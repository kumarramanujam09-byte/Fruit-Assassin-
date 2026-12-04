package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campaign.CampaignCatalog
import com.example.data.AppLanguage
import com.example.data.DifficultyMode
import com.example.data.GameRepository
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.LocalProgressStore
import com.example.data.SettingsRepository
import com.example.model.ArenaBackgroundCatalog
import com.example.model.BladeCatalog
import com.example.model.LeaderboardEntry
import com.example.model.LevelProgress
import com.example.model.LuckyWheelSegment
import com.example.model.ProfileCatalog
import com.example.model.SpinHistoryEntry
import com.example.model.SplitScreenMatch
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MatchResultReport(
    val levelNumber: Int?, // null for Endless
    val isEndless: Boolean,
    val victory: Boolean,
    val score: Int,
    val stars: Int,
    val accuracy: Int,
    val fastestSwipeKmh: Int,
    val longestCombo: Int,
    val fruitsSliced: Int,
    val coinsEarned: Int,
    val xpEarned: Int,
    val newlyUnlockedAchievements: List<String>
)

class GameViewModel(
    private val gameRepository: GameRepository,
    private val localProgressStore: LocalProgressStore,
    private val settingsRepository: SettingsRepository,
    private val currentUserId: String?,
    initialDisplayName: String?
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val settings: StateFlow<GameSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    val profileState: StateFlow<UiState<UserProfile>> = if (currentUserId != null) {
        gameRepository.observeProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile>> { prof ->
                if (prof != null) UiState.Success(prof) else UiState.Loading
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load ninja profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    } else {
        localProgressStore.profileFlow
            .map<UserProfile, UiState<UserProfile>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    val levelProgressState: StateFlow<Map<Int, LevelProgress>> = if (currentUserId != null) {
        gameRepository.observeLevelProgress(currentUserId)
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                Log.w("GameVM", "Error observing level progress", fsError ?: error)
                emit(emptyMap())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())
    } else {
        localProgressStore.levelProgressFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())
    }

    val spinHistoryState: StateFlow<List<SpinHistoryEntry>> = if (currentUserId != null) {
        gameRepository.observeSpinHistory(currentUserId)
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        localProgressStore.spinHistoryFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val splitMatchesState: StateFlow<List<SplitScreenMatch>> = if (currentUserId != null) {
        gameRepository.observeSplitMatches(currentUserId)
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        localProgressStore.splitMatchesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val globalLeaderboardState: StateFlow<List<LeaderboardEntry>> = if (currentUserId != null) {
        gameRepository.observeGlobalLeaderboard(currentUserId)
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        flowOf(emptyList<LeaderboardEntry>())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    init {
        if (currentUserId != null) {
            viewModelScope.launch {
                gameRepository.ensureUserProfile(currentUserId, initialDisplayName)
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showNotice(msg: String) {
        _toastMessage.value = msg
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun currentProfileOrNull(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    fun recordCampaignMatch(
        levelNumber: Int,
        victory: Boolean,
        score: Int,
        accuracy: Int,
        fastestSwipePx: Float,
        longestCombo: Int,
        fruitsSliced: Int,
        goldenSliced: Int,
        criticalSlices: Int,
        bossDefeated: Boolean,
        playtimeSeconds: Int
    ): MatchResultReport {
        val spec = CampaignCatalog.getLevel(levelNumber)
        val stars = if (!victory) 0 else when {
            score >= spec.threeStarScore -> 3
            score >= spec.twoStarScore -> 2
            else -> 1
        }
        val coinsEarned = if (victory) {
            spec.coinReward + (stars * 35) + (fruitsSliced * 2) + (if (bossDefeated) (spec.bossSpec?.rewardCoins ?: 0) else 0)
        } else {
            (fruitsSliced / 2).coerceAtLeast(5)
        }
        val xpEarned = if (victory) {
            spec.xpReward + (score * 2) + (if (bossDefeated) (spec.bossSpec?.rewardXp ?: 0) else 0)
        } else {
            (score / 2).coerceAtLeast(80)
        }

        val profile = currentProfileOrNull()
        val newAchievements = mutableListOf<String>()
        var bonusAchCoins = 0
        var bonusAchXp = 0

        if (profile != null) {
            val ownedAch = profile.unlockedAchievements.toMutableSet()
            val nextFruits = profile.totalFruitsSliced + fruitsSliced
            val nextLevelUnlocked = if (victory) maxOf(profile.highestUnlockedLevel.toInt(), (levelNumber + 1).coerceAtMost(1500)) else profile.highestUnlockedLevel.toInt()

            fun grant(id: String) {
                if (id !in ownedAch) {
                    val ach = ProfileCatalog.achievements.firstOrNull { it.id == id } ?: return
                    ownedAch.add(id)
                    newAchievements.add(ach.title)
                    bonusAchCoins += ach.coinReward
                    bonusAchXp += ach.xpReward
                }
            }

            if (nextFruits >= 1) grant("ach_first_slice")
            if (longestCombo >= 5) grant("ach_combo_master")
            if (nextFruits >= 250) grant("ach_fruit_slayer")
            if (goldenSliced >= 1 && (profile.totalCombos + goldenSliced) >= 10) grant("ach_golden_hunter")
            if (criticalSlices >= 1) grant("ach_speed_demon")
            if (victory && accuracy >= 90) grant("ach_perfect_slice")
            if (bossDefeated) grant("ach_boss_vanquisher")
            if (nextLevelUnlocked >= 50 && (profile.xp + xpEarned) >= 1_000_000L) grant("ach_ultimate_assassin")

            val updatedCoins = profile.coins + coinsEarned + bonusAchCoins
            val updatedXp = profile.xp + xpEarned + bonusAchXp
            val updatedTotalScore = profile.totalScore + score
            val updatedBest = maxOf(profile.bestScore, score.toLong())
            val nextCombos = profile.totalCombos + if (longestCombo >= 2) 1L else 0L
            val nextHighestCombo = maxOf(profile.highestCombo, longestCombo.toLong())
            val nextPlaytime = profile.totalPlaytimeSeconds + playtimeSeconds.toLong()
            val nextGamesPlayed = profile.totalGamesPlayed + 1L
            val achList = ownedAch.toList().take(20)

            val uid = currentUserId
            viewModelScope.launch {
                if (uid != null) {
                    if (victory) {
                        gameRepository.saveLevelProgress(uid, levelNumber, stars, score, accuracy)
                    }
                    val updates = mapOf(
                        "coins" to updatedCoins,
                        "xp" to updatedXp,
                        "highestUnlockedLevel" to nextLevelUnlocked.toLong(),
                        "totalScore" to updatedTotalScore,
                        "bestScore" to updatedBest,
                        "totalGamesPlayed" to nextGamesPlayed,
                        "totalFruitsSliced" to nextFruits,
                        "totalCombos" to nextCombos,
                        "highestCombo" to nextHighestCombo,
                        "totalPlaytimeSeconds" to nextPlaytime,
                        "unlockedAchievements" to achList,
                        "favoriteMode" to "Campaign"
                    )
                    gameRepository.updateProfileFields(uid, updates)
                    gameRepository.syncLeaderboardEntry(
                        profile.copy(
                            coins = updatedCoins,
                            xp = updatedXp,
                            highestUnlockedLevel = nextLevelUnlocked.toLong(),
                            totalScore = updatedTotalScore,
                            bestScore = updatedBest
                        )
                    )
                } else {
                    if (victory) {
                        localProgressStore.saveLevelProgress(levelNumber, stars, score, accuracy)
                    }
                    localProgressStore.updateProfile { cur ->
                        cur.copy(
                            coins = updatedCoins,
                            xp = updatedXp,
                            highestUnlockedLevel = nextLevelUnlocked.toLong(),
                            totalScore = updatedTotalScore,
                            bestScore = updatedBest,
                            totalGamesPlayed = nextGamesPlayed,
                            totalFruitsSliced = nextFruits,
                            totalCombos = nextCombos,
                            highestCombo = nextHighestCombo,
                            totalPlaytimeSeconds = nextPlaytime,
                            unlockedAchievements = achList,
                            favoriteMode = "Campaign"
                        )
                    }
                }
            }
        }

        return MatchResultReport(
            levelNumber = levelNumber,
            isEndless = false,
            victory = victory,
            score = score,
            stars = stars,
            accuracy = accuracy,
            fastestSwipeKmh = (fastestSwipePx / 45f).toInt().coerceIn(32, 320),
            longestCombo = longestCombo,
            fruitsSliced = fruitsSliced,
            coinsEarned = coinsEarned + bonusAchCoins,
            xpEarned = xpEarned + bonusAchXp,
            newlyUnlockedAchievements = newAchievements
        )
    }

    fun recordEndlessMatch(
        score: Int,
        accuracy: Int,
        fastestSwipePx: Float,
        longestCombo: Int,
        fruitsSliced: Int,
        criticalSlices: Int,
        playtimeSeconds: Int
    ): MatchResultReport {
        val coinsEarned = (fruitsSliced * 3 + score / 12).coerceAtLeast(20)
        val xpEarned = (score * 3 + fruitsSliced * 45).coerceAtLeast(250)
        val profile = currentProfileOrNull()
        val newAchievements = mutableListOf<String>()
        var bonusCoins = 0
        var bonusXp = 0

        if (profile != null) {
            val ownedAch = profile.unlockedAchievements.toMutableSet()
            fun grant(id: String) {
                if (id !in ownedAch) {
                    val ach = ProfileCatalog.achievements.firstOrNull { it.id == id } ?: return
                    ownedAch.add(id)
                    newAchievements.add(ach.title)
                    bonusCoins += ach.coinReward
                    bonusXp += ach.xpReward
                }
            }
            if (profile.totalFruitsSliced + fruitsSliced >= 1) grant("ach_first_slice")
            if (longestCombo >= 5) grant("ach_combo_master")
            if (profile.totalFruitsSliced + fruitsSliced >= 250) grant("ach_fruit_slayer")
            if (criticalSlices >= 1) grant("ach_speed_demon")
            if (score >= 400) grant("ach_survival_champ")

            val updatedCoins = profile.coins + coinsEarned + bonusCoins
            val updatedXp = profile.xp + xpEarned + bonusXp
            val updatedTotal = profile.totalScore + score
            val updatedBest = maxOf(profile.bestScore, score.toLong())
            val updatedEndless = maxOf(profile.endlessBestScore, score.toLong())
            val nextSurvival = maxOf(profile.bestSurvivalSeconds, playtimeSeconds.toLong())
            val nextGamesPlayed = profile.totalGamesPlayed + 1L
            val nextFruits = profile.totalFruitsSliced + fruitsSliced
            val nextHighestCombo = maxOf(profile.highestCombo, longestCombo.toLong())
            val nextPlaytime = profile.totalPlaytimeSeconds + playtimeSeconds.toLong()
            val achList = ownedAch.toList().take(20)

            val uid = currentUserId
            viewModelScope.launch {
                if (uid != null) {
                    gameRepository.updateProfileFields(
                        uid,
                        mapOf(
                            "coins" to updatedCoins,
                            "xp" to updatedXp,
                            "totalScore" to updatedTotal,
                            "bestScore" to updatedBest,
                            "endlessBestScore" to updatedEndless,
                            "bestSurvivalSeconds" to nextSurvival,
                            "totalGamesPlayed" to nextGamesPlayed,
                            "totalFruitsSliced" to nextFruits,
                            "highestCombo" to nextHighestCombo,
                            "totalPlaytimeSeconds" to nextPlaytime,
                            "unlockedAchievements" to achList,
                            "favoriteMode" to "Endless Dojo"
                        )
                    )
                    gameRepository.syncLeaderboardEntry(
                        profile.copy(
                            xp = updatedXp,
                            totalScore = updatedTotal,
                            bestScore = updatedBest
                        )
                    )
                } else {
                    localProgressStore.updateProfile { cur ->
                        cur.copy(
                            coins = updatedCoins,
                            xp = updatedXp,
                            totalScore = updatedTotal,
                            bestScore = updatedBest,
                            endlessBestScore = updatedEndless,
                            bestSurvivalSeconds = nextSurvival,
                            totalGamesPlayed = nextGamesPlayed,
                            totalFruitsSliced = nextFruits,
                            highestCombo = nextHighestCombo,
                            totalPlaytimeSeconds = nextPlaytime,
                            unlockedAchievements = achList,
                            favoriteMode = "Endless Dojo"
                        )
                    }
                }
            }
        }

        return MatchResultReport(
            levelNumber = null,
            isEndless = true,
            victory = true,
            score = score,
            stars = if (score >= 500) 3 else if (score >= 250) 2 else 1,
            accuracy = accuracy,
            fastestSwipeKmh = (fastestSwipePx / 45f).toInt().coerceIn(32, 320),
            longestCombo = longestCombo,
            fruitsSliced = fruitsSliced,
            coinsEarned = coinsEarned + bonusCoins,
            xpEarned = xpEarned + bonusXp,
            newlyUnlockedAchievements = newAchievements
        )
    }

    fun saveSplitMatch(
        p1Name: String,
        p2Name: String,
        p1Score: Int,
        p2Score: Int,
        p1Combo: Int,
        p2Combo: Int
    ) {
        val winner = when {
            p1Score > p2Score -> p1Name.ifBlank { "Player 1" }
            p2Score > p1Score -> p2Name.ifBlank { "Player 2" }
            else -> "Tie Match"
        }
        val uid = currentUserId
        viewModelScope.launch {
            if (uid != null) {
                gameRepository.addSplitMatch(uid, p1Name, p2Name, p1Score, p2Score, p1Combo, p2Combo, winner)
                currentProfileOrNull()?.let { prof ->
                    gameRepository.updateProfileFields(
                        uid,
                        mapOf(
                            "coins" to (prof.coins + 120L),
                            "xp" to (prof.xp + 1000L),
                            "totalGamesPlayed" to (prof.totalGamesPlayed + 1L)
                        )
                    )
                }
            } else {
                localProgressStore.addSplitMatch(p1Name, p2Name, p1Score, p2Score, p1Combo, p2Combo, winner)
                localProgressStore.updateProfile { cur ->
                    cur.copy(
                        coins = cur.coins + 120L,
                        xp = cur.xp + 1000L,
                        totalGamesPlayed = cur.totalGamesPlayed + 1L
                    )
                }
            }
        }
    }

    fun buyOrEquipBlade(bladeId: String) {
        val profile = currentProfileOrNull() ?: return
        val blade = BladeCatalog.byId(bladeId)
        val owned = profile.unlockedBlades.toMutableSet()
        val uid = currentUserId
        if (bladeId in owned) {
            viewModelScope.launch {
                if (uid != null) {
                    gameRepository.updateProfileFields(uid, mapOf("equippedBladeId" to bladeId))
                } else {
                    localProgressStore.updateProfile { it.copy(equippedBladeId = bladeId) }
                }
                _toastMessage.value = "Equipped ${blade.name}!"
            }
            return
        }
        if (blade.usdPrice != null) {
            _toastMessage.value = "Use VIP / Ultra Checkout to unlock ${blade.name}"
            return
        }
        if (profile.coins < blade.coinPrice) {
            _toastMessage.value = "Need ${blade.coinPrice - profile.coins} more coins for ${blade.name}"
            return
        }
        owned.add(bladeId)
        val ownedAch = profile.unlockedAchievements.toMutableSet()
        if (owned.size >= 4) ownedAch.add("ach_blade_collector")
        val nextCoins = profile.coins - blade.coinPrice
        val bladeList = owned.toList().take(30)
        val achList = ownedAch.toList().take(20)
        viewModelScope.launch {
            if (uid != null) {
                gameRepository.updateProfileFields(
                    uid,
                    mapOf(
                        "coins" to nextCoins,
                        "unlockedBlades" to bladeList,
                        "equippedBladeId" to bladeId,
                        "unlockedAchievements" to achList
                    )
                )
            } else {
                localProgressStore.updateProfile { cur ->
                    cur.copy(
                        coins = nextCoins,
                        unlockedBlades = bladeList,
                        equippedBladeId = bladeId,
                        unlockedAchievements = achList
                    )
                }
            }
            _toastMessage.value = "Unlocked & Equipped ${blade.name}!"
        }
    }

    fun buyOrEquipBackground(bgId: String) {
        val profile = currentProfileOrNull() ?: return
        val bg = ArenaBackgroundCatalog.byId(bgId)
        val owned = profile.unlockedBackgrounds.toMutableSet()
        val uid = currentUserId
        if (bgId in owned) {
            viewModelScope.launch {
                if (uid != null) {
                    gameRepository.updateProfileFields(uid, mapOf("equippedBackgroundId" to bgId))
                } else {
                    localProgressStore.updateProfile { it.copy(equippedBackgroundId = bgId) }
                }
                _toastMessage.value = "Equipped ${bg.name}!"
            }
            return
        }
        if (profile.coins < bg.coinPrice) {
            _toastMessage.value = "Need ${bg.coinPrice - profile.coins} more coins"
            return
        }
        owned.add(bgId)
        val nextCoins = profile.coins - bg.coinPrice
        val bgList = owned.toList().take(20)
        viewModelScope.launch {
            if (uid != null) {
                gameRepository.updateProfileFields(
                    uid,
                    mapOf(
                        "coins" to nextCoins,
                        "unlockedBackgrounds" to bgList,
                        "equippedBackgroundId" to bgId
                    )
                )
            } else {
                localProgressStore.updateProfile { cur ->
                    cur.copy(
                        coins = nextCoins,
                        unlockedBackgrounds = bgList,
                        equippedBackgroundId = bgId
                    )
                }
            }
            _toastMessage.value = "Unlocked ${bg.name} Arena!"
        }
    }

    fun unlockPremiumItemDemo(packId: String) {
        val profile = currentProfileOrNull() ?: return
        val updates = mutableMapOf<String, Any>()
        when (packId) {
            "ads_free" -> {
                updates["adsFreeUnlocked"] = true
                updates["vipUnlocked"] = true
                _toastMessage.value = "Ads-Free VIP Pass Activated!"
            }
            "coins_1000" -> {
                updates["coins"] = profile.coins + 1000L
                _toastMessage.value = "+1,000 Coins Added!"
            }
            "coins_2000" -> {
                updates["coins"] = profile.coins + 2000L
                _toastMessage.value = "+2,000 Coins Added!"
            }
            "coins_5000" -> {
                updates["coins"] = profile.coins + 5000L
                _toastMessage.value = "+5,000 Coins Added!"
            }
            "coins_25000" -> {
                updates["coins"] = profile.coins + 25000L
                _toastMessage.value = "+25,000 Coins Added!"
            }
            "hyper_storm_ultra", "void_reaper_ultra", "celestial_nova_ultra" -> {
                val blades = (profile.unlockedBlades + packId).distinct().take(30)
                updates["unlockedBlades"] = blades
                updates["equippedBladeId"] = packId
                _toastMessage.value = "Ultra Blade ${BladeCatalog.byId(packId).name} Unlocked!"
            }
        }
        if (updates.isNotEmpty()) {
            val uid = currentUserId
            viewModelScope.launch {
                if (uid != null) {
                    gameRepository.updateProfileFields(uid, updates)
                } else {
                    localProgressStore.updateProfile { cur ->
                        when (packId) {
                            "ads_free" -> cur.copy(adsFreeUnlocked = true, vipUnlocked = true)
                            "coins_1000" -> cur.copy(coins = cur.coins + 1000L)
                            "coins_2000" -> cur.copy(coins = cur.coins + 2000L)
                            "coins_5000" -> cur.copy(coins = cur.coins + 5000L)
                            "coins_25000" -> cur.copy(coins = cur.coins + 25000L)
                            "hyper_storm_ultra", "void_reaper_ultra", "celestial_nova_ultra" -> cur.copy(
                                unlockedBlades = (cur.unlockedBlades + packId).distinct().take(30),
                                equippedBladeId = packId
                            )
                            else -> cur
                        }
                    }
                }
            }
        }
    }

    fun claimDailyBonus() {
        val profile = currentProfileOrNull() ?: return
        val today = todayKey()
        if (profile.lastDailyClaimDay == today) {
            _toastMessage.value = "Today's Daily Bonus already claimed!"
            return
        }
        val nextStreak = profile.dailyStreak + 1L
        val bonusCoins = 400L + (nextStreak.coerceAtMost(7L) * 200L)
        val bonusXp = 2500L + (nextStreak.coerceAtMost(7L) * 800L)
        val uid = currentUserId
        viewModelScope.launch {
            if (uid != null) {
                gameRepository.updateProfileFields(
                    uid,
                    mapOf(
                        "coins" to (profile.coins + bonusCoins),
                        "xp" to (profile.xp + bonusXp),
                        "dailyStreak" to nextStreak,
                        "lastDailyClaimDay" to today
                    )
                )
            } else {
                localProgressStore.updateProfile { cur ->
                    cur.copy(
                        coins = cur.coins + bonusCoins,
                        xp = cur.xp + bonusXp,
                        dailyStreak = nextStreak,
                        lastDailyClaimDay = today
                    )
                }
            }
            _toastMessage.value = "Day $nextStreak Bonus: +$bonusCoins Coins & +$bonusXp XP!"
        }
    }

    fun markLuckySpinStarted() {
        val nowMs = System.currentTimeMillis()
        val today = todayKey()
        val uid = currentUserId
        viewModelScope.launch {
            if (uid != null) {
                gameRepository.updateProfileFields(
                    uid,
                    mapOf(
                        "lastSpinDay" to today,
                        "lastSpinTimestampMs" to nowMs
                    )
                )
            } else {
                localProgressStore.updateProfile { cur ->
                    cur.copy(
                        lastSpinDay = today,
                        lastSpinTimestampMs = nowMs
                    )
                }
            }
        }
    }

    fun collectLuckyWheelReward(segment: LuckyWheelSegment) {
        val profile = currentProfileOrNull() ?: return
        val today = todayKey()
        val nowMs = System.currentTimeMillis()
        val uid = currentUserId

        // Handle Katana Sword unlock (unlocks first unowned katana/blade up to Gold/Dragon, or +1,500 coins if all owned)
        var unlockedBladeName: String? = null
        val updatedBlades = profile.unlockedBlades.toMutableSet()
        var bonusSwordCoins = 0
        var nextEquippedBlade = profile.equippedBladeId

        if (segment.unlocksKatana) {
            val candidate = BladeCatalog.allBlades.firstOrNull {
                it.usdPrice == null && it.id !in updatedBlades
            }
            if (candidate != null) {
                updatedBlades.add(candidate.id)
                nextEquippedBlade = candidate.id
                unlockedBladeName = candidate.name
            } else {
                bonusSwordCoins = 1500
            }
        }

        val totalCoinsWon = segment.coinsReward + bonusSwordCoins
        val nextCoins = profile.coins + totalCoinsWon
        val nextGems = profile.gems + segment.gemsReward
        val nextEnergy = profile.energy + segment.energyReward
        val nextHearts = profile.extraHearts + segment.heartsReward
        val spinTs = if (profile.lastSpinTimestampMs > 0L) profile.lastSpinTimestampMs else nowMs
        val rewardHistoryLabel = unlockedBladeName?.let { "${segment.title} ($it)" } ?: segment.title

        viewModelScope.launch {
            if (uid != null) {
                gameRepository.updateProfileFields(
                    uid,
                    mapOf(
                        "coins" to nextCoins,
                        "gems" to nextGems,
                        "energy" to nextEnergy,
                        "extraHearts" to nextHearts,
                        "unlockedBlades" to updatedBlades.toList().take(30),
                        "equippedBladeId" to nextEquippedBlade,
                        "lastSpinDay" to today,
                        "lastSpinTimestampMs" to spinTs
                    )
                )
                gameRepository.addSpinHistory(uid, today, rewardHistoryLabel, totalCoinsWon, segment.isJackpot)
            } else {
                localProgressStore.updateProfile { cur ->
                    cur.copy(
                        coins = nextCoins,
                        gems = nextGems,
                        energy = nextEnergy,
                        extraHearts = nextHearts,
                        unlockedBlades = updatedBlades.toList().take(30),
                        equippedBladeId = nextEquippedBlade,
                        lastSpinDay = today,
                        lastSpinTimestampMs = spinTs
                    )
                }
                localProgressStore.addSpinHistory(today, rewardHistoryLabel, totalCoinsWon, segment.isJackpot)
            }
            _toastMessage.value = unlockedBladeName?.let {
                "Collected $it & equipped!"
            } ?: "Collected ${segment.quantityText}!"
        }
    }

    fun updateUsername(newName: String) {
        val clean = newName.trim()
        if (clean.length !in 2..24) {
            _toastMessage.value = "Username must be 2–24 characters"
            return
        }
        val profile = currentProfileOrNull() ?: return
        val uid = currentUserId
        viewModelScope.launch {
            if (uid != null) {
                gameRepository.updateProfileFields(uid, mapOf("username" to clean))
                gameRepository.syncLeaderboardEntry(profile.copy(username = clean))
            } else {
                localProgressStore.updateProfile { it.copy(username = clean) }
            }
            _toastMessage.value = "Username updated to $clean"
        }
    }

    fun buyOrEquipAvatar(avatarId: String) {
        val profile = currentProfileOrNull() ?: return
        val spec = ProfileCatalog.avatars.firstOrNull { it.id == avatarId } ?: return
        val owned = profile.unlockedAvatars.toMutableSet()
        val uid = currentUserId
        if (avatarId in owned) {
            viewModelScope.launch {
                if (uid != null) {
                    gameRepository.updateProfileFields(uid, mapOf("avatarId" to avatarId))
                    gameRepository.syncLeaderboardEntry(profile.copy(avatarId = avatarId))
                } else {
                    localProgressStore.updateProfile { it.copy(avatarId = avatarId) }
                }
            }
            return
        }
        if (profile.coins < spec.coinPrice) {
            _toastMessage.value = "Need ${spec.coinPrice - profile.coins} more coins"
            return
        }
        owned.add(avatarId)
        val nextCoins = profile.coins - spec.coinPrice
        val avatarList = owned.toList().take(30)
        viewModelScope.launch {
            if (uid != null) {
                gameRepository.updateProfileFields(
                    uid,
                    mapOf(
                        "coins" to nextCoins,
                        "unlockedAvatars" to avatarList,
                        "avatarId" to avatarId
                    )
                )
            } else {
                localProgressStore.updateProfile { cur ->
                    cur.copy(
                        coins = nextCoins,
                        unlockedAvatars = avatarList,
                        avatarId = avatarId
                    )
                }
            }
            _toastMessage.value = "Unlocked Avatar: ${spec.name}!"
        }
    }

    fun buyOrEquipProfileTheme(themeId: String) {
        val profile = currentProfileOrNull() ?: return
        val spec = ProfileCatalog.profileThemes.firstOrNull { it.id == themeId } ?: return
        val owned = profile.unlockedProfileThemes.toMutableSet()
        val uid = currentUserId
        if (themeId in owned) {
            viewModelScope.launch {
                if (uid != null) {
                    gameRepository.updateProfileFields(uid, mapOf("profileThemeId" to themeId))
                } else {
                    localProgressStore.updateProfile { it.copy(profileThemeId = themeId) }
                }
            }
            return
        }
        if (profile.coins < spec.coinPrice) {
            _toastMessage.value = "Need ${spec.coinPrice - profile.coins} more coins"
            return
        }
        owned.add(themeId)
        val nextCoins = profile.coins - spec.coinPrice
        val themeList = owned.toList().take(20)
        viewModelScope.launch {
            if (uid != null) {
                gameRepository.updateProfileFields(
                    uid,
                    mapOf(
                        "coins" to nextCoins,
                        "unlockedProfileThemes" to themeList,
                        "profileThemeId" to themeId
                    )
                )
            } else {
                localProgressStore.updateProfile { cur ->
                    cur.copy(
                        coins = nextCoins,
                        unlockedProfileThemes = themeList,
                        profileThemeId = themeId
                    )
                }
            }
            _toastMessage.value = "Unlocked Profile Theme: ${spec.name}!"
        }
    }

    fun equipProfileCosmetic(field: String, valueId: String, cost: Int) {
        val profile = currentProfileOrNull() ?: return
        if (cost > 0 && profile.coins < cost) {
            _toastMessage.value = "Need ${cost - profile.coins} more coins"
            return
        }
        val uid = currentUserId
        viewModelScope.launch {
            if (uid != null) {
                val updates = mutableMapOf<String, Any>(field to valueId)
                if (cost > 0) updates["coins"] = (profile.coins - cost)
                gameRepository.updateProfileFields(uid, updates)
            } else {
                localProgressStore.updateProfile { cur ->
                    val nextCoins = if (cost > 0) cur.coins - cost else cur.coins
                    when (field) {
                        "usernameColorId" -> cur.copy(usernameColorId = valueId, coins = nextCoins)
                        "nameBadgeId" -> cur.copy(nameBadgeId = valueId, coins = nextCoins)
                        "fontStyleId" -> cur.copy(fontStyleId = valueId, coins = nextCoins)
                        "avatarBgId" -> cur.copy(avatarBgId = valueId, coins = nextCoins)
                        else -> cur.copy(coins = nextCoins)
                    }
                }
            }
            _toastMessage.value = "Profile style updated!"
        }
    }

    fun setSfx(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSfx(enabled) }
    fun setBgm(enabled: Boolean) = viewModelScope.launch { settingsRepository.setBgm(enabled) }
    fun setHaptics(enabled: Boolean) = viewModelScope.launch { settingsRepository.setHaptics(enabled) }
    fun setGraphics(q: GraphicsQuality) = viewModelScope.launch { settingsRepository.setGraphics(q) }
    fun setDifficulty(d: DifficultyMode) = viewModelScope.launch { settingsRepository.setDifficulty(d) }
    fun setLanguage(l: AppLanguage) = viewModelScope.launch { settingsRepository.setLanguage(l) }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
}
