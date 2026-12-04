package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LevelProgress
import com.example.model.SpinHistoryEntry
import com.example.model.SplitScreenMatch
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.guestProgressDataStore by preferencesDataStore(name = "fruit_assassin_guest_progress")

class LocalProgressStore(private val context: Context) {

    private object Keys {
        val PROFILE_JSON = stringPreferencesKey("guest_profile_json")
        val LEVEL_PROGRESS_JSON = stringPreferencesKey("guest_level_progress_json")
        val SPIN_HISTORY_JSON = stringPreferencesKey("guest_spin_history_json")
        val SPLIT_MATCHES_JSON = stringPreferencesKey("guest_split_matches_json")
    }

    val profileFlow: Flow<UserProfile> = context.guestProgressDataStore.data.map { prefs ->
        decodeProfile(prefs[Keys.PROFILE_JSON])
    }

    val levelProgressFlow: Flow<Map<Int, LevelProgress>> = context.guestProgressDataStore.data.map { prefs ->
        decodeLevelProgress(prefs[Keys.LEVEL_PROGRESS_JSON])
    }

    val spinHistoryFlow: Flow<List<SpinHistoryEntry>> = context.guestProgressDataStore.data.map { prefs ->
        decodeSpinHistory(prefs[Keys.SPIN_HISTORY_JSON])
    }

    val splitMatchesFlow: Flow<List<SplitScreenMatch>> = context.guestProgressDataStore.data.map { prefs ->
        decodeSplitMatches(prefs[Keys.SPLIT_MATCHES_JSON])
    }

    suspend fun updateProfile(transform: (UserProfile) -> UserProfile) {
        context.guestProgressDataStore.edit { prefs ->
            val current = decodeProfile(prefs[Keys.PROFILE_JSON])
            val updated = transform(current)
            prefs[Keys.PROFILE_JSON] = encodeProfile(updated)
        }
    }

    suspend fun saveLevelProgress(levelNumber: Int, stars: Int, score: Int, accuracy: Int) {
        val safeLevel = levelNumber.coerceIn(1, 1500)
        val safeStars = stars.coerceIn(0, 3).toLong()
        val safeScore = score.coerceAtLeast(0).toLong()
        val safeAccuracy = accuracy.coerceIn(0, 100).toLong()

        context.guestProgressDataStore.edit { prefs ->
            val map = decodeLevelProgress(prefs[Keys.LEVEL_PROGRESS_JSON]).toMutableMap()
            val prev = map[safeLevel]
            map[safeLevel] = if (prev == null) {
                LevelProgress(
                    id = "level_$safeLevel",
                    levelNumber = safeLevel.toLong(),
                    stars = safeStars,
                    bestScore = safeScore,
                    bestAccuracy = safeAccuracy
                )
            } else {
                prev.copy(
                    stars = maxOf(prev.stars, safeStars),
                    bestScore = maxOf(prev.bestScore, safeScore),
                    bestAccuracy = maxOf(prev.bestAccuracy, safeAccuracy)
                )
            }
            prefs[Keys.LEVEL_PROGRESS_JSON] = encodeLevelProgress(map)
        }
    }

    suspend fun addSpinHistory(dateLabel: String, rewardLabel: String, coinsWon: Int, jackpot: Boolean) {
        context.guestProgressDataStore.edit { prefs ->
            val current = decodeSpinHistory(prefs[Keys.SPIN_HISTORY_JSON]).toMutableList()
            val entry = SpinHistoryEntry(
                id = UUID.randomUUID().toString(),
                dateLabel = dateLabel.take(40),
                rewardLabel = rewardLabel.take(40),
                coinsWon = coinsWon.coerceAtLeast(0).toLong(),
                jackpot = jackpot
            )
            current.add(0, entry)
            prefs[Keys.SPIN_HISTORY_JSON] = encodeSpinHistory(current.take(5))
        }
    }

    suspend fun addSplitMatch(
        player1Name: String,
        player2Name: String,
        player1Score: Int,
        player2Score: Int,
        player1Combo: Int,
        player2Combo: Int,
        winnerName: String
    ) {
        context.guestProgressDataStore.edit { prefs ->
            val current = decodeSplitMatches(prefs[Keys.SPLIT_MATCHES_JSON]).toMutableList()
            val entry = SplitScreenMatch(
                id = UUID.randomUUID().toString(),
                player1Name = player1Name.trim().take(24).ifBlank { "Player 1" },
                player2Name = player2Name.trim().take(24).ifBlank { "Player 2" },
                player1Score = player1Score.coerceAtLeast(0).toLong(),
                player2Score = player2Score.coerceAtLeast(0).toLong(),
                player1Combo = player1Combo.coerceIn(0, 500).toLong(),
                player2Combo = player2Combo.coerceIn(0, 500).toLong(),
                winnerName = winnerName.trim().take(30).ifBlank { "Draw" }
            )
            current.add(0, entry)
            prefs[Keys.SPLIT_MATCHES_JSON] = encodeSplitMatches(current.take(15))
        }
    }

    private fun defaultGuestProfile(): UserProfile = UserProfile(
        id = "guest_ninja",
        userId = "guest_ninja",
        username = "ShadowNinja",
        playerCode = "FA-GUEST1",
        coins = 1200L,
        xp = 0L,
        highestUnlockedLevel = 1L
    )

    private fun decodeProfile(raw: String?): UserProfile {
        if (raw.isNullOrBlank()) return defaultGuestProfile()
        return try {
            val o = JSONObject(raw)
            val fallback = defaultGuestProfile()
            UserProfile(
                id = o.optString("id", fallback.id),
                userId = o.optString("userId", fallback.userId),
                username = o.optString("username", fallback.username),
                playerCode = o.optString("playerCode", fallback.playerCode),
                avatarId = o.optString("avatarId", fallback.avatarId),
                avatarBgId = o.optString("avatarBgId", fallback.avatarBgId),
                profileThemeId = o.optString("profileThemeId", fallback.profileThemeId),
                usernameColorId = o.optString("usernameColorId", fallback.usernameColorId),
                nameBadgeId = o.optString("nameBadgeId", fallback.nameBadgeId),
                fontStyleId = o.optString("fontStyleId", fallback.fontStyleId),
                coins = o.optLong("coins", fallback.coins),
                gems = o.optLong("gems", fallback.gems),
                energy = o.optLong("energy", fallback.energy),
                extraHearts = o.optLong("extraHearts", fallback.extraHearts),
                xp = o.optLong("xp", fallback.xp),
                highestUnlockedLevel = o.optLong("highestUnlockedLevel", fallback.highestUnlockedLevel).coerceIn(1L, 1500L),
                totalScore = o.optLong("totalScore", fallback.totalScore),
                bestScore = o.optLong("bestScore", fallback.bestScore),
                endlessBestScore = o.optLong("endlessBestScore", fallback.endlessBestScore),
                bestSurvivalSeconds = o.optLong("bestSurvivalSeconds", fallback.bestSurvivalSeconds),
                totalGamesPlayed = o.optLong("totalGamesPlayed", fallback.totalGamesPlayed),
                totalFruitsSliced = o.optLong("totalFruitsSliced", fallback.totalFruitsSliced),
                totalCombos = o.optLong("totalCombos", fallback.totalCombos),
                highestCombo = o.optLong("highestCombo", fallback.highestCombo),
                totalPlaytimeSeconds = o.optLong("totalPlaytimeSeconds", fallback.totalPlaytimeSeconds),
                equippedBladeId = o.optString("equippedBladeId", fallback.equippedBladeId),
                equippedBackgroundId = o.optString("equippedBackgroundId", fallback.equippedBackgroundId),
                vipUnlocked = o.optBoolean("vipUnlocked", fallback.vipUnlocked),
                adsFreeUnlocked = o.optBoolean("adsFreeUnlocked", fallback.adsFreeUnlocked),
                unlockedBlades = decodeStringList(o.optJSONArray("unlockedBlades"), fallback.unlockedBlades),
                unlockedBackgrounds = decodeStringList(o.optJSONArray("unlockedBackgrounds"), fallback.unlockedBackgrounds),
                unlockedAvatars = decodeStringList(o.optJSONArray("unlockedAvatars"), fallback.unlockedAvatars),
                unlockedProfileThemes = decodeStringList(o.optJSONArray("unlockedProfileThemes"), fallback.unlockedProfileThemes),
                unlockedAchievements = decodeStringList(o.optJSONArray("unlockedAchievements"), fallback.unlockedAchievements),
                dailyStreak = o.optLong("dailyStreak", fallback.dailyStreak),
                lastDailyClaimDay = o.optString("lastDailyClaimDay", fallback.lastDailyClaimDay),
                lastSpinDay = o.optString("lastSpinDay", fallback.lastSpinDay),
                lastSpinTimestampMs = o.optLong("lastSpinTimestampMs", fallback.lastSpinTimestampMs),
                favoriteMode = o.optString("favoriteMode", fallback.favoriteMode)
            )
        } catch (_: Exception) {
            defaultGuestProfile()
        }
    }

    private fun encodeProfile(p: UserProfile): String {
        val o = JSONObject()
        o.put("id", p.id)
        o.put("userId", p.userId)
        o.put("username", p.username)
        o.put("playerCode", p.playerCode)
        o.put("avatarId", p.avatarId)
        o.put("avatarBgId", p.avatarBgId)
        o.put("profileThemeId", p.profileThemeId)
        o.put("usernameColorId", p.usernameColorId)
        o.put("nameBadgeId", p.nameBadgeId)
        o.put("fontStyleId", p.fontStyleId)
        o.put("coins", p.coins.coerceAtLeast(0L))
        o.put("gems", p.gems.coerceAtLeast(0L))
        o.put("energy", p.energy.coerceAtLeast(0L))
        o.put("extraHearts", p.extraHearts.coerceAtLeast(0L))
        o.put("xp", p.xp.coerceAtLeast(0L))
        o.put("highestUnlockedLevel", p.highestUnlockedLevel.coerceIn(1L, 1500L))
        o.put("totalScore", p.totalScore.coerceAtLeast(0L))
        o.put("bestScore", p.bestScore.coerceAtLeast(0L))
        o.put("endlessBestScore", p.endlessBestScore.coerceAtLeast(0L))
        o.put("bestSurvivalSeconds", p.bestSurvivalSeconds.coerceAtLeast(0L))
        o.put("totalGamesPlayed", p.totalGamesPlayed.coerceAtLeast(0L))
        o.put("totalFruitsSliced", p.totalFruitsSliced.coerceAtLeast(0L))
        o.put("totalCombos", p.totalCombos.coerceAtLeast(0L))
        o.put("highestCombo", p.highestCombo.coerceAtLeast(0L))
        o.put("totalPlaytimeSeconds", p.totalPlaytimeSeconds.coerceAtLeast(0L))
        o.put("equippedBladeId", p.equippedBladeId)
        o.put("equippedBackgroundId", p.equippedBackgroundId)
        o.put("vipUnlocked", p.vipUnlocked)
        o.put("adsFreeUnlocked", p.adsFreeUnlocked)
        o.put("unlockedBlades", JSONArray(p.unlockedBlades.take(30)))
        o.put("unlockedBackgrounds", JSONArray(p.unlockedBackgrounds.take(20)))
        o.put("unlockedAvatars", JSONArray(p.unlockedAvatars.take(30)))
        o.put("unlockedProfileThemes", JSONArray(p.unlockedProfileThemes.take(20)))
        o.put("unlockedAchievements", JSONArray(p.unlockedAchievements.take(20)))
        o.put("dailyStreak", p.dailyStreak.coerceIn(0L, 3650L))
        o.put("lastDailyClaimDay", p.lastDailyClaimDay)
        o.put("lastSpinDay", p.lastSpinDay)
        o.put("lastSpinTimestampMs", p.lastSpinTimestampMs.coerceAtLeast(0L))
        o.put("favoriteMode", p.favoriteMode)
        return o.toString()
    }

    private fun decodeStringList(array: JSONArray?, fallback: List<String>): List<String> {
        if (array == null) return fallback
        val list = ArrayList<String>(array.length())
        for (i in 0 until array.length()) {
            val s = array.optString(i, "")
            if (s.isNotEmpty()) list.add(s)
        }
        return list
    }

    private fun decodeLevelProgress(raw: String?): Map<Int, LevelProgress> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val arr = JSONArray(raw)
            val result = LinkedHashMap<Int, LevelProgress>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val lvl = o.optInt("levelNumber", 0)
                if (lvl in 1..1500) {
                    result[lvl] = LevelProgress(
                        id = "level_$lvl",
                        levelNumber = lvl.toLong(),
                        stars = o.optLong("stars", 0L).coerceIn(0L, 3L),
                        bestScore = o.optLong("bestScore", 0L).coerceAtLeast(0L),
                        bestAccuracy = o.optLong("bestAccuracy", 0L).coerceIn(0L, 100L)
                    )
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeLevelProgress(map: Map<Int, LevelProgress>): String {
        val arr = JSONArray()
        map.values.sortedBy { it.levelNumber }.forEach { lp ->
            arr.put(
                JSONObject().apply {
                    put("levelNumber", lp.levelNumber)
                    put("stars", lp.stars)
                    put("bestScore", lp.bestScore)
                    put("bestAccuracy", lp.bestAccuracy)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeSpinHistory(raw: String?): List<SpinHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<SpinHistoryEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    SpinHistoryEntry(
                        id = o.optString("id", "spin_$i"),
                        dateLabel = o.optString("dateLabel", ""),
                        rewardLabel = o.optString("rewardLabel", ""),
                        coinsWon = o.optLong("coinsWon", 0L),
                        jackpot = o.optBoolean("jackpot", false)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeSpinHistory(items: List<SpinHistoryEntry>): String {
        val arr = JSONArray()
        items.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("dateLabel", s.dateLabel)
                    put("rewardLabel", s.rewardLabel)
                    put("coinsWon", s.coinsWon)
                    put("jackpot", s.jackpot)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeSplitMatches(raw: String?): List<SplitScreenMatch> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<SplitScreenMatch>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    SplitScreenMatch(
                        id = o.optString("id", "split_$i"),
                        player1Name = o.optString("player1Name", "Player 1"),
                        player2Name = o.optString("player2Name", "Player 2"),
                        player1Score = o.optLong("player1Score", 0L),
                        player2Score = o.optLong("player2Score", 0L),
                        player1Combo = o.optLong("player1Combo", 0L),
                        player2Combo = o.optLong("player2Combo", 0L),
                        winnerName = o.optString("winnerName", "Draw")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeSplitMatches(items: List<SplitScreenMatch>): String {
        val arr = JSONArray()
        items.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("player1Name", m.player1Name)
                    put("player2Name", m.player2Name)
                    put("player1Score", m.player1Score)
                    put("player2Score", m.player2Score)
                    put("player1Combo", m.player1Combo)
                    put("player2Combo", m.player2Combo)
                    put("winnerName", m.winnerName)
                }
            )
        }
        return arr.toString()
    }
}
