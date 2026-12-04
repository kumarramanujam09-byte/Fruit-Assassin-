package com.example.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ProfileCatalog
import com.example.model.UserProfile
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DojoObsidian
import com.example.ui.theme.DojoPanelWood
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSand
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PlusJakartaFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AppRoute {
    HOME,
    PLAY_LEVEL,
    ENDLESS_DOJO,
    SPLIT_SCREEN,
    LEVEL_MAP,
    CHAPTERS,
    BADGES,
    MISSIONS,
    PROFILE,
    LUCKY_WHEEL,
    SHOP,
    DAILY_CHALLENGE,
    LEADERBOARD,
    ABOUT_US,
    SETTINGS,
    DAILY_BONUS
}

@Composable
fun HomeScreen(
    profile: UserProfile,
    todayKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    onNavigate: (AppRoute) -> Unit,
    onPlayCurrentLevel: (Int) -> Unit,
    onOpenVipShop: () -> Unit
) {
    val currentLevel = profile.highestUnlockedLevel.toInt().coerceIn(1, 1500)
    val currentRank = ProfileCatalog.rankForXp(profile.xp.toInt())
    val nextRank = ProfileCatalog.nextRankForXp(profile.xp.toInt())
    val xpFraction = if (nextRank == null) 1f else {
        val span = (nextRank.minXp - currentRank.minXp).coerceAtLeast(1)
        ((profile.xp - currentRank.minXp).toFloat() / span).coerceIn(0.06f, 1f)
    }
    val avatar = ProfileCatalog.avatars.firstOrNull { it.id == profile.avatarId } ?: ProfileCatalog.avatars.first()
    val isDailyClaimed = profile.lastDailyClaimDay == todayKey
    val isWheelFree = (System.currentTimeMillis() - profile.lastSpinTimestampMs) >= 24L * 60L * 60L * 1000L

    var midnightCountdown by remember { mutableStateOf(computeMidnightCountdown()) }
    LaunchedEffect(isDailyClaimed) {
        if (isDailyClaimed) {
            while (true) {
                midnightCountdown = computeMidnightCountdown()
                delay(1000L)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Section 2: Nighttime Japanese Samurai Village (moon, pagoda, sakura, lanterns, bridge)
        Image(
            painter = painterResource(id = R.drawable.img_home_village_night),
            contentDescription = "Japanese Samurai Village at Night",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Atmospheric moonlight depth & warm lantern vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xAA070E21),
                            Color(0x550A1328),
                            Color(0x77160B05),
                            Color(0xCC0D0603)
                        )
                    )
                )
        )
        // Floating cherry blossom petals
        FloatingSakuraPetalsOverlay(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            // Adaptive body above pinned Bottom Navigation Bar
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                val availHeight = maxHeight
                val fruitHeroHeight = when {
                    availHeight < 620.dp -> 108.dp
                    availHeight < 700.dp -> 124.dp
                    else -> 144.dp
                }
                val sectionSpacing = if (availHeight < 640.dp) 6.dp else 8.dp

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(sectionSpacing),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 580.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    // Section 3: Top Player Status Bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(10.dp, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .background(WoodDarkGradient)
                            .woodGrainOverlay()
                            .border(2.dp, GoldBorderBrush, RoundedCornerShape(16.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        // Left: Square masked ninja avatar + Player name + Lv + Yellow XP bar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onNavigate(AppRoute.PROFILE) }
                        ) {
                            SquareNinjaAvatar(
                                emoji = avatar.emoji,
                                accentColor = avatar.primaryColor,
                                size = 42.dp,
                                onClick = { onNavigate(AppRoute.PROFILE) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = profile.username,
                                        fontFamily = PlusJakartaFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Lv.$currentLevel",
                                        fontFamily = BungeeFontFamily,
                                        fontSize = 11.sp,
                                        color = ImperialGold,
                                        maxLines = 1
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.90f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF140B06))
                                        .border(0.8.dp, BurnishedGold.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(xpFraction)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFFFFEA61), Color(0xFFFFB703))
                                                )
                                            )
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(6.dp))

                        // Right: Golden Coin Icon + Balance + Green '+' + White Settings Gear
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(DojoPanelWood)
                                    .border(1.5.dp, ImperialGold, RoundedCornerShape(14.dp))
                                    .clickable { onOpenVipShop() }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                GoldCoinEmblem(size = 18.dp)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${profile.coins}",
                                    fontFamily = BungeeFontFamily,
                                    fontSize = 12.sp,
                                    color = ImperialGold,
                                    maxLines = 1
                                )
                                Spacer(Modifier.width(5.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(NeonEmerald)
                                        .border(1.dp, Color.White, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add Coins",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onNavigate(AppRoute.SETTINGS) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DojoPanelWood)
                                    .border(1.5.dp, GoldBorderBrush, RoundedCornerShape(12.dp))
                                    .testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = stringResource(R.string.settings),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Sections 4, 5, 6: Upper-Left VIP + Upper-Middle Title Crest + Upper-Right Daily Bonus
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VipCrownBadgeCard(
                            vipActive = profile.vipUnlocked,
                            onClick = onOpenVipShop,
                            modifier = Modifier.testTag("vip_button")
                        )

                        HeroTitleCrest(
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                        )

                        DailyBonusChestCard(
                            isClaimedToday = isDailyClaimed,
                            countdownText = midnightCountdown,
                            onClick = { onNavigate(AppRoute.DAILY_BONUS) },
                            modifier = Modifier.testTag("daily_bonus_button")
                        )
                    }

                    // Section 7: Centerpiece Fruit Slicing Artwork (Sliced Watermelon + Katana Trail + Fruits)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(fruitHeroHeight)
                            .shadow(14.dp, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                            .border(2.dp, GoldBorderBrush, RoundedCornerShape(22.dp))
                            .testTag("fruit_hero_artwork")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_home_fruit_hero),
                            contentDescription = "Sliced Watermelon and Fruit Splash",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Subtle edge sheen so artwork melts gracefully into the night wood theme
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Transparent,
                                            DojoObsidian.copy(alpha = 0.42f)
                                        )
                                    )
                                )
                        )
                        // Compact studio signature whisper bottom-right
                        Text(
                            text = stringResource(R.string.subtitle_studio),
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = MutedSand.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    // Section 8: Main PLAY Button (Wooden Texture, Glowing Gold Border, Leaf Flanks, 40s Timer)
                    MainPlayPlaqueButton(
                        currentLevel = currentLevel,
                        onClick = { onPlayCurrentLevel(currentLevel) },
                        modifier = Modifier.testTag("play_level_button")
                    )

                    // Section 9: Two Side-by-Side Game Mode Buttons (2P Split-Screen & Level Map 1–1500)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DualModeButton(
                            title = "2P Split-Screen",
                            subtitle = null,
                            isSplitScreenIcon = true,
                            onClick = { onNavigate(AppRoute.SPLIT_SCREEN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("split_screen_button")
                        )
                        DualModeButton(
                            title = "Level Map",
                            subtitle = "(1–1500)",
                            isSplitScreenIcon = false,
                            onClick = { onNavigate(AppRoute.LEVEL_MAP) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("level_map_button")
                        )
                    }

                    // Section 10: Four Equally Sized Square Wooden Cards (Chapters, Badges, Missions, Profile)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SquareWoodMenuCard(
                            label = "Chapters",
                            iconType = SquareCardIconType.CHAPTERS,
                            onClick = { onNavigate(AppRoute.CHAPTERS) },
                            modifier = Modifier.weight(1f)
                        )
                        SquareWoodMenuCard(
                            label = "Badges",
                            iconType = SquareCardIconType.BADGES,
                            onClick = { onNavigate(AppRoute.BADGES) },
                            modifier = Modifier.weight(1f)
                        )
                        SquareWoodMenuCard(
                            label = "Missions",
                            iconType = SquareCardIconType.MISSIONS,
                            onClick = { onNavigate(AppRoute.MISSIONS) },
                            modifier = Modifier.weight(1f)
                        )
                        SquareWoodMenuCard(
                            label = "Profile",
                            iconType = SquareCardIconType.PROFILE,
                            onClick = { onNavigate(AppRoute.PROFILE) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Section 11: Endless Arcade Dojo Horizontal Wooden Button
                    EndlessDojoBannerButton(
                        onClick = { onNavigate(AppRoute.ENDLESS_DOJO) },
                        modifier = Modifier.testTag("endless_dojo_button")
                    )

                    // Section 12: Daily Lucky Wheel Golden Reward Button
                    DailyLuckyWheelBannerButton(
                        isFreeReady = isWheelFree,
                        onClick = { onNavigate(AppRoute.LUCKY_WHEEL) },
                        modifier = Modifier.testTag("lucky_wheel_button")
                    )

                    Spacer(Modifier.height(2.dp))
                }
            }

            // Section 13: Pinned 5-Section Dark Wooden Bottom Navigation Bar
            HomeWoodenBottomNavBar(
                hasDailyChallengeDot = true,
                onNavigate = onNavigate
            )
        }
    }
}

private fun computeMidnightCountdown(): String {
    val now = Calendar.getInstance()
    val midnight = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 24)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffSec = ((midnight.timeInMillis - now.timeInMillis) / 1000L).coerceIn(0L, 86_399L)
    val h = diffSec / 3600L
    val m = (diffSec % 3600L) / 60L
    val s = diffSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}
