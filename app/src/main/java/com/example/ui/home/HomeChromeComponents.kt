package com.example.ui.home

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CrimsonBlade
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.DojoObsidian
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SakuraPink
import kotlin.math.cos
import kotlin.math.sin

val WoodDarkGradient = Brush.verticalGradient(
    listOf(Color(0xFF472916), Color(0xFF2B170B), Color(0xFF190C05))
)

val WoodPlayGradient = Brush.verticalGradient(
    listOf(Color(0xFF6B3C1E), Color(0xFF452310), Color(0xFF2B1307))
)

val GoldBorderBrush = Brush.horizontalGradient(
    listOf(BurnishedGold, ImperialGold, Color(0xFFFFF2B2), ImperialGold, BurnishedGold)
)

fun Modifier.woodGrainOverlay(): Modifier = drawBehind {
    val lines = 5
    for (i in 1..lines) {
        val y = size.height * (i / (lines + 1f))
        drawLine(
            color = Color.Black.copy(alpha = 0.18f),
            start = Offset(0f, y),
            end = Offset(size.width, y + (if (i % 2 == 0) 2f else -2f)),
            strokeWidth = 1.5f
        )
    }
    // Subtle top specular highlight
    drawLine(
        color = ImperialGold.copy(alpha = 0.24f),
        start = Offset(14f, 2f),
        end = Offset(size.width - 14f, 2f),
        strokeWidth = 2f
    )
}

@Composable
fun FloatingSakuraPetalsOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "sakura_petals")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "petal_drift"
    )
    Canvas(modifier = modifier) {
        for (i in 0 until 18) {
            val seedX = ((i * 59 + 17) % 100) / 100f
            val speed = 0.7f + (i % 4) * 0.2f
            val yFrac = ((i * 0.13f) + progress * speed) % 1f
            val sway = sin((yFrac * 6.283f) + i) * 18.dp.toPx()
            val cx = seedX * size.width + sway
            val cy = yFrac * size.height
            val r = (3.5f + (i % 3) * 1.4f).dp.toPx()
            rotate(degrees = (progress * 360f + i * 40f) % 360f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = SakuraPink.copy(alpha = 0.52f),
                    topLeft = Offset(cx - r, cy - r * 0.55f),
                    size = Size(r * 2f, r * 1.1f)
                )
            }
        }
    }
}

@Composable
fun SquareNinjaAvatar(
    emoji: String,
    accentColor: Color,
    size: Dp = 44.dp,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .shadow(6.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1F273D), Color(0xFF101524))
                )
            )
            .border(2.dp, GoldBorderBrush, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Masked ninja hood & crimson headband accent
            drawCircle(
                color = accentColor.copy(alpha = 0.25f),
                radius = w * 0.44f,
                center = Offset(w * 0.5f, h * 0.5f)
            )
            drawRect(
                color = CrimsonBlade.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.14f, h * 0.24f),
                size = Size(w * 0.72f, h * 0.14f)
            )
        }
        Text(emoji, fontSize = 22.sp)
    }
}

@Composable
fun GoldCoinEmblem(size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(r, r)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFF4B8), ImperialGold, BurnishedGold)),
            radius = r,
            center = c
        )
        drawCircle(color = Color(0xFF8C5A14), radius = r * 0.72f, center = c, style = Stroke(width = r * 0.14f))
        drawRect(
            color = Color(0xFF8C5A14),
            topLeft = Offset(c.x - r * 0.16f, c.y - r * 0.16f),
            size = Size(r * 0.32f, r * 0.32f)
        )
    }
}

@Composable
fun VipCrownBadgeCard(
    vipActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(WoodDarkGradient)
            .woodGrainOverlay()
            .border(2.dp, GoldBorderBrush, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Canvas(modifier = Modifier.size(30.dp, 22.dp)) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(w * 0.08f, h * 0.86f)
                lineTo(w * 0.04f, h * 0.28f)
                lineTo(w * 0.30f, h * 0.56f)
                lineTo(w * 0.50f, h * 0.12f)
                lineTo(w * 0.70f, h * 0.56f)
                lineTo(w * 0.96f, h * 0.28f)
                lineTo(w * 0.92f, h * 0.86f)
                close()
            }
            drawPath(path, brush = Brush.verticalGradient(listOf(Color(0xFFFFF1A8), ImperialGold, BurnishedGold)))
            drawPath(path, color = Color(0xFF7A4B0A), style = Stroke(width = 1.6f))
            drawCircle(CrimsonBlade, radius = 2.6f, center = Offset(w * 0.50f, h * 0.62f))
            drawCircle(CyanLaser, radius = 2.2f, center = Offset(w * 0.25f, h * 0.68f))
            drawCircle(CyanLaser, radius = 2.2f, center = Offset(w * 0.75f, h * 0.68f))
        }
        Spacer(Modifier.height(2.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFFB71C1C), CrimsonBlade, Color(0xFFB71C1C))))
                .border(1.dp, ImperialGold, RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 1.dp)
        ) {
            Text(
                text = if (vipActive) "VIP ★" else "VIP",
                fontFamily = BungeeFontFamily,
                fontSize = 10.sp,
                color = IvoryText,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DailyBonusChestCard(
    isClaimedToday: Boolean,
    countdownText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(WoodDarkGradient)
            .woodGrainOverlay()
            .border(2.dp, if (isClaimedToday) GoldBorderBrush else Brush.horizontalGradient(listOf(NeonEmerald, ImperialGold, NeonEmerald)), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        // Open golden treasure chest with shining gold coins
        Canvas(modifier = Modifier.size(34.dp, 22.dp)) {
            val w = size.width
            val h = size.height
            // Open lid angled back
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF8C4E23), Color(0xFF4F2811))),
                topLeft = Offset(w * 0.14f, h * 0.08f),
                size = Size(w * 0.72f, h * 0.34f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Overflowing gold coins glow
            drawCircle(ImperialGold, radius = w * 0.10f, center = Offset(w * 0.34f, h * 0.44f))
            drawCircle(Color(0xFFFFF4B8), radius = w * 0.11f, center = Offset(w * 0.50f, h * 0.38f))
            drawCircle(ImperialGold, radius = w * 0.10f, center = Offset(w * 0.66f, h * 0.44f))
            // Chest body
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF7A421D), Color(0xFF3E1E0B))),
                topLeft = Offset(w * 0.12f, h * 0.46f),
                size = Size(w * 0.76f, h * 0.50f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRoundRect(
                color = ImperialGold,
                topLeft = Offset(w * 0.12f, h * 0.46f),
                size = Size(w * 0.76f, h * 0.50f),
                cornerRadius = CornerRadius(5f, 5f),
                style = Stroke(width = 2.2f)
            )
            // Gold clasp
            drawRect(ImperialGold, topLeft = Offset(w * 0.44f, h * 0.50f), size = Size(w * 0.12f, h * 0.24f))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(CrimsonBlade)
                .padding(horizontal = 5.dp, vertical = 0.5.dp)
        ) {
            Text(
                text = "DAILY BONUS",
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 7.5.sp,
                color = IvoryText,
                maxLines = 1
            )
        }
        Text(
            text = if (isClaimedToday) countdownText else "READY!",
            fontFamily = BungeeFontFamily,
            fontSize = 9.sp,
            color = if (isClaimedToday) ImperialGold else NeonEmerald,
            maxLines = 1
        )
    }
}

@Composable
fun HeroTitleCrest(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        // Samurai katana + red brush stroke + green leaves behind the title
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Red dynamic brush stroke background
            val brushPath = Path().apply {
                moveTo(w * 0.04f, h * 0.52f)
                quadraticTo(w * 0.35f, h * 0.20f, w * 0.94f, h * 0.34f)
                lineTo(w * 0.96f, h * 0.72f)
                quadraticTo(w * 0.50f, h * 0.88f, w * 0.06f, h * 0.74f)
                close()
            }
            drawPath(
                path = brushPath,
                brush = Brush.horizontalGradient(
                    listOf(Color(0x00B71C1C), Color(0xFFD61F3C), Color(0xFF9E1025), Color(0x00B71C1C))
                )
            )

            // Diagonal Samurai Katana blade behind title
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFE5EDF5), Color.White, Color(0xFFB7C4D4)),
                    start = Offset(w * 0.08f, h * 0.86f),
                    end = Offset(w * 0.94f, h * 0.14f)
                ),
                start = Offset(w * 0.08f, h * 0.86f),
                end = Offset(w * 0.94f, h * 0.14f),
                strokeWidth = 5.5f,
                cap = StrokeCap.Round
            )
            // Gold Tsuba (handguard) & wrapped hilt bottom-left
            drawCircle(ImperialGold, radius = 6f, center = Offset(w * 0.16f, h * 0.79f))
            drawLine(
                color = Color(0xFF3A1E0E),
                start = Offset(w * 0.05f, h * 0.90f),
                end = Offset(w * 0.15f, h * 0.80f),
                strokeWidth = 7f,
                cap = StrokeCap.Round
            )

            // Green decorative leaves flanking lettering
            drawLeafCluster(Offset(w * 0.06f, h * 0.42f), flipX = false, scale = 0.85f)
            drawLeafCluster(Offset(w * 0.94f, h * 0.44f), flipX = true, scale = 0.85f)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // FRUIT in metallic 3D gold
            Box {
                Text(
                    text = "FRUIT",
                    fontFamily = BungeeFontFamily,
                    fontSize = 24.sp,
                    color = Color(0xFF3E1800),
                    modifier = Modifier.padding(top = 2.dp, start = 2.dp),
                    maxLines = 1
                )
                Text(
                    text = "FRUIT",
                    style = TextStyle(
                        fontFamily = BungeeFontFamily,
                        fontSize = 24.sp,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFFFF6B3), ImperialGold, Color(0xFFB8700B))
                        )
                    ),
                    maxLines = 1
                )
            }
            // ASSASSIN in glossy silver-white 3D
            Box(modifier = Modifier.padding(top = 0.dp)) {
                Text(
                    text = "ASSASSIN",
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    letterSpacing = 2.sp,
                    color = Color(0xFF1A0708),
                    modifier = Modifier.padding(top = 2.dp, start = 1.5.dp),
                    maxLines = 1
                )
                Text(
                    text = "ASSASSIN",
                    style = TextStyle(
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = 2.sp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White, Color(0xFFE8EEF5), Color(0xFFA9B7C6))
                        )
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

fun DrawScope.drawLeafCluster(origin: Offset, flipX: Boolean, scale: Float = 1f) {
    val dir = if (flipX) -1f else 1f
    val leaves = listOf(
        Triple(0f, -10f, -28f),
        Triple(-4f, 4f, -8f),
        Triple(2f, 14f, 16f)
    )
    leaves.forEach { (dx, dy, angle) ->
        val cx = origin.x + dx * dir * scale
        val cy = origin.y + dy * scale
        rotate(degrees = angle * dir, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.linearGradient(listOf(Color(0xFF56EE78), Color(0xFF1A8F36))),
                topLeft = Offset(cx - 11f * scale, cy - 5f * scale),
                size = Size(22f * scale, 10f * scale)
            )
            drawLine(
                color = Color(0xFFA8FFB8),
                start = Offset(cx - 8f * scale, cy),
                end = Offset(cx + 8f * scale, cy),
                strokeWidth = 1.2f
            )
        }
    }
}

@Composable
fun MainPlayPlaqueButton(
    currentLevel: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "play_glow")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "border_pulse"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .shadow(12.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(WoodPlayGradient)
            .woodGrainOverlay()
            .border(
                width = 3.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        BurnishedGold.copy(alpha = glowAlpha),
                        Color(0xFFFFF2B2),
                        ImperialGold,
                        BurnishedGold.copy(alpha = glowAlpha)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
    ) {
        // Green decorative leaves on both left and right flanks
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLeafCluster(Offset(14.dp.toPx(), size.height * 0.5f), flipX = false, scale = 1.15f)
            drawLeafCluster(Offset(size.width - 14.dp.toPx(), size.height * 0.5f), flipX = true, scale = 1.15f)
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Large yellow triangular Play icon
            Canvas(modifier = Modifier.size(30.dp)) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(w * 0.16f, h * 0.10f)
                    lineTo(w * 0.92f, h * 0.50f)
                    lineTo(w * 0.16f, h * 0.90f)
                    close()
                }
                drawPath(path, brush = Brush.verticalGradient(listOf(Color(0xFFFFF494), Color(0xFFFFC107))))
                drawPath(path, color = Color(0xFF7A4700), style = Stroke(width = 2.2f, join = StrokeJoin.Round))
            }

            // Center: Main PLAY + Subtitle Level N
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "PLAY",
                    fontFamily = BungeeFontFamily,
                    fontSize = 24.sp,
                    color = Color.White,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "Level $currentLevel",
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = ImperialGold
                )
            }

            // Right: Circular stopwatch icon + 40s
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xAA130804))
                    .border(1.5.dp, ImperialGold, RoundedCornerShape(14.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    val c = Offset(size.width / 2f, size.height * 0.55f)
                    val r = size.minDimension * 0.36f
                    // Top crown button
                    drawLine(ImperialGold, Offset(c.x, c.y - r - 4f), Offset(c.x, c.y - r), strokeWidth = 2.5f)
                    drawCircle(Color(0xFF1F2B38), radius = r, center = c)
                    drawCircle(ImperialGold, radius = r, center = c, style = Stroke(width = 2.2f))
                    // Hand
                    drawLine(NeonEmerald, c, Offset(c.x + r * 0.55f, c.y - r * 0.35f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "40s",
                    fontFamily = BungeeFontFamily,
                    fontSize = 14.sp,
                    color = IvoryText
                )
            }
        }
    }
}

@Composable
fun DualModeButton(
    title: String,
    subtitle: String?,
    isSplitScreenIcon: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(58.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(WoodDarkGradient)
            .woodGrainOverlay()
            .border(2.dp, GoldBorderBrush, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        if (isSplitScreenIcon) {
            DualControllersIcon(Modifier.size(38.dp))
        } else {
            TreasureMapPinIcon(Modifier.size(38.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = title,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontFamily = BungeeFontFamily,
                    fontSize = 10.sp,
                    color = ImperialGold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DualControllersIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Back controller (Cyan)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(CyanLaser, Color(0xFF0077B6))),
            topLeft = Offset(w * 0.06f, h * 0.16f),
            size = Size(w * 0.58f, h * 0.42f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawCircle(Color.White, radius = 2.5f, center = Offset(w * 0.22f, h * 0.37f))
        // Front controller (Coral-Gold)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(CrimsonBlade, Color(0xFFB71C1C))),
            topLeft = Offset(w * 0.34f, h * 0.42f),
            size = Size(w * 0.60f, h * 0.44f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = ImperialGold,
            topLeft = Offset(w * 0.34f, h * 0.42f),
            size = Size(w * 0.60f, h * 0.44f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(width = 1.6f)
        )
        drawCircle(ImperialGold, radius = 2.6f, center = Offset(w * 0.76f, h * 0.58f))
        drawCircle(NeonEmerald, radius = 2.6f, center = Offset(w * 0.68f, h * 0.68f))
    }
}

@Composable
private fun TreasureMapPinIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Green folded map base
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF39D96C), Color(0xFF147D3F))),
            topLeft = Offset(w * 0.08f, h * 0.24f),
            size = Size(w * 0.84f, h * 0.64f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = ImperialGold,
            topLeft = Offset(w * 0.08f, h * 0.24f),
            size = Size(w * 0.84f, h * 0.64f),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = 2f)
        )
        // Dashed treasure path
        drawLine(Color(0xFFFFF4B8), Offset(w * 0.22f, h * 0.72f), Offset(w * 0.52f, h * 0.52f), strokeWidth = 2.5f, cap = StrokeCap.Round)
        // Red location pin
        drawCircle(CrimsonBlade, radius = w * 0.16f, center = Offset(w * 0.62f, h * 0.34f))
        drawCircle(Color.White, radius = w * 0.06f, center = Offset(w * 0.62f, h * 0.34f))
    }
}

enum class SquareCardIconType { CHAPTERS, BADGES, MISSIONS, PROFILE }

@Composable
fun SquareWoodMenuCard(
    label: String,
    iconType: SquareCardIconType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(74.dp)
            .shadow(6.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(WoodDarkGradient)
            .woodGrainOverlay()
            .border(1.8.dp, GoldBorderBrush, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Canvas(modifier = Modifier.size(34.dp)) {
            val w = size.width
            val h = size.height
            when (iconType) {
                SquareCardIconType.CHAPTERS -> {
                    // Open book with gold trim
                    val leftPage = Path().apply {
                        moveTo(w * 0.50f, h * 0.24f)
                        lineTo(w * 0.12f, h * 0.16f)
                        lineTo(w * 0.12f, h * 0.76f)
                        lineTo(w * 0.50f, h * 0.84f)
                        close()
                    }
                    val rightPage = Path().apply {
                        moveTo(w * 0.50f, h * 0.24f)
                        lineTo(w * 0.88f, h * 0.16f)
                        lineTo(w * 0.88f, h * 0.76f)
                        lineTo(w * 0.50f, h * 0.84f)
                        close()
                    }
                    drawPath(leftPage, Color(0xFFFFF3DC))
                    drawPath(rightPage, Color(0xFFF0DFC0))
                    drawPath(leftPage, ImperialGold, style = Stroke(2f))
                    drawPath(rightPage, ImperialGold, style = Stroke(2f))
                    drawLine(BurnishedGold, Offset(w * 0.22f, h * 0.38f), Offset(w * 0.42f, h * 0.42f), strokeWidth = 2f)
                    drawLine(BurnishedGold, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.78f, h * 0.38f), strokeWidth = 2f)
                }
                SquareCardIconType.BADGES -> {
                    // Red ribbon + golden medal with star
                    drawRect(CrimsonBlade, topLeft = Offset(w * 0.32f, h * 0.08f), size = Size(w * 0.36f, h * 0.28f))
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFFF4B8), ImperialGold, BurnishedGold)),
                        radius = w * 0.29f,
                        center = Offset(w * 0.50f, h * 0.58f)
                    )
                    drawCircle(Color(0xFF7A4700), radius = w * 0.22f, center = Offset(w * 0.50f, h * 0.58f), style = Stroke(1.5f))
                    drawStar(Offset(w * 0.50f, h * 0.58f), outerRadius = w * 0.15f, color = Color(0xFF7A4700))
                }
                SquareCardIconType.MISSIONS -> {
                    // Red & Blue bullseye target with arrow
                    val c = Offset(w * 0.48f, h * 0.54f)
                    drawCircle(CrimsonBlade, radius = w * 0.34f, center = c)
                    drawCircle(Color(0xFF1E88E5), radius = w * 0.24f, center = c)
                    drawCircle(Color.White, radius = w * 0.14f, center = c)
                    drawCircle(CrimsonBlade, radius = w * 0.06f, center = c)
                    // Arrow hitting center
                    drawLine(ImperialGold, Offset(w * 0.88f, h * 0.14f), c, strokeWidth = 3f, cap = StrokeCap.Round)
                }
                SquareCardIconType.PROFILE -> {
                    // Golden ninja/human profile medallion
                    drawCircle(
                        color = Color(0xFF2B190E),
                        radius = w * 0.38f,
                        center = Offset(w * 0.50f, h * 0.50f)
                    )
                    drawCircle(
                        ImperialGold,
                        radius = w * 0.38f,
                        center = Offset(w * 0.50f, h * 0.50f),
                        style = Stroke(2.2f)
                    )
                    drawCircle(ImperialGold, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.38f))
                    drawArc(
                        color = ImperialGold,
                        startAngle = 190f,
                        sweepAngle = 160f,
                        useCenter = true,
                        topLeft = Offset(w * 0.24f, h * 0.54f),
                        size = Size(w * 0.52f, h * 0.38f)
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun DrawScope.drawStar(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val angle = Math.toRadians((i * 36 - 90).toDouble())
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

@Composable
fun EndlessDojoBannerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(WoodDarkGradient)
            .woodGrainOverlay()
            .border(2.dp, GoldBorderBrush, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLeafCluster(Offset(size.width - 10.dp.toPx(), size.height * 0.5f), flipX = true, scale = 0.85f)
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Green shield with infinity symbol
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val shield = Path().apply {
                        moveTo(w * 0.50f, h * 0.08f)
                        lineTo(w * 0.88f, h * 0.22f)
                        lineTo(w * 0.82f, h * 0.64f)
                        lineTo(w * 0.50f, h * 0.94f)
                        lineTo(w * 0.18f, h * 0.64f)
                        lineTo(w * 0.12f, h * 0.22f)
                        close()
                    }
                    drawPath(shield, brush = Brush.verticalGradient(listOf(NeonEmerald, Color(0xFF107A33))))
                    drawPath(shield, color = ImperialGold, style = Stroke(2f))
                }
                Text("∞", fontFamily = BungeeFontFamily, fontSize = 18.sp, color = IvoryText)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "ENDLESS ARCADE DOJO",
                fontFamily = BungeeFontFamily,
                fontSize = 15.sp,
                color = ImperialGold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(24.dp))
        }
    }
}

@Composable
fun DailyLuckyWheelBannerButton(
    isFreeReady: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spinTransition = rememberInfiniteTransition(label = "wheel_spin")
    val angle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "wheel_rot"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(10.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFF59E0B), Color(0xFFFFE169), Color(0xFFFFC107), Color(0xFFE08700))
                )
            )
            .border(2.dp, Color(0xFFFFF6C7), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        // Colourful spinning lucky wheel icon
        Canvas(modifier = Modifier.size(34.dp)) {
            val colors = listOf(CrimsonBlade, CyanLaser, NeonEmerald, Color(0xFF9D4EDD), Color(0xFFFF7A00), Color(0xFF2196F3))
            rotate(degrees = angle) {
                colors.forEachIndexed { idx, col ->
                    drawArc(
                        color = col,
                        startAngle = idx * 60f,
                        sweepAngle = 60f,
                        useCenter = true
                    )
                }
            }
            drawCircle(DojoObsidian, radius = size.minDimension * 0.48f, style = Stroke(2.2f))
            drawCircle(IvoryText, radius = size.minDimension * 0.14f)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "DAILY LUCKY WHEEL",
            fontFamily = BungeeFontFamily,
            fontSize = 15.sp,
            color = DojoObsidian,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (isFreeReady) Color(0xFFE5092B) else Color(0xFFB71C1C))
                .border(1.5.dp, Color.White, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (isFreeReady) "FREE" else "SPIN",
                fontFamily = BungeeFontFamily,
                fontSize = 11.sp,
                color = Color.White
            )
        }
    }
}

@Composable
fun HomeWoodenBottomNavBar(
    hasDailyChallengeDot: Boolean,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF2C180C), Color(0xFF140904))))
            .drawBehind {
                drawLine(ImperialGold, Offset(0f, 1f), Offset(size.width, 1f), strokeWidth = 2.5f)
            }
            .navigationBarsPadding()
            .height(64.dp)
            .padding(horizontal = 4.dp)
    ) {
        BottomDockItem(
            label = "Shop",
            onClick = { onNavigate(AppRoute.SHOP) },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.Home, contentDescription = "Shop", tint = ImperialGold, modifier = Modifier.size(23.dp))
        }
        DockSeparator()
        BottomDockItem(
            label = "Daily Challenge",
            onClick = { onNavigate(AppRoute.DAILY_CHALLENGE) },
            modifier = Modifier.weight(1.15f)
        ) {
            Box {
                Canvas(modifier = Modifier.size(23.dp)) {
                    val w = size.width
                    val h = size.height
                    drawRoundRect(ImperialGold, topLeft = Offset(w * 0.10f, h * 0.16f), size = Size(w * 0.80f, h * 0.76f), cornerRadius = CornerRadius(4f, 4f))
                    drawRect(Color(0xFF382114), topLeft = Offset(w * 0.10f, h * 0.16f), size = Size(w * 0.80f, h * 0.22f))
                    drawStar(Offset(w * 0.50f, h * 0.64f), outerRadius = w * 0.20f, color = Color(0xFF382114))
                }
                if (hasDailyChallengeDot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF1E38))
                            .border(1.dp, Color.White, CircleShape)
                    )
                }
            }
        }
        DockSeparator()
        BottomDockItem(
            label = "Leaderboard",
            onClick = { onNavigate(AppRoute.LEADERBOARD) },
            modifier = Modifier.weight(1f)
        ) {
            Canvas(modifier = Modifier.size(23.dp)) {
                val w = size.width
                val h = size.height
                val cup = Path().apply {
                    moveTo(w * 0.22f, h * 0.14f)
                    lineTo(w * 0.78f, h * 0.14f)
                    lineTo(w * 0.68f, h * 0.58f)
                    lineTo(w * 0.32f, h * 0.58f)
                    close()
                }
                drawPath(cup, ImperialGold)
                drawRect(ImperialGold, topLeft = Offset(w * 0.43f, h * 0.58f), size = Size(w * 0.14f, h * 0.18f))
                drawRoundRect(ImperialGold, topLeft = Offset(w * 0.28f, h * 0.76f), size = Size(w * 0.44f, h * 0.14f), cornerRadius = CornerRadius(3f, 3f))
            }
        }
        DockSeparator()
        BottomDockItem(
            label = "About Us",
            onClick = { onNavigate(AppRoute.ABOUT_US) },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.Info, contentDescription = "About Us", tint = ImperialGold, modifier = Modifier.size(23.dp))
        }
        DockSeparator()
        BottomDockItem(
            label = "Settings",
            onClick = { onNavigate(AppRoute.SETTINGS) },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = ImperialGold, modifier = Modifier.size(23.dp))
        }
    }
}

@Composable
private fun DockSeparator() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(BurnishedGold.copy(alpha = 0.35f))
    )
}

@Composable
private fun BottomDockItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp)
    ) {
        icon()
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = IvoryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
