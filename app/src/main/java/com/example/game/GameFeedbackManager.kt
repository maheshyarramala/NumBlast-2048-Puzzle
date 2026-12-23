package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates and plays lightweight procedural sound effects via [SoundPool]
 * and tactile haptic feedback via [Vibrator] without external audio assets.
 */
class GameFeedbackManager(context: Context) {

    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var released = false

    @Volatile
    private var soundEnabled = true

    @Volatile
    private var hapticsEnabled = true

    private var soundPool: SoundPool? = null
    private var slideSoundId = 0
    private var mergeSoundId = 0
    private var hammerSoundId = 0
    private var swapSoundId = 0
    private var undoSoundId = 0
    private var fanfareSoundId = 0
    private var gameOverSoundId = 0

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    init {
        executor.execute {
            runCatching { initSoundPool() }
        }
    }

    fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        this.soundEnabled = soundEnabled
        this.hapticsEnabled = hapticsEnabled
    }

    fun playSlide() {
        if (soundEnabled) {
            playSound(slideSoundId, volume = 0.42f, rate = 0.96f + Random.nextFloat() * 0.08f)
        }
        if (hapticsEnabled) {
            triggerHaptic(HapticKind.TICK)
        }
    }

    fun playMerge(topMergeValue: Int, comboCount: Int) {
        if (soundEnabled) {
            // Scale pitch smoothly up a musical range as tiles grow or combos chain
            val tier = when {
                topMergeValue >= 2048 -> 7
                topMergeValue >= 1024 -> 6
                topMergeValue >= 512 -> 5
                topMergeValue >= 256 -> 4
                topMergeValue >= 128 -> 3
                topMergeValue >= 64 -> 2
                topMergeValue >= 16 -> 1
                else -> 0
            }
            val semitones = (tier + (comboCount - 1).coerceAtLeast(0)).coerceAtMost(10)
            val rate = 2.0.pow(semitones / 12.0).toFloat().coerceIn(0.85f, 1.85f)
            val volume = if (comboCount >= 2 || topMergeValue >= 64) 0.78f else 0.62f
            playSound(mergeSoundId, volume = volume, rate = rate)
        }
        if (hapticsEnabled) {
            triggerHaptic(if (comboCount >= 2 || topMergeValue >= 64) HapticKind.HEAVY else HapticKind.CLICK)
        }
    }

    fun playHammerSmash() {
        if (soundEnabled) {
            playSound(hammerSoundId, volume = 0.85f, rate = 1.0f)
        }
        if (hapticsEnabled) {
            triggerHaptic(HapticKind.HEAVY)
        }
    }

    fun playSwap() {
        if (soundEnabled) {
            playSound(swapSoundId, volume = 0.62f, rate = 1.0f)
        }
        if (hapticsEnabled) {
            triggerHaptic(HapticKind.DOUBLE)
        }
    }

    fun playUndo() {
        if (soundEnabled) {
            playSound(undoSoundId, volume = 0.55f, rate = 1.0f)
        }
        if (hapticsEnabled) {
            triggerHaptic(HapticKind.CLICK)
        }
    }

    fun playFanfare() {
        if (soundEnabled) {
            playSound(fanfareSoundId, volume = 0.82f, rate = 1.0f)
        }
        if (hapticsEnabled) {
            triggerHaptic(HapticKind.DOUBLE)
        }
    }

    fun playGameOver() {
        if (soundEnabled) {
            playSound(gameOverSoundId, volume = 0.58f, rate = 1.0f)
        }
        if (hapticsEnabled) {
            triggerHaptic(HapticKind.HEAVY)
        }
    }

    fun playButtonTap() {
        if (hapticsEnabled) {
            triggerHaptic(HapticKind.TICK)
        }
    }

    fun release() {
        released = true
        runCatching {
            soundPool?.release()
            soundPool = null
        }
        runCatching { executor.shutdownNow() }
    }

    private fun playSound(soundId: Int, volume: Float, rate: Float) {
        if (released || soundId == 0) return
        val pool = soundPool ?: return
        runCatching {
            pool.play(soundId, volume, volume, 1, 0, rate)
        }
    }

    private fun initSoundPool() {
        if (released) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        if (released) {
            pool.release()
            return
        }

        val dir = File(appContext.cacheDir, "sfx").apply { mkdirs() }
        soundPool = pool
        slideSoundId = loadWav(pool, File(dir, "slide.wav"), synthSlide())
        mergeSoundId = loadWav(pool, File(dir, "merge.wav"), synthMerge())
        hammerSoundId = loadWav(pool, File(dir, "hammer.wav"), synthHammer())
        swapSoundId = loadWav(pool, File(dir, "swap.wav"), synthSwap())
        undoSoundId = loadWav(pool, File(dir, "undo.wav"), synthUndo())
        fanfareSoundId = loadWav(pool, File(dir, "fanfare.wav"), synthFanfare())
        gameOverSoundId = loadWav(pool, File(dir, "gameover.wav"), synthGameOver())
    }

    private fun loadWav(pool: SoundPool, file: File, samples: ShortArray): Int = runCatching {
        if (!file.exists() || file.length() == 0L) {
            writeWav(file, samples)
        }
        if (released) 0 else pool.load(file.absolutePath, 1)
    }.getOrDefault(0)

    private fun writeWav(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        // RIFF header
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        // fmt chunk
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16) // PCM chunk size
        buffer.putShort(1) // AudioFormat PCM
        buffer.putShort(1) // Mono
        buffer.putInt(SAMPLE_RATE)
        buffer.putInt(SAMPLE_RATE * 2) // ByteRate
        buffer.putShort(2) // BlockAlign
        buffer.putShort(16) // BitsPerSample
        // data chunk
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize)
        for (s in samples) {
            buffer.putShort(s)
        }
        FileOutputStream(file).use { it.write(buffer.array()) }
    }

    private fun synthSlide(): ShortArray {
        val count = (SAMPLE_RATE * 0.065).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val freq = 340.0 - 170.0 * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = sin(PI * progress) * exp(-t * 28.0)
            val sample = (sin(phase) * 0.55 + (Random.nextDouble() - 0.5) * 0.14) * env
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthMerge(): ShortArray {
        val count = (SAMPLE_RATE * 0.17).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        var overtonePhase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val freq = 392.0 + 185.0 * (1.0 - exp(-t * 32.0))
            phase += 2.0 * PI * freq / SAMPLE_RATE
            overtonePhase += 2.0 * PI * (freq * 1.5) / SAMPLE_RATE
            val attack = (t / 0.008).coerceAtMost(1.0)
            val decay = exp(-t * 17.0)
            val env = attack * decay * (1.0 - progress * 0.15)
            val sample = (sin(phase) * 0.68 + sin(overtonePhase) * 0.24) * env
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthHammer(): ShortArray {
        val count = (SAMPLE_RATE * 0.21).toInt()
        val out = ShortArray(count)
        val rng = Random(42)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 185.0 * exp(-t * 18.0) + 46.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val thud = sin(phase) * exp(-t * 15.0) * 0.80
            val crack = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 36.0) * 0.55
            val sample = (thud + crack).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthSwap(): ShortArray {
        val count = (SAMPLE_RATE * 0.14).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val freq = if (progress < 0.5) 440.0 + progress * 260.0 else 660.0 - (progress - 0.5) * 180.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = sin(PI * progress) * 0.72
            out[i] = (sin(phase) * env).coerceIn(-1.0, 1.0).times(Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthUndo(): ShortArray {
        val count = (SAMPLE_RATE * 0.13).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val freq = 520.0 - 220.0 * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (t / 0.008).coerceAtMost(1.0)
            val env = attack * exp(-t * 18.0) * 0.65
            out[i] = (sin(phase) * env).coerceIn(-1.0, 1.0).times(Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthFanfare(): ShortArray {
        val duration = 0.62
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        val notes = listOf(
            0.00 to 523.25, // C5
            0.10 to 659.25, // E5
            0.20 to 783.99, // G5
            0.30 to 1046.50, // C6
        )
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((start, freq) in notes) {
                if (t >= start) {
                    val nt = t - start
                    val attack = (nt / 0.012).coerceAtMost(1.0)
                    val decay = exp(-nt * 6.8)
                    val env = attack * decay * 0.34
                    mix += (sin(2.0 * PI * freq * nt) + 0.25 * sin(2.0 * PI * freq * 2.0 * nt)) * env
                }
            }
            out[i] = (mix.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthGameOver(): ShortArray {
        val duration = 0.36
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        val notes = listOf(
            0.00 to 330.0, // E4
            0.15 to 261.63, // C4
        )
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((start, freq) in notes) {
                if (t >= start) {
                    val nt = t - start
                    val attack = (nt / 0.015).coerceAtMost(1.0)
                    val decay = exp(-nt * 8.5)
                    mix += sin(2.0 * PI * freq * nt) * attack * decay * 0.48
                }
            }
            out[i] = (mix.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun triggerHaptic(kind: HapticKind) {
        val vib = vibrator ?: return
        runCatching {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effectId = when (kind) {
                    HapticKind.TICK -> VibrationEffect.EFFECT_TICK
                    HapticKind.CLICK -> VibrationEffect.EFFECT_CLICK
                    HapticKind.HEAVY -> VibrationEffect.EFFECT_HEAVY_CLICK
                    HapticKind.DOUBLE -> VibrationEffect.EFFECT_DOUBLE_CLICK
                }
                vib.vibrate(VibrationEffect.createPredefined(effectId))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val (ms, amp) = when (kind) {
                    HapticKind.TICK -> 12L to 70
                    HapticKind.CLICK -> 20L to 120
                    HapticKind.HEAVY -> 35L to 210
                    HapticKind.DOUBLE -> 45L to 160
                }
                vib.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                val ms = when (kind) {
                    HapticKind.TICK -> 12L
                    HapticKind.CLICK -> 20L
                    HapticKind.HEAVY -> 35L
                    HapticKind.DOUBLE -> 45L
                }
                @Suppress("DEPRECATION")
                vib.vibrate(ms)
            }
        }
    }

    private enum class HapticKind {
        TICK,
        CLICK,
        HEAVY,
        DOUBLE,
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}
