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

@Keep
@IgnoreExtraProperties
data class AppUpdateConfig(
    val enabled: Boolean = true,
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val minSupportedVersionCode: Int = 0,
    val forceUpdate: Boolean = false,
    val title: String = "Update Available",
    val message: String = "",
    val downloadUrl: String = "",
) {
    fun isMandatoryFor(currentVersionCode: Int): Boolean =
        enabled && (forceUpdate || minSupportedVersionCode > currentVersionCode)

    fun isUpdateAvailableFor(
        currentVersionCode: Int,
        currentVersionName: String,
    ): Boolean {
        if (!enabled) return false
        if (minSupportedVersionCode > currentVersionCode) return true
        if (latestVersionCode > 0) return latestVersionCode > currentVersionCode
        if (latestVersionName.isNotBlank()) {
            return compareVersionNames(latestVersionName, currentVersionName) > 0
        }
        return false
    }

    fun sanitizedDownloadUrl(): String? {
        val trimmed = downloadUrl.trim()
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return trimmed
        }
        return null
    }

    companion object {
        fun compareVersionNames(remote: String, current: String): Int {
            val remoteParts = remote.trim().removePrefix("v").removePrefix("V")
                .split('.').map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
            val currentParts = current.trim().removePrefix("v").removePrefix("V")
                .split('.').map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r.compareTo(c)
            }
            return 0
        }
    }
}
