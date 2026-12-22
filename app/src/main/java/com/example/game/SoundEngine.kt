package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural PCM synthesizer so Stride delivers crisp arcade sound effects
 * with zero external audio assets and instant pitch-scaled combo feedback.
 */
class SoundEngine {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val sampleRate = 22050
  @Volatile var enabled: Boolean = true
  @Volatile private var lastCoinMs: Long = 0L

  fun play(cue: SoundCue, combo: Int = 1) {
    if (!enabled) return
    if (cue == SoundCue.COIN) {
      val now = System.currentTimeMillis()
      if (now - lastCoinMs < 55L) return
      lastCoinMs = now
    }
    scope.launch {
      val pcm = when (cue) {
        SoundCue.LANE_SWIPE -> synthSweep(320f, 540f, 0.06f, 0.14f, wave = Wave.SINE)
        SoundCue.JUMP -> synthSweep(210f, 590f, 0.11f, 0.18f, wave = Wave.TRIANGLE)
        SoundCue.SLIDE -> synthNoiseSweep(0.11f, 0.12f)
        SoundCue.COIN -> {
          val pitchBoost = 1f + (combo.coerceAtMost(12) - 1) * 0.045f
          synthChime(740f * pitchBoost, 1110f * pitchBoost, 0.10f, 0.17f)
        }
        SoundCue.POWER_UP -> synthArpeggio(listOf(523f, 659f, 784f, 1046f), 0.24f, 0.20f)
        SoundCue.SHIELD_BLOCK -> synthChord(listOf(440f, 660f, 220f), 0.18f, 0.22f, decay = 7f)
        SoundCue.OBSTACLE_SMASH -> synthSmash(0.16f, 0.24f)
        SoundCue.BURST -> synthArpeggio(listOf(392f, 587f, 784f, 1175f, 1568f), 0.34f, 0.22f)
        SoundCue.NEAR_MISS -> synthSweep(620f, 920f, 0.07f, 0.12f, wave = Wave.SINE)
        SoundCue.CRASH -> synthCrash(0.28f, 0.28f)
      }
      playPcm(pcm)
    }
  }

  fun release() {
    scope.cancel()
  }

  private enum class Wave { SINE, TRIANGLE }

  private fun synthSweep(
    startFreq: Float,
    endFreq: Float,
    durationSec: Float,
    volume: Float,
    wave: Wave,
  ): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val freq = startFreq + (endFreq - startFreq) * t
      phase += 2.0 * PI * freq / sampleRate
      val sample = when (wave) {
        Wave.SINE -> sin(phase)
        Wave.TRIANGLE -> {
          val n = (phase / (2.0 * PI)) % 1.0
          if (n < 0.5) n * 4.0 - 1.0 else 3.0 - n * 4.0
        }
      }
      val env = (1f - t) * (t * 8f).coerceAtMost(1f)
      out[i] = (sample * volume * env * Short.MAX_VALUE).toInt().coerceIn(
        Short.MIN_VALUE.toInt(),
        Short.MAX_VALUE.toInt(),
      ).toShort()
    }
    return out
  }

  private fun synthChime(f1: Float, f2: Float, durationSec: Float, volume: Float): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var p1 = 0.0
    var p2 = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      p1 += 2.0 * PI * f1 / sampleRate
      p2 += 2.0 * PI * f2 / sampleRate
      val env = exp((-t * 6.5).toDouble()).toFloat() * (t * 25f).coerceAtMost(1f)
      val sample = (sin(p1) * 0.65 + sin(p2) * 0.35) * env * volume
      out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun synthArpeggio(notes: List<Float>, durationSec: Float, volume: Float): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    val noteLen = count / notes.size
    var phase = 0.0
    for (i in 0 until count) {
      val idx = (i / noteLen).coerceAtMost(notes.lastIndex)
      val localT = (i % noteLen).toFloat() / noteLen
      phase += 2.0 * PI * notes[idx] / sampleRate
      val env = exp((-localT * 4.2).toDouble()).toFloat() * (localT * 20f).coerceAtMost(1f)
      val sample = (sin(phase) * 0.7 + sin(phase * 2.0) * 0.25) * env * volume
      out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun synthChord(
    freqs: List<Float>,
    durationSec: Float,
    volume: Float,
    decay: Float,
  ): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    val phases = DoubleArray(freqs.size)
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val env = exp((-t * decay).toDouble()).toFloat()
      var sum = 0.0
      for (j in freqs.indices) {
        phases[j] += 2.0 * PI * freqs[j] / sampleRate
        sum += sin(phases[j]) / freqs.size
      }
      out[i] = (sum * env * volume * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun synthNoiseSweep(durationSec: Float, volume: Float): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var last = 0f
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val raw = Random.nextFloat() * 2f - 1f
      // Simple low-pass smoothing for a whooshy slide
      last = last * 0.72f + raw * 0.28f
      val env = (1f - t) * (t * 10f).coerceAtMost(1f)
      out[i] = (last * env * volume * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun synthSmash(durationSec: Float, volume: Float): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val freq = 180f - 110f * t
      phase += 2.0 * PI * freq / sampleRate
      val noise = (Random.nextFloat() * 2f - 1f) * 0.45f
      val env = exp((-t * 8.0).toDouble()).toFloat()
      val sample = (sin(phase) * 0.55 + noise) * env * volume
      out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(
        Short.MIN_VALUE.toInt(),
        Short.MAX_VALUE.toInt(),
      ).toShort()
    }
    return out
  }

  private fun synthCrash(durationSec: Float, volume: Float): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var phase = 0.0
    var lp = 0f
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val freq = 135f * (1f - t * 0.65f)
      phase += 2.0 * PI * freq / sampleRate
      lp = lp * 0.65f + (Random.nextFloat() * 2f - 1f) * 0.35f
      val env = exp((-t * 5.2).toDouble()).toFloat()
      val sample = (sin(phase) * 0.5 + lp * 0.65) * env * volume
      out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(
        Short.MIN_VALUE.toInt(),
        Short.MAX_VALUE.toInt(),
      ).toShort()
    }
    return out
  }

  private fun playPcm(pcm: ShortArray) {
    runCatching {
      val minBuf = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      )
      val bufBytes = (pcm.size * 2).coerceAtLeast(minBuf)
      val track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build(),
        )
        .setBufferSizeInBytes(bufBytes)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
      track.write(pcm, 0, pcm.size)
      track.play()
      Thread.sleep(((pcm.size.toFloat() / sampleRate) * 1000L).toLong() + 40L)
      track.release()
    }
  }
}
