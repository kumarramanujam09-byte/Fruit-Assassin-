package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "ShadowNinja",
    val playerCode: String = "FA-100001",
    val avatarId: String = "ninja_classic",
    val avatarBgId: String = "bg_obsidian",
    val profileThemeId: String = "theme_dark_gold",
    val usernameColorId: String = "color_gold",
    val nameBadgeId: String = "badge_none",
    val fontStyleId: String = "font_cinzel",
    val coins: Long = 1000L,
    val gems: Long = 10L,
    val energy: Long = 10L,
    val extraHearts: Long = 3L,
    val xp: Long = 0L,
    val highestUnlockedLevel: Long = 1L,
    val totalScore: Long = 0L,
    val bestScore: Long = 0L,
    val endlessBestScore: Long = 0L,
    val bestSurvivalSeconds: Long = 0L,
    val totalGamesPlayed: Long = 0L,
    val totalFruitsSliced: Long = 0L,
    val totalCombos: Long = 0L,
    val highestCombo: Long = 0L,
    val totalPlaytimeSeconds: Long = 0L,
    val equippedBladeId: String = "classic_katana",
    val equippedBackgroundId: String = "wood_dark",
    val vipUnlocked: Boolean = false,
    val adsFreeUnlocked: Boolean = false,
    val unlockedBlades: List<String> = listOf("classic_katana"),
    val unlockedBackgrounds: List<String> = listOf("wood_dark"),
    val unlockedAvatars: List<String> = listOf("ninja_classic"),
    val unlockedProfileThemes: List<String> = listOf("theme_dark_gold"),
    val unlockedAchievements: List<String> = emptyList(),
    val dailyStreak: Long = 0L,
    val lastDailyClaimDay: String = "",
    val lastSpinDay: String = "",
    val lastSpinTimestampMs: Long = 0L,
    val favoriteMode: String = "Campaign",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "username" to username.take(24).ifBlank { "ShadowNinja" },
        "playerCode" to playerCode,
        "avatarId" to avatarId,
        "avatarBgId" to avatarBgId,
        "profileThemeId" to profileThemeId,
        "usernameColorId" to usernameColorId,
        "nameBadgeId" to nameBadgeId,
        "fontStyleId" to fontStyleId,
        "coins" to coins.coerceAtLeast(0L),
        "gems" to gems.coerceAtLeast(0L),
        "energy" to energy.coerceAtLeast(0L),
        "extraHearts" to extraHearts.coerceAtLeast(0L),
        "xp" to xp.coerceAtLeast(0L),
        "highestUnlockedLevel" to highestUnlockedLevel.coerceIn(1L, 1500L),
        "totalScore" to totalScore.coerceAtLeast(0L),
        "bestScore" to bestScore.coerceAtLeast(0L),
        "endlessBestScore" to endlessBestScore.coerceAtLeast(0L),
        "bestSurvivalSeconds" to bestSurvivalSeconds.coerceAtLeast(0L),
        "totalGamesPlayed" to totalGamesPlayed.coerceAtLeast(0L),
        "totalFruitsSliced" to totalFruitsSliced.coerceAtLeast(0L),
        "totalCombos" to totalCombos.coerceAtLeast(0L),
        "highestCombo" to highestCombo.coerceAtLeast(0L),
        "totalPlaytimeSeconds" to totalPlaytimeSeconds.coerceAtLeast(0L),
        "equippedBladeId" to equippedBladeId,
        "equippedBackgroundId" to equippedBackgroundId,
        "vipUnlocked" to vipUnlocked,
        "adsFreeUnlocked" to adsFreeUnlocked,
        "unlockedBlades" to unlockedBlades.take(30),
        "unlockedBackgrounds" to unlockedBackgrounds.take(20),
        "unlockedAvatars" to unlockedAvatars.take(30),
        "unlockedProfileThemes" to unlockedProfileThemes.take(20),
        "unlockedAchievements" to unlockedAchievements.take(20),
        "dailyStreak" to dailyStreak.coerceIn(0L, 3650L),
        "lastDailyClaimDay" to lastDailyClaimDay.take(20),
        "lastSpinDay" to lastSpinDay.take(20),
        "lastSpinTimestampMs" to lastSpinTimestampMs.coerceAtLeast(0L),
        "favoriteMode" to favoriteMode.take(30),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LevelProgress(
    @DocumentId val id: String = "",
    val levelNumber: Long = 1L,
    val stars: Long = 0L,
    val bestScore: Long = 0L,
    val bestAccuracy: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SpinHistoryEntry(
    @DocumentId val id: String = "",
    val dateLabel: String = "",
    val rewardLabel: String = "",
    val coinsWon: Long = 0L,
    val jackpot: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SplitScreenMatch(
    @DocumentId val id: String = "",
    val player1Name: String = "Player 1",
    val player2Name: String = "Player 2",
    val player1Score: Long = 0L,
    val player2Score: Long = 0L,
    val player1Combo: Long = 0L,
    val player2Combo: Long = 0L,
    val winnerName: String = "Draw",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Ninja",
    val avatarId: String = "ninja_classic",
    val rankTitle: String = "Beginner Ninja",
    val totalScore: Long = 0L,
    val bestScore: Long = 0L,
    val highestUnlockedLevel: Long = 1L,
    val equippedBladeId: String = "classic_katana",
    val visibility: String = "public",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
