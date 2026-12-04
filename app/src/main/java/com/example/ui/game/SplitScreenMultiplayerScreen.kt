package com.example.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.GameAudioEngine
import com.example.campaign.CampaignCatalog
import com.example.engine.EngineSoundEvent
import com.example.engine.FruitPhysicsEngine
import com.example.model.ArenaBackgroundCatalog
import com.example.model.BladeCatalog
import com.example.model.SplitScreenMatch
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CrimsonBlade
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.DojoDarkWood
import com.example.ui.theme.DojoObsidian
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSand
import com.example.ui.theme.NeonEmerald

@Composable
fun SplitScreenMultiplayerScreen(
    equippedBladeId: String,
    equippedBackgroundId: String,
    matchHistory: List<SplitScreenMatch>,
    audioEngine: GameAudioEngine,
    onSaveMatch: (p1Name: String, p2Name: String, p1Score: Int, p2Score: Int, p1Combo: Int, p2Combo: Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler { onNavigateBack() }

    var p1Name by remember { mutableStateOf("Player 1") }
    var p2Name by remember { mutableStateOf("Player 2") }
    var flipTopPlayer by remember { mutableStateOf(true) }
    var matchStarted by remember { mutableStateOf(false) }
    var matchFinished by remember { mutableStateOf(false) }
    var roundKey by remember { mutableIntStateOf(0) }

    val density = LocalDensity.current.density
    val blade1 = remember(equippedBladeId) { BladeCatalog.byId(equippedBladeId) }
    val blade2 = remember { BladeCatalog.byId("neon_laser") }
    val bgSpec = remember(equippedBackgroundId) { ArenaBackgroundCatalog.byId(equippedBackgroundId) }
    val duelSpec = remember { CampaignCatalog.getLevel(15) }

    if (!matchStarted) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DojoObsidian)
                .safeDrawingPadding()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .align(Alignment.Center)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ImperialGold)
                    }
                    Text(
                        text = "2P SPLIT-SCREEN DUEL",
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = ImperialGold
                    )
                }

                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(DojoDarkWood)
                        .border(1.5.dp, BurnishedGold, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = p1Name,
                        onValueChange = { if (it.length <= 20) p1Name = it },
                        label = { Text("Player 1 Name (Bottom Half)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = p2Name,
                        onValueChange = { if (it.length <= 20) p2Name = it },
                        label = { Text("Player 2 Name (Top Half)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Flip Top Half 180° (Face-to-Face)", color = IvoryText, style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = flipTopPlayer, onCheckedChange = { flipTopPlayer = it })
                    }
                    Button(
                        onClick = {
                            matchFinished = false
                            roundKey++
                            matchStarted = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = DojoObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("⚔ START 40s DUEL", fontFamily = BungeeFontFamily, fontSize = 16.sp)
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("RECENT MATCH HISTORY", fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, color = ImperialGold)
                Spacer(Modifier.height(8.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (matchHistory.isEmpty()) {
                        item {
                            Text("No 2P duels played yet. Start a local split-screen duel!", color = MutedSand)
                        }
                    } else {
                        items(matchHistory) { m ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DojoDarkWood)
                                    .border(1.dp, BurnishedGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${m.player1Name} vs ${m.player2Name}", color = IvoryText, fontWeight = FontWeight.Bold)
                                    Text("Winner: ${m.winnerName}", color = NeonEmerald, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text("${m.player1Score} - ${m.player2Score}", fontFamily = BungeeFontFamily, color = ImperialGold)
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val engineTop = remember(roundKey) {
        FruitPhysicsEngine(duelSpec, isEndlessMode = false, difficultyMultiplier = 1.0f, bladeSpec = blade2, density = density)
    }
    val engineBottom = remember(roundKey) {
        FruitPhysicsEngine(duelSpec, isEndlessMode = false, difficultyMultiplier = 1.0f, bladeSpec = blade1, density = density)
    }
    var frameTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(roundKey) {
        var last = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (last != 0L && !matchFinished) {
                    val dt = (nanos - last) / 1_000_000_000f
                    engineTop.step(dt)
                    engineBottom.step(dt)

                    (engineTop.soundEvents + engineBottom.soundEvents).forEach { ev ->
                        when (ev) {
                            is EngineSoundEvent.FruitSliced -> audioEngine.playSlice(ev.fruitType, ev.isCritical, blade1.effectStyle)
                            EngineSoundEvent.BombExploded -> audioEngine.playBombExplosion()
                            is EngineSoundEvent.ComboAchieved -> audioEngine.playComboStinger(ev.comboCount)
                            else -> Unit
                        }
                    }
                    engineTop.soundEvents.clear()
                    engineBottom.soundEvents.clear()

                    if (engineTop.timeRemaining <= 0f || (engineTop.isMatchFinished() && engineBottom.isMatchFinished())) {
                        matchFinished = true
                        audioEngine.playLevelFanfare(true)
                        onSaveMatch(
                            p1Name.ifBlank { "Player 1" },
                            p2Name.ifBlank { "Player 2" },
                            engineBottom.score,
                            engineTop.score,
                            engineBottom.longestCombo,
                            engineTop.longestCombo
                        )
                    }
                }
                last = nanos
                frameTick++
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ArenaBackgroundLayer(bgSpec = bgSpec)

        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            // TOP HALF: PLAYER 2
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .rotate(if (flipTopPlayer) 180f else 0f)
            ) {
                HalfArenaCanvas(
                    engine = engineTop,
                    bladeSpec = blade2,
                    frameTick = frameTick,
                    playerName = p2Name.ifBlank { "Player 2" },
                    accentColor = CyanLaser
                )
            }

            HorizontalDivider(thickness = 3.dp, color = ImperialGold)

            // BOTTOM HALF: PLAYER 1
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                HalfArenaCanvas(
                    engine = engineBottom,
                    bladeSpec = blade1,
                    frameTick = frameTick,
                    playerName = p1Name.ifBlank { "Player 1" },
                    accentColor = ImperialGold
                )
            }
        }

        // Back button at center-left divider
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp)
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(DojoDarkWood.copy(alpha = 0.9f))
                .border(1.5.dp, ImperialGold, RoundedCornerShape(12.dp))
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ImperialGold)
        }

        // Final Win Analysis Overlay
        if (matchFinished) {
            val s1 = engineBottom.score
            val s2 = engineTop.score
            val winner = when {
                s1 > s2 -> p1Name.ifBlank { "Player 1" }
                s2 > s1 -> p2Name.ifBlank { "Player 2" }
                else -> "Tie Match!"
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .padding(20.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(DojoDarkWood)
                        .border(2.5.dp, ImperialGold, RoundedCornerShape(24.dp))
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("FINAL WIN ANALYSIS", fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = ImperialGold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (s1 == s2) "🤝 DRAW!" else "🏆 WINNER: $winner",
                        fontFamily = BungeeFontFamily,
                        fontSize = 20.sp,
                        color = NeonEmerald,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(p1Name.ifBlank { "Player 1" }, color = ImperialGold, fontWeight = FontWeight.Bold)
                            Text("$s1 PTS", fontFamily = BungeeFontFamily, fontSize = 22.sp, color = IvoryText)
                            Text("${engineBottom.fruitsSliced} fruits • ${engineBottom.longestCombo}x", color = MutedSand, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(p2Name.ifBlank { "Player 2" }, color = CyanLaser, fontWeight = FontWeight.Bold)
                            Text("$s2 PTS", fontFamily = BungeeFontFamily, fontSize = 22.sp, color = IvoryText)
                            Text("${engineTop.fruitsSliced} fruits • ${engineTop.longestCombo}x", color = MutedSand, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onNavigateBack, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Exit", color = IvoryText)
                        }
                        Button(
                            onClick = {
                                matchFinished = false
                                roundKey++
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = DojoObsidian),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Rematch", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HalfArenaCanvas(
    engine: FruitPhysicsEngine,
    bladeSpec: com.example.model.BladeSpec,
    frameTick: Int,
    playerName: String,
    accentColor: Color
) {
    val prevPositions = remember(engine) { mutableMapOf<Long, Pair<Offset, Long>>() }
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { engine.updateBounds(it.width.toFloat(), it.height.toFloat()) }
                .pointerInput(engine) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val now = System.nanoTime()
                            for (change in event.changes) {
                                val id = change.id.value
                                when (event.type) {
                                    PointerEventType.Press -> if (change.pressed) {
                                        engine.startStroke(id, change.position)
                                        prevPositions[id] = change.position to now
                                        change.consume()
                                    }
                                    PointerEventType.Move -> if (change.pressed) {
                                        val prev = prevPositions[id]
                                        if (prev != null) {
                                            val dt = ((now - prev.second) / 1_000_000_000f).coerceAtLeast(0.008f)
                                            engine.moveStroke(id, prev.first, change.position, dt)
                                        }
                                        prevPositions[id] = change.position to now
                                        change.consume()
                                    }
                                    else -> if (!change.pressed) {
                                        engine.endStroke(id)
                                        prevPositions.remove(id)
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            if (frameTick >= 0) {
                drawJuiceSplatters(engine.splatters)
                for (piece in engine.pieces) drawFruitPiece(piece)
                for (bomb in engine.bombs) drawBomb(bomb)
                drawJuiceParticles(engine.particles)
                drawBladeTrails(engine.activeTrails, bladeSpec)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$playerName: ${engine.score}",
                fontFamily = BungeeFontFamily,
                fontSize = 17.sp,
                color = accentColor
            )
            Text(
                text = "${engine.timeRemaining.toInt()}s • ❤${engine.hearts}",
                fontFamily = BungeeFontFamily,
                fontSize = 14.sp,
                color = if (engine.hearts <= 1) CrimsonBlade else IvoryText
            )
        }
    }
}
