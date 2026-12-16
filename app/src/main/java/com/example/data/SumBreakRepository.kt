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

            // Always verify against the server first so deleting users/{uid} in Firebase Console
            // never gets masked by offline disk cache, and any orphaned subcollections are purged cleanly.
            var checkedServer = false
            val snapshot = try {
                val serverSnap = docRef.get(Source.SERVER).await()
                checkedServer = true
                serverSnap
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                docRef.get().await()
            }

            if (!snapshot.exists()) {
                if (checkedServer) {
                    purgeUserSubcollections(uid, source = Source.SERVER)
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
                docRef.set(payload).await()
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
            val userRef = db.collection("users").document(uid)
            runCatching { userRef.delete().await() }
            val safeName = (displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Puzzle Master")
                .take(60)
            userRef.set(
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
            ).await()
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
        val refs = mutableListOf<DocumentReference>()
        val levelsSnap = try {
            userDoc.collection("levelProgress").get(source).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            userDoc.collection("levelProgress").get().await()
        }
        for (doc in levelsSnap.documents) {
            refs.add(doc.reference)
        }

        val dailySnap = try {
            userDoc.collection("dailyCompletions").get(source).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            userDoc.collection("dailyCompletions").get().await()
        }
        for (doc in dailySnap.documents) {
            refs.add(doc.reference)
        }

        if (refs.isEmpty()) return
        for (chunk in refs.chunked(400)) {
            val batch = db.batch()
            for (ref in chunk) {
                batch.delete(ref)
            }
            batch.commit().await()
        }
    }

    suspend fun recordHintUsed(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            var snap = docRef.get().await()
            if (!snap.exists()) {
                ensureUserProfile(uid, auth.currentUser?.displayName)
                snap = docRef.get().await()
            }
            val currentHints = (snap.getLong("hintsUsed") ?: 0L).coerceAtMost(99999L)
            docRef.update(
                mapOf(
                    "hintsUsed" to (currentHints + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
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

            ensureUserProfile(uid, displayName)

            val levelRef = db.collection("users").document(uid)
                .collection("levelProgress").document(levelKey)
            val existingLevelSnap = levelRef.get().await()
            val isNewLevelClear = !existingLevelSnap.exists()

            if (isNewLevelClear) {
                val payload = mapOf(
                    "userId" to uid,
                    "levelKey" to levelKey,
                    "stars" to clampedStars,
                    "bestScore" to clampedScore,
                    "bestMoves" to clampedMoves,
                    "bestTimeSec" to clampedTime,
                    "solvedWithoutSolution" to solvedWithoutSolution,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                levelRef.set(payload).await()
            } else {
                val prevStars = existingLevelSnap.getLong("stars") ?: 1L
                val prevBestScore = existingLevelSnap.getLong("bestScore") ?: 0L
                val prevBestMoves = existingLevelSnap.getLong("bestMoves") ?: 1000L
                val prevBestTime = existingLevelSnap.getLong("bestTimeSec") ?: 86400L
                val prevClean = existingLevelSnap.getBoolean("solvedWithoutSolution") ?: false

                levelRef.update(
                    mapOf(
                        "stars" to maxOf(prevStars, clampedStars),
                        "bestScore" to maxOf(prevBestScore, clampedScore),
                        "bestMoves" to minOf(prevBestMoves, clampedMoves),
                        "bestTimeSec" to minOf(prevBestTime, clampedTime),
                        "solvedWithoutSolution" to (prevClean || solvedWithoutSolution),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val prevTotalScore = userSnap.getLong("totalScore") ?: 0L
            val prevLevelsCompleted = userSnap.getLong("levelsCompleted") ?: 0L
            val prevMerges = userSnap.getLong("totalMerges") ?: 0L

            userRef.update(
                mapOf(
                    "totalScore" to (prevTotalScore + clampedScore).coerceAtMost(100_000_000L),
                    "levelsCompleted" to (prevLevelsCompleted + if (isNewLevelClear) 1L else 0L).coerceAtMost(1000L),
                    "totalMerges" to (prevMerges + clampedMoves).coerceAtMost(10_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(Unit)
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

            ensureUserProfile(uid, displayName)

            val clampedStars = stars.coerceIn(1, 3).toLong()
            val clampedScore = score.coerceIn(0, 1_000_000).toLong()
            val clampedMoves = moves.coerceIn(1, 1_000).toLong()
            val clampedTime = timeSec.coerceIn(0, 86_400).toLong()

            val dailyRef = db.collection("users").document(uid)
                .collection("dailyCompletions").document(dateKey)
            val existingDaily = dailyRef.get().await()
            val isNewDaily = !existingDaily.exists()

            if (isNewDaily) {
                dailyRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "score" to clampedScore,
                        "moves" to clampedMoves,
                        "timeSec" to clampedTime,
                        "stars" to clampedStars,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val prevScore = existingDaily.getLong("score") ?: 0L
                val prevMoves = existingDaily.getLong("moves") ?: 1000L
                val prevTime = existingDaily.getLong("timeSec") ?: 86400L
                val prevStars = existingDaily.getLong("stars") ?: 1L
                dailyRef.update(
                    mapOf(
                        "score" to maxOf(prevScore, clampedScore),
                        "moves" to minOf(prevMoves, clampedMoves),
                        "timeSec" to minOf(prevTime, clampedTime),
                        "stars" to maxOf(prevStars, clampedStars),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val prevTotalScore = userSnap.getLong("totalScore") ?: 0L
            val prevMerges = userSnap.getLong("totalMerges") ?: 0L
            val prevStreak = userSnap.getLong("dailyStreak") ?: 0L
            val prevLastDaily = userSnap.getString("lastDailyDate")

            val newStreak = if (isNewDaily && prevLastDaily != dateKey) {
                if (isYesterday(prevLastDaily, dateKey)) prevStreak + 1L else maxOf(1L, prevStreak)
            } else {
                maxOf(1L, prevStreak)
            }

            userRef.update(
                mapOf(
                    "totalScore" to (prevTotalScore + clampedScore).coerceAtMost(100_000_000L),
                    "totalMerges" to (prevMerges + clampedMoves).coerceAtMost(10_000_000L),
                    "dailyStreak" to newStreak.coerceAtMost(10_000L),
                    "lastDailyDate" to dateKey,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(Unit)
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
            ensureUserProfile(uid, displayName)
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val prevScore = userSnap.getLong("totalScore") ?: 0L
            val prevMerges = userSnap.getLong("totalMerges") ?: 0L
            userRef.update(
                mapOf(
                    "totalScore" to (prevScore + score.coerceIn(0, 1_000_000)).coerceAtMost(100_000_000L),
                    "totalMerges" to (prevMerges + moves.coerceIn(1, 1000)).coerceAtMost(10_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun isYesterday(prevDate: String?, todayDate: String): Boolean {
        if (prevDate.isNullOrBlank()) return false
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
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
