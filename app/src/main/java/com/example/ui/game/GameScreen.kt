package com.example.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.GameAudioEngine
import com.example.campaign.CampaignCatalog
import com.example.data.GameSettings
import com.example.engine.EngineSoundEvent
import com.example.engine.FruitPhysicsEngine
import com.example.model.ArenaBackgroundCatalog
import com.example.model.BladeCatalog
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CrimsonBlade
import com.example.ui.theme.DojoDarkWood
import com.example.ui.theme.DojoObsidian
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSand
import com.example.ui.theme.NeonEmerald
import com.example.viewmodel.MatchResultReport
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun GamePlayScreen(
    levelNumber: Int?, // null => Endless Arcade Dojo
    equippedBladeId: String,
    equippedBackgroundId: String,
    settings: GameSettings,
    audioEngine: GameAudioEngine,
    onMatchFinished: (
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
    ) -> MatchResultReport,
    onNavigateBack: () -> Unit,
    onPlayLevel: (Int) -> Unit
) {
    BackHandler { onNavigateBack() }

    val density = LocalDensity.current.density
    val haptics = LocalHapticFeedback.current
    val isEndless = levelNumber == null
    val levelSpec = remember(levelNumber) { levelNumber?.let { CampaignCatalog.getLevel(it) } }
    val bladeSpec = remember(equippedBladeId) { BladeCatalog.byId(equippedBladeId) }
    val bgSpec = remember(equippedBackgroundId) { ArenaBackgroundCatalog.byId(equippedBackgroundId) }

    var roundKey by remember(levelNumber) { mutableIntStateOf(0) }
    val engine = remember(levelNumber, roundKey, equippedBladeId, settings.difficultyMode) {
        FruitPhysicsEngine(
            levelSpec = levelSpec,
            isEndlessMode = isEndless,
            difficultyMultiplier = settings.difficultyMode.multiplier,
            bladeSpec = bladeSpec,
            density = density
        )
    }

    var frameTick by remember { mutableIntStateOf(0) }
    var resultReport by remember(roundKey, levelNumber) { mutableStateOf<MatchResultReport?>(null) }
    var activeComboBanner by remember { mutableStateOf<Pair<Int, String>?>(null) }

    // 60 FPS Game Loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        audioEngine.intensityBoost = false
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = (nanos - lastNanos) / 1_000_000_000f
                    engine.step(dt)
                    // Drain audio & haptic events
                    if (engine.soundEvents.isNotEmpty()) {
                        val events = engine.soundEvents.toList()
                        engine.soundEvents.clear()
                        for (ev in events) {
                            when (ev) {
                                is EngineSoundEvent.FruitSliced -> {
                                    audioEngine.playSlice(ev.fruitType, ev.isCritical, bladeSpec.effectStyle)
                                }
                                is EngineSoundEvent.ComboAchieved -> {
                                    audioEngine.playComboStinger(ev.comboCount)
                                    val label = when (ev.comboCount) {
                                        1 -> "ONE X COMBO!"
                                        2 -> "DOUBLE COMBO!"
                                        3 -> "TRIPLE COMBO!"
                                        4 -> "MEGA COMBO!"
                                        5 -> "SUPER COMBO!"
                                        6 -> "ULTRA COMBO!"
                                        7 -> "INSANE COMBO!"
                                        8 -> "UNSTOPPABLE!"
                                        9 -> "EPIC COMBO!"
                                        else -> "LEGENDARY COMBO!"
                                    }
                                    activeComboBanner = ev.comboCount to label
                                }
                                EngineSoundEvent.BombExploded -> {
                                    audioEngine.playBombExplosion()
                                    if (settings.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                                EngineSoundEvent.BossHit -> {
                                    audioEngine.playSlice(com.example.model.FruitType.WATERMELON, true, bladeSpec.effectStyle)
                                    if (settings.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                EngineSoundEvent.BossDefeated -> audioEngine.playLevelFanfare(true)
                                EngineSoundEvent.PieceBounce -> audioEngine.playBounceThud()
                                EngineSoundEvent.FrenzyStarted -> audioEngine.playComboStinger(10)
                            }
                        }
                    }
                    audioEngine.intensityBoost = engine.frenzyTimer > 0f || (engine.boss != null && engine.boss?.defeated == false)

                    if (engine.isMatchFinished() && resultReport == null) {
                        val snap = engine.snapshot()
                        val acc = ((engine.hitSwipes.toFloat() / engine.totalSwipes.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                        audioEngine.playLevelFanfare(snap.isVictory)
                        resultReport = onMatchFinished(
                            snap.isVictory,
                            snap.score,
                            acc,
                            snap.fastestSwipeSpeedPx,
                            snap.longestCombo,
                            snap.fruitsSliced,
                            snap.goldenFruitsSliced,
                            snap.criticalSlices,
                            snap.bossDefeated,
                            engine.elapsedPlayTime.toInt().coerceAtLeast(1)
                        )
                    }
                }
                lastNanos = nanos
                frameTick++
            }
        }
    }

    // Clear combo banner after 1.1s
    LaunchedEffect(activeComboBanner) {
        if (activeComboBanner != null) {
            kotlinx.coroutines.delay(1100L)
            activeComboBanner = null
        }
    }

    val shakeOffset = remember(frameTick) {
        if (engine.screenShakeTimer > 0f) {
            val mag = engine.screenShakeIntensity * (engine.screenShakeTimer / 0.36f).coerceIn(0f, 1f)
            IntOffset(
                ((Random.nextFloat() - 0.5f) * 2f * mag).roundToInt(),
                ((Random.nextFloat() - 0.5f) * 2f * mag).roundToInt()
            )
        } else IntOffset.Zero
    }

    val snap = remember(frameTick) { engine.snapshot() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { shakeOffset }
    ) {
        ArenaBackgroundLayer(bgSpec = bgSpec)

        // Subtle Frenzy Golden Vignette
        if (snap.frenzyRemainingSec > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(5.dp, ImperialGold.copy(alpha = 0.7f))
                    .background(ImperialGold.copy(alpha = 0.08f))
            )
        }

        // Main Physics & Slicing Canvas
        val prevPositions = remember { mutableMapOf<Long, Pair<Offset, Long>>() }
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    engine.updateBounds(size.width.toFloat(), size.height.toFloat())
                }
                .pointerInput(engine) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val now = System.nanoTime()
                            for (change in event.changes) {
                                val id = change.id.value
                                when (event.type) {
                                    PointerEventType.Press -> {
                                        if (change.pressed && !change.previousPressed) {
                                            engine.startStroke(id, change.position)
                                            prevPositions[id] = change.position to now
                                            change.consume()
                                        }
                                    }
                                    PointerEventType.Move -> {
                                        if (change.pressed) {
                                            val prev = prevPositions[id]
                                            if (prev != null) {
                                                val dt = ((now - prev.second) / 1_000_000_000f).coerceAtLeast(0.008f)
                                                engine.moveStroke(id, prev.first, change.position, dt)
                                            }
                                            prevPositions[id] = change.position to now
                                            change.consume()
                                        }
                                    }
                                    PointerEventType.Release -> {
                                        if (!change.pressed) {
                                            engine.endStroke(id)
                                            prevPositions.remove(id)
                                        }
                                    }
                                    else -> {
                                        if (change.pressed) {
                                            val prev = prevPositions[id]
                                            if (prev != null) {
                                                val dt = ((now - prev.second) / 1_000_000_000f).coerceAtLeast(0.008f)
                                                engine.moveStroke(id, prev.first, change.position, dt)
                                            } else {
                                                engine.startStroke(id, change.position)
                                            }
                                            prevPositions[id] = change.position to now
                                        } else {
                                            engine.endStroke(id)
                                            prevPositions.remove(id)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            // Force Canvas redraw every frameTick
            val tick = frameTick
            if (tick >= 0) {
                drawJuiceSplatters(engine.splatters)
                for (piece in engine.pieces) drawFruitPiece(piece)
                engine.boss?.let { drawBoss(it) }
                for (bomb in engine.bombs) drawBomb(bomb)
                drawJuiceParticles(engine.particles)
                drawBladeTrails(engine.activeTrails, bladeSpec)
            }
        }

        // Floating Combo & Critical Callouts in Dynamic Bungee Typography
        engine.callouts.forEach { callout ->
            val xDp = with(LocalDensity.current) { callout.position.x.toDp() }
            val yDp = with(LocalDensity.current) { callout.position.y.toDp() }
            Text(
                text = callout.text,
                fontFamily = BungeeFontFamily,
                fontSize = (17 * callout.scale).sp,
                color = callout.color.copy(alpha = (callout.life / callout.maxLife).coerceIn(0f, 1f)),
                modifier = Modifier
                    .offset(x = (xDp - 70.dp).coerceAtLeast(8.dp), y = yDp.coerceAtLeast(60.dp))
            )
        }

        // Top HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(DojoDarkWood.copy(alpha = 0.85f))
                            .border(1.5.dp, BurnishedGold, CircleShape)
                            .testTag("game_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ImperialGold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isEndless) "ENDLESS DOJO" else "LVL ${levelSpec?.levelNumber} • CH ${levelSpec?.chapterNumber}",
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = ImperialGold
                        )
                        Text(
                            text = "${snap.score}" + if (levelSpec != null) " / ${levelSpec.targetScore}" else " PTS",
                            fontFamily = BungeeFontFamily,
                            fontSize = 22.sp,
                            color = IvoryText
                        )
                    }
                }

                // Persistent Dynamic Combo Multiplier HUD Badge
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (snap.currentCombo >= 2 || snap.frenzyRemainingSec > 0f) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (snap.frenzyRemainingSec > 0f) ImperialGold else CrimsonBlade)
                                .border(1.5.dp, IvoryText, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (snap.frenzyRemainingSec > 0f) "FRENZY 2x" else "STREAK ${snap.currentCombo}/10",
                                fontFamily = BungeeFontFamily,
                                fontSize = 12.sp,
                                color = DojoObsidian
                            )
                        }
                    }

                    // Timer pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(DojoDarkWood.copy(alpha = 0.88f))
                            .border(1.5.dp, if (snap.timeRemainingSec <= 10 && !isEndless) CrimsonBlade else BurnishedGold, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isEndless) "${engine.elapsedPlayTime.toInt()}s" else "${snap.timeRemainingSec}s",
                            fontFamily = BungeeFontFamily,
                            fontSize = 16.sp,
                            color = if (snap.timeRemainingSec <= 10 && !isEndless) CrimsonBlade else ImperialGold
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Hearts + Combo Announcer Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (h in 1..3) {
                        Icon(
                            imageVector = if (h <= snap.heartsRemaining) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Heart $h",
                            tint = if (h <= snap.heartsRemaining) CrimsonBlade else MutedSand.copy(alpha = 0.4f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = activeComboBanner != null, enter = fadeIn()) {
                    activeComboBanner?.let { (count, label) ->
                        Text(
                            text = "⚡ $label (${count}x)",
                            fontFamily = BungeeFontFamily,
                            fontSize = 15.sp,
                            color = ImperialGold
                        )
                    }
                }
            }

            // Boss Health Bar if active Boss Level
            if (snap.bossMaxHp > 0 && !snap.bossDefeated) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DojoDarkWood.copy(alpha = 0.88f))
                        .border(1.5.dp, CrimsonBlade, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "👹 ${snap.bossName ?: "BOSS"}",
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = ImperialGold
                        )
                        Text(
                            text = "HP ${snap.bossHp}/${snap.bossMaxHp}",
                            fontFamily = BungeeFontFamily,
                            fontSize = 12.sp,
                            color = CrimsonBlade
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction = (snap.bossHp.toFloat() / snap.bossMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f))
                                .background(Brush.horizontalGradient(listOf(CrimsonBlade, ImperialGold)))
                        )
                    }
                }
            }
        }

        // Bomb explosion flash overlay
        if (engine.bombFlashAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF595E).copy(alpha = engine.bombFlashAlpha))
            )
        }

        // End-of-Level Summary Overlay
        resultReport?.let { report ->
            MatchSummaryOverlay(
                report = report,
                onReplay = {
                    resultReport = null
                    roundKey++
                },
                onNextLevel = {
                    val next = (report.levelNumber ?: 1) + 1
                    if (next <= 1500) {
                        resultReport = null
                        onPlayLevel(next)
                    } else {
                        onNavigateBack()
                    }
                },
                onHome = onNavigateBack
            )
        }
    }
}

@Composable
private fun MatchSummaryOverlay(
    report: MatchResultReport,
    onReplay: () -> Unit,
    onNextLevel: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(DojoDarkWood)
                .border(2.5.dp, if (report.victory) ImperialGold else CrimsonBlade, RoundedCornerShape(24.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when {
                    report.isEndless -> "DOJO RUN COMPLETE"
                    report.victory -> "LEVEL ${report.levelNumber} CLEARED!"
                    else -> "DEFEATED — TRY AGAIN"
                },
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = if (report.victory) ImperialGold else CrimsonBlade,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            // 3-Star Rating Row
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (s in 1..3) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Star $s",
                        tint = if (s <= report.stars) ImperialGold else MutedSand.copy(alpha = 0.25f),
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            StatRow(stringResource(R.string.score), "${report.score}")
            StatRow(stringResource(R.string.accuracy), "${report.accuracy}%")
            StatRow(stringResource(R.string.fastest_swipe), "${report.fastestSwipeKmh} km/h")
            StatRow(stringResource(R.string.longest_combo), "${report.longestCombo}x")
            StatRow(stringResource(R.string.fruits_sliced), "${report.fruitsSliced}")
            StatRow(stringResource(R.string.coins_earned), "+${report.coinsEarned} 🪙")
            StatRow("XP Earned", "+${report.xpEarned} XP")

            if (report.newlyUnlockedAchievements.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "🏆 Unlocked: ${report.newlyUnlockedAchievements.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NeonEmerald,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onHome,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(stringResource(R.string.home), color = IvoryText)
                }
                Button(
                    onClick = onReplay,
                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = DojoObsidian),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(stringResource(R.string.replay), fontWeight = FontWeight.Bold)
                }
            }

            if (report.victory && !report.isEndless && (report.levelNumber ?: 0) < 1500) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onNextLevel,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = DojoObsidian),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("next_level_button")
                ) {
                    Text("⚔  " + stringResource(R.string.next_level), fontFamily = BungeeFontFamily, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MutedSand)
        Text(value, fontFamily = BungeeFontFamily, fontSize = 15.sp, color = IvoryText)
    }
}
