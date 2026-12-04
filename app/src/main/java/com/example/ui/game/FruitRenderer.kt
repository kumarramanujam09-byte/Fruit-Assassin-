package com.example.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.engine.BombEntity
import com.example.engine.BossEntity
import com.example.engine.FloatingCallout
import com.example.engine.FruitPiece
import com.example.engine.JuiceParticle
import com.example.engine.JuiceSplatter
import com.example.engine.TrailPoint
import com.example.model.ArenaBackgroundSpec
import com.example.model.BladeSpec
import com.example.model.FruitType
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArenaBackgroundLayer(
    bgSpec: ArenaBackgroundSpec,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            bgSpec.usesWoodTexture -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wood_arena),
                    contentDescription = bgSpec.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            bgSpec.usesForestTexture -> {
                Image(
                    painter = painterResource(id = R.drawable.img_forest_arena),
                    contentDescription = bgSpec.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            bgSpec.usesSplashTexture -> {
                Image(
                    painter = painterResource(id = R.drawable.img_splash_dojo),
                    contentDescription = bgSpec.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(bgSpec.topColor, bgSpec.bottomColor))
                        )
                )
            }
        }
        // Subtle dark contrast scrim so flying fruits and swipe trails always pop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.24f))
        )
    }
}

fun DrawScope.drawJuiceSplatters(splatters: List<JuiceSplatter>) {
    for (sp in splatters) {
        drawCircle(
            color = sp.color.copy(alpha = sp.alpha * 0.45f),
            radius = sp.radius,
            center = sp.position
        )
        for ((offset, r) in sp.blobs) {
            drawCircle(
                color = sp.color.copy(alpha = sp.alpha * 0.65f),
                radius = r,
                center = sp.position + offset
            )
        }
    }
}

fun DrawScope.drawFruitPiece(piece: FruitPiece) {
    if (piece.vertices.size < 3) return
    val deg = Math.toDegrees(piece.rotation.toDouble()).toFloat()
    translate(piece.position.x, piece.position.y) {
        rotate(deg, pivot = Offset.Zero) {
            val path = Path().apply {
                moveTo(piece.vertices[0].offset.x, piece.vertices[0].offset.y)
                for (i in 1 until piece.vertices.size) {
                    lineTo(piece.vertices[i].offset.x, piece.vertices[i].offset.y)
                }
                close()
            }

            // Fill: Whole fruit shows glossy outer skin; sliced pieces expose juicy inner flesh!
            if (piece.cutCount == 0) {
                drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            piece.fruitType.rindColor.copy(alpha = 1f),
                            piece.fruitType.rindColor.copy(red = (piece.fruitType.rindColor.red * 0.72f), green = (piece.fruitType.rindColor.green * 0.72f), blue = (piece.fruitType.rindColor.blue * 0.72f))
                        ),
                        center = Offset(-piece.radius * 0.25f, -piece.radius * 0.25f),
                        radius = piece.radius * 1.4f
                    )
                )
                // Glossy highlight & fruit-specific surface pattern
                drawCircle(
                    color = Color.White.copy(alpha = 0.28f),
                    radius = piece.radius * 0.28f,
                    center = Offset(-piece.radius * 0.30f, -piece.radius * 0.30f)
                )
                if (piece.fruitType == FruitType.WATERMELON) {
                    for (s in -2..2) {
                        drawLine(
                            color = Color(0xFF0D3D19),
                            start = Offset(s * piece.radius * 0.28f, -piece.radius * 0.75f),
                            end = Offset(s * piece.radius * 0.20f, piece.radius * 0.75f),
                            strokeWidth = 4.5f,
                            cap = StrokeCap.Round
                        )
                    }
                } else if (piece.fruitType == FruitType.PINEAPPLE) {
                    drawLine(Color(0xFF7A4908), Offset(-piece.radius * 0.5f, -piece.radius * 0.4f), Offset(piece.radius * 0.5f, piece.radius * 0.4f), 3f)
                    drawLine(Color(0xFF7A4908), Offset(-piece.radius * 0.5f, piece.radius * 0.4f), Offset(piece.radius * 0.5f, -piece.radius * 0.4f), 3f)
                }
            } else {
                // Exposed realistic interior flesh
                drawPath(
                    path = path,
                    color = piece.fruitType.fleshColor
                )
                // Draw seeds/segments inside flesh clipped visually inside polygon bounds
                for (seed in piece.seedOffsets) {
                    // Only draw seeds that lie roughly inside the current piece polygon bounding radius
                    if (seed.getDistance() < piece.radius * 0.72f) {
                        drawCircle(
                            color = piece.fruitType.seedColor,
                            radius = 3.2f,
                            center = seed * 0.55f
                        )
                    }
                }
            }

            // Draw outer rind edges thick vs interior cut edges thin!
            val verts = piece.vertices
            for (i in verts.indices) {
                val a = verts[i]
                val b = verts[(i + 1) % verts.size]
                if (a.isOuterEdge && b.isOuterEdge) {
                    drawLine(
                        color = piece.fruitType.rindColor,
                        start = a.offset,
                        end = b.offset,
                        strokeWidth = if (piece.cutCount == 0) 5f else 9f,
                        cap = StrokeCap.Round
                    )
                } else {
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = a.offset,
                        end = b.offset,
                        strokeWidth = 2.5f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

fun DrawScope.drawBoss(boss: BossEntity) {
    if (boss.defeated) return
    val pos = boss.position
    val r = boss.radius
    val auraColor = if (boss.spec.isChapterFinal) Color(0xFFFFD15C) else Color(0xFFFF3B5C)

    // Pulsing energy aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(auraColor.copy(alpha = 0.48f), Color.Transparent),
            center = pos,
            radius = r * 1.55f
        ),
        center = pos,
        radius = r * 1.55f
    )

    // Main giant boss fruit body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (boss.hitFlash > 0f) Color.White else boss.spec.fruitType.fleshColor,
                boss.spec.fruitType.rindColor
            ),
            center = Offset(pos.x - r * 0.25f, pos.y - r * 0.25f),
            radius = r * 1.3f
        ),
        radius = r,
        center = pos
    )
    drawCircle(
        color = auraColor,
        radius = r,
        center = pos,
        style = Stroke(width = 6f)
    )

    // Angry samurai boss eyes
    val eyeY = pos.y - r * 0.14f
    drawLine(Color.Black, Offset(pos.x - r * 0.42f, eyeY - r * 0.10f), Offset(pos.x - r * 0.14f, eyeY), strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(Color.Black, Offset(pos.x + r * 0.42f, eyeY - r * 0.10f), Offset(pos.x + r * 0.14f, eyeY), strokeWidth = 6f, cap = StrokeCap.Round)
    drawCircle(Color(0xFFFFD15C), r * 0.08f, Offset(pos.x - r * 0.26f, eyeY + 6f))
    drawCircle(Color(0xFFFFD15C), r * 0.08f, Offset(pos.x + r * 0.26f, eyeY + 6f))

    // Rotating Weak-Point target ring
    val wp = Offset(
        pos.x + cos(boss.weakPointAngle) * r * 0.45f,
        pos.y + sin(boss.weakPointAngle) * r * 0.45f
    )
    drawCircle(
        color = Color(0xFFFFD15C).copy(alpha = 0.85f),
        radius = r * 0.24f,
        center = wp,
        style = Stroke(width = 4f)
    )
    drawCircle(
        color = Color(0xFFFF3B5C),
        radius = r * 0.10f,
        center = wp
    )
}

fun DrawScope.drawBomb(bomb: BombEntity) {
    val pos = bomb.position
    val r = bomb.radius
    // Warning glow
    drawCircle(
        color = Color(0xFFFF3B5C).copy(alpha = 0.25f),
        radius = r * 1.35f,
        center = pos
    )
    // Iron sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4A4E59), Color(0xFF15171C)),
            center = Offset(pos.x - r * 0.3f, pos.y - r * 0.3f),
            radius = r * 1.25f
        ),
        radius = r,
        center = pos
    )
    drawCircle(Color(0xFFFF3B5C), radius = r, center = pos, style = Stroke(width = 3.5f))

    // Danger X emblem
    val xLen = r * 0.38f
    drawLine(Color(0xFFFF3B5C), Offset(pos.x - xLen, pos.y - xLen), Offset(pos.x + xLen, pos.y + xLen), strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(Color(0xFFFF3B5C), Offset(pos.x + xLen, pos.y - xLen), Offset(pos.x - xLen, pos.y + xLen), strokeWidth = 6f, cap = StrokeCap.Round)

    // Sizzling fuse spark at top
    val sparkTip = Offset(pos.x + r * 0.35f, pos.y - r * 1.15f)
    drawLine(Color(0xFF9C7A54), Offset(pos.x, pos.y - r * 0.85f), sparkTip, strokeWidth = 5f, cap = StrokeCap.Round)
    val sparkPulse = 6f + (sin(bomb.fusePhase) * 4f)
    drawCircle(Color(0xFFFFD15C), radius = sparkPulse, center = sparkTip)
    drawCircle(Color(0xFFFF595E), radius = sparkPulse * 0.55f, center = sparkTip)
}

fun DrawScope.drawJuiceParticles(particles: List<JuiceParticle>) {
    for (pt in particles) {
        drawCircle(
            color = pt.color.copy(alpha = pt.alpha),
            radius = pt.radius,
            center = pt.position
        )
    }
}

fun DrawScope.drawBladeTrails(
    activeTrails: Map<Long, List<TrailPoint>>,
    blade: BladeSpec
) {
    for ((_, pts) in activeTrails) {
        if (pts.size < 2) continue
        val path = Path().apply {
            moveTo(pts[0].position.x, pts[0].position.y)
            for (i in 1 until pts.size) {
                lineTo(pts[i].position.x, pts[i].position.y)
            }
        }
        val baseWidth = 14f * blade.trailWidthBoost
        // Outer glow ribbon
        drawPath(
            path = path,
            color = blade.glowColor.copy(alpha = 0.42f),
            style = Stroke(width = baseWidth * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Secondary colored trail
        drawPath(
            path = path,
            brush = Brush.linearGradient(listOf(blade.secondaryColor, blade.primaryColor)),
            style = Stroke(width = baseWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Crisp white-hot core
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.92f),
            style = Stroke(width = baseWidth * 0.36f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Extra ULTRA blade particle flares along the tip
        if (blade.effectStyle.startsWith("ultra")) {
            val tip = pts.last().position
            drawCircle(
                color = blade.glowColor.copy(alpha = 0.65f),
                radius = baseWidth * 1.6f,
                center = tip
            )
            drawCircle(
                color = Color.White,
                radius = baseWidth * 0.6f,
                center = tip
            )
        }
    }
}
