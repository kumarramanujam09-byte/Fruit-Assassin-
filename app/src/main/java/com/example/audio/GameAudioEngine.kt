package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import com.example.model.FruitType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure PCM synthesized arcade sound effects, dynamic combo stingers,
 * and seamless looping marimba/xylophone tropical-arcade BGM.
 */
class GameAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var bgmJob: Job? = null

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var bgmEnabled: Boolean = true
    @Volatile var intensityBoost: Boolean = false

    private val sampleRate = 22050
    private val activeTracks = mutableListOf<AudioTrack>()

    fun startBgm() {
        if (!bgmEnabled || bgmJob?.isActive == true) return
        bgmJob = scope.launch {
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(bufferSize)
                .build()

            try {
                track.play()
                // Catchy 8-bar pentatonic marimba & xylophone tropical-arcade loop
                val melodyNotes = doubleArrayOf(
                    523.25, 659.25, 783.99, 1046.50, 783.99, 659.25, 587.33, 659.25,
                    523.25, 659.25, 880.00, 1046.50, 880.00, 783.99, 659.25, 587.33,
                    440.00, 523.25, 659.25, 783.99, 659.25, 523.25, 587.33, 659.25,
                    587.33, 659.25, 783.99, 880.00, 1046.50, 880.00, 783.99, 659.25
                )
                val bassNotes = doubleArrayOf(130.81, 146.83, 110.00, 146.83)
                val stepSamples = (sampleRate * 0.165).toInt()
                val pcm = ShortArray(stepSamples)
                var stepIdx = 0

                while (isActive && bgmEnabled) {
                    val freq = melodyNotes[stepIdx % melodyNotes.size]
                    val bassFreq = bassNotes[(stepIdx / 8) % bassNotes.size]
                    val accent = if (intensityBoost && stepIdx % 2 == 0) 1.35 else 1.0

                    for (i in 0 until stepSamples) {
                        val t = i.toDouble() / sampleRate
                        // Marimba / xylophone harmonic pluck
                        val env = exp(-t * 11.5)
                        val marimba = (sin(2.0 * PI * freq * t) + 0.35 * sin(2.0 * PI * (freq * 2.0) * t) * exp(-t * 18.0)) * env
                        // Warm sub-bass pulse
                        val bassEnv = exp(-t * 4.5)
                        val bass = sin(2.0 * PI * bassFreq * t) * bassEnv * 0.45
                        // Crisp tropical shaker percussion on offbeats
                        val shaker = if (stepIdx % 2 == 1 && i < 600) (Random.nextDouble() - 0.5) * 0.18 * exp(-t * 40.0) else 0.0

                        val sample = ((marimba * 0.24 * accent) + bass * 0.22 + shaker).coerceIn(-0.9, 0.9)
                        pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                    stepIdx++
                }
            } catch (_: Throwable) {
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun stopBgm() {
        bgmJob?.cancel()
        bgmJob = null
    }

    fun setMusicEnabled(enabled: Boolean) {
        bgmEnabled = enabled
        if (enabled) startBgm() else stopBgm()
    }

    fun playSlice(fruitType: FruitType, isCritical: Boolean, effectStyle: String) {
        if (!sfxEnabled) return
        val basePitch = when (fruitType) {
            FruitType.WATERMELON, FruitType.COCONUT -> 320.0
            FruitType.PINEAPPLE, FruitType.DRAGON_FRUIT -> 440.0
            FruitType.GOLDEN_STARFRUIT -> 740.0
            else -> 540.0
        }
        val durationMs = if (isCritical) 145 else 105
        playOneShot(durationMs) { t, dur ->
            val sweepFreq = basePitch + (1.0 - t / dur) * if (effectStyle.contains("ultra")) 920.0 else 580.0
            val whoosh = sin(2.0 * PI * sweepFreq * t) * exp(-t * 22.0)
            val splashNoise = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 28.0) * 0.42
            val sparkle = if (isCritical || effectStyle.contains("ultra")) {
                sin(2.0 * PI * 1320.0 * t) * exp(-t * 16.0) * 0.35
            } else 0.0
            (whoosh * 0.5 + splashNoise + sparkle).coerceIn(-0.95, 0.95)
        }
    }

    fun playComboStinger(comboCount: Int) {
        if (!sfxEnabled) return
        val root = 440.0 * 2.0.pow((comboCount.coerceIn(1, 10) - 1) / 12.0)
        playOneShot(230) { t, _ ->
            val bassImpact = sin(2.0 * PI * (110.0 * exp(-t * 8.0)) * t) * exp(-t * 9.0) * 0.55
            val chime1 = sin(2.0 * PI * root * t) * exp(-t * 10.0) * 0.35
            val chime2 = sin(2.0 * PI * (root * 1.5) * t) * exp(-t * 12.0) * 0.28
            (bassImpact + chime1 + chime2).coerceIn(-0.95, 0.95)
        }
    }

    fun playBombExplosion() {
        if (!sfxEnabled) return
        playOneShot(380) { t, _ ->
            val sub = sin(2.0 * PI * (85.0 * exp(-t * 3.5)) * t) * exp(-t * 5.0) * 0.75
            val rumble = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 6.5) * 0.65
            (sub + rumble).coerceIn(-0.98, 0.98)
        }
    }

    fun playBounceThud() {
        if (!sfxEnabled) return
        playOneShot(65) { t, _ ->
            sin(2.0 * PI * 140.0 * exp(-t * 14.0) * t) * exp(-t * 35.0) * 0.45
        }
    }

    fun playCoinChime() {
        if (!sfxEnabled) return
        playOneShot(180) { t, _ ->
            val f = if (t < 0.08) 987.77 else 1318.51
            sin(2.0 * PI * f * t) * exp(-t * 14.0) * 0.45
        }
    }

    fun playButtonClick() {
        if (!sfxEnabled) return
        playOneShot(45) { t, _ ->
            val tone = sin(2.0 * PI * (680.0 * exp(-t * 18.0)) * t) * exp(-t * 50.0)
            tone * 0.48
        }
    }

    fun playWheelTick() {
        if (!sfxEnabled) return
        playOneShot(32) { t, _ ->
            val peg = sin(2.0 * PI * (1080.0 - t * 9000.0).coerceAtLeast(300.0) * t) * exp(-t * 75.0)
            val snap = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 90.0) * 0.25
            (peg * 0.55 + snap).coerceIn(-0.9, 0.9)
        }
    }

    fun playRewardWinFanfare(isJackpot: Boolean) {
        if (!sfxEnabled) return
        val dur = if (isJackpot) 720 else 520
        playOneShot(dur) { t, totalDur ->
            val notes = if (isJackpot) {
                doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51, 1567.98)
            } else {
                doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
            }
            val idx = ((t / totalDur) * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val f = notes[idx]
            val shimmer = sin(2.0 * PI * (f * 2.0) * t) * 0.28
            (sin(2.0 * PI * f * t) + shimmer) * exp(-(t % (totalDur / notes.size)) * 12.0) * 0.46
        }
    }

    fun playLevelFanfare(victory: Boolean) {
        if (!sfxEnabled) return
        playOneShot(460) { t, _ ->
            val notes = if (victory) doubleArrayOf(523.25, 659.25, 783.99, 1046.50) else doubleArrayOf(392.0, 349.23, 311.13, 261.63)
            val idx = ((t / 0.46) * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val f = notes[idx]
            (sin(2.0 * PI * f * t) + 0.3 * sin(2.0 * PI * f * 2.0 * t)) * exp(-(t % 0.115) * 14.0) * 0.42
        }
    }

    private fun playOneShot(durationMs: Int, generator: (t: Double, durSec: Double) -> Double) {
        scope.launch {
            val durSec = durationMs / 1000.0
            val count = (sampleRate * durSec).toInt().coerceAtLeast(256)
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                pcm[i] = (generator(t, durSec) * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }
            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                delay(durationMs.toLong() + 40L)
            } catch (_: Throwable) {
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }
}
