package com.example.engine

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.campaign.BossAttackPattern
import com.example.campaign.BossSpec
import com.example.campaign.LevelSpec
import com.example.model.BladeSpec
import com.example.model.FruitType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class PolyVertex(
    val offset: Offset,
    val isOuterEdge: Boolean
)

data class FruitPiece(
    val id: Long,
    val fruitType: FruitType,
    val position: Offset,
    val velocity: Offset,
    val rotation: Float,
    val angularVelocity: Float,
    val radius: Float,
    val vertices: List<PolyVertex>,
    val cutCount: Int,
    val slicedByStrokes: Set<Long>,
    val canScoreOnSlice: Boolean,
    val seedOffsets: List<Offset>
)

data class BombEntity(
    val id: Long,
    val position: Offset,
    val velocity: Offset,
    val rotation: Float,
    val angularVelocity: Float,
    val radius: Float,
    val fusePhase: Float = 0f,
    val fromBoss: Boolean = false
)

data class BossEntity(
    val spec: BossSpec,
    val position: Offset,
    val velocity: Offset,
    val radius: Float,
    val hp: Int,
    val maxHp: Int,
    val phaseTimer: Float = 0f,
    val bombCooldown: Float = 2.0f,
    val hitFlash: Float = 0f,
    val weakPointAngle: Float = 0f,
    val slicedByStrokes: Set<Long> = emptySet(),
    val defeated: Boolean = false
)

data class JuiceParticle(
    val position: Offset,
    val velocity: Offset,
    val radius: Float,
    val color: Color,
    val alpha: Float = 1f,
    val life: Float = 0.7f,
    val maxLife: Float = 0.7f,
    val isSeed: Boolean = false,
    val rotation: Float = 0f
)

data class JuiceSplatter(
    val position: Offset,
    val radius: Float,
    val color: Color,
    val alpha: Float,
    val blobs: List<Pair<Offset, Float>>
)

data class FloatingCallout(
    val id: Long,
    val text: String,
    val position: Offset,
    val color: Color,
    val scale: Float = 1f,
    val life: Float = 0.95f,
    val maxLife: Float = 0.95f
)

data class TrailPoint(
    val position: Offset,
    val age: Float = 0f
)

sealed interface EngineSoundEvent {
    data class FruitSliced(val fruitType: FruitType, val isCritical: Boolean, val pieceCountAfterCut: Int) : EngineSoundEvent
    data class ComboAchieved(val comboCount: Int) : EngineSoundEvent
    data object BombExploded : EngineSoundEvent
    data object BossHit : EngineSoundEvent
    data object BossDefeated : EngineSoundEvent
    data object PieceBounce : EngineSoundEvent
    data object FrenzyStarted : EngineSoundEvent
}

data class MatchStatsSnapshot(
    val score: Int,
    val heartsRemaining: Int,
    val timeRemainingSec: Int,
    val fruitsSliced: Int,
    val totalSlicesAttempted: Int,
    val longestCombo: Int,
    val currentCombo: Int,
    val fastestSwipeSpeedPx: Float,
    val frenzyRemainingSec: Float,
    val bossHp: Int,
    val bossMaxHp: Int,
    val bossName: String?,
    val bossDefeated: Boolean,
    val goldenFruitsSliced: Int,
    val criticalSlices: Int,
    val isGameOver: Boolean,
    val isVictory: Boolean
)

class FruitPhysicsEngine(
    private val levelSpec: LevelSpec?,
    private val isEndlessMode: Boolean = false,
    private val difficultyMultiplier: Float = 1.0f,
    private val bladeSpec: BladeSpec,
    private val density: Float
) {
    private var nextEntityId = 1L
    private val rng = Random(System.nanoTime())

    val pieces = mutableListOf<FruitPiece>()
    val bombs = mutableListOf<BombEntity>()
    val particles = mutableListOf<JuiceParticle>()
    val splatters = mutableListOf<JuiceSplatter>()
    val callouts = mutableListOf<FloatingCallout>()
    val activeTrails = mutableMapOf<Long, MutableList<TrailPoint>>()
    val soundEvents = mutableListOf<EngineSoundEvent>()

    var boss: BossEntity? = null
        private set

    var canvasWidth = 1080f
    var canvasHeight = 1920f

    var score = 0
        private set
    var hearts = 3
        private set
    var timeRemaining = if (isEndlessMode) 999f else (levelSpec?.durationSeconds ?: 40).toFloat()
        private set
    var elapsedPlayTime = 0f
        private set

    var fruitsSliced = 0
        private set
    var goldenFruitsSliced = 0
        private set
    var criticalSlices = 0
        private set
    var totalSwipes = 0
        private set
    var hitSwipes = 0
        private set
    var longestCombo = 0
        private set
    var currentStreak = 0
        private set
    var fastestSwipePx = 0f
        private set
    var frenzyTimer = 0f
        private set
    var screenShakeTimer = 0f
        private set
    var screenShakeIntensity = 0f
        private set
    var bombFlashAlpha = 0f
        private set

    private var spawnTimer = 0.4f
    private var lastBounceSoundCooldown = 0f
    private val strokeComboCounters = mutableMapOf<Long, Pair<Int, Offset>>()
    private val strokeAlreadyCountedHit = mutableSetOf<Long>()
    private var initializedBounds = false

    fun updateBounds(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        canvasWidth = width
        canvasHeight = height
        if (!initializedBounds) {
            initializedBounds = true
            levelSpec?.bossSpec?.let { spec ->
                boss = BossEntity(
                    spec = spec,
                    position = Offset(width * 0.5f, height * 0.22f),
                    velocity = Offset(140f * density, 0f),
                    radius = 78f * density,
                    hp = spec.maxHp,
                    maxHp = spec.maxHp
                )
            }
        }
    }

    fun startStroke(strokeId: Long, point: Offset) {
        activeTrails[strokeId] = mutableListOf(TrailPoint(point, 0f))
        strokeComboCounters[strokeId] = 0 to point
        totalSwipes++
    }

    fun moveStroke(strokeId: Long, from: Offset, to: Offset, dtSec: Float) {
        val list = activeTrails.getOrPut(strokeId) { mutableListOf() }
        list.add(TrailPoint(to, 0f))
        if (list.size > 24) list.removeAt(0)

        val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
        if (dist < 4f * density) return

        val speed = dist / max(0.008f, dtSec)
        if (speed > fastestSwipePx) fastestSwipePx = speed

        checkSwipeCollisions(strokeId, from, to, speed)
    }

    fun endStroke(strokeId: Long) {
        val combo = strokeComboCounters.remove(strokeId)
        if (combo != null && combo.first >= 2) {
            val count = combo.first.coerceAtMost(10)
            val bonus = count * 15 * (if (frenzyTimer > 0f) 2 else 1)
            score += bonus
            if (count > longestCombo) longestCombo = count
            callouts.add(
                FloatingCallout(
                    id = nextEntityId++,
                    text = "${count}x COMBO! +$bonus",
                    position = combo.second.copy(y = (combo.second.y - 45f * density).coerceAtLeast(110f * density)),
                    color = when {
                        count >= 8 -> Color(0xFF00F5D4)
                        count >= 5 -> Color(0xFFFFD15C)
                        else -> Color(0xFF34E86C)
                    },
                    scale = 1.0f + (count * 0.08f)
                )
            )
            soundEvents.add(EngineSoundEvent.ComboAchieved(count))
        }
        strokeAlreadyCountedHit.remove(strokeId)
    }

    fun step(dtSec: Float) {
        val dt = dtSec.coerceIn(0.001f, 0.05f)
        if (isMatchFinished()) return

        elapsedPlayTime += dt
        if (!isEndlessMode) {
            timeRemaining = (timeRemaining - dt).coerceAtLeast(0f)
        }
        if (frenzyTimer > 0f) frenzyTimer = (frenzyTimer - dt).coerceAtLeast(0f)
        if (screenShakeTimer > 0f) screenShakeTimer = (screenShakeTimer - dt).coerceAtLeast(0f)
        if (bombFlashAlpha > 0f) bombFlashAlpha = (bombFlashAlpha - dt * 2.4f).coerceAtLeast(0f)
        if (lastBounceSoundCooldown > 0f) lastBounceSoundCooldown = (lastBounceSoundCooldown - dt).coerceAtLeast(0f)

        // Age trails
        val trailIterator = activeTrails.entries.iterator()
        while (trailIterator.hasNext()) {
            val entry = trailIterator.next()
            val pts = entry.value
            for (i in pts.indices) {
                pts[i] = pts[i].copy(age = pts[i].age + dt)
            }
            pts.removeAll { it.age > 0.22f }
            if (pts.isEmpty()) trailIterator.remove()
        }

        // Spawn waves
        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            spawnWave()
            val baseIntervalSec = if (isEndlessMode) {
                (1.45f - (elapsedPlayTime / 90f)).coerceIn(0.55f, 1.45f)
            } else {
                (levelSpec?.spawnIntervalMs ?: 1100L) / 1000f
            }
            spawnTimer = (baseIntervalSec / difficultyMultiplier).coerceIn(0.48f, 1.6f)
        }

        // Gravity scaled to screen density
        val gravity = 1280f * density

        // Update fruit pieces
        for (i in pieces.indices) {
            val p = pieces[i]
            val newVel = Offset(p.velocity.x, p.velocity.y + gravity * dt)
            var newPos = Offset(p.position.x + newVel.x * dt, p.position.y + newVel.y * dt)
            var bounceVx = newVel.x
            var bounced = false

            if (newPos.x - p.radius * 0.65f < 0f && bounceVx < 0f) {
                newPos = newPos.copy(x = p.radius * 0.65f)
                bounceVx = -bounceVx * 0.72f
                bounced = true
            } else if (newPos.x + p.radius * 0.65f > canvasWidth && bounceVx > 0f) {
                newPos = newPos.copy(x = canvasWidth - p.radius * 0.65f)
                bounceVx = -bounceVx * 0.72f
                bounced = true
            }

            if (bounced && p.cutCount > 0 && lastBounceSoundCooldown <= 0f) {
                soundEvents.add(EngineSoundEvent.PieceBounce)
                lastBounceSoundCooldown = 0.14f
            }

            pieces[i] = p.copy(
                position = newPos,
                velocity = Offset(bounceVx, newVel.y),
                rotation = p.rotation + p.angularVelocity * dt
            )
        }

        // Elastic piece-to-piece collisions for cut fragments
        resolvePieceCollisions()

        // Remove fallen pieces
        pieces.removeAll { it.position.y > canvasHeight + 180f * density }

        // Update bombs
        for (i in bombs.indices) {
            val b = bombs[i]
            val bombGravity = if (b.fromBoss) 680f * density else 1180f * density
            val newVel = Offset(b.velocity.x, b.velocity.y + bombGravity * dt)
            var newPos = Offset(b.position.x + newVel.x * dt, b.position.y + newVel.y * dt)
            var vx = newVel.x
            if (newPos.x < b.radius && vx < 0f) {
                newPos = newPos.copy(x = b.radius)
                vx = -vx * 0.75f
            } else if (newPos.x > canvasWidth - b.radius && vx > 0f) {
                newPos = newPos.copy(x = canvasWidth - b.radius)
                vx = -vx * 0.75f
            }
            bombs[i] = b.copy(
                position = newPos,
                velocity = Offset(vx, newVel.y),
                rotation = b.rotation + b.angularVelocity * dt,
                fusePhase = b.fusePhase + dt * 12f
            )
        }
        bombs.removeAll { it.position.y > canvasHeight + 160f * density }

        // Update Boss AI (every 10th level)
        updateBossAi(dt)

        // Update particles
        for (i in particles.indices) {
            val pt = particles[i]
            val nextLife = pt.life - dt
            particles[i] = pt.copy(
                position = Offset(pt.position.x + pt.velocity.x * dt, pt.position.y + pt.velocity.y * dt),
                velocity = Offset(pt.velocity.x * 0.985f, pt.velocity.y + 820f * density * dt),
                life = nextLife,
                alpha = (nextLife / pt.maxLife).coerceIn(0f, 1f),
                rotation = pt.rotation + 4f * dt
            )
        }
        particles.removeAll { it.life <= 0f }

        // Fade splatters gently
        for (i in splatters.indices) {
            val sp = splatters[i]
            splatters[i] = sp.copy(alpha = (sp.alpha - dt * 0.14f).coerceAtLeast(0f))
        }
        splatters.removeAll { it.alpha <= 0.02f }

        // Update callouts
        for (i in callouts.indices) {
            val c = callouts[i]
            val nextLife = c.life - dt
            callouts[i] = c.copy(
                position = c.position.copy(y = c.position.y - 48f * density * dt),
                life = nextLife
            )
        }
        callouts.removeAll { it.life <= 0f }
    }

    private fun updateBossAi(dt: Float) {
        val currentBoss = boss ?: return
        if (currentBoss.defeated) return

        val nextPhase = currentBoss.phaseTimer + dt
        val nextFlash = (currentBoss.hitFlash - dt * 4f).coerceAtLeast(0f)
        val centerX = canvasWidth * 0.5f
        val topCenterY = canvasHeight * 0.21f

        val targetPos = when (currentBoss.spec.attackPattern) {
            BossAttackPattern.BOMB_BARRAGE -> Offset(
                centerX + sin(nextPhase * 1.4f) * (canvasWidth * 0.22f),
                topCenterY + cos(nextPhase * 2.1f) * (24f * density)
            )
            BossAttackPattern.ORBIT_SHIELD -> Offset(
                centerX + sin(nextPhase * 1.8f) * (canvasWidth * 0.26f),
                topCenterY + sin(nextPhase * 3.0f) * (34f * density)
            )
            BossAttackPattern.ZIGZAG_DIVE -> Offset(
                centerX + sin(nextPhase * 2.6f) * (canvasWidth * 0.30f),
                topCenterY + abs(sin(nextPhase * 1.5f)) * (70f * density)
            )
            BossAttackPattern.SPIRAL_VOLLEY -> Offset(
                centerX + cos(nextPhase * 2.2f) * (canvasWidth * 0.24f),
                topCenterY + sin(nextPhase * 2.2f) * (36f * density)
            )
            BossAttackPattern.GRANDMASTER_FURY -> Offset(
                centerX + sin(nextPhase * 3.1f) * (canvasWidth * 0.32f),
                topCenterY + cos(nextPhase * 2.4f) * (58f * density)
            )
        }

        // Launch bombs downward from boss top-center position fairly
        var nextBombCd = currentBoss.bombCooldown - dt
        if (nextBombCd <= 0f && bombs.size < 3) {
            bombs.add(
                BombEntity(
                    id = nextEntityId++,
                    position = Offset(targetPos.x, targetPos.y + currentBoss.radius * 0.55f),
                    velocity = Offset(
                        (rng.nextFloat() - 0.5f) * 160f * density,
                        180f * density
                    ),
                    rotation = 0f,
                    angularVelocity = (rng.nextFloat() - 0.5f) * 4f,
                    radius = 28f * density,
                    fromBoss = true
                )
            )
            nextBombCd = if (currentBoss.spec.isChapterFinal) 2.2f else 3.0f
        }

        boss = currentBoss.copy(
            position = targetPos,
            phaseTimer = nextPhase,
            bombCooldown = nextBombCd,
            hitFlash = nextFlash,
            weakPointAngle = currentBoss.weakPointAngle + 2.2f * dt
        )
    }

    private fun resolvePieceCollisions() {
        val cutPieces = pieces.filter { it.cutCount > 0 }
        val limit = min(cutPieces.size, 20)
        for (i in 0 until limit) {
            val a = cutPieces[i]
            for (j in i + 1 until limit) {
                val b = cutPieces[j]
                val dx = b.position.x - a.position.x
                val dy = b.position.y - a.position.y
                val minDist = (a.radius + b.radius) * 0.58f
                val distSq = dx * dx + dy * dy
                if (distSq > 0.01f && distSq < minDist * minDist) {
                    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                    val nx = dx / dist
                    val ny = dy / dist
                    val overlap = (minDist - dist) * 0.5f
                    val idxA = pieces.indexOfFirst { it.id == a.id }
                    val idxB = pieces.indexOfFirst { it.id == b.id }
                    if (idxA >= 0 && idxB >= 0) {
                        val pa = pieces[idxA]
                        val pb = pieces[idxB]
                        val relVx = pb.velocity.x - pa.velocity.x
                        val relVy = pb.velocity.y - pa.velocity.y
                        val sepVel = relVx * nx + relVy * ny
                        if (sepVel < 0f) {
                            val impulse = -0.65f * sepVel
                            pieces[idxA] = pa.copy(
                                position = Offset(pa.position.x - nx * overlap, pa.position.y - ny * overlap),
                                velocity = Offset(pa.velocity.x - nx * impulse, pa.velocity.y - ny * impulse)
                            )
                            pieces[idxB] = pb.copy(
                                position = Offset(pb.position.x + nx * overlap, pb.position.y + ny * overlap),
                                velocity = Offset(pb.velocity.x + nx * impulse, pb.velocity.y + ny * impulse)
                            )
                        }
                    }
                }
            }
        }
    }

    private fun spawnWave() {
        if (canvasWidth <= 0f || canvasHeight <= 0f) return
        val minW = levelSpec?.minFruitsPerWave ?: 1
        val maxW = if (isEndlessMode) (2 + (elapsedPlayTime / 25f).toInt()).coerceAtMost(5) else (levelSpec?.maxFruitsPerWave ?: 3)
        // Bias towards 1-3 crisp central jumps for early levels as requested
        val count = if (minW == maxW) minW else rng.nextInt(minW, maxW + 1).coerceAtMost(4)
        val pool = levelSpec?.allowedFruits ?: FruitType.entries
        val velMult = (levelSpec?.launchVelocityMultiplier ?: (1.0f + (elapsedPlayTime / 90f).coerceAtMost(0.55f))) * difficultyMultiplier

        // Center-focused arc launch towards upper-center screen
        val targetCenterX = canvasWidth * 0.5f
        val targetPeakY = canvasHeight * rng.nextDouble(0.20, 0.36).toFloat()
        val gravity = 1280f * density

        for (i in 0 until count) {
            val fruit = if (rng.nextFloat() < 0.06f) {
                FruitType.GOLDEN_STARFRUIT
            } else {
                pool[rng.nextInt(pool.size)]
            }
            val startX = canvasWidth * (0.18f + rng.nextFloat() * 0.64f)
            val startY = canvasHeight + 48f * density
            val riseHeight = (startY - targetPeakY).coerceAtLeast(canvasHeight * 0.45f)
            val vy = -kotlin.math.sqrt(2f * gravity * riseHeight) * (0.94f + rng.nextFloat() * 0.12f)
            val flightTimeToPeak = abs(vy) / gravity
            val aimOffsetX = (targetCenterX - startX) + (rng.nextFloat() - 0.5f) * canvasWidth * 0.28f
            val vx = (aimOffsetX / max(0.35f, flightTimeToPeak)) * (0.85f + 0.15f * velMult)
            val radius = fruit.baseRadiusDp * density
            pieces.add(
                createWholeFruitPiece(
                    fruitType = fruit,
                    position = Offset(startX, startY),
                    velocity = Offset(vx, vy),
                    radius = radius
                )
            )
        }

        // Fair Bomb spawning
        val bombChance = levelSpec?.bombChance ?: (0.18f + (elapsedPlayTime / 140f).coerceAtMost(0.14f))
        val maxBombs = levelSpec?.maxSimultaneousBombs ?: 2
        if (bombs.size < maxBombs && rng.nextFloat() < bombChance) {
            val startX = canvasWidth * (0.20f + rng.nextFloat() * 0.60f)
            val startY = canvasHeight + 48f * density
            val riseHeight = canvasHeight * rng.nextDouble(0.48, 0.68).toFloat()
            val vy = -kotlin.math.sqrt(2f * 1180f * density * riseHeight)
            val vx = ((targetCenterX - startX) / 0.9f) + (rng.nextFloat() - 0.5f) * 120f * density
            bombs.add(
                BombEntity(
                    id = nextEntityId++,
                    position = Offset(startX, startY),
                    velocity = Offset(vx, vy),
                    rotation = 0f,
                    angularVelocity = (rng.nextFloat() - 0.5f) * 5f,
                    radius = 29f * density
                )
            )
        }
    }

    private fun createWholeFruitPiece(
        fruitType: FruitType,
        position: Offset,
        velocity: Offset,
        radius: Float
    ): FruitPiece {
        val segments = 20
        val rx = when (fruitType) {
            FruitType.BANANA -> radius * 1.25f
            FruitType.PINEAPPLE -> radius * 0.88f
            FruitType.WATERMELON -> radius * 1.08f
            else -> radius
        }
        val ry = when (fruitType) {
            FruitType.BANANA -> radius * 0.55f
            FruitType.PINEAPPLE -> radius * 1.15f
            FruitType.WATERMELON -> radius * 0.94f
            else -> radius
        }
        val verts = List(segments) { idx ->
            val angle = (2.0 * PI * idx / segments).toFloat()
            PolyVertex(Offset(cos(angle) * rx, sin(angle) * ry), isOuterEdge = true)
        }
        val seeds = List(8) { idx ->
            val a = (2.0 * PI * idx / 8.0).toFloat()
            val dist = radius * (0.32f + (idx % 2) * 0.18f)
            Offset(cos(a) * dist, sin(a) * dist)
        }
        return FruitPiece(
            id = nextEntityId++,
            fruitType = fruitType,
            position = position,
            velocity = velocity,
            rotation = rng.nextFloat() * 6.28f,
            angularVelocity = (rng.nextFloat() - 0.5f) * 4.5f,
            radius = max(rx, ry),
            vertices = verts,
            cutCount = 0,
            slicedByStrokes = emptySet(),
            canScoreOnSlice = true,
            seedOffsets = seeds
        )
    }

    private fun checkSwipeCollisions(strokeId: Long, from: Offset, to: Offset, speedPx: Float) {
        // 1. Check bombs first
        val bombIter = bombs.iterator()
        while (bombIter.hasNext()) {
            val b = bombIter.next()
            if (segmentIntersectsCircle(from, to, b.position, b.radius * 0.86f)) {
                bombIter.remove()
                triggerBombExplosion(b.position)
                return
            }
        }

        // 2. Check Boss collision
        val activeBoss = boss
        if (activeBoss != null && !activeBoss.defeated && strokeId !in activeBoss.slicedByStrokes) {
            if (segmentIntersectsCircle(from, to, activeBoss.position, activeBoss.radius * 0.92f)) {
                val wpPos = Offset(
                    activeBoss.position.x + cos(activeBoss.weakPointAngle) * activeBoss.radius * 0.45f,
                    activeBoss.position.y + sin(activeBoss.weakPointAngle) * activeBoss.radius * 0.45f
                )
                val isCritical = segmentIntersectsCircle(from, to, wpPos, activeBoss.radius * 0.42f) || speedPx > 2600f * density
                val dmg = if (isCritical) 2 else 1
                val newHp = (activeBoss.hp - dmg).coerceAtLeast(0)
                val hitPoints = if (isCritical) 55 else 30
                score += hitPoints
                screenShakeTimer = 0.22f
                screenShakeIntensity = 12f * density
                spawnJuiceEffects(activeBoss.position, activeBoss.spec.fruitType, to - from)
                soundEvents.add(EngineSoundEvent.BossHit)
                callouts.add(
                    FloatingCallout(
                        id = nextEntityId++,
                        text = if (isCritical) "WEAK POINT! -$dmg HP" else "BOSS HIT! -$dmg HP",
                        position = activeBoss.position,
                        color = if (isCritical) Color(0xFFFFD15C) else Color(0xFFFF595E),
                        scale = 1.25f
                    )
                )

                if (newHp <= 0) {
                    boss = activeBoss.copy(hp = 0, defeated = true, hitFlash = 1f)
                    score += activeBoss.spec.rewardCoins / 2
                    soundEvents.add(EngineSoundEvent.BossDefeated)
                    spawnJuiceEffects(activeBoss.position, activeBoss.spec.fruitType, Offset(1f, 0f), countBoost = 28)
                    callouts.add(
                        FloatingCallout(
                            id = nextEntityId++,
                            text = "BOSS DEFEATED!",
                            position = activeBoss.position,
                            color = Color(0xFFFFD15C),
                            scale = 1.6f,
                            life = 1.5f,
                            maxLife = 1.5f
                        )
                    )
                } else {
                    boss = activeBoss.copy(
                        hp = newHp,
                        hitFlash = 1f,
                        slicedByStrokes = activeBoss.slicedByStrokes + strokeId
                    )
                }
            }
        }

        // 3. Dynamic polygon splitting on fruits & already-cut pieces!
        val snapshot = pieces.toList()
        for (piece in snapshot) {
            if (strokeId in piece.slicedByStrokes) continue
            if (piece.cutCount >= 6) continue // Cap subdivision depth cleanly at 6+ pieces per fruit

            val splitResult = trySplitPiece(piece, from, to, strokeId)
            if (splitResult != null) {
                pieces.removeAll { it.id == piece.id }
                pieces.addAll(splitResult)

                val swipeVec = to - from
                val isCritical = speedPx > 2400f * density || piece.cutCount == 0 && distancePointToSegment(piece.position, from, to) < piece.radius * 0.26f
                val isHighSpeed = speedPx > 2700f * density

                if (piece.canScoreOnSlice) {
                    fruitsSliced++
                    if (piece.fruitType == FruitType.GOLDEN_STARFRUIT || piece.fruitType == FruitType.DRAGON_FRUIT) {
                        goldenFruitsSliced++
                    }
                    currentStreak++
                    if (currentStreak >= 10 && frenzyTimer <= 0f) {
                        frenzyTimer = 3.0f
                        currentStreak = 0
                        soundEvents.add(EngineSoundEvent.FrenzyStarted)
                        callouts.add(
                            FloatingCallout(
                                id = nextEntityId++,
                                text = "10x FRENZY BLITZ! 2x PTS",
                                position = Offset(canvasWidth * 0.5f, canvasHeight * 0.32f),
                                color = Color(0xFFFFD15C),
                                scale = 1.45f,
                                life = 1.4f,
                                maxLife = 1.4f
                            )
                        )
                    }
                }

                if (strokeId !in strokeAlreadyCountedHit) {
                    strokeAlreadyCountedHit.add(strokeId)
                    hitSwipes++
                }

                val prevCombo = strokeComboCounters[strokeId]?.first ?: 0
                strokeComboCounters[strokeId] = (prevCombo + 1) to to

                val bladeMult = 1f + (bladeSpec.scoreBonusPct / 100f)
                val frenzyMult = if (frenzyTimer > 0f) 2 else 1
                val basePts = if (piece.canScoreOnSlice) piece.fruitType.points else 5
                val critBonus = if (isCritical) { criticalSlices++; 10 } else 0
                val gained = ((basePts + critBonus) * bladeMult * frenzyMult).toInt()
                score += gained

                if (isCritical) {
                    callouts.add(
                        FloatingCallout(
                            id = nextEntityId++,
                            text = if (isHighSpeed) "HIGH-SPEED SLICE! +$gained" else "CRITICAL SLICE! +$gained",
                            position = piece.position.copy(y = piece.position.y - 24f * density),
                            color = bladeSpec.glowColor,
                            scale = 1.15f
                        )
                    )
                }

                spawnJuiceEffects(piece.position, piece.fruitType, swipeVec)
                soundEvents.add(EngineSoundEvent.FruitSliced(piece.fruitType, isCritical, piece.cutCount + 2))
            }
        }
    }

    private fun trySplitPiece(
        piece: FruitPiece,
        worldA: Offset,
        worldB: Offset,
        strokeId: Long
    ): List<FruitPiece>? {
        // Transform swipe endpoints into piece local space
        val localA = worldToLocal(worldA, piece.position, piece.rotation)
        val localB = worldToLocal(worldB, piece.position, piece.rotation)

        // Quick bounding circle reject
        if (distancePointToSegment(Offset.Zero, localA, localB) > piece.radius * 0.94f) {
            return null
        }

        val dx = localB.x - localA.x
        val dy = localB.y - localA.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (len < 1f) return null

        // Line equation: nx*(x - ax) + ny*(y - ay) = 0
        val nx = -dy / len
        val ny = dx / len
        fun signedDist(p: Offset): Float = nx * (p.x - localA.x) + ny * (p.y - localA.y)

        val posPoly = mutableListOf<PolyVertex>()
        val negPoly = mutableListOf<PolyVertex>()
        val intersections = mutableListOf<Offset>()

        val verts = piece.vertices
        val n = verts.size
        if (n < 3) return null

        for (i in 0 until n) {
            val curr = verts[i]
            val next = verts[(i + 1) % n]
            val dCurr = signedDist(curr.offset)
            val dNext = signedDist(next.offset)

            if (dCurr >= 0f) posPoly.add(curr)
            if (dCurr <= 0f) negPoly.add(curr)

            if ((dCurr > 0f && dNext < 0f) || (dCurr < 0f && dNext > 0f)) {
                val t = dCurr / (dCurr - dNext)
                val ix = curr.offset.x + t * (next.offset.x - curr.offset.x)
                val iy = curr.offset.y + t * (next.offset.y - curr.offset.y)
                val hitPt = Offset(ix, iy)
                intersections.add(hitPt)
                // Intersection vertex marks the cut edge (interior flesh)
                posPoly.add(PolyVertex(hitPt, isOuterEdge = false))
                negPoly.add(PolyVertex(hitPt, isOuterEdge = false))
            }
        }

        if (intersections.size < 2 || posPoly.size < 3 || negPoly.size < 3) return null

        // Ensure the swipe segment actually crosses through the intersection chord (not just pointing in line far away)
        val segDirX = dx / len
        val segDirY = dy / len
        val projA = 0f
        val projB = len
        val projI1 = (intersections[0].x - localA.x) * segDirX + (intersections[0].y - localA.y) * segDirY
        val projI2 = (intersections[1].x - localA.x) * segDirX + (intersections[1].y - localA.y) * segDirY
        val chordMin = min(projI1, projI2)
        val chordMax = max(projI1, projI2)
        if (projB < chordMin - 10f * density || projA > chordMax + 10f * density) return null

        val area1 = polygonArea(posPoly)
        val area2 = polygonArea(negPoly)
        val minArea = 95f * density * density
        if (area1 < minArea || area2 < minArea) return null

        // Recenter both polygons around their respective centroids and compute new world positions
        val (worldPos1, centered1, radius1) = recenterPoly(posPoly, piece.position, piece.rotation)
        val (worldPos2, centered2, radius2) = recenterPoly(negPoly, piece.position, piece.rotation)

        // World normal perpendicular to swipe direction
        val worldSwipe = worldB - worldA
        val wLen = max(1f, hypot(worldSwipe.x.toDouble(), worldSwipe.y.toDouble()).toFloat())
        val wNx = -worldSwipe.y / wLen
        val wNy = worldSwipe.x / wLen
        val wDirX = worldSwipe.x / wLen
        val wDirY = worldSwipe.y / wLen

        val push = 145f * density
        val forwardMom = 70f * density
        val newStrokes = piece.slicedByStrokes + strokeId

        val piece1 = piece.copy(
            id = nextEntityId++,
            position = worldPos1,
            velocity = Offset(
                piece.velocity.x + wNx * push + wDirX * forwardMom,
                piece.velocity.y + wNy * push + wDirY * forwardMom - 60f * density
            ),
            angularVelocity = piece.angularVelocity + 3.2f + rng.nextFloat() * 2.5f,
            radius = radius1,
            vertices = centered1,
            cutCount = piece.cutCount + 1,
            slicedByStrokes = newStrokes,
            canScoreOnSlice = false
        )

        val piece2 = piece.copy(
            id = nextEntityId++,
            position = worldPos2,
            velocity = Offset(
                piece.velocity.x - wNx * push + wDirX * forwardMom,
                piece.velocity.y - wNy * push + wDirY * forwardMom - 40f * density
            ),
            angularVelocity = piece.angularVelocity - 3.2f - rng.nextFloat() * 2.5f,
            radius = radius2,
            vertices = centered2,
            cutCount = piece.cutCount + 1,
            slicedByStrokes = newStrokes,
            canScoreOnSlice = false
        )

        return listOf(piece1, piece2)
    }

    private fun recenterPoly(
        verts: List<PolyVertex>,
        worldCenter: Offset,
        rotation: Float
    ): Triple<Offset, List<PolyVertex>, Float> {
        var cx = 0f
        var cy = 0f
        for (v in verts) {
            cx += v.offset.x
            cy += v.offset.y
        }
        cx /= verts.size
        cy /= verts.size

        val shifted = verts.map { it.copy(offset = Offset(it.offset.x - cx, it.offset.y - cy)) }
        var maxR = 12f * density
        for (v in shifted) {
            val r = hypot(v.offset.x.toDouble(), v.offset.y.toDouble()).toFloat()
            if (r > maxR) maxR = r
        }
        val cosR = cos(rotation)
        val sinR = sin(rotation)
        val newWorld = Offset(
            worldCenter.x + cx * cosR - cy * sinR,
            worldCenter.y + cx * sinR + cy * cosR
        )
        return Triple(newWorld, shifted, maxR)
    }

    private fun triggerBombExplosion(pos: Offset) {
        hearts = (hearts - 1).coerceAtLeast(0)
        currentStreak = 0
        screenShakeTimer = 0.36f
        screenShakeIntensity = 20f * density
        bombFlashAlpha = 0.72f
        score = (score - 30).coerceAtLeast(0)
        soundEvents.add(EngineSoundEvent.BombExploded)

        callouts.add(
            FloatingCallout(
                id = nextEntityId++,
                text = "BOMB BLAST! -1 ❤",
                position = pos,
                color = Color(0xFFFF3B5C),
                scale = 1.45f,
                life = 1.2f,
                maxLife = 1.2f
            )
        )

        for (i in 0 until 32) {
            val angle = rng.nextFloat() * 6.283f
            val speed = (180f + rng.nextFloat() * 520f) * density
            val col = when (i % 3) {
                0 -> Color(0xFFFF3B5C)
                1 -> Color(0xFFFF961F)
                else -> Color(0xFFFFE082)
            }
            particles.add(
                JuiceParticle(
                    position = pos,
                    velocity = Offset(cos(angle) * speed, sin(angle) * speed),
                    radius = (4f + rng.nextFloat() * 8f) * density,
                    color = col,
                    life = 0.65f,
                    maxLife = 0.65f
                )
            )
        }
    }

    private fun spawnJuiceEffects(pos: Offset, fruit: FruitType, swipeVec: Offset, countBoost: Int = 0) {
        val blobs = List(5) {
            val ang = rng.nextFloat() * 6.28f
            val d = rng.nextFloat() * 24f * density
            Offset(cos(ang) * d, sin(ang) * d) to ((8f + rng.nextFloat() * 14f) * density)
        }
        splatters.add(JuiceSplatter(pos, 26f * density, fruit.juiceColor, 0.52f, blobs))
        if (splatters.size > 14) splatters.removeAt(0)

        val baseAngle = atan2(swipeVec.y.toDouble(), swipeVec.x.toDouble()).toFloat()
        val particleCount = 16 + countBoost
        for (i in 0 until particleCount) {
            val spreadAngle = if (i % 2 == 0) baseAngle + (rng.nextFloat() - 0.5f) * 1.4f else rng.nextFloat() * 6.283f
            val spd = (140f + rng.nextFloat() * 440f) * density
            val isSeed = (i % 5 == 0)
            particles.add(
                JuiceParticle(
                    position = pos,
                    velocity = Offset(cos(spreadAngle) * spd, sin(spreadAngle) * spd - 90f * density),
                    radius = if (isSeed) 3.2f * density else (3.5f + rng.nextFloat() * 6f) * density,
                    color = if (isSeed) fruit.seedColor else if (i % 3 == 0) bladeSpec.glowColor else fruit.juiceColor,
                    life = 0.58f + rng.nextFloat() * 0.28f,
                    maxLife = 0.85f,
                    isSeed = isSeed
                )
            )
        }
    }

    fun isMatchFinished(): Boolean {
        if (hearts <= 0) return true
        if (isEndlessMode) return false
        val b = boss
        if (b != null && b.defeated) return true
        return timeRemaining <= 0f
    }

    fun snapshot(): MatchStatsSnapshot {
        val accuracy = if (totalSwipes == 0) 100 else ((hitSwipes.toFloat() / totalSwipes) * 100f).toInt().coerceIn(0, 100)
        val b = boss
        val finished = isMatchFinished()
        val victory = when {
            hearts <= 0 -> false
            isEndlessMode -> false
            b != null -> b.defeated || (timeRemaining <= 0f && score >= (levelSpec?.targetScore ?: 100))
            else -> timeRemaining <= 0f && score >= (levelSpec?.targetScore ?: 100)
        }
        return MatchStatsSnapshot(
            score = score,
            heartsRemaining = hearts,
            timeRemainingSec = timeRemaining.toInt(),
            fruitsSliced = fruitsSliced,
            totalSlicesAttempted = max(1, totalSwipes),
            longestCombo = max(longestCombo, currentStreak),
            currentCombo = currentStreak,
            fastestSwipeSpeedPx = fastestSwipePx,
            frenzyRemainingSec = frenzyTimer,
            bossHp = b?.hp ?: 0,
            bossMaxHp = b?.maxHp ?: 0,
            bossName = b?.spec?.name,
            bossDefeated = b?.defeated ?: false,
            goldenFruitsSliced = goldenFruitsSliced,
            criticalSlices = criticalSlices,
            isGameOver = finished,
            isVictory = victory
        )
    }

    private fun worldToLocal(world: Offset, center: Offset, rotation: Float): Offset {
        val dx = world.x - center.x
        val dy = world.y - center.y
        val cosR = cos(-rotation)
        val sinR = sin(-rotation)
        return Offset(dx * cosR - dy * sinR, dx * sinR + dy * cosR)
    }

    private fun polygonArea(verts: List<PolyVertex>): Float {
        var area = 0f
        for (i in verts.indices) {
            val a = verts[i].offset
            val b = verts[(i + 1) % verts.size].offset
            area += a.x * b.y - b.x * a.y
        }
        return abs(area) * 0.5f
    }

    private fun segmentIntersectsCircle(a: Offset, b: Offset, center: Offset, radius: Float): Boolean =
        distancePointToSegment(center, a, b) <= radius

    private fun distancePointToSegment(p: Offset, a: Offset, b: Offset): Float {
        val abx = b.x - a.x
        val aby = b.y - a.y
        val lenSq = abx * abx + aby * aby
        if (lenSq <= 0.0001f) return hypot((p.x - a.x).toDouble(), (p.y - a.y).toDouble()).toFloat()
        val t = (((p.x - a.x) * abx + (p.y - a.y) * aby) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * abx
        val projY = a.y + t * aby
        return hypot((p.x - projX).toDouble(), (p.y - projY).toDouble()).toFloat()
    }
}
