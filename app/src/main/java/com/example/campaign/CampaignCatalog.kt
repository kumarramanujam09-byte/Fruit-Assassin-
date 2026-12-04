package com.example.campaign

import androidx.compose.ui.graphics.Color
import com.example.model.FruitType
import java.util.Calendar
import kotlin.math.min

data class ChapterInfo(
    val chapterNumber: Int, // 1..15
    val title: String,
    val subtitle: String,
    val environmentTag: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val startLevel: Int,
    val endLevel: Int,
    val featuredFruits: List<FruitType>,
    val chapterFinalBossName: String
)

enum class BossAttackPattern {
    BOMB_BARRAGE,
    ORBIT_SHIELD,
    ZIGZAG_DIVE,
    SPIRAL_VOLLEY,
    GRANDMASTER_FURY
}

data class BossSpec(
    val name: String,
    val fruitType: FruitType,
    val maxHp: Int,
    val attackPattern: BossAttackPattern,
    val isChapterFinal: Boolean,
    val rewardCoins: Int,
    val rewardXp: Int
)

data class LevelSpec(
    val levelNumber: Int, // 1..1500
    val chapterNumber: Int, // 1..15
    val levelInChapter: Int, // 1..100
    val objectiveTitle: String,
    val targetScore: Int,
    val durationSeconds: Int,
    val spawnIntervalMs: Long,
    val minFruitsPerWave: Int,
    val maxFruitsPerWave: Int,
    val launchVelocityMultiplier: Float,
    val bombChance: Float,
    val maxSimultaneousBombs: Int,
    val allowedFruits: List<FruitType>,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val coinReward: Int,
    val xpReward: Int,
    val bossSpec: BossSpec?
)

data class SeasonalEventInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeEmoji: String,
    val accentColor: Color,
    val bonusFruit: FruitType,
    val targetSlices: Int,
    val rewardCoins: Int,
    val rewardXp: Int
)

object CampaignCatalog {

    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(1, "Bamboo Dojo", "Fundamentals of the Steel Edge", "Roasted Wood Arena", Color(0xFFFFD15C), Color(0xFF472B1B), 1, 100, listOf(FruitType.WATERMELON, FruitType.APPLE, FruitType.ORANGE, FruitType.BANANA), "Iron Melon Shogun"),
        ChapterInfo(2, "Sakura Twilight", "Moonlit Petals & Swift Combos", "Cherry Blossom Courtyard", Color(0xFFFF9EC4), Color(0xFF3E1E36), 101, 200, listOf(FruitType.WATERMELON, FruitType.STRAWBERRY, FruitType.ORANGE, FruitType.KIWI), "Sakura Pineapple Titan"),
        ChapterInfo(3, "Jade Bamboo Forest", "Wind Through Towering Canopies", "Sunlit Bamboo Grove", Color(0xFF34E86C), Color(0xFF16331B), 201, 300, listOf(FruitType.PINEAPPLE, FruitType.KIWI, FruitType.COCONUT, FruitType.MANGO), "Emerald Coconut Sovereign"),
        ChapterInfo(4, "Golden Temple", "Imperial Lacquer & Gilded Blades", "Sacred Gold Pavilion", Color(0xFFFFB703), Color(0xFF422806), 301, 400, listOf(FruitType.PINEAPPLE, FruitType.MANGO, FruitType.ORANGE, FruitType.GOLDEN_STARFRUIT), "Gilded Dragonfruit Emperor"),
        ChapterInfo(5, "Crimson Autumn", "Scarlet Leaves & Precision Cuts", "Maple Shrine Steps", Color(0xFFFF595E), Color(0xFF3B1014), 401, 500, listOf(FruitType.APPLE, FruitType.POMEGRANATE, FruitType.STRAWBERRY, FruitType.WATERMELON), "Crimson Pomegranate Lord"),
        ChapterInfo(6, "Mist Waterfall", "Cascading Rapids & Double Arcs", "Jade Gorge Falls", Color(0xFF2CE6FF), Color(0xFF0E2C30), 501, 600, listOf(FruitType.COCONUT, FruitType.KIWI, FruitType.DRAGON_FRUIT, FruitType.BANANA), "Tidal Melon Leviathan"),
        ChapterInfo(7, "Midnight Lantern", "Silent Shadows Under Paper Glow", "Edo Night Market", Color(0xFFFF961F), Color(0xFF241206), 601, 700, listOf(FruitType.DRAGON_FRUIT, FruitType.POMEGRANATE, FruitType.MANGO, FruitType.PINEAPPLE), "Shadow Lantern Oni"),
        ChapterInfo(8, "Volcanic Ember", "Molten Sparks & Blazing Speed", "Obsidian Caldera Forge", Color(0xFFFF6D00), Color(0xFF3A1208), 701, 800, listOf(FruitType.MANGO, FruitType.DRAGON_FRUIT, FruitType.WATERMELON, FruitType.ORANGE), "Magma Pineapple Demon"),
        ChapterInfo(9, "Frost Glacier", "Crystalline Ice & Sharp Reflexes", "Frozen Peak Cavern", Color(0xFF7DF9FF), Color(0xFF0E243B), 801, 900, listOf(FruitType.COCONUT, FruitType.APPLE, FruitType.KIWI, FruitType.GOLDEN_STARFRUIT), "Glacial Starfruit Warden"),
        ChapterInfo(10, "Neon Cyber", "Hyper-Speed Synthwave Dojo", "Neo-Tokyo Rooftop", Color(0xFF00F5D4), Color(0xFF1A0B2E), 901, 1000, listOf(FruitType.DRAGON_FRUIT, FruitType.STRAWBERRY, FruitType.PINEAPPLE, FruitType.GOLDEN_STARFRUIT), "Cyber Dragon Overlord"),
        ChapterInfo(11, "Coral Island", "Tropical Waves & Citrus Storms", "Sunset Lagoon Dock", Color(0xFFFFB703), Color(0xFF0C3547), 1001, 1100, listOf(FruitType.PINEAPPLE, FruitType.COCONUT, FruitType.MANGO, FruitType.BANANA), "Tropical Kraken Melon"),
        ChapterInfo(12, "Desert Mirage", "Sandstorm Trails & Golden Feasts", "Saffron Dune Oasis", Color(0xFFFFD15C), Color(0xFF4A2B0E), 1101, 1200, listOf(FruitType.POMEGRANATE, FruitType.ORANGE, FruitType.WATERMELON, FruitType.GOLDEN_STARFRUIT), "Mirage Sun Emperor"),
        ChapterInfo(13, "Thunder Citadel", "Lightning Strikes & Rapid Barrages", "Storm Spire Dojo", Color(0xFF38BDF8), Color(0xFF111827), 1201, 1300, listOf(FruitType.DRAGON_FRUIT, FruitType.PINEAPPLE, FruitType.POMEGRANATE, FruitType.KIWI), "Tempest Shogun Titan"),
        ChapterInfo(14, "Celestial Shrine", "Astral Starlight & Cosmic Velocity", "Astral Cloud Temple", Color(0xFFE0AAFF), Color(0xFF1D1142), 1301, 1400, listOf(FruitType.GOLDEN_STARFRUIT, FruitType.DRAGON_FRUIT, FruitType.POMEGRANATE, FruitType.WATERMELON), "Astral Nova Guardian"),
        ChapterInfo(15, "Imperial Shadow", "Grandmaster Ascent to 1,500", "Obsidian Throne Room", Color(0xFFFF3B5C), Color(0xFF14050B), 1401, 1500, FruitType.entries, "Eternal Fruit Assassin Emperor")
    )

    fun getChapter(chapterNumber: Int): ChapterInfo =
        chapters.getOrElse((chapterNumber - 1).coerceIn(0, 14)) { chapters.first() }

    fun getLevel(levelNumber: Int): LevelSpec {
        val lvl = levelNumber.coerceIn(1, 1500)
        val chapterNum = ((lvl - 1) / 100) + 1
        val levelInChap = ((lvl - 1) % 100) + 1
        val chapter = getChapter(chapterNum)
        val progress = (lvl - 1) / 1499f // 0.0 -> 1.0

        val isBoss = (levelInChap % 10 == 0)
        val isChapterFinal = (levelInChap == 100)

        // Progressive difficulty curve (Levels 1-10 gentle tutorial -> escalating smoothly to 1500)
        val baseScore = when {
            lvl <= 10 -> 110 + lvl * 22
            lvl <= 50 -> 320 + (lvl - 10) * 14
            else -> 880 + ((lvl - 50) * 6.5f).toInt()
        }

        val spawnIntervalMs = (1450L - (progress * 820f).toLong()).coerceIn(580L, 1450L)
        val speedMult = 0.88f + progress * 0.72f
        val bombChance = when {
            lvl <= 3 -> 0.0f
            lvl <= 10 -> 0.08f + lvl * 0.01f
            lvl <= 50 -> 0.16f + ((lvl - 10) / 40f) * 0.10f
            else -> min(0.34f, 0.24f + progress * 0.10f)
        }
        val maxBombs = when {
            lvl <= 10 -> 1
            lvl <= 40 -> 2
            else -> 3
        }

        val minWave = if (lvl <= 10) 1 else if (lvl <= 100) 1 else 2
        val maxWave = when {
            lvl <= 10 -> 2
            lvl <= 30 -> 3
            lvl <= 300 -> 4
            else -> 5
        }

        val fruitPool = if (lvl <= 10) {
            listOf(FruitType.WATERMELON, FruitType.ORANGE, FruitType.APPLE, FruitType.BANANA)
        } else if (lvl <= 50) {
            (chapter.featuredFruits + listOf(FruitType.WATERMELON, FruitType.PINEAPPLE, FruitType.STRAWBERRY, FruitType.KIWI)).distinct()
        } else {
            FruitType.entries
        }

        val bossSpec = if (isBoss) {
            val bossIndex = levelInChap / 10 // 1..10
            val bossFruits = listOf(
                FruitType.WATERMELON,
                FruitType.PINEAPPLE,
                FruitType.COCONUT,
                FruitType.DRAGON_FRUIT,
                FruitType.POMEGRANATE,
                FruitType.GOLDEN_STARFRUIT
            )
            val bossFruit = bossFruits[(chapterNum + bossIndex) % bossFruits.size]
            val patterns = BossAttackPattern.entries
            val pattern = if (isChapterFinal) BossAttackPattern.GRANDMASTER_FURY else patterns[(bossIndex + chapterNum) % patterns.size]
            val bossName = if (isChapterFinal) {
                chapter.chapterFinalBossName
            } else {
                "${chapter.title.split(" ").first()} Warden #${bossIndex}"
            }
            val bossHp = (12 + (lvl / 12) + if (isChapterFinal) 18 else 0).coerceAtMost(160)
            BossSpec(
                name = bossName,
                fruitType = bossFruit,
                maxHp = bossHp,
                attackPattern = pattern,
                isChapterFinal = isChapterFinal,
                rewardCoins = if (isChapterFinal) 900 + chapterNum * 120 else 300 + (lvl / 5),
                rewardXp = if (isChapterFinal) 12000 + chapterNum * 1500 else 3500 + lvl * 15
            )
        } else null

        val objective = when {
            isChapterFinal -> "Defeat Chapter ${chapterNum} Final Boss: ${bossSpec?.name}"
            isBoss -> "Boss Battle: Vanquish ${bossSpec?.name}"
            lvl <= 10 -> "Tutorial Stage ${lvl}: Slice cleanly & avoid bombs"
            levelInChap % 5 == 0 -> "Combo Trial: Reach $baseScore pts in 40s"
            else -> "${chapter.title} Stage $levelInChap: Score $baseScore+"
        }

        val targetScore = if (isBoss) (baseScore * 1.15f).toInt() else baseScore
        return LevelSpec(
            levelNumber = lvl,
            chapterNumber = chapterNum,
            levelInChapter = levelInChap,
            objectiveTitle = objective,
            targetScore = targetScore,
            durationSeconds = 40,
            spawnIntervalMs = spawnIntervalMs,
            minFruitsPerWave = minWave,
            maxFruitsPerWave = maxWave,
            launchVelocityMultiplier = speedMult,
            bombChance = bombChance,
            maxSimultaneousBombs = maxBombs,
            allowedFruits = fruitPool,
            twoStarScore = (targetScore * 1.35f).toInt(),
            threeStarScore = (targetScore * 1.75f).toInt(),
            coinReward = 60 + (lvl / 3) + if (isBoss) 250 else 0,
            xpReward = 450 + lvl * 12 + if (isBoss) 1800 else 0,
            bossSpec = bossSpec
        )
    }
}

object SeasonalEventService {
    fun currentEvent(): SeasonalEventInfo {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) // 0..11
        return when (month) {
            Calendar.MARCH, Calendar.APRIL, Calendar.MAY -> SeasonalEventInfo(
                id = "spring_sakura",
                title = "Sakura Blossom Festival",
                subtitle = "Spring Edition • Bonus Strawberry & Dragonfruit Waves",
                badgeEmoji = "🌸",
                accentColor = Color(0xFFFF9EC4),
                bonusFruit = FruitType.STRAWBERRY,
                targetSlices = 35,
                rewardCoins = 1200,
                rewardXp = 15000
            )
            Calendar.JUNE, Calendar.JULY, Calendar.AUGUST -> SeasonalEventInfo(
                id = "summer_harvest",
                title = "Summer Tropical Harvest",
                subtitle = "Summer Edition • Giant Watermelon & Pineapple Rush",
                badgeEmoji = "☀️",
                accentColor = Color(0xFFFFD15C),
                bonusFruit = FruitType.WATERMELON,
                targetSlices = 40,
                rewardCoins = 1500,
                rewardXp = 18000
            )
            Calendar.SEPTEMBER, Calendar.OCTOBER, Calendar.NOVEMBER -> SeasonalEventInfo(
                id = "autumn_moon",
                title = "Crimson Autumn Moon",
                subtitle = "Autumn Edition • Pomegranate & Starfruit Trials",
                badgeEmoji = "🍁",
                accentColor = Color(0xFFFF6D00),
                bonusFruit = FruitType.POMEGRANATE,
                targetSlices = 35,
                rewardCoins = 1400,
                rewardXp = 17000
            )
            else -> SeasonalEventInfo(
                id = "winter_frost",
                title = "Winter Frost Dojo",
                subtitle = "Winter Solstice • Golden Starfruit Mastery Challenge",
                badgeEmoji = "❄️",
                accentColor = Color(0xFF7DF9FF),
                bonusFruit = FruitType.GOLDEN_STARFRUIT,
                targetSlices = 30,
                rewardCoins = 1800,
                rewardXp = 22000
            )
        }
    }
}
