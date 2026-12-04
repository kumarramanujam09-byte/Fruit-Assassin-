package com.example.model

import androidx.compose.ui.graphics.Color

enum class FruitCategory { BIG, MEDIUM }

enum class FruitType(
    val displayName: String,
    val category: FruitCategory,
    val baseRadiusDp: Float,
    val rindColor: Color,
    val fleshColor: Color,
    val seedColor: Color,
    val juiceColor: Color,
    val points: Int,
    val isSpecial: Boolean = false
) {
    WATERMELON("Watermelon", FruitCategory.BIG, 46f, Color(0xFF1F7A33), Color(0xFFFF3652), Color(0xFF1B1210), Color(0xFFFF4965), 15),
    PINEAPPLE("Pineapple", FruitCategory.BIG, 44f, Color(0xFFB87814), Color(0xFFFFDC4A), Color(0xFFE09F1F), Color(0xFFFFE15D), 18),
    COCONUT("Coconut", FruitCategory.BIG, 41f, Color(0xFF5D3A24), Color(0xFFFDF8F0), Color(0xFFD9C7B2), Color(0xFFEFF8FF), 16),
    DRAGON_FRUIT("Dragon Fruit", FruitCategory.BIG, 43f, Color(0xFFD91E73), Color(0xFFFCE6F1), Color(0xFF1A1418), Color(0xFFFF3D96), 22, true),
    ORANGE("Orange", FruitCategory.MEDIUM, 34f, Color(0xFFFF7B00), Color(0xFFFFA826), Color(0xFFFFF0C2), Color(0xFFFF961F), 10),
    APPLE("Apple", FruitCategory.MEDIUM, 33f, Color(0xFFD91E2A), Color(0xFFFFF4D6), Color(0xFF422212), Color(0xFFFF595E), 10),
    KIWI("Kiwi", FruitCategory.MEDIUM, 31f, Color(0xFF7D5A36), Color(0xFF74D63B), Color(0xFF151910), Color(0xFF8BE84F), 12),
    BANANA("Banana", FruitCategory.MEDIUM, 35f, Color(0xFFFFD426), Color(0xFFFFF7BF), Color(0xFFD9B85B), Color(0xFFFFEA75), 10),
    MANGO("Mango", FruitCategory.MEDIUM, 35f, Color(0xFFFF5E36), Color(0xFFFFBA26), Color(0xFFFFE599), Color(0xFFFF9B26), 12),
    STRAWBERRY("Strawberry", FruitCategory.MEDIUM, 29f, Color(0xFFE61C34), Color(0xFFFF5E6C), Color(0xFFFFDE6B), Color(0xFFFF364B), 12),
    POMEGRANATE("Pomegranate", FruitCategory.MEDIUM, 35f, Color(0xFF9E1930), Color(0xFFD91A3D), Color(0xFFFFB3C1), Color(0xFFC41435), 18, true),
    GOLDEN_STARFRUIT("Golden Starfruit", FruitCategory.MEDIUM, 36f, Color(0xFFFFDF4D), Color(0xFFFFF6B3), Color(0xFFFFFFFF), Color(0xFFFFD15C), 35, true)
}

enum class BladeRarity(val label: String, val badgeColor: Color) {
    COMMON("Common", Color(0xFFB0BEC5)),
    RARE("Rare", Color(0xFF38BDF8)),
    EPIC("Epic", Color(0xFFC084FC)),
    LEGENDARY("Legendary", Color(0xFFFFC83D)),
    MYTHIC("Mythic", Color(0xFFFF3B5C)),
    ULTRA("ULTRA", Color(0xFF00F5D4))
}

data class BladeSpec(
    val id: String,
    val name: String,
    val rarity: BladeRarity,
    val description: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color,
    val coinPrice: Int,
    val usdPrice: String? = null,
    val scoreBonusPct: Int = 0,
    val trailWidthBoost: Float = 1f,
    val effectStyle: String = "slash"
)

object BladeCatalog {
    val allBlades: List<BladeSpec> = listOf(
        BladeSpec("classic_katana", "Classic Katana", BladeRarity.COMMON, "Balanced steel katana forged for precision dojo slices.", Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFFFFFFFF), 0, null, 0, 1.0f, "steel"),
        BladeSpec("samurai_sword", "Samurai Sword", BladeRarity.COMMON, "Polished feudal blade with crimson silk hilt.", Color(0xFFF8FAFC), Color(0xFFDC2626), Color(0xFFFCA5A5), 4500, null, 5, 1.08f, "crimson"),
        BladeSpec("ice_sword", "Ice Sword", BladeRarity.RARE, "Glacial frost arc leaving shimmering crystalline mist.", Color(0xFFA5F3FC), Color(0xFF0284C7), Color(0xFF67E8F9), 9000, null, 8, 1.15f, "ice"),
        BladeSpec("fire_blade", "Fire Blade", BladeRarity.RARE, "Blazing ember edge that ignites fruit splashes.", Color(0xFFFDE047), Color(0xFFEA580C), Color(0xFFFB923C), 14000, null, 10, 1.18f, "fire"),
        BladeSpec("lightning_blade", "Lightning Blade", BladeRarity.EPIC, "High-voltage jagged arc crackling at supersonic speed.", Color(0xFFE0F2FE), Color(0xFF3B82F6), Color(0xFF38BDF8), 18500, null, 12, 1.22f, "lightning"),
        BladeSpec("golden_blade", "Golden Blade", BladeRarity.EPIC, "Imperial solid-gold edge (+15% bonus score & coins).", Color(0xFFFFF3B0), Color(0xFFD97706), Color(0xFFFFD15C), 24000, null, 15, 1.25f, "gold"),
        BladeSpec("diamond_sword", "Diamond Sword", BladeRarity.EPIC, "Faceted prism edge shattering fruits with dazzling flare.", Color(0xFFE0F7FA), Color(0xFF06B6D4), Color(0xFF22D3EE), 30000, null, 16, 1.26f, "crystal"),
        BladeSpec("neon_laser", "Neon Laser Blade", BladeRarity.EPIC, "Cyber-tokyo plasma beam slicing with electric synth trails.", Color(0xFF5EEAD4), Color(0xFFEC4899), Color(0xFF2CE6FF), 36000, null, 18, 1.3f, "neon"),
        BladeSpec("shadow_blade", "Shadow Blade", BladeRarity.LEGENDARY, "Phantom obsidian katana cloaked in dark assassin smoke.", Color(0xFFC084FC), Color(0xFF1E1B4B), Color(0xFF9333EA), 42000, null, 20, 1.32f, "shadow"),
        BladeSpec("plasma_sword", "Plasma Sword", BladeRarity.LEGENDARY, "Superheated ionized blade radiating violet shockwaves.", Color(0xFFF0ABFC), Color(0xFF7E22CE), Color(0xFFE879F9), 48000, null, 22, 1.35f, "plasma"),
        BladeSpec("rainbow_blade", "Rainbow Blade", BladeRarity.LEGENDARY, "Chromatic prism arc cycling through radiant spectrum ribbons.", Color(0xFFFF595E), Color(0xFF38BDF8), Color(0xFF34E86C), 54000, null, 25, 1.38f, "rainbow"),
        BladeSpec("dragon_blade", "Dragon Blade", BladeRarity.MYTHIC, "Ancient emerald-gold dragonfang unleashing fiery aura.", Color(0xFF6EE7B7), Color(0xFFD97706), Color(0xFF10B981), 62000, null, 28, 1.42f, "dragon"),
        BladeSpec("crystal_sword", "Crystal Sword", BladeRarity.MYTHIC, "Star-quartz heirloom blade ringing with harmonic chimes.", Color(0xFFFCE7F3), Color(0xFF6366F1), Color(0xFFA5B4FC), 70000, null, 30, 1.44f, "crystal"),
        BladeSpec("dark_matter", "Dark Matter Blade", BladeRarity.MYTHIC, "Gravitational singularity edge warping light around cuts.", Color(0xFFE879F9), Color(0xFF090514), Color(0xFF6D28D9), 80000, null, 32, 1.46f, "void"),
        BladeSpec("legendary_ninja", "Legendary Ninja Blade", BladeRarity.MYTHIC, "Grandmaster blade of the 15-Chapter Assassin Order.", Color(0xFFFFE082), Color(0xFFB91C1C), Color(0xFFFFD15C), 95000, null, 35, 1.5f, "legendary"),
        // 3 ULTRA PREMIUM BLADES
        BladeSpec("hyper_storm_ultra", "Hyper Storm Ultra", BladeRarity.ULTRA, "ULTRA cyclone lightning & sonic thunder shockwave trail (+45% Score).", Color(0xFF7DF9FF), Color(0xFF0EA5E9), Color(0xFF00F5D4), 0, "$2.99", 45, 1.75f, "ultra_storm"),
        BladeSpec("void_reaper_ultra", "Void Reaper Ultra", BladeRarity.ULTRA, "ULTRA dimensional rift slashes with dark-violet singularity sparks (+55% Score).", Color(0xFFE0AAFF), Color(0xFF3C096C), Color(0xFF9D4EDD), 0, "$4.99", 55, 1.85f, "ultra_void"),
        BladeSpec("celestial_nova_ultra", "Celestial Nova Ultra", BladeRarity.ULTRA, "ULTRA cosmic supernova radiance & golden stardust cascade (+70% Score).", Color(0xFFFFF3B0), Color(0xFFFF006E), Color(0xFFFFD15C), 0, "$6.99", 70, 1.95f, "ultra_nova")
    )

    fun byId(id: String): BladeSpec = allBlades.firstOrNull { it.id == id } ?: allBlades.first()
}

data class ArenaBackgroundSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val coinPrice: Int,
    val topColor: Color,
    val bottomColor: Color,
    val accentColor: Color,
    val usesWoodTexture: Boolean = false,
    val usesForestTexture: Boolean = false,
    val usesSplashTexture: Boolean = false
)

object ArenaBackgroundCatalog {
    val allBackgrounds: List<ArenaBackgroundSpec> = listOf(
        ArenaBackgroundSpec("wood_dark", "Dark Premium Wood", "Signature roasted walnut dojo planks", 0, Color(0xFF28160C), Color(0xFF140A05), Color(0xFFFFD15C), usesWoodTexture = true),
        ArenaBackgroundSpec("forest_bamboo", "Mystical Forest", "Sunlit bamboo & falling maple leaves", 3500, Color(0xFF1D3319), Color(0xFF0E1B0C), Color(0xFF8BE84F), usesForestTexture = true),
        ArenaBackgroundSpec("zen_garden", "Zen Sakura Garden", "Tranquil stone lanterns & blossoms", 5000, Color(0xFF2E1E2B), Color(0xFF170E18), Color(0xFFFF9EC4), usesSplashTexture = true),
        ArenaBackgroundSpec("golden_temple", "Golden Temple", "Imperial shrine gilded lacquer glow", 7500, Color(0xFF3D2709), Color(0xFF1C1004), Color(0xFFFFD15C)),
        ArenaBackgroundSpec("crimson_shrine", "Crimson Autumn", "Scarlet torii & drifting maple embers", 9500, Color(0xFF3B1014), Color(0xFF1A0709), Color(0xFFFF595E)),
        ArenaBackgroundSpec("mist_waterfall", "Mist Waterfall", "Emerald jade gorge & cool spray", 12000, Color(0xFF0E2C30), Color(0xFF07161A), Color(0xFF2CE6FF)),
        ArenaBackgroundSpec("volcanic_forge", "Volcanic Forge", "Molten obsidian sparks & heat shimmer", 15000, Color(0xFF3A1208), Color(0xFF170603), Color(0xFFFF7B00)),
        ArenaBackgroundSpec("frost_glacier", "Frost Glacier Peak", "Aurora ice cavern & crystal glow", 18000, Color(0xFF0E243B), Color(0xFF06101C), Color(0xFF7DF9FF)),
        ArenaBackgroundSpec("neon_cyber", "Neon Cyber Dojo", "Electric magenta & cyan skyline", 22000, Color(0xFF1A0B2E), Color(0xFF090414), Color(0xFF00F5D4)),
        ArenaBackgroundSpec("celestial_shrine", "Celestial Starlight", "Astral nebula & golden constellations", 28000, Color(0xFF141136), Color(0xFF07051A), Color(0xFFFFD15C))
    )

    fun byId(id: String): ArenaBackgroundSpec = allBackgrounds.firstOrNull { it.id == id } ?: allBackgrounds.first()
}

data class AvatarSpec(
    val id: String,
    val name: String,
    val category: String,
    val emoji: String,
    val primaryColor: Color,
    val coinPrice: Int
)

data class ProfileThemeSpec(
    val id: String,
    val name: String,
    val startColor: Color,
    val endColor: Color,
    val borderColor: Color,
    val coinPrice: Int
)

data class AchievementSpec(
    val id: String,
    val title: String,
    val description: String,
    val xpReward: Int,
    val coinReward: Int,
    val iconEmoji: String
)

data class RankTier(
    val title: String,
    val minXp: Int,
    val badgeColor: Color
)

object ProfileCatalog {
    val ranks: List<RankTier> = listOf(
        RankTier("Beginner Ninja", 0, Color(0xFF94A3B8)),
        RankTier("Apprentice Ninja", 50_000, Color(0xFF38BDF8)),
        RankTier("Skilled Ninja", 150_000, Color(0xFF34E86C)),
        RankTier("Master Ninja", 320_000, Color(0xFFC084FC)),
        RankTier("Elite Ninja", 550_000, Color(0xFFFF961F)),
        RankTier("Legendary Ninja", 820_000, Color(0xFFFFD15C)),
        RankTier("Mythic Ninja", 1_000_000, Color(0xFFFF3B5C)),
        RankTier("Godlike Ninja", 1_200_000, Color(0xFF00F5D4))
    )

    fun rankForXp(xp: Int): RankTier = ranks.lastOrNull { xp >= it.minXp } ?: ranks.first()

    fun nextRankForXp(xp: Int): RankTier? = ranks.firstOrNull { xp < it.minXp }

    val avatars: List<AvatarSpec> = listOf(
        AvatarSpec("ninja_classic", "Shadow Shinobi", "Ninja", "🥷", Color(0xFF38BDF8), 0),
        AvatarSpec("samurai_crimson", "Crimson Ronin", "Samurai", "⛩️", Color(0xFFFF3B5C), 15000),
        AvatarSpec("anime_sakura", "Sakura Kunoichi", "Anime", "🌸", Color(0xFFFF9EC4), 18000),
        AvatarSpec("anime_thunder", "Thunder Blade", "Anime", "⚡", Color(0xFFFFD15C), 22000),
        AvatarSpec("samurai_shogun", "Golden Shogun", "Samurai", "👑", Color(0xFFFFB703), 26000),
        AvatarSpec("legend_dragon", "Jade Dragon", "Legendary", "🐉", Color(0xFF34E86C), 32000),
        AvatarSpec("legend_phoenix", "Solar Phoenix", "Legendary", "🔥", Color(0xFFFF5E36), 38000),
        AvatarSpec("legend_void", "Void Assassin", "Legendary", "🌀", Color(0xFF9D4EDD), 45000)
    )

    val avatarBackgrounds: List<Pair<String, Pair<String, Int>>> = listOf(
        "bg_obsidian" to ("Obsidian Ring" to 0),
        "bg_sakura_aura" to ("Sakura Aura" to 15000),
        "bg_neon_ring" to ("Neon Cyber Ring" to 20000),
        "bg_solar_flare" to ("Solar Flare" to 28000),
        "bg_void_halo" to ("Void Halo" to 35000)
    )

    val profileThemes: List<ProfileThemeSpec> = listOf(
        ProfileThemeSpec("theme_dark_gold", "Dark Premium Gold", Color(0xFF2B190E), Color(0xFF120A05), Color(0xFFFFD15C), 0),
        ProfileThemeSpec("theme_neon_cyber", "Neon Cyber", Color(0xFF150A30), Color(0xFF071B26), Color(0xFF2CE6FF), 18000),
        ProfileThemeSpec("theme_golden_legend", "Golden Legendary", Color(0xFF472F07), Color(0xFF211402), Color(0xFFFFE082), 25000),
        ProfileThemeSpec("theme_fire", "Inferno Flame", Color(0xFF451008), Color(0xFF1A0503), Color(0xFFFF6D00), 28000),
        ProfileThemeSpec("theme_ice", "Glacial Frost", Color(0xFF0A2A3B), Color(0xFF05131C), Color(0xFF7DF9FF), 30000),
        ProfileThemeSpec("theme_galaxy", "Purple Galaxy", Color(0xFF290F45), Color(0xFF0D041C), Color(0xFFE0AAFF), 36000)
    )

    val usernameColors: List<Triple<String, String, Pair<Color, Int>>> = listOf(
        Triple("color_gold", "Imperial Gold", Color(0xFFFFD15C) to 0),
        Triple("color_neon_cyan", "Neon Cyan", Color(0xFF2CE6FF) to 15000),
        Triple("color_crimson", "Blade Crimson", Color(0xFFFF3B5C) to 18000),
        Triple("color_emerald", "Jade Neon", Color(0xFF34E86C) to 22000),
        Triple("color_violet", "Astral Violet", Color(0xFFE0AAFF) to 26000)
    )

    val nameBadges: List<Triple<String, String, Int>> = listOf(
        Triple("badge_none", "Dojo Initiate", 0),
        Triple("badge_katana", "⚔ Blade Master", 16000),
        Triple("badge_crown", "👑 Shogun Crown", 24000),
        Triple("badge_dragon", "🐉 Dragon Slayer", 32000),
        Triple("badge_mythic", "✦ Mythic Legend", 45000)
    )

    val fontStyles: List<Triple<String, String, Int>> = listOf(
        Triple("font_cinzel", "Imperial Serif", 0),
        Triple("font_bungee", "Arcade Bold", 15000),
        Triple("font_jakarta", "Sleek Cyber", 20000)
    )

    val achievements: List<AchievementSpec> = listOf(
        AchievementSpec("ach_first_slice", "First Fruit Slice", "Slice your very first fruit in the dojo.", 5000, 300, "🍉"),
        AchievementSpec("ach_combo_master", "Combo Master", "Land a 5x or higher multi-fruit combo.", 15000, 600, "⚡"),
        AchievementSpec("ach_fruit_slayer", "Fruit Slayer", "Slice 250 fruits across all modes.", 30000, 1200, "🔪"),
        AchievementSpec("ach_golden_hunter", "Golden Ninja", "Slice 10 Golden Starfruits or Dragonfruits.", 45000, 1800, "⭐"),
        AchievementSpec("ach_speed_demon", "Speed Master", "Achieve an ultra-fast critical slice.", 60000, 2200, "💨"),
        AchievementSpec("ach_perfect_slice", "Perfect Slice Master", "Finish a round with 90%+ accuracy.", 75000, 2800, "🎯"),
        AchievementSpec("ach_survival_champ", "Survival Champion", "Score 400+ in Endless Arcade Dojo.", 100000, 3500, "🛡️"),
        AchievementSpec("ach_blade_collector", "Blade Collector", "Unlock 4 or more blades in the Shop.", 125000, 4500, "⚔️"),
        AchievementSpec("ach_boss_vanquisher", "Boss Vanquisher", "Defeat your first Chapter Boss.", 150000, 6000, "👹"),
        AchievementSpec("ach_ultimate_assassin", "Legendary Player", "Reach Level 50+ & unlock 1,000,000+ XP glory.", 250000, 10000, "🏆")
    )
}

enum class LuckyWheelIconKind {
    GOLD_COIN_STACK,
    TREASURE_CHEST,
    ENERGY_BOLT,
    RED_HEART,
    COIN_SINGLE,
    PURPLE_DIAMOND,
    KATANA_SWORD,
    MYSTERY_GIFT
}

data class LuckyWheelSegment(
    val id: String,
    val title: String,
    val wheelLabel: String,
    val quantityText: String,
    val iconKind: LuckyWheelIconKind,
    val sliceColorTop: Color,
    val sliceColorBottom: Color,
    val probabilityPct: Int,
    val coinsReward: Int = 0,
    val gemsReward: Int = 0,
    val energyReward: Int = 0,
    val heartsReward: Int = 0,
    val unlocksKatana: Boolean = false,
    val isJackpot: Boolean = false
)

object LuckyWheelCatalog {
    val segments: List<LuckyWheelSegment> = listOf(
        LuckyWheelSegment(
            id = "coins_1000",
            title = "1000 Gold Coins",
            wheelLabel = "1000\nCOINS",
            quantityText = "+1,000 Gold Coins",
            iconKind = LuckyWheelIconKind.GOLD_COIN_STACK,
            sliceColorTop = Color(0xFFFFD15C),
            sliceColorBottom = Color(0xFFC97A00),
            probabilityPct = 10,
            coinsReward = 1000,
            isJackpot = true
        ),
        LuckyWheelSegment(
            id = "coins_500",
            title = "500 Gold Coins",
            wheelLabel = "500\nCOINS",
            quantityText = "+500 Gold Coins",
            iconKind = LuckyWheelIconKind.TREASURE_CHEST,
            sliceColorTop = Color(0xFFFF7A2F),
            sliceColorBottom = Color(0xFFB53B00),
            probabilityPct = 14,
            coinsReward = 500
        ),
        LuckyWheelSegment(
            id = "energy_5",
            title = "5 Energy",
            wheelLabel = "5\nENERGY",
            quantityText = "+5 Energy",
            iconKind = LuckyWheelIconKind.ENERGY_BOLT,
            sliceColorTop = Color(0xFF2CE6FF),
            sliceColorBottom = Color(0xFF0077B6),
            probabilityPct = 15,
            energyReward = 5
        ),
        LuckyWheelSegment(
            id = "hearts_3",
            title = "3 Hearts",
            wheelLabel = "3\nHEARTS",
            quantityText = "+3 Hearts",
            iconKind = LuckyWheelIconKind.RED_HEART,
            sliceColorTop = Color(0xFFFF4D6D),
            sliceColorBottom = Color(0xFFA4133C),
            probabilityPct = 15,
            heartsReward = 3
        ),
        LuckyWheelSegment(
            id = "coins_250",
            title = "250 Gold Coins",
            wheelLabel = "250\nCOINS",
            quantityText = "+250 Gold Coins",
            iconKind = LuckyWheelIconKind.COIN_SINGLE,
            sliceColorTop = Color(0xFF34E86C),
            sliceColorBottom = Color(0xFF0E7C3A),
            probabilityPct = 18,
            coinsReward = 250
        ),
        LuckyWheelSegment(
            id = "gems_10",
            title = "10 Gems",
            wheelLabel = "10\nGEMS",
            quantityText = "+10 Gems",
            iconKind = LuckyWheelIconKind.PURPLE_DIAMOND,
            sliceColorTop = Color(0xFFC084FC),
            sliceColorBottom = Color(0xFF6B21A8),
            probabilityPct = 12,
            gemsReward = 10,
            isJackpot = true
        ),
        LuckyWheelSegment(
            id = "katana_sword",
            title = "Katana Sword",
            wheelLabel = "KATANA\nSWORD",
            quantityText = "1x Samurai Katana",
            iconKind = LuckyWheelIconKind.KATANA_SWORD,
            sliceColorTop = Color(0xFF60A5FA),
            sliceColorBottom = Color(0xFF1D4ED8),
            probabilityPct = 7,
            unlocksKatana = true,
            isJackpot = true
        ),
        LuckyWheelSegment(
            id = "mystery_gift",
            title = "1 Mystery Gift",
            wheelLabel = "MYSTERY\nGIFT",
            quantityText = "+350 Coins & +5 Gems",
            iconKind = LuckyWheelIconKind.MYSTERY_GIFT,
            sliceColorTop = Color(0xFFF472B6),
            sliceColorBottom = Color(0xFF9D174D),
            probabilityPct = 9,
            coinsReward = 350,
            gemsReward = 5,
            isJackpot = true
        )
    )
}

