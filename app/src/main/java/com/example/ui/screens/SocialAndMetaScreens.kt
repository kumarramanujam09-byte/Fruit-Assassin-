package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.campaign.SeasonalEventService
import com.example.data.AppLanguage
import com.example.data.DifficultyMode
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.model.BladeCatalog
import com.example.model.LeaderboardEntry
import com.example.model.ProfileCatalog
import com.example.model.UserProfile
import com.example.ui.auth.GoogleSignInButton
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CrimsonBlade
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.DojoDarkWood
import com.example.ui.theme.DojoObsidian
import com.example.ui.theme.DojoPanelWood
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSand
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PlusJakartaFontFamily

@Composable
fun GlobalLeaderboardScreen(
    profile: UserProfile,
    liveEntries: List<LeaderboardEntry>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val globalCommunity = remember(liveEntries, profile) {
        val communityChampions = listOf(
            LeaderboardEntry(userId = "g1", username = "KuroganeMaster", avatarId = "legend_dragon", rankTitle = "Godlike Ninja", totalScore = 1_230_456L, bestScore = 9840L, highestUnlockedLevel = 1500L),
            LeaderboardEntry(userId = "g2", username = "SakuraSlicerJP", avatarId = "anime_sakura", rankTitle = "Mythic Ninja", totalScore = 1_085_200L, bestScore = 8420L, highestUnlockedLevel = 1420L),
            LeaderboardEntry(userId = "g3", username = "VortexKatana", avatarId = "legend_phoenix", rankTitle = "Legendary Ninja", totalScore = 942_110L, bestScore = 7610L, highestUnlockedLevel = 1280L),
            LeaderboardEntry(userId = "g4", username = "VenkateshBlade", avatarId = "samurai_shogun", rankTitle = "Legendary Ninja", totalScore = 815_600L, bestScore = 6950L, highestUnlockedLevel = 1150L),
            LeaderboardEntry(userId = "g5", username = "RajuShogun", avatarId = "legend_void", rankTitle = "Elite Ninja", totalScore = 764_300L, bestScore = 6400L, highestUnlockedLevel = 1090L)
        )
        val selfEntry = LeaderboardEntry(
            userId = profile.userId,
            username = profile.username,
            avatarId = profile.avatarId,
            rankTitle = ProfileCatalog.rankForXp(profile.xp.toInt()).title,
            totalScore = profile.totalScore,
            bestScore = profile.bestScore,
            highestUnlockedLevel = profile.highestUnlockedLevel,
            equippedBladeId = profile.equippedBladeId
        )
        (listOf(selfEntry) + liveEntries + communityChampions)
            .distinctBy { it.userId.ifBlank { it.username } }
            .sortedByDescending { it.totalScore }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DojoObsidian)
            .safeDrawingPadding()
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            ScreenHeader("GLOBAL LEADERBOARD", onBack)

            // Global stats banner (25,345 players, Rank #1: 1,230,456)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DojoPanelWood)
                    .border(1.5.dp, ImperialGold, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Total Global Players", color = MutedSand, fontSize = 12.sp)
                    Text("25,345", fontFamily = BungeeFontFamily, fontSize = 19.sp, color = NeonEmerald)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Your Live Score", color = MutedSand, fontSize = 12.sp)
                    Text("${profile.totalScore} PTS", fontFamily = BungeeFontFamily, fontSize = 19.sp, color = ImperialGold)
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(globalCommunity) { index, entry ->
                    val isMe = entry.userId == profile.userId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isMe) Color(0xFF2F230B) else DojoDarkWood)
                            .border(1.5.dp, if (isMe) ImperialGold else BurnishedGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "#${index + 1}",
                            fontFamily = BungeeFontFamily,
                            fontSize = 16.sp,
                            color = if (index == 0) ImperialGold else if (index < 3) CyanLaser else MutedSand,
                            modifier = Modifier.width(44.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.username + if (isMe) " (YOU)" else "",
                                color = if (isMe) ImperialGold else IvoryText,
                                fontWeight = FontWeight.Bold
                            )
                            Text("${entry.rankTitle} • Lv.${entry.highestUnlockedLevel}", color = MutedSand, fontSize = 11.sp)
                        }
                        Text("${entry.totalScore}", fontFamily = BungeeFontFamily, color = NeonEmerald, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    profile: UserProfile,
    isSignedIn: Boolean,
    onUpdateUsername: (String) -> Unit,
    onBuyOrEquipAvatar: (String) -> Unit,
    onBuyOrEquipTheme: (String) -> Unit,
    onEquipCosmetic: (field: String, valueId: String, cost: Int) -> Unit,
    onAuthSuccess: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var authError by remember { mutableStateOf<String?>(null) }
    var draftName by remember(profile.username) { mutableStateOf(profile.username) }
    val theme = ProfileCatalog.profileThemes.firstOrNull { it.id == profile.profileThemeId } ?: ProfileCatalog.profileThemes.first()
    val avatar = ProfileCatalog.avatars.firstOrNull { it.id == profile.avatarId } ?: ProfileCatalog.avatars.first()
    val rank = ProfileCatalog.rankForXp(profile.xp.toInt())
    val nameColor = ProfileCatalog.usernameColors.firstOrNull { it.first == profile.usernameColorId }?.third?.first ?: ImperialGold
    val badgeLabel = ProfileCatalog.nameBadges.firstOrNull { it.first == profile.nameBadgeId }?.second ?: "Dojo Initiate"
    val fontFamily = when (profile.fontStyleId) {
        "font_bungee" -> BungeeFontFamily
        "font_jakarta" -> PlusJakartaFontFamily
        else -> CinzelFontFamily
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DojoObsidian)
            .safeDrawingPadding()
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                ScreenHeader("NINJA PROFILE", onBack)

                // Animated Showcase Profile Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(theme.startColor, theme.endColor)))
                        .border(2.dp, theme.borderColor, RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .background(avatar.primaryColor.copy(alpha = 0.25f))
                            .border(3.dp, theme.borderColor, CircleShape)
                    ) {
                        Text(avatar.emoji, fontSize = 40.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = profile.username,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = nameColor
                    )
                    Text("$badgeLabel • ID: ${profile.playerCode}", color = MutedSand, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${rank.title} (${profile.xp} / 1,200,000 XP)",
                        fontFamily = BungeeFontFamily,
                        fontSize = 13.sp,
                        color = rank.badgeColor
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.Black)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((profile.xp.toFloat() / 1_200_000f).coerceIn(0.03f, 1f))
                                .background(Brush.horizontalGradient(listOf(NeonEmerald, ImperialGold)))
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Equipped Blade: ${BladeCatalog.byId(profile.equippedBladeId).name} • Achievements: ${profile.unlockedAchievements.size}/10",
                        color = IvoryText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Player Statistics
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(DojoDarkWood)
                    .border(1.dp, BurnishedGold, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("LIFETIME STATISTICS", fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, color = ImperialGold)
                ProfileStatLine("Total Fruits Sliced", "${profile.totalFruitsSliced}")
                ProfileStatLine("Total Combos", "${profile.totalCombos}")
                ProfileStatLine("Highest Combo", "${profile.highestCombo}x")
                ProfileStatLine("Best Score", "${profile.bestScore}")
                ProfileStatLine("Endless Dojo Best", "${profile.endlessBestScore}")
                ProfileStatLine("Total Games Played", "${profile.totalGamesPlayed}")
                ProfileStatLine("Total Playtime", "${profile.totalPlaytimeSeconds}s")
                ProfileStatLine("Favorite Mode", profile.favoriteMode)
            }
        }

        // Username Customization
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(DojoDarkWood)
                    .border(1.dp, BurnishedGold, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("USERNAME & STYLE", fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, color = ImperialGold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { if (it.length <= 24) draftName = it },
                        label = { Text("Ninja Username") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onUpdateUsername(draftName) },
                        colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = DojoObsidian)
                    ) {
                        Text("Save")
                    }
                }
                Text("Neon Name Color:", color = MutedSand, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    ProfileCatalog.usernameColors.forEach { (id, _, pair) ->
                        val selected = profile.usernameColorId == id
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(pair.first)
                                .border(if (selected) 3.dp else 1.dp, IvoryText, CircleShape)
                                .clickable { onEquipCosmetic("usernameColorId", id, if (selected) 0 else pair.second) }
                        )
                    }
                }
            }
        }

        // Avatars (Starting 15,000 Coins) & Profile Themes
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(DojoDarkWood)
                    .border(1.dp, BurnishedGold, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("AVATARS (COINS: ${profile.coins})", fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, color = ImperialGold)
                ProfileCatalog.avatars.forEach { av ->
                    val owned = av.id in profile.unlockedAvatars
                    val eq = av.id == profile.avatarId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${av.emoji} ${av.name} (${av.category})", color = IvoryText, fontSize = 13.sp)
                        Button(
                            onClick = { onBuyOrEquipAvatar(av.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (eq) NeonEmerald else ImperialGold, contentColor = DojoObsidian)
                        ) {
                            Text(if (eq) "EQUIPPED" else if (owned) "EQUIP" else "🪙 ${av.coinPrice}", fontSize = 11.sp)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("PROFILE THEMES", fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, color = ImperialGold)
                ProfileCatalog.profileThemes.forEach { th ->
                    val owned = th.id in profile.unlockedProfileThemes
                    val eq = th.id == profile.profileThemeId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(th.name, color = th.borderColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Button(
                            onClick = { onBuyOrEquipTheme(th.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (eq) NeonEmerald else ImperialGold, contentColor = DojoObsidian)
                        ) {
                            Text(if (eq) "EQUIPPED" else if (owned) "EQUIP" else "🪙 ${th.coinPrice}", fontSize = 11.sp)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                if (isSignedIn) {
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign Out of Google Account", color = CrimsonBlade)
                    }
                } else {
                    Text(
                        text = "Optional Cloud Sync & Global Rank",
                        color = MutedSand,
                        fontSize = 12.sp
                    )
                    if (authError != null) {
                        Text(
                            text = authError!!,
                            color = CrimsonBlade,
                            fontSize = 12.sp
                        )
                    }
                    GoogleSignInButton(
                        onAuthSuccess = {
                            authError = null
                            onAuthSuccess()
                        },
                        onAuthError = { authError = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MutedSand, fontSize = 13.sp)
        Text(value, fontFamily = BungeeFontFamily, color = IvoryText, fontSize = 13.sp)
    }
}

@Composable
fun AchievementsAndBadgesScreen(
    title: String,
    profile: UserProfile,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DojoObsidian)
            .safeDrawingPadding()
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            ScreenHeader(title, onBack)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ProfileCatalog.achievements) { ach ->
                    val unlocked = ach.id in profile.unlockedAchievements
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(DojoDarkWood)
                            .border(1.5.dp, if (unlocked) NeonEmerald else MutedSand.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(ach.iconEmoji, fontSize = 30.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ach.title, color = if (unlocked) ImperialGold else IvoryText, fontWeight = FontWeight.Bold)
                            Text(ach.description, color = MutedSand, fontSize = 12.sp)
                            Text("+${ach.xpReward} XP • +${ach.coinReward} Coins", color = CyanLaser, fontSize = 11.sp)
                        }
                        Text(
                            text = if (unlocked) "UNLOCKED" else "LOCKED",
                            fontFamily = BungeeFontFamily,
                            fontSize = 11.sp,
                            color = if (unlocked) NeonEmerald else MutedSand
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyBonusAndChallengeScreen(
    isDailyBonus: Boolean,
    profile: UserProfile,
    todayKey: String,
    onClaimDailyBonus: () -> Unit,
    onPlayChallengeLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val seasonal = SeasonalEventService.currentEvent()
    val claimed = profile.lastDailyClaimDay == todayKey

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DojoObsidian)
            .safeDrawingPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ScreenHeader(if (isDailyBonus) "DAILY BONUS CHEST" else "DAILY CHALLENGE", onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(DojoDarkWood)
                    .border(2.dp, ImperialGold, RoundedCornerShape(20.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (isDailyBonus) "🎁" else seasonal.badgeEmoji, fontSize = 48.sp)
                Text(
                    text = if (isDailyBonus) "Day ${profile.dailyStreak + 1} Samurai Treasure" else seasonal.title,
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = ImperialGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isDailyBonus) {
                        "Log in every single day for escalating gold coins & ninja XP rewards!"
                    } else {
                        "${seasonal.subtitle}\nTarget: Slice ${seasonal.targetSlices} fruits & earn +${seasonal.rewardCoins} Bonus Coins!"
                    },
                    color = IvoryText,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = {
                        if (isDailyBonus) onClaimDailyBonus()
                        else onPlayChallengeLevel(profile.highestUnlockedLevel.toInt().coerceIn(1, 1500))
                    },
                    enabled = if (isDailyBonus) !claimed else true,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = DojoObsidian),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(
                        text = if (isDailyBonus) {
                            if (claimed) "CLAIMED TODAY" else "CLAIM DAILY CHEST"
                        } else "⚔ PLAY DAILY CHALLENGE",
                        fontFamily = BungeeFontFamily,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onSfxChange: (Boolean) -> Unit,
    onBgmChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onGraphicsChange: (GraphicsQuality) -> Unit,
    onDifficultyChange: (DifficultyMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DojoObsidian)
            .safeDrawingPadding()
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth()) {
                ScreenHeader(stringResource(R.string.settings), onBack)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(DojoDarkWood)
                        .border(1.5.dp, BurnishedGold, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingSwitchRow(stringResource(R.string.sound_effects), settings.sfxEnabled, onSfxChange)
                    SettingSwitchRow(stringResource(R.string.background_music), settings.bgmEnabled, onBgmChange)
                    SettingSwitchRow(stringResource(R.string.haptic_feedback), settings.hapticsEnabled, onHapticsChange)

                    Text(stringResource(R.string.graphics_quality), color = ImperialGold, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            FilterChip(
                                selected = settings.graphicsQuality == q,
                                onClick = { onGraphicsChange(q) },
                                label = { Text(q.label) }
                            )
                        }
                    }

                    Text(stringResource(R.string.difficulty), color = ImperialGold, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DifficultyMode.entries.forEach { d ->
                            FilterChip(
                                selected = settings.difficultyMode == d,
                                onClick = { onDifficultyChange(d) },
                                label = { Text(d.label) }
                            )
                        }
                    }

                    Text(stringResource(R.string.language) + " (9 Languages)", color = ImperialGold, fontWeight = FontWeight.Bold)
                    AppLanguage.entries.chunked(3).forEach { rowLangs ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowLangs.forEach { lang ->
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = { onLanguageChange(lang) },
                                    label = { Text(lang.displayName, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ImperialGold,
                                        selectedLabelColor = DojoObsidian
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = IvoryText, style = MaterialTheme.typography.titleMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun AboutUsScreen(onBack: () -> Unit) {
    BackHandler { onBack() }

    val transition = rememberInfiniteTransition(label = "about_particles")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing), RepeatMode.Restart),
        label = "gold_float"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0604), DojoDarkWood, Color(0xFF0A0604))))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 22) {
                val x = ((i * 73) % 100) / 100f * size.width
                val y = (((i * 37) / 100f + phase) % 1f) * size.height
                drawCircle(ImperialGold.copy(alpha = 0.35f), radius = (2.5f + (i % 4)).dp.toPx(), center = Offset(x, y))
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ScreenHeader("ABOUT US", onBack)

                    Text(
                        text = "ABOUT US",
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = ImperialGold,
                        letterSpacing = 3.sp
                    )
                    Text("Fruit Assassin • VRP Game Ltd.", color = MutedSand, fontSize = 13.sp)
                    Spacer(Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(DojoDarkWood.copy(alpha = 0.85f))
                            .border(1.5.dp, BurnishedGold, RoundedCornerShape(20.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Welcome to our gaming world! We are passionate game creators dedicated to building exciting, entertaining, and memorable gaming experiences. Our goal is to deliver fun, creativity, and an amazing arcade experience to every player.",
                            color = IvoryText,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            lineHeight = 23.sp
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "CREATED & DEVELOPED BY:",
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ImperialGold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(10.dp))

                    DeveloperCreditCard("1. VENKATESH")
                    Spacer(Modifier.height(10.dp))
                    DeveloperCreditCard("2. RAJU")

                    Spacer(Modifier.height(18.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(DojoDarkWood.copy(alpha = 0.85f))
                            .border(1.5.dp, ImperialGold, RoundedCornerShape(20.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "THANKS FOR ALL",
                            fontFamily = BungeeFontFamily,
                            fontSize = 20.sp,
                            color = ImperialGold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Thank you for playing our game and supporting our journey. Your love and support motivate us to create even better gaming experiences.",
                            color = IvoryText,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Made with Passion ❤️", color = CrimsonBlade, fontWeight = FontWeight.Bold)
                    Text("Created & Developed by Venkatesh & Raju", color = ImperialGold, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DeveloperCreditCard(name: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF2B190E), Color(0xFF472B1B), Color(0xFF2B190E))))
            .border(2.dp, Brush.horizontalGradient(listOf(BurnishedGold, ImperialGold, BurnishedGold)), RoundedCornerShape(18.dp))
            .padding(vertical = 16.dp, horizontal = 12.dp)
    ) {
        Text(
            text = name,
            fontFamily = BungeeFontFamily,
            fontSize = 24.sp,
            color = ImperialGold,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center
        )
    }
}
