package com.example.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.campaign.CampaignCatalog
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DojoObsidian
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SakuraPink
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class PetalParticle(
    val xFrac: Float,
    val startYFrac: Float,
    val speed: Float,
    val sizeDp: Float,
    val isGold: Boolean
)

@Composable
fun AnimatedSplashScreen(
    onPrepareAssets: suspend () -> Unit,
    onEnterGame: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }
    var readyToPlay by remember { mutableStateOf(false) }
    var flashAlpha by remember { mutableFloatStateOf(0f) }
    var navigated by remember { mutableStateOf(false) }

    val particles = remember {
        val rng = Random(42)
        List(28) { idx ->
            PetalParticle(
                xFrac = rng.nextFloat(),
                startYFrac = rng.nextFloat(),
                speed = 0.08f + rng.nextFloat() * 0.10f,
                sizeDp = if (idx % 3 == 0) 5.5f else 3.5f,
                isGold = idx % 3 == 0
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_anim")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing), RepeatMode.Restart),
        label = "petal_phase"
    )
    val shineShift by infiniteTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "bar_shine"
    )

    // Synchronized EXACT 10-second timeline while preloading level catalog & audio
    LaunchedEffect(Unit) {
        onPrepareAssets()
        // Pre-warm all 15 chapters and verify 1500th level spec during splash
        CampaignCatalog.getLevel(1)
        CampaignCatalog.getLevel(1500)

        val totalDurationMs = 10_000L
        val startMs = System.currentTimeMillis()
        while (true) {
            val elapsed = System.currentTimeMillis() - startMs
            val p = (elapsed.toFloat() / totalDurationMs).coerceIn(0f, 1f)
            progress = p
            if (p >= 1f) break
            delay(33L)
        }
        readyToPlay = true
        flashAlpha = 0.45f
        delay(120L)
        flashAlpha = 0f
        delay(500L)
        if (!navigated) {
            navigated = true
            onEnterGame()
        }
    }

    val pct = (progress * 100).toInt().coerceIn(0, 100)
    val statusText = when {
        pct < 20 -> "Initializing Ninja..."
        pct < 40 -> "Preparing Fruits..."
        pct < 60 -> "Sharpening Katana..."
        pct < 80 -> "Loading Game Levels..."
        pct < 100 -> "Preparing Battlefield..."
        else -> "READY TO PLAY!"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen 9:16 Japanese Samurai Village Artwork
        Image(
            painter = painterResource(id = R.drawable.img_splash_dojo),
            contentDescription = "Fruit Assassin Splash Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle atmospheric gradient for crisp readability without covering moon/village
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.22f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
        )

        // Falling Cherry Blossom Petals & Floating Golden Fireflies
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Soft moonlight halo pulse near top-center moon
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ImperialGold.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.22f),
                    radius = w * 0.45f
                ),
                center = Offset(w * 0.5f, h * 0.22f),
                radius = w * 0.45f
            )

            particles.forEachIndexed { idx, p ->
                val yNorm = (p.startYFrac + animPhase * (0.7f + p.speed * 3f)) % 1f
                val sway = sin((animPhase * 6.28f + idx).toDouble()).toFloat() * 18.dp.toPx()
                val px = p.xFrac * w + sway
                val py = yNorm * h
                if (p.isGold) {
                    drawCircle(
                        color = ImperialGold.copy(alpha = 0.72f),
                        radius = p.sizeDp.dp.toPx(),
                        center = Offset(px, py)
                    )
                } else {
                    drawOval(
                        color = SakuraPink.copy(alpha = 0.78f),
                        topLeft = Offset(px, py),
                        size = androidx.compose.ui.geometry.Size(p.sizeDp.dp.toPx() * 2.1f, p.sizeDp.dp.toPx() * 1.2f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Logo & Katana Watermelon Emblem
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 18.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .background(DojoObsidian.copy(alpha = 0.7f))
                        .border(2.5.dp, ImperialGold, CircleShape)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_icon_fruit_assassin),
                        contentDescription = "Fruit Assassin Crest",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "FRUIT ASSASSIN",
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 33.sp,
                    color = ImperialGold,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "VRP GAME LTD.",
                    fontFamily = BungeeFontFamily,
                    fontSize = 13.sp,
                    color = IvoryText.copy(alpha = 0.9f),
                    letterSpacing = 3.sp
                )
            }

            // Bottom Progress Bar, Status, Tagline & Enter Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
            ) {
                AnimatedVisibility(visible = readyToPlay, enter = fadeIn()) {
                    Button(
                        onClick = {
                            if (!navigated) {
                                navigated = true
                                onEnterGame()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialGold,
                            contentColor = DojoObsidian
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .padding(bottom = 10.dp)
                            .testTag("enter_game_button")
                    ) {
                        Text(
                            text = stringResource(R.string.enter_game),
                            fontFamily = BungeeFontFamily,
                            fontSize = 18.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.loading_game),
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText
                    )
                    Text(
                        text = "$pct%",
                        fontFamily = BungeeFontFamily,
                        fontSize = 17.sp,
                        color = if (pct == 100) NeonEmerald else ImperialGold
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Golden Metallic Bordered Neon Green Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E1109))
                        .border(2.5.dp, Brush.horizontalGradient(listOf(BurnishedGold, ImperialGold, BurnishedGold)), RoundedCornerShape(12.dp))
                        .padding(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = progress.coerceAtLeast(0.02f))
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF12B84A), NeonEmerald, Color(0xFF8CFFAD))
                                )
                            )
                    ) {
                        // Moving golden shine overlay
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0f to Color.Transparent,
                                        (shineShift - 0.15f).coerceIn(0f, 1f) to Color.Transparent,
                                        shineShift.coerceIn(0f, 1f) to ImperialGold.copy(alpha = 0.55f),
                                        (shineShift + 0.15f).coerceIn(0f, 1f) to Color.Transparent,
                                        1f to Color.Transparent
                                    )
                                )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (pct == 100) NeonEmerald else ImperialGold,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.tagline),
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = ImperialGold,
                    letterSpacing = 1.5.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.powered_by),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ImperialGold.copy(alpha = 0.85f)
                )
            }
        }

        if (flashAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ImperialGold.copy(alpha = flashAlpha))
            )
        }
    }
}
