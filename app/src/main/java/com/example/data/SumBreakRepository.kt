package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface AccountDeletionOutcome {
    data object DeletedCompletely : AccountDeletionOutcome
    data object CloudDataClearedNeedsReauth : AccountDeletionOutcome
}

class SumBreakRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeUserStats(userId: String): Flow<UserStats?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLevelProgress(userId: String): Flow<List<LevelProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/levelProgress"
        emitAll(
            db.collection("users").document(uid).collection("levelProgress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LevelProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDailyCompletions(userId: String): Flow<List<DailyCompletion>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/dailyCompletions"
        emitAll(
            db.collection("users").document(uid).collection("dailyCompletions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, displayName: String?): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeName = (displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Puzzle Master")
                .take(60)
            val docRef = db.collection("users").document(uid)

            // Briefly probe the server on startup so deleting users/{uid} in Firebase Console
            // is detected immediately, while offline sessions fall back within 2 seconds.
            var checkedServer = false
            val snapshot = try {
                val serverSnap = kotlinx.coroutines.withTimeoutOrNull(2000L) {
                    docRef.get(Source.SERVER).await()
                }
                if (serverSnap != null) {
                    checkedServer = true
                    serverSnap
                } else {
                    docRef.get(Source.DEFAULT).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                docRef.get(Source.DEFAULT).await()
            }

            if (!snapshot.exists()) {
                if (checkedServer) {
                    purgeUserSubcollections(uid, source = Source.SERVER)
                    purgeUserSubcollections(uid, source = Source.CACHE)
                }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "totalScore" to 0L,
                    "levelsCompleted" to 0L,
                    "totalMerges" to 0L,
                    "hintsUsed" to 0L,
                    "dailyStreak" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                val task = docRef.set(payload)
                kotlinx.coroutines.withTimeoutOrNull(2000L) { task.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetUserProgress(userId: String, displayName: String?): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            purgeUserSubcollections(uid, source = Source.DEFAULT)
            purgeUserSubcollections(uid, source = Source.CACHE)
            val userRef = db.collection("users").document(uid)
            runCatching { kotlinx.coroutines.withTimeoutOrNull(2500L) { userRef.delete().await() } }
            val safeName = (displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Puzzle Master")
                .take(60)
            val setTask = userRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "totalScore" to 0L,
                    "levelsCompleted" to 0L,
                    "totalMerges" to 0L,
                    "hintsUsed" to 0L,
                    "dailyStreak" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            kotlinx.coroutines.withTimeoutOrNull(2500L) { setTask.await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccountAndData(userId: String): Result<AccountDeletionOutcome> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            purgeUserSubcollections(uid, source = Source.DEFAULT)
            purgeUserSubcollections(uid, source = Source.CACHE)
            db.collection("users").document(uid).delete().await()

            val user = auth.currentUser
            if (user == null) {
                return Result.success(AccountDeletionOutcome.DeletedCompletely)
            }
            return try {
                user.delete().await()
                Result.success(AccountDeletionOutcome.DeletedCompletely)
            } catch (_: FirebaseAuthRecentLoginRequiredException) {
                Result.success(AccountDeletionOutcome.CloudDataClearedNeedsReauth)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun purgeUserSubcollections(uid: String, source: Source) {
        val userDoc = db.collection("users").document(uid)
        val refs = LinkedHashSet<DocumentReference>()
        val levelsSnap = try {
            userDoc.collection("levelProgress").get(source).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        levelsSnap?.documents?.forEach { refs.add(it.reference) }

        val dailySnap = try {
            userDoc.collection("dailyCompletions").get(source).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        dailySnap?.documents?.forEach { refs.add(it.reference) }

        if (refs.isEmpty()) return
        for (chunk in refs.chunked(400)) {
            val batch = db.batch()
            for (ref in chunk) {
                batch.delete(ref)
            }
            val task = batch.commit()
            kotlinx.coroutines.withTimeoutOrNull(2500L) { task.await() }
        }
    }

    suspend fun recordHintUsed(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get(Source.DEFAULT).await()
            if (!snap.exists()) {
                val safeName = (auth.currentUser?.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Puzzle Master")
                    .take(60)
                val task = docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "totalScore" to 0L,
                        "levelsCompleted" to 0L,
                        "totalMerges" to 0L,
                        "hintsUsed" to 1L,
                        "dailyStreak" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                kotlinx.coroutines.withTimeoutOrNull(2000L) { task.await() }
            } else {
                val currentHints = (snap.getLong("hintsUsed") ?: 0L).coerceIn(0L, 99999L)
                val task = docRef.update(
                    mapOf(
                        "hintsUsed" to (currentHints + 1L).coerceAtMost(100_000L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                kotlinx.coroutines.withTimeoutOrNull(2000L) { task.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordCampaignVictory(
        userId: String,
        displayName: String?,
        levelKey: String,
        stars: Int,
        score: Int,
        moves: Int,
        timeSec: Int,
        solvedWithoutSolution: Boolean,
    ): Result<Unit> {
        val levelPath = "users/$userId/levelProgress/$levelKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(levelKey.isNotBlank() && levelKey.length <= 64) { "Invalid levelKey" }

            val clampedStars = stars.coerceIn(1, 3).toLong()
            val clampedScore = score.coerceIn(0, 1_000_000).toLong()
            val clampedMoves = moves.coerceIn(1, 1_000).toLong()
            val clampedTime = timeSec.coerceIn(0, 86_400).toLong()
            val safeName = (displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Puzzle Master").take(60)

            val userRef = db.collection("users").document(uid)
            val levelRef = userRef.collection("levelProgress").document(levelKey)

            val userSnap = userRef.get(Source.DEFAULT).await()
            val existingLevelSnap = levelRef.get(Source.DEFAULT).await()
            val isNewLevelClear = !existingLevelSnap.exists()

            val batch = db.batch()
            if (isNewLevelClear) {
                batch.set(
                    levelRef,
                    mapOf(
                        "userId" to uid,
                        "levelKey" to levelKey,
                        "stars" to clampedStars,
                        "bestScore" to clampedScore,
                        "bestMoves" to clampedMoves,
                        "bestTimeSec" to clampedTime,
                        "solvedWithoutSolution" to solvedWithoutSolution,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                val prevStars = existingLevelSnap.getLong("stars") ?: 1L
                val prevBestScore = existingLevelSnap.getLong("bestScore") ?: 0L
                val prevBestMoves = existingLevelSnap.getLong("bestMoves") ?: 1000L
                val prevBestTime = existingLevelSnap.getLong("bestTimeSec") ?: 86400L
                val prevClean = existingLevelSnap.getBoolean("solvedWithoutSolution") ?: false

                batch.update(
                    levelRef,
                    mapOf(
                        "stars" to maxOf(prevStars, clampedStars),
                        "bestScore" to maxOf(prevBestScore, clampedScore),
                        "bestMoves" to minOf(prevBestMoves, clampedMoves),
                        "bestTimeSec" to minOf(prevBestTime, clampedTime),
                        "solvedWithoutSolution" to (prevClean || solvedWithoutSolution),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            if (!userSnap.exists()) {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "totalScore" to clampedScore.coerceAtMost(100_000_000L),
                        "levelsCompleted" to 1L,
                        "totalMerges" to clampedMoves.coerceAtMost(10_000_000L),
                        "hintsUsed" to 0L,
                        "dailyStreak" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                val prevTotalScore = userSnap.getLong("totalScore") ?: 0L
                val prevLevelsCompleted = userSnap.getLong("levelsCompleted") ?: 0L
                val prevMerges = userSnap.getLong("totalMerges") ?: 0L
                batch.update(
                    userRef,
                    mapOf(
                        "totalScore" to (prevTotalScore + clampedScore).coerceAtMost(100_000_000L),
                        "levelsCompleted" to (prevLevelsCompleted + if (isNewLevelClear) 1L else 0L).coerceAtMost(1000L),
                        "totalMerges" to (prevMerges + clampedMoves).coerceAtMost(10_000_000L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            val commitTask = batch.commit()
            val acked = kotlinx.coroutines.withTimeoutOrNull(2500L) {
                commitTask.await()
                true
            } ?: false
            if (acked) Result.success(Unit)
            else Result.failure(IllegalStateException("Queued offline"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, levelPath)
            Result.failure(e)
        }
    }

    suspend fun recordDailyVictory(
        userId: String,
        displayName: String?,
        dateKey: String,
        stars: Int,
        score: Int,
        moves: Int,
        timeSec: Int,
    ): Result<Unit> {
        val dailyPath = "users/$userId/dailyCompletions/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) { "Invalid dateKey" }

            val clampedStars = stars.coerceIn(1, 3).toLong()
            val clampedScore = score.coerceIn(0, 1_000_000).toLong()
            val clampedMoves = moves.coerceIn(1, 1_000).toLong()
            val clampedTime = timeSec.coerceIn(0, 86_400).toLong()
            val safeName = (displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Puzzle Master").take(60)

            val userRef = db.collection("users").document(uid)
            val dailyRef = userRef.collection("dailyCompletions").document(dateKey)
            val userSnap = userRef.get(Source.DEFAULT).await()
            val existingDaily = dailyRef.get(Source.DEFAULT).await()
            val isNewDaily = !existingDaily.exists()

            val batch = db.batch()
            if (isNewDaily) {
                batch.set(
                    dailyRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "score" to clampedScore,
                        "moves" to clampedMoves,
                        "timeSec" to clampedTime,
                        "stars" to clampedStars,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                val prevScore = existingDaily.getLong("score") ?: 0L
                val prevMoves = existingDaily.getLong("moves") ?: 1000L
                val prevTime = existingDaily.getLong("timeSec") ?: 86400L
                val prevStars = existingDaily.getLong("stars") ?: 1L
                batch.update(
                    dailyRef,
                    mapOf(
                        "score" to maxOf(prevScore, clampedScore),
                        "moves" to minOf(prevMoves, clampedMoves),
                        "timeSec" to minOf(prevTime, clampedTime),
                        "stars" to maxOf(prevStars, clampedStars),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            if (!userSnap.exists()) {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "totalScore" to clampedScore.coerceAtMost(100_000_000L),
                        "levelsCompleted" to 0L,
                        "totalMerges" to clampedMoves.coerceAtMost(10_000_000L),
                        "hintsUsed" to 0L,
                        "dailyStreak" to 1L,
                        "lastDailyDate" to dateKey,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                val prevTotalScore = userSnap.getLong("totalScore") ?: 0L
                val prevMerges = userSnap.getLong("totalMerges") ?: 0L
                val prevStreak = userSnap.getLong("dailyStreak") ?: 0L
                val prevLastDaily = userSnap.getString("lastDailyDate")

                val newStreak = when {
                    prevLastDaily == dateKey -> maxOf(1L, prevStreak)
                    isYesterday(prevLastDaily, dateKey) -> (prevStreak + 1L).coerceAtMost(10_000L)
                    else -> 1L
                }

                batch.update(
                    userRef,
                    mapOf(
                        "totalScore" to (prevTotalScore + clampedScore).coerceAtMost(100_000_000L),
                        "totalMerges" to (prevMerges + clampedMoves).coerceAtMost(10_000_000L),
                        "dailyStreak" to newStreak,
                        "lastDailyDate" to dateKey,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            val commitTask = batch.commit()
            val acked = kotlinx.coroutines.withTimeoutOrNull(2500L) {
                commitTask.await()
                true
            } ?: false
            if (acked) Result.success(Unit)
            else Result.failure(IllegalStateException("Queued offline"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, dailyPath)
            Result.failure(e)
        }
    }

    suspend fun recordArcadeVictory(
        userId: String,
        displayName: String?,
        score: Int,
        moves: Int,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get(Source.DEFAULT).await()
            val safeName = (displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Puzzle Master").take(60)
            val addScore = score.coerceIn(0, 1_000_000).toLong()
            val addMoves = moves.coerceIn(1, 1_000).toLong()

            val task = if (!userSnap.exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "totalScore" to addScore.coerceAtMost(100_000_000L),
                        "levelsCompleted" to 0L,
                        "totalMerges" to addMoves.coerceAtMost(10_000_000L),
                        "hintsUsed" to 0L,
                        "dailyStreak" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                val prevScore = userSnap.getLong("totalScore") ?: 0L
                val prevMerges = userSnap.getLong("totalMerges") ?: 0L
                userRef.update(
                    mapOf(
                        "totalScore" to (prevScore + addScore).coerceAtMost(100_000_000L),
                        "totalMerges" to (prevMerges + addMoves).coerceAtMost(10_000_000L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            val acked = kotlinx.coroutines.withTimeoutOrNull(2500L) {
                task.await()
                true
            } ?: false
            if (acked) Result.success(Unit)
            else Result.failure(IllegalStateException("Queued offline"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeAppUpdateConfig(): Flow<AppUpdateConfig?> = flow {
        val path = "appConfig/updates"
        emitAll(
            db.collection("appConfig").document("updates")
                .snapshots()
                .map { snapshot -> parseAppUpdateConfig(snapshot) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun fetchAppUpdateConfig(): AppUpdateConfig? {
        val path = "appConfig/updates"
        return try {
            val docRef = db.collection("appConfig").document("updates")
            val serverSnap = kotlinx.coroutines.withTimeoutOrNull(2500L) {
                docRef.get(Source.SERVER).await()
            }
            if (serverSnap != null) {
                parseAppUpdateConfig(serverSnap)
            } else {
                parseAppUpdateConfig(docRef.get(Source.DEFAULT).await())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    private fun parseAppUpdateConfig(snapshot: DocumentSnapshot?): AppUpdateConfig? {
        if (snapshot == null || !snapshot.exists()) return null
        val enabled = (snapshot.get("enabled") as? Boolean) ?: true
        val latestCode = (snapshot.get("latestVersionCode") as? Number)?.toInt() ?: 0
        val latestName = (snapshot.get("latestVersionName") as? String)?.trim().orEmpty()
        val minSupported = (snapshot.get("minSupportedVersionCode") as? Number)?.toInt() ?: 0
        val forceUpdate = (snapshot.get("forceUpdate") as? Boolean) ?: false
        val title = (snapshot.get("title") as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Update Available"
        val message = (snapshot.get("message") as? String)?.trim().orEmpty()
        val downloadUrl = (snapshot.get("downloadUrl") as? String)?.trim().orEmpty()
        return AppUpdateConfig(
            enabled = enabled,
            latestVersionCode = latestCode,
            latestVersionName = latestName,
            minSupportedVersionCode = minSupported,
            forceUpdate = forceUpdate,
            title = title,
            message = message,
            downloadUrl = downloadUrl,
        )
    }

    internal fun isYesterday(prevDate: String?, todayDate: String): Boolean {
        if (prevDate.isNullOrBlank()) return false
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val d1 = fmt.parse(prevDate)?.time ?: return false
            val d2 = fmt.parse(todayDate)?.time ?: return false
            val diffDays = (d2 - d1) / (1000L * 60L * 60L * 24L)
            diffDays == 1L
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        fun todayDateKey(): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
    }
}
