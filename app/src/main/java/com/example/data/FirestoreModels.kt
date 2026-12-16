package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserStats(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val totalScore: Long = 0L,
    val levelsCompleted: Long = 0L,
    val totalMerges: Long = 0L,
    val hintsUsed: Long = 0L,
    val dailyStreak: Long = 0L,
    val lastDailyDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LevelProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val levelKey: String = "",
    val stars: Long = 1L,
    val bestScore: Long = 0L,
    val bestMoves: Long = 1L,
    val bestTimeSec: Long = 0L,
    val solvedWithoutSolution: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DailyCompletion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val score: Long = 0L,
    val moves: Long = 1L,
    val timeSec: Long = 0L,
    val stars: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
