const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write any user stats, level progress, or daily completions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("levelProgress").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalScore: 0,
      levelsCompleted: 0,
      totalMerges: 0,
      hintsUsed: 0,
      dailyStreak: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid UserStats create and partial update succeed; shadow/immutable edits fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalScore: 500,
      levelsCompleted: 2,
      totalMerges: 18,
      hintsUsed: 1,
      dailyStreak: 1,
      lastDailyDate: "2026-12-16",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalScore: 1200,
      levelsCompleted: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalScore: 2000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner: LevelProgress create, update, list, and @DocumentId id rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelProgress").doc("w1_l1").set({
      userId: ALICE_UID,
      levelKey: "w1_l1",
      stars: 3,
      bestScore: 950,
      bestMoves: 8,
      bestTimeSec: 19,
      solvedWithoutSolution: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelProgress").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelProgress").doc("w1_l1").update({
      bestScore: 1100,
      bestTimeSec: 14,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // @DocumentId `id` field in body must be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelProgress").doc("w1_l2").set({
      id: "w1_l2",
      userId: ALICE_UID,
      levelKey: "w1_l2",
      stars: 2,
      bestScore: 600,
      bestMoves: 10,
      bestTimeSec: 30,
      solvedWithoutSolution: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid stars > 3 must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelProgress").doc("w1_l3").set({
      userId: ALICE_UID,
      levelKey: "w1_l3",
      stars: 5,
      bestScore: 600,
      bestMoves: 10,
      bestTimeSec: 30,
      solvedWithoutSolution: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Authenticated owner: DailyCompletion create & query succeed; invalid date format fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyCompletions").doc("2026-12-16").set({
      userId: ALICE_UID,
      dateKey: "2026-12-16",
      score: 1450,
      moves: 15,
      timeSec: 42,
      stars: 3,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyCompletions").get()
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyCompletions").doc("bad-date").set({
      userId: ALICE_UID,
      dateKey: "bad-date",
      score: 1450,
      moves: 15,
      timeSec: 42,
      stars: 3,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's documents", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      totalScore: 250,
      levelsCompleted: 1,
      totalMerges: 8,
      hintsUsed: 0,
      dailyStreak: 0,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("levelProgress").doc("w1_l1").set({
      userId: BOB_UID,
      levelKey: "w1_l1",
      stars: 2,
      bestScore: 250,
      bestMoves: 8,
      bestTimeSec: 25,
      solvedWithoutSolution: true,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("levelProgress").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("levelProgress").doc("w1_l1").update({
      stars: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
});

test("Authenticated owner: can delete own levelProgress, dailyCompletions, and user profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalScore: 500,
      levelsCompleted: 1,
      totalMerges: 8,
      hintsUsed: 0,
      dailyStreak: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelProgress").doc("w1_l1").set({
      userId: ALICE_UID,
      levelKey: "w1_l1",
      stars: 3,
      bestScore: 500,
      bestMoves: 8,
      bestTimeSec: 15,
      solvedWithoutSolution: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyCompletions").doc("2026-12-16").set({
      userId: ALICE_UID,
      dateKey: "2026-12-16",
      score: 900,
      moves: 12,
      timeSec: 30,
      stars: 3,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelProgress").doc("w1_l1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyCompletions").doc("2026-12-16").delete()
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("AppConfig updates doc: readable by anyone, other docIds/list/writes rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("appConfig").doc("updates").set({
      enabled: true,
      latestVersionCode: 6,
      latestVersionName: "1.0.5",
      forceUpdate: false,
      title: "Update Available",
      message: "New version is ready.",
      downloadUrl: "https://github.com/example/sumbreak/releases/latest",
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(unauthDb.collection("appConfig").doc("updates").get());
  await assertSucceeds(aliceDb.collection("appConfig").doc("updates").get());

  // Other document IDs, collection listing, and all client writes must fail
  await assertFails(aliceDb.collection("appConfig").doc("secrets").get());
  await assertFails(aliceDb.collection("appConfig").get());
  await assertFails(
    aliceDb.collection("appConfig").doc("updates").set({
      enabled: false,
      latestVersionCode: 99,
    })
  );
  await assertFails(
    aliceDb.collection("appConfig").doc("updates").update({
      downloadUrl: "https://evil.example.com",
    })
  );
  await assertFails(aliceDb.collection("appConfig").doc("updates").delete());
});
