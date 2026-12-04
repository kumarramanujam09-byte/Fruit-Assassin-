package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.GameAudioEngine
import com.example.model.LuckyWheelCatalog
import com.example.model.LuckyWheelIconKind
import com.example.model.LuckyWheelSegment
import com.example.model.SpinHistoryEntry
import com.example.model.UserProfile
import com.example.ui.home.FloatingSakuraPetalsOverlay
import com.example.ui.home.GoldBorderBrush
import com.example.ui.home.WoodDarkGradient
import com.example.ui.home.drawLeafCluster
import com.example.ui.home.woodGrainOverlay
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

private const val COOLDOWN_24H_MS = 24L * 60L * 60L * 1000L

@Composable
fun DailyLuckyWheelScreen(
    profile: UserProfile,
    spinHistory: List<SpinHistoryEntry>,
    soundEnabled: Boolean,
    audioEngine: GameAudioEngine,
    onToggleSound: (Boolean) -> Unit,
    onSpinStarted: () -> Unit,
    onCollectReward: (LuckyWheelSegment) -> Unit,
    onBack: () -> Unit
) {
    val segments = remember { LuckyWheelCatalog.segments }
    var isSpinning by remember { mutableStateOf(false) }
    var pendingReward by remember { mutableStateOf<LuckyWheelSegment?>(null) }
    var showOddsDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    val wheelAngle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    BackHandler {
        when {
            isSpinning -> Unit
            pendingReward != null -> {
                pendingReward?.let { onCollectReward(it) }
                pendingReward = null
            }
            else -> onBack()
        }
    }

    // Live 24-hour cooldown ticker derived from persisted lastSpinTimestampMs
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(profile.lastSpinTimestampMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val remainingCooldownMs = (profile.lastSpinTimestampMs + COOLDOWN_24H_MS - nowMs).coerceAtLeast(0L)
    val canSpinFree = !isSpinning && pendingReward == null && remainingCooldownMs == 0L

    // Play realistic peg click whenever the wheel passes a 45° divider
    var lastPegIndex by remember { mutableStateOf(-1) }
    LaunchedEffect(wheelAngle.value, isSpinning) {
        if (isSpinning) {
            val peg = floor((wheelAngle.value / 45f).toDouble()).toInt()
            if (peg != lastPegIndex) {
                lastPegIndex = peg
                audioEngine.playWheelTick()
            }
        }
    }

    fun triggerSpin() {
        if (!canSpinFree) return
        audioEngine.playButtonClick()
        isSpinning = true
        lastPegIndex = floor((wheelAngle.value / 45f).toDouble()).toInt()

        // Lock 24-hour cooldown immediately so refreshing/closing cannot bypass
        onSpinStarted()

        // Fair weighted random selection BEFORE spinning
        val totalWeight = segments.sumOf { it.probabilityPct }.coerceAtLeast(1)
        val roll = Random.nextInt(totalWeight)
        var acc = 0
        var chosenIdx = 0
        for (i in segments.indices) {
            acc += segments[i].probabilityPct
            if (roll < acc) {
                chosenIdx = i
                break
            }
        }
        val chosenSeg = segments[chosenIdx]
        val sweep = 360f / segments.size
        // Target mod angle so segment center aligns directly beneath the top 12-o'clock pointer
        val desiredMod = (360f - (chosenIdx * sweep + sweep / 2f)) % 360f
        val currentMod = ((wheelAngle.value % 360f) + 360f) % 360f
        val delta = ((desiredMod - currentMod) + 360f) % 360f
        val targetDeg = wheelAngle.value + (360f * 6f) + delta

        scope.launch {
            wheelAngle.animateTo(
                targetValue = targetDeg,
                animationSpec = tween(
                    durationMillis = 4400,
                    easing = CubicBezierEasing(0.10f, 0.86f, 0.22f, 1.0f)
                )
            )
            isSpinning = false
            audioEngine.playRewardWinFanfare(chosenSeg.isJackpot)
            pendingReward = chosenSeg
        }
    }

    val ambientTransition = rememberInfiniteTransition(label = "wheel_lights")
    val bulbPulse by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "bulb_pulse"
    )
    val glowPulse by ambientTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse),
        label = "cta_glow"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Section 1: Japanese Cherry Blossom Night Background (Full Moon, Pagoda, Lanterns, Wooden Floor)
        Image(
            painter = painterResource(id = R.drawable.img_home_village_night),
            contentDescription = "Japanese Cherry Blossom Night Dojo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xBB070E23),
                            Color(0x660B1530),
                            Color(0x99160A05),
                            Color(0xE00C0503)
                        )
                    )
                )
        )
        FloatingSakuraPetalsOverlay(modifier = Modifier.fillMaxSize())
        GoldenSparklesOverlay(phase = bulbPulse, modifier = Modifier.fillMaxSize())

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val availH = maxHeight
            val wheelDiameter = when {
                availH < 640.dp -> 248.dp
                availH < 740.dp -> 282.dp
                else -> 310.dp
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Top Bar: Real Inventory Balances + History + Odds + Sound ON/OFF + Close (X)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        InventoryChip("🪙", "${profile.coins}", ImperialGold)
                        InventoryChip("💎", "${profile.gems}", Color(0xFFD8B4FE))
                        InventoryChip("⚡", "${profile.energy}", CyanLaser)
                        InventoryChip("❤️", "${profile.extraHearts}", CrimsonBlade)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmallCircleControlButton(
                            onClick = {
                                audioEngine.playButtonClick()
                                onToggleSound(!soundEnabled)
                            },
                            tag = "wheel_sound_toggle"
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Toggle Sound",
                                tint = if (soundEnabled) ImperialGold else MutedSand,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        SmallCircleControlButton(
                            onClick = {
                                audioEngine.playButtonClick()
                                showHistoryDialog = true
                            },
                            tag = "wheel_history_button"
                        ) {
                            Icon(Icons.Filled.History, contentDescription = "Spin History", tint = ImperialGold, modifier = Modifier.size(18.dp))
                        }
                        SmallCircleControlButton(
                            onClick = {
                                audioEngine.playButtonClick()
                                showOddsDialog = true
                            },
                            tag = "wheel_odds_button"
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = "Prize Odds", tint = ImperialGold, modifier = Modifier.size(18.dp))
                        }
                        // Close (X) button at top-right corner
                        IconButton(
                            onClick = {
                                if (!isSpinning) {
                                    audioEngine.playButtonClick()
                                    onBack()
                                }
                            },
                            enabled = !isSpinning,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(CrimsonBlade)
                                .border(2.dp, ImperialGold, CircleShape)
                                .testTag("wheel_close_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Lucky Wheel", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Section 2: Wooden Golden Title Banner with Crown, Red Ribbon, Leaves, Stars
                LuckyWheelTitleBanner()

                Spacer(Modifier.height(10.dp))

                // Section 3 & 4: Large Circular 3D Wheel + Fixed Golden Pointer + Central Red SPIN Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(wheelDiameter + 22.dp)
                ) {
                    // Ambient halo behind wheel
                    Canvas(modifier = Modifier.size(wheelDiameter + 18.dp)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(ImperialGold.copy(alpha = 0.42f), Color.Transparent)
                            )
                        )
                    }

                    // Rotating 8-Segment 3D Wheel
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(wheelDiameter)
                            .rotate(wheelAngle.value)
                    ) {
                        LuckyWheelDiscCanvas(
                            segments = segments,
                            bulbPulse = bulbPulse,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Fixed Golden Pointer at the very top (12 o'clock)
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(38.dp, 42.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val pointer = Path().apply {
                            moveTo(w * 0.12f, h * 0.08f)
                            lineTo(w * 0.88f, h * 0.08f)
                            lineTo(w * 0.50f, h * 0.96f)
                            close()
                        }
                        drawPath(
                            pointer,
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFF4B8), ImperialGold, BurnishedGold))
                        )
                        drawPath(pointer, color = Color(0xFF5C3200), style = Stroke(width = 3f, join = StrokeJoin.Round))
                        drawCircle(CrimsonBlade, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.28f))
                        drawCircle(Color.White, radius = w * 0.06f, center = Offset(w * 0.47f, h * 0.24f))
                    }

                    // Section 4: Central Glossy Red SPIN Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(12.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    if (canSpinFree) {
                                        listOf(Color(0xFFFF5E73), Color(0xFFD90429), Color(0xFF7D0216))
                                    } else {
                                        listOf(Color(0xFF5E4747), Color(0xFF3A2929))
                                    }
                                )
                            )
                            .border(3.5.dp, GoldBorderBrush, CircleShape)
                            .clickable(enabled = canSpinFree) { triggerSpin() }
                            .testTag("wheel_center_spin_button")
                    ) {
                        // Top glossy highlight arc
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                                .size(44.dp, 16.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.28f))
                        )
                        Text(
                            text = if (isSpinning) "..." else "SPIN",
                            fontFamily = BungeeFontFamily,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Section 8: 24-Hour Daily Spin Cooldown Status Card
                if (remainingCooldownMs > 0L && !isSpinning) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(WoodDarkGradient)
                            .woodGrainOverlay()
                            .border(2.dp, GoldBorderBrush, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "NEXT FREE SPIN IN",
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            letterSpacing = 1.5.sp,
                            color = MutedSand
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatDurationHms(remainingCooldownMs),
                            fontFamily = BungeeFontFamily,
                            fontSize = 24.sp,
                            color = ImperialGold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                } else {
                    Text(
                        text = if (isSpinning) "⚔ SPINNING THE WHEEL OF FORTUNE..." else "✦ DAILY FREE SPIN AVAILABLE ✦",
                        fontFamily = BungeeFontFamily,
                        fontSize = 12.sp,
                        color = if (isSpinning) ImperialGold else NeonEmerald,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                }

                // Section 5: Bottom Red-and-Gold SPIN NOW Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .shadow(14.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                if (canSpinFree) {
                                    listOf(Color(0xFFFF4D61), Color(0xFFD60B28), Color(0xFF800315))
                                } else {
                                    listOf(Color(0xFF4A3B36), Color(0xFF2B201C))
                                }
                            )
                        )
                        .border(
                            width = 3.dp,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    BurnishedGold.copy(alpha = glowPulse),
                                    Color(0xFFFFF4B8),
                                    ImperialGold,
                                    BurnishedGold.copy(alpha = glowPulse)
                                )
                            ),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable(enabled = canSpinFree) { triggerSpin() }
                        .testTag("wheel_spin_now_button")
                ) {
                    Text(
                        text = when {
                            isSpinning -> "SPINNING..."
                            remainingCooldownMs > 0L -> "COOLDOWN ACTIVE"
                            else -> "SPIN NOW"
                        },
                        style = TextStyle(
                            fontFamily = BungeeFontFamily,
                            fontSize = 21.sp,
                            letterSpacing = 1.4.sp,
                            brush = Brush.verticalGradient(
                                if (canSpinFree) listOf(Color(0xFFFFF7B2), Color(0xFFFFC300))
                                else listOf(MutedSand, Color(0xFF9C8B7A))
                            )
                        )
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }

        // Section 7: Reward Celebration Popup Overlay
        AnimatedVisibility(
            visible = pendingReward != null,
            enter = fadeIn(tween(240)) + scaleIn(tween(300)),
            exit = fadeOut(tween(180))
        ) {
            pendingReward?.let { reward ->
                RewardCelebrationOverlay(
                    reward = reward,
                    onCollect = {
                        audioEngine.playCoinChime()
                        onCollectReward(reward)
                        pendingReward = null
                    }
                )
            }
        }
    }

    if (showOddsDialog) {
        AlertDialog(
            onDismissRequest = { showOddsDialog = false },
            containerColor = DojoDarkWood,
            title = { Text("Wheel Prize Odds", color = ImperialGold, fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    segments.forEach { seg ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(seg.title, color = IvoryText, fontSize = 13.sp)
                            Text("${seg.probabilityPct}%", color = ImperialGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOddsDialog = false }) { Text("Close", color = ImperialGold) }
            }
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            containerColor = DojoDarkWood,
            title = { Text("Recent Wheel Rewards", color = ImperialGold, fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                if (spinHistory.isEmpty()) {
                    Text("No spins recorded yet. Tap SPIN NOW to claim today's reward!", color = MutedSand)
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(220.dp)
                    ) {
                        items(spinHistory.take(5)) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DojoPanelWood)
                                    .border(1.dp, if (entry.jackpot) ImperialGold else BurnishedGold.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.rewardLabel, color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(entry.dateLabel, color = MutedSand, fontSize = 11.sp)
                                }
                                if (entry.coinsWon > 0) {
                                    Text("+${entry.coinsWon} 🪙", fontFamily = BungeeFontFamily, color = NeonEmerald, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Close", color = ImperialGold) }
            }
        )
    }
}

@Composable
private fun InventoryChip(emoji: String, value: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(DojoDarkWood.copy(alpha = 0.9f))
            .border(1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(emoji, fontSize = 11.sp)
        Spacer(Modifier.width(3.dp))
        Text(value, fontFamily = BungeeFontFamily, fontSize = 10.sp, color = color, maxLines = 1)
    }
}

@Composable
private fun SmallCircleControlButton(
    onClick: () -> Unit,
    tag: String,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(DojoDarkWood.copy(alpha = 0.92f))
            .border(1.5.dp, BurnishedGold, CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        content()
    }
}

@Composable
private fun LuckyWheelTitleBanner() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(WoodDarkGradient)
            .woodGrainOverlay()
            .border(2.5.dp, GoldBorderBrush, RoundedCornerShape(18.dp))
            .padding(vertical = 8.dp, horizontal = 12.dp)
    ) {
        // Crown + leaves + golden stars decoration
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawLeafCluster(Offset(14.dp.toPx(), h * 0.52f), flipX = false, scale = 0.85f)
            drawLeafCluster(Offset(w - 14.dp.toPx(), h * 0.52f), flipX = true, scale = 0.85f)
            drawWheelStar(Offset(w * 0.14f, h * 0.24f), 6.dp.toPx(), ImperialGold)
            drawWheelStar(Offset(w * 0.86f, h * 0.24f), 6.dp.toPx(), ImperialGold)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Golden Crown above title
            Canvas(modifier = Modifier.size(34.dp, 20.dp)) {
                val w = size.width
                val h = size.height
                val crown = Path().apply {
                    moveTo(w * 0.08f, h * 0.88f)
                    lineTo(w * 0.04f, h * 0.24f)
                    lineTo(w * 0.30f, h * 0.56f)
                    lineTo(w * 0.50f, h * 0.08f)
                    lineTo(w * 0.70f, h * 0.56f)
                    lineTo(w * 0.96f, h * 0.24f)
                    lineTo(w * 0.92f, h * 0.88f)
                    close()
                }
                drawPath(crown, Brush.verticalGradient(listOf(Color(0xFFFFF6B3), ImperialGold, BurnishedGold)))
                drawPath(crown, Color(0xFF7A4700), style = Stroke(1.8f))
                drawCircle(CrimsonBlade, radius = 2.8f, center = Offset(w * 0.50f, h * 0.62f))
            }
            Text(
                text = "DAILY LUCKY WHEEL",
                style = TextStyle(
                    fontFamily = BungeeFontFamily,
                    fontSize = 20.sp,
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFF6B3), ImperialGold, Color(0xFFD97706)))
                ),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            // Red Ribbon Subtitle
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF9E0B22), CrimsonBlade, Color(0xFF9E0B22))))
                    .border(1.dp, ImperialGold, RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Spin and Win Amazing Rewards!",
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = IvoryText,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LuckyWheelDiscCanvas(
    segments: List<LuckyWheelSegment>,
    bulbPulse: Float,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(210, 0, 0, 0))
        }
    }

    Canvas(modifier = modifier) {
        val outerR = size.minDimension / 2f
        val innerR = outerR * 0.89f
        val center = Offset(size.width / 2f, size.height / 2f)
        val sweep = 360f / segments.size

        // Metallic Golden Outer Bezel
        drawCircle(
            brush = Brush.radialGradient(
                listOf(BurnishedGold, ImperialGold, Color(0xFF8C5A14)),
                center = center,
                radius = outerR
            ),
            radius = outerR,
            center = center
        )

        // 8 Vibrant Wedges with Gloss & Gold Dividers
        segments.forEachIndexed { idx, seg ->
            val startDeg = idx * sweep - 90f
            val midDeg = startDeg + sweep / 2f
            val midRad = Math.toRadians(midDeg.toDouble())

            drawArc(
                brush = Brush.radialGradient(
                    listOf(seg.sliceColorTop, seg.sliceColorBottom),
                    center = center,
                    radius = innerR
                ),
                startAngle = startDeg,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(center.x - innerR, center.y - innerR),
                size = Size(innerR * 2f, innerR * 2f)
            )

            // Draw Custom 3D Reward Icon inside outer band
            val iconDist = innerR * 0.70f
            val iconCenter = Offset(
                x = center.x + (cos(midRad) * iconDist).toFloat(),
                y = center.y + (sin(midRad) * iconDist).toFloat()
            )
            rotate(degrees = midDeg + 90f, pivot = iconCenter) {
                drawLuckyWheelIcon(seg.iconKind, iconCenter, innerR * 0.16f)
            }

            // Draw Quantity / Label along the mid-inner band
            val textDist = innerR * 0.44f
            val tx = center.x + (cos(midRad) * textDist).toFloat()
            val ty = center.y + (sin(midRad) * textDist).toFloat()
            labelPaint.textSize = (innerR * 0.088f).coerceIn(18f, 34f)
            drawContext.canvas.nativeCanvas.apply {
                save()
                rotate(midDeg + 90f, tx, ty)
                val lines = seg.wheelLabel.split("\n")
                val lineSpacing = labelPaint.textSize * 1.05f
                lines.forEachIndexed { li, txt ->
                    drawText(txt, tx, ty + (li - 0.15f) * lineSpacing, labelPaint)
                }
                restore()
            }
        }

        // Golden Separating Borders between segments
        for (i in segments.indices) {
            val deg = i * sweep - 90f
            val rad = Math.toRadians(deg.toDouble())
            val end = Offset(
                center.x + (cos(rad) * innerR).toFloat(),
                center.y + (sin(rad) * innerR).toFloat()
            )
            drawLine(ImperialGold, center, end, strokeWidth = 4.5f)
        }

        // Inner & Outer Gold Rim Rings
        drawCircle(color = Color(0xFFFFF4B8), radius = innerR, center = center, style = Stroke(width = 5f))
        drawCircle(color = Color(0xFF6B3E07), radius = outerR - 2f, center = center, style = Stroke(width = 4f))

        // 16 Glowing Marquee Bulbs on the outer rim
        val bulbRingR = (outerR + innerR) / 2f
        for (b in 0 until 16) {
            val rad = Math.toRadians((b * 22.5 - 90.0))
            val bx = center.x + (cos(rad) * bulbRingR).toFloat()
            val by = center.y + (sin(rad) * bulbRingR).toFloat()
            val isLit = (b % 2 == 0)
            val alpha = if (isLit) (0.55f + 0.45f * bulbPulse) else (1f - 0.45f * bulbPulse)
            drawCircle(Color(0xFFFFF8C2).copy(alpha = alpha), radius = outerR * 0.028f, center = Offset(bx, by))
        }
    }
}

fun DrawScope.drawLuckyWheelIcon(kind: LuckyWheelIconKind, c: Offset, r: Float) {
    when (kind) {
        LuckyWheelIconKind.GOLD_COIN_STACK -> {
            // Stack of 3 golden coins
            listOf(Offset(-r * 0.25f, r * 0.20f), Offset(r * 0.25f, r * 0.20f), Offset(0f, -r * 0.15f)).forEach { off ->
                val p = Offset(c.x + off.x, c.y + off.y)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF8C2), ImperialGold, BurnishedGold)), r * 0.56f, p)
                drawCircle(Color(0xFF7A4700), r * 0.56f, p, style = Stroke(2.2f))
                drawCircle(Color(0xFF7A4700), r * 0.34f, p, style = Stroke(1.5f))
            }
        }
        LuckyWheelIconKind.TREASURE_CHEST -> {
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF9C5221), Color(0xFF4D230B))),
                topLeft = Offset(c.x - r * 0.78f, c.y - r * 0.45f),
                size = Size(r * 1.56f, r * 1.05f),
                cornerRadius = CornerRadius(r * 0.2f, r * 0.2f)
            )
            drawRoundRect(
                ImperialGold,
                topLeft = Offset(c.x - r * 0.78f, c.y - r * 0.45f),
                size = Size(r * 1.56f, r * 1.05f),
                cornerRadius = CornerRadius(r * 0.2f, r * 0.2f),
                style = Stroke(2.6f)
            )
            drawCircle(Color(0xFFFFF6B3), r * 0.25f, Offset(c.x, c.y - r * 0.38f))
            drawRect(ImperialGold, Offset(c.x - r * 0.14f, c.y - r * 0.05f), Size(r * 0.28f, r * 0.34f))
        }
        LuckyWheelIconKind.ENERGY_BOLT -> {
            val bolt = Path().apply {
                moveTo(c.x + r * 0.12f, c.y - r * 0.85f)
                lineTo(c.x - r * 0.52f, c.y + r * 0.08f)
                lineTo(c.x + r * 0.02f, c.y + r * 0.08f)
                lineTo(c.x - r * 0.18f, c.y + r * 0.88f)
                lineTo(c.x + r * 0.54f, c.y - r * 0.08f)
                lineTo(c.x - r * 0.02f, c.y - r * 0.08f)
                close()
            }
            drawPath(bolt, Brush.verticalGradient(listOf(Color(0xFFFFF9B0), Color(0xFFFFD100))))
            drawPath(bolt, Color(0xFF7A4700), style = Stroke(2.2f, join = StrokeJoin.Round))
        }
        LuckyWheelIconKind.RED_HEART -> {
            val heart = Path().apply {
                moveTo(c.x, c.y + r * 0.78f)
                cubicTo(c.x - r * 1.10f, c.y + r * 0.10f, c.x - r * 0.90f, c.y - r * 0.85f, c.x, c.y - r * 0.32f)
                cubicTo(c.x + r * 0.90f, c.y - r * 0.85f, c.x + r * 1.10f, c.y + r * 0.10f, c.x, c.y + r * 0.78f)
                close()
            }
            drawPath(heart, Brush.verticalGradient(listOf(Color(0xFFFF758F), Color(0xFFD90429))))
            drawPath(heart, Color.White, style = Stroke(2.2f))
        }
        LuckyWheelIconKind.COIN_SINGLE -> {
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF8C2), ImperialGold, BurnishedGold)), r * 0.74f, c)
            drawCircle(Color(0xFF7A4700), r * 0.74f, c, style = Stroke(2.6f))
            drawCircle(Color(0xFF7A4700), r * 0.48f, c, style = Stroke(1.8f))
        }
        LuckyWheelIconKind.PURPLE_DIAMOND -> {
            val gem = Path().apply {
                moveTo(c.x - r * 0.52f, c.y - r * 0.62f)
                lineTo(c.x + r * 0.52f, c.y - r * 0.62f)
                lineTo(c.x + r * 0.88f, c.y - r * 0.10f)
                lineTo(c.x, c.y + r * 0.84f)
                lineTo(c.x - r * 0.88f, c.y - r * 0.10f)
                close()
            }
            drawPath(gem, Brush.verticalGradient(listOf(Color(0xFFF3E8FF), Color(0xFFA855F7), Color(0xFF581C87))))
            drawPath(gem, Color.White, style = Stroke(2.2f, join = StrokeJoin.Round))
            drawLine(Color.White.copy(alpha = 0.7f), Offset(c.x - r * 0.82f, c.y - r * 0.10f), Offset(c.x + r * 0.82f, c.y - r * 0.10f), 1.8f)
        }
        LuckyWheelIconKind.KATANA_SWORD -> {
            // Diagonal shiny katana blade + gold guard + dark hilt
            drawLine(
                brush = Brush.linearGradient(listOf(Color.White, Color(0xFFCBD5E1))),
                start = Offset(c.x - r * 0.72f, c.y + r * 0.72f),
                end = Offset(c.x + r * 0.82f, c.y - r * 0.82f),
                strokeWidth = r * 0.28f,
                cap = StrokeCap.Round
            )
            // Gold handguard
            drawLine(
                ImperialGold,
                Offset(c.x - r * 0.55f, c.y + r * 0.12f),
                Offset(c.x - r * 0.12f, c.y + r * 0.55f),
                strokeWidth = r * 0.22f,
                cap = StrokeCap.Round
            )
            // Hilt
            drawLine(
                Color(0xFF2B1307),
                Offset(c.x - r * 0.78f, c.y + r * 0.78f),
                Offset(c.x - r * 0.36f, c.y + r * 0.36f),
                strokeWidth = r * 0.26f,
                cap = StrokeCap.Round
            )
        }
        LuckyWheelIconKind.MYSTERY_GIFT -> {
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFFF4D6D), Color(0xFFB5179E))),
                topLeft = Offset(c.x - r * 0.68f, c.y - r * 0.42f),
                size = Size(r * 1.36f, r * 1.12f),
                cornerRadius = CornerRadius(r * 0.16f, r * 0.16f)
            )
            // Golden ribbon cross
            drawRect(ImperialGold, Offset(c.x - r * 0.14f, c.y - r * 0.42f), Size(r * 0.28f, r * 1.12f))
            drawRect(ImperialGold, Offset(c.x - r * 0.68f, c.y + r * 0.02f), Size(r * 1.36f, r * 0.24f))
            // Bow loops
            drawCircle(ImperialGold, r * 0.24f, Offset(c.x - r * 0.24f, c.y - r * 0.56f), style = Stroke(3f))
            drawCircle(ImperialGold, r * 0.24f, Offset(c.x + r * 0.24f, c.y - r * 0.56f), style = Stroke(3f))
        }
    }
}

@Composable
private fun RewardCelebrationOverlay(
    reward: LuckyWheelSegment,
    onCollect: () -> Unit
) {
    val burstAnim = remember { Animatable(0f) }
    LaunchedEffect(reward.id) {
        burstAnim.snapTo(0f)
        burstAnim.animateTo(1f, tween(1500, easing = CubicBezierEasing(0.1f, 0.9f, 0.2f, 1f)))
    }
    val particles = remember(reward.id) {
        val rng = Random(System.currentTimeMillis())
        List(44) { idx ->
            val angle = rng.nextFloat() * 6.283f
            val dist = 0.22f + rng.nextFloat() * 0.55f
            val isCoin = idx % 2 == 0
            val col = listOf(ImperialGold, NeonEmerald, CrimsonBlade, CyanLaser)[idx % 4]
            Triple(angle, dist, isCoin to col)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8050712))
            .clickable(enabled = false) {}
    ) {
        // Coin Explosion & Golden Celebration Particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val spread = size.minDimension * burstAnim.value
            val alpha = (1f - burstAnim.value * 0.65f).coerceIn(0f, 1f)
            particles.forEach { (angle, dist, meta) ->
                val (isCoin, col) = meta
                val px = cx + cos(angle.toDouble()).toFloat() * spread * dist
                val py = cy + sin(angle.toDouble()).toFloat() * spread * dist + (burstAnim.value * 90f)
                if (isCoin) {
                    drawCircle(ImperialGold.copy(alpha = alpha), radius = 11f, center = Offset(px, py))
                    drawCircle(Color(0xFF8C5A14).copy(alpha = alpha), radius = 11f, center = Offset(px, py), style = Stroke(2f))
                } else {
                    drawCircle(col.copy(alpha = alpha), radius = 7f, center = Offset(px, py))
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(26.dp))
                .clip(RoundedCornerShape(26.dp))
                .background(WoodDarkGradient)
                .woodGrainOverlay()
                .border(3.dp, GoldBorderBrush, RoundedCornerShape(26.dp))
                .padding(24.dp)
        ) {
            Text(
                text = "CONGRATULATIONS!",
                style = TextStyle(
                    fontFamily = BungeeFontFamily,
                    fontSize = 22.sp,
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFF6B3), ImperialGold, Color(0xFFD97706)))
                ),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(CrimsonBlade)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "YOU WON!",
                    fontFamily = BungeeFontFamily,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(18.dp))

            // Glowing Reward Showcase Medallion
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(reward.sliceColorTop.copy(alpha = 0.45f), DojoObsidian)))
                    .border(3.dp, GoldBorderBrush, CircleShape)
            ) {
                Canvas(modifier = Modifier.size(66.dp)) {
                    drawLuckyWheelIcon(reward.iconKind, Offset(size.width / 2f, size.height / 2f), size.minDimension * 0.44f)
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = reward.title,
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = IvoryText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = reward.quantityText,
                fontFamily = BungeeFontFamily,
                fontSize = 16.sp,
                color = NeonEmerald,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(22.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .shadow(10.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF16A34A), NeonEmerald, Color(0xFF16A34A))))
                    .border(2.5.dp, GoldBorderBrush, RoundedCornerShape(18.dp))
                    .clickable(onClick = onCollect)
                    .testTag("wheel_collect_reward_button")
            ) {
                Text(
                    text = "COLLECT REWARD",
                    fontFamily = BungeeFontFamily,
                    fontSize = 17.sp,
                    color = DojoObsidian
                )
            }
        }
    }
}

@Composable
private fun GoldenSparklesOverlay(phase: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        for (i in 0 until 20) {
            val x = ((i * 67 + 19) % 100) / 100f * size.width
            val y = ((i * 43 + 11) % 100) / 100f * size.height
            val alpha = if (i % 2 == 0) 0.25f + 0.5f * phase else 0.75f - 0.5f * phase
            drawCircle(ImperialGold.copy(alpha = alpha), radius = (2.2f + (i % 3)).dp.toPx(), center = Offset(x, y))
        }
    }
}

private fun DrawScope.drawWheelStar(center: Offset, outerR: Float, color: Color) {
    val innerR = outerR * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val angle = Math.toRadians((i * 36 - 90).toDouble())
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

private fun formatDurationHms(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}
