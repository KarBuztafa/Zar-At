package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.model.DiceMaterial
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Procedural studio-quality foley sound engine.
 * Synthesizes 44.1kHz 16-bit PCM acoustic waveforms using modal synthesis,
 * wood-table resonance, and filtered impact transients — zero external files or network needed.
 */
class DiceSoundEngine(private val context: Context) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val soundPool: SoundPool = SoundPool.Builder()
    .setMaxStreams(16)
    .setAudioAttributes(
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    )
    .build()

  private val heavyImpactIds = mutableMapOf<DiceMaterial, Int>()
  private val mediumImpactIds = mutableMapOf<DiceMaterial, Int>()
  private val softImpactIds = mutableMapOf<DiceMaterial, Int>()
  private val clackIds = mutableMapOf<DiceMaterial, Int>()

  private var rimKnockId: Int = 0
  private var cupShakeId: Int = 0
  private var specialChimeId: Int = 0
  private var uiTickId: Int = 0

  @Volatile
  private var isReady: Boolean = false

  @Volatile
  var enabled: Boolean = true

  private var lastShakeSoundMs = 0L
  private var lastClackSoundMs = 0L

  init {
    scope.launch {
      synthesizeAndLoadAll()
    }
  }

  private fun synthesizeAndLoadAll() {
    val sfxDir = File(context.cacheDir, "dice_sfx_v2").apply { mkdirs() }

    DiceMaterial.entries.forEach { material ->
      val profile = material.acousticProfile()
      heavyImpactIds[material] = loadSynthesizedWav(
        File(sfxDir, "heavy_${material.name.lowercase()}.wav"),
        generateTableImpact(profile, intensity = 1.0f, durationSec = 0.14f, seed = material.ordinal * 17 + 1)
      )
      mediumImpactIds[material] = loadSynthesizedWav(
        File(sfxDir, "medium_${material.name.lowercase()}.wav"),
        generateTableImpact(profile, intensity = 0.65f, durationSec = 0.10f, seed = material.ordinal * 17 + 2)
      )
      softImpactIds[material] = loadSynthesizedWav(
        File(sfxDir, "soft_${material.name.lowercase()}.wav"),
        generateTableImpact(profile, intensity = 0.35f, durationSec = 0.065f, seed = material.ordinal * 17 + 3)
      )
      clackIds[material] = loadSynthesizedWav(
        File(sfxDir, "clack_${material.name.lowercase()}.wav"),
        generateDiceClack(profile, seed = material.ordinal * 17 + 4)
      )
    }

    rimKnockId = loadSynthesizedWav(
      File(sfxDir, "rim_knock.wav"),
      generateRimKnock()
    )
    cupShakeId = loadSynthesizedWav(
      File(sfxDir, "cup_shake.wav"),
      generateCupShake()
    )
    specialChimeId = loadSynthesizedWav(
      File(sfxDir, "special_chime.wav"),
      generateSpecialChime()
    )
    uiTickId = loadSynthesizedWav(
      File(sfxDir, "ui_tick.wav"),
      generateUiTick()
    )

    isReady = true
  }

  fun playTableImpact(material: DiceMaterial, speedNormalized: Float, panX: Float) {
    if (!enabled || !isReady) return
    val clampedSpeed = speedNormalized.coerceIn(0.08f, 1.0f)
    val soundId = when {
      clampedSpeed > 0.62f -> heavyImpactIds[material]
      clampedSpeed > 0.28f -> mediumImpactIds[material]
      else -> softImpactIds[material]
    } ?: return

    val gain = (0.28f + clampedSpeed * 0.72f).coerceIn(0.15f, 1.0f)
    val rate = 0.90f + Random.nextFloat() * 0.22f
    playSpatial(soundId, gain, panX, rate)
  }

  fun playDiceClack(material: DiceMaterial, speedNormalized: Float, panX: Float) {
    if (!enabled || !isReady) return
    val now = System.currentTimeMillis()
    if (now - lastClackSoundMs < 24L) return
    lastClackSoundMs = now

    val soundId = clackIds[material] ?: return
    val gain = (0.35f + speedNormalized.coerceIn(0f, 1f) * 0.65f).coerceIn(0.25f, 1.0f)
    val rate = 0.88f + Random.nextFloat() * 0.28f
    playSpatial(soundId, gain, panX, rate)
  }

  fun playRimKnock(speedNormalized: Float, panX: Float) {
    if (!enabled || !isReady || rimKnockId == 0) return
    val gain = (0.25f + speedNormalized.coerceIn(0f, 1f) * 0.65f).coerceIn(0.2f, 0.95f)
    val rate = 0.92f + Random.nextFloat() * 0.16f
    playSpatial(rimKnockId, gain, panX, rate)
  }

  fun playCupShake(intensity: Float = 0.85f) {
    if (!enabled || !isReady || cupShakeId == 0) return
    val now = System.currentTimeMillis()
    if (now - lastShakeSoundMs < 130L) return
    lastShakeSoundMs = now
    val gain = intensity.coerceIn(0.3f, 0.95f)
    val rate = 0.92f + Random.nextFloat() * 0.18f
    soundPool.play(cupShakeId, gain, gain, 1, 0, rate)
  }

  fun playSpecialChime() {
    if (!enabled || !isReady || specialChimeId == 0) return
    soundPool.play(specialChimeId, 0.68f, 0.68f, 2, 0, 1.0f)
  }

  fun playUiTick() {
    if (!enabled || !isReady || uiTickId == 0) return
    val rate = 0.96f + Random.nextFloat() * 0.08f
    soundPool.play(uiTickId, 0.45f, 0.45f, 0, 0, rate)
  }

  private fun playSpatial(soundId: Int, volume: Float, panX: Float, rate: Float) {
    val pan = panX.coerceIn(-0.85f, 0.85f)
    val left = volume * (1f - (pan.coerceAtLeast(0f) * 0.55f))
    val right = volume * (1f - ((-pan).coerceAtLeast(0f) * 0.55f))
    soundPool.play(soundId, left, right, 1, 0, rate)
  }

  fun release() {
    soundPool.release()
  }

  private fun loadSynthesizedWav(file: File, samples: ShortArray): Int {
    if (!file.exists() || file.length() < 44L) {
      writeWavFile(file, samples)
    }
    return soundPool.load(file.absolutePath, 1)
  }

  private data class AcousticProfile(
    val modalFreqs: FloatArray,
    val modalDecays: FloatArray,
    val modalWeights: FloatArray,
    val transientBrightness: Float,
    val woodThudWeight: Float,
  )

  private fun DiceMaterial.acousticProfile(): AcousticProfile = when (this) {
    DiceMaterial.IVORY -> AcousticProfile(
      modalFreqs = floatArrayOf(1480f, 2740f, 4290f),
      modalDecays = floatArrayOf(48f, 65f, 95f),
      modalWeights = floatArrayOf(0.50f, 0.35f, 0.22f),
      transientBrightness = 0.55f,
      woodThudWeight = 0.68f,
    )
    DiceMaterial.CRIMSON_RUBY -> AcousticProfile(
      modalFreqs = floatArrayOf(1920f, 3450f, 5210f),
      modalDecays = floatArrayOf(42f, 58f, 82f),
      modalWeights = floatArrayOf(0.48f, 0.38f, 0.24f),
      transientBrightness = 0.68f,
      woodThudWeight = 0.58f,
    )
    DiceMaterial.CRYSTAL_EMERALD -> AcousticProfile(
      modalFreqs = floatArrayOf(2890f, 4680f, 6940f),
      modalDecays = floatArrayOf(30f, 44f, 65f),
      modalWeights = floatArrayOf(0.52f, 0.42f, 0.30f),
      transientBrightness = 0.85f,
      woodThudWeight = 0.45f,
    )
    DiceMaterial.BRASS -> AcousticProfile(
      modalFreqs = floatArrayOf(960f, 2120f, 3680f, 5540f),
      modalDecays = floatArrayOf(18f, 26f, 42f, 68f),
      modalWeights = floatArrayOf(0.55f, 0.42f, 0.28f, 0.16f),
      transientBrightness = 0.72f,
      woodThudWeight = 0.85f,
    )
    DiceMaterial.OBSIDIAN -> AcousticProfile(
      modalFreqs = floatArrayOf(1780f, 3260f, 4980f),
      modalDecays = floatArrayOf(58f, 82f, 115f),
      modalWeights = floatArrayOf(0.52f, 0.36f, 0.22f),
      transientBrightness = 0.75f,
      woodThudWeight = 0.72f,
    )
    DiceMaterial.WOOD -> AcousticProfile(
      modalFreqs = floatArrayOf(620f, 1280f, 2080f),
      modalDecays = floatArrayOf(40f, 62f, 92f),
      modalWeights = floatArrayOf(0.60f, 0.38f, 0.18f),
      transientBrightness = 0.35f,
      woodThudWeight = 0.75f,
    )
  }

  private fun generateTableImpact(
    profile: AcousticProfile,
    intensity: Float,
    durationSec: Float,
    seed: Int,
  ): ShortArray {
    val count = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(count)
    val rng = Random(seed)

    var prevNoise = 0f
    var lpNoise = 0f
    val phaseOffsets = FloatArray(profile.modalFreqs.size) { rng.nextFloat() * 0.4f }

    for (i in 0 until count) {
      val t = i.toFloat() / SAMPLE_RATE

      // 1. Mahogany-backed felt table thud (low-mid dual mode)
      val tableEnv = exp(-t * (42f + (1f - intensity) * 28f))
      val tableBody = (
        sin(2.0 * PI * 138.0 * t).toFloat() * 0.70f +
          sin(2.0 * PI * 246.0 * t).toFloat() * 0.38f
        ) * tableEnv * profile.woodThudWeight * intensity

      // 2. Material modal body click
      var modalSum = 0f
      for (m in profile.modalFreqs.indices) {
        val env = exp(-t * profile.modalDecays[m])
        modalSum += sin(2.0 * PI * profile.modalFreqs[m] * t + phaseOffsets[m]).toFloat() *
          env * profile.modalWeights[m]
      }
      modalSum *= (0.55f + intensity * 0.45f)

      // 3. Micro contact transient (band-shaped burst in first 4ms)
      val white = rng.nextFloat() * 2f - 1f
      val hpNoise = white - prevNoise * 0.75f
      prevNoise = white
      lpNoise += (white - lpNoise) * 0.12f
      val clickEnv = exp(-t * 420f)
      val thumpNoiseEnv = exp(-t * 140f)
      val transient = (hpNoise * clickEnv * profile.transientBrightness * 0.65f) +
        (lpNoise * thumpNoiseEnv * profile.woodThudWeight * 0.45f)

      // Subtle secondary micro-chatter tap for heavy impacts
      val secondaryChatter = if (intensity > 0.75f && t > 0.018f && t < 0.045f) {
        val t2 = t - 0.018f
        sin(2.0 * PI * profile.modalFreqs[0] * 1.07 * t2).toFloat() * exp(-t2 * 95f) * 0.22f
      } else {
        0f
      }

      val fadeOut = if (i > count - 300) (count - i) / 300f else 1f
      val raw = (tableBody + modalSum * 0.75f + transient + secondaryChatter) * fadeOut * 0.92f
      out[i] = (tanh(raw.toDouble()).toFloat() * Short.MAX_VALUE * 0.92f).toInt().toShort()
    }
    return out
  }

  private fun generateDiceClack(profile: AcousticProfile, seed: Int): ShortArray {
    val durationSec = 0.09f
    val count = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(count)
    val rng = Random(seed)
    var prevNoise = 0f

    for (i in 0 until count) {
      val t = i.toFloat() / SAMPLE_RATE
      var modal = 0f
      for (m in profile.modalFreqs.indices) {
        // Colliding dice ring slightly higher in pitch than table bounce
        val freq = profile.modalFreqs[m] * 1.24f
        val env = exp(-t * (profile.modalDecays[m] * 1.15f))
        modal += sin(2.0 * PI * freq * t).toFloat() * env * profile.modalWeights[m]
      }
      val white = rng.nextFloat() * 2f - 1f
      val hp = white - prevNoise * 0.85f
      prevNoise = white
      val snap = hp * exp(-t * 580f) * 0.55f

      val fadeOut = if (i > count - 200) (count - i) / 200f else 1f
      val raw = (modal * 0.85f + snap) * fadeOut
      out[i] = (tanh(raw.toDouble()).toFloat() * Short.MAX_VALUE * 0.90f).toInt().toShort()
    }
    return out
  }

  private fun generateRimKnock(): ShortArray {
    val durationSec = 0.11f
    val count = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(count)
    val rng = Random(91)
    var lp = 0f

    for (i in 0 until count) {
      val t = i.toFloat() / SAMPLE_RATE
      val woodKnock = (
        sin(2.0 * PI * 310.0 * t).toFloat() * 0.65f +
          sin(2.0 * PI * 540.0 * t).toFloat() * 0.45f +
          sin(2.0 * PI * 1120.0 * t).toFloat() * 0.25f
        ) * exp(-t * 52f)

      val white = rng.nextFloat() * 2f - 1f
      lp += (white - lp) * 0.25f
      val transient = lp * exp(-t * 320f) * 0.4f

      val fadeOut = if (i > count - 250) (count - i) / 250f else 1f
      val raw = (woodKnock + transient) * fadeOut * 0.85f
      out[i] = (tanh(raw.toDouble()).toFloat() * Short.MAX_VALUE * 0.9f).toInt().toShort()
    }
    return out
  }

  private fun generateCupShake(): ShortArray {
    val durationSec = 0.26f
    val count = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(count)
    val rng = Random(303)
    // 4 staggered muffled impacts inside a leather dice cup
    val tapTimes = floatArrayOf(0.01f, 0.065f, 0.125f, 0.19f)
    val tapPitches = floatArrayOf(1320f, 1680f, 1460f, 1890f)
    var lp = 0f

    for (i in 0 until count) {
      val t = i.toFloat() / SAMPLE_RATE
      var sum = 0f
      for (k in tapTimes.indices) {
        val dt = t - tapTimes[k]
        if (dt >= 0f) {
          val leatherThump = sin(2.0 * PI * 195.0 * dt).toFloat() * exp(-dt * 48f) * 0.38f
          val dieClick = sin(2.0 * PI * tapPitches[k] * dt).toFloat() * exp(-dt * 85f) * 0.42f
          val dieHarm = sin(2.0 * PI * (tapPitches[k] * 1.72f) * dt).toFloat() * exp(-dt * 110f) * 0.20f
          sum += leatherThump + dieClick + dieHarm
        }
      }
      val white = rng.nextFloat() * 2f - 1f
      lp += (white - lp) * 0.14f
      val swishEnv = sin(PI * (t / durationSec)).toFloat()
      sum += lp * swishEnv * 0.12f

      val fadeOut = if (i > count - 300) (count - i) / 300f else 1f
      out[i] = (tanh((sum * fadeOut).toDouble()).toFloat() * Short.MAX_VALUE * 0.85f).toInt().toShort()
    }
    return out
  }

  private fun generateSpecialChime(): ShortArray {
    val durationSec = 0.65f
    val count = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(count)
    // Warm golden triad + major7 (C5, E5, G5, B5) staggered by 45ms
    val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 987.77f)
    val delays = floatArrayOf(0.00f, 0.045f, 0.090f, 0.140f)

    for (i in 0 until count) {
      val t = i.toFloat() / SAMPLE_RATE
      var sum = 0f
      for (n in notes.indices) {
        val dt = t - delays[n]
        if (dt >= 0f) {
          val attack = (1f - exp(-dt * 180f))
          val decay = exp(-dt * 5.8f)
          val fund = sin(2.0 * PI * notes[n] * dt).toFloat()
          val overtone = sin(2.0 * PI * (notes[n] * 2.0) * dt).toFloat() * 0.22f * exp(-dt * 12f)
          sum += (fund + overtone) * attack * decay * 0.28f
        }
      }
      val fadeOut = if (i > count - 800) (count - i) / 800f else 1f
      out[i] = (tanh((sum * fadeOut).toDouble()).toFloat() * Short.MAX_VALUE * 0.85f).toInt().toShort()
    }
    return out
  }

  private fun generateUiTick(): ShortArray {
    val durationSec = 0.032f
    val count = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toFloat() / SAMPLE_RATE
      val tone = (
        sin(2.0 * PI * 920.0 * t).toFloat() * 0.55f +
          sin(2.0 * PI * 1840.0 * t).toFloat() * 0.30f
        ) * exp(-t * 165f)
      val fadeOut = if (i > count - 120) (count - i) / 120f else 1f
      out[i] = (tanh((tone * fadeOut).toDouble()).toFloat() * Short.MAX_VALUE * 0.70f).toInt().toShort()
    }
    return out
  }

  private fun writeWavFile(file: File, samples: ShortArray) {
    val dataSize = samples.size * 2
    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
      put("RIFF".toByteArray(Charsets.US_ASCII))
      putInt(36 + dataSize)
      put("WAVE".toByteArray(Charsets.US_ASCII))
      put("fmt ".toByteArray(Charsets.US_ASCII))
      putInt(16) // Subchunk1Size for PCM
      putShort(1) // AudioFormat = 1 (PCM)
      putShort(1) // NumChannels = 1 (Mono)
      putInt(SAMPLE_RATE)
      putInt(SAMPLE_RATE * 2) // ByteRate
      putShort(2) // BlockAlign
      putShort(16) // BitsPerSample
      put("data".toByteArray(Charsets.US_ASCII))
      putInt(dataSize)
    }.array()

    val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN).apply {
      for (s in samples) putShort(s)
    }.array()

    FileOutputStream(file).use { fos ->
      fos.write(header)
      fos.write(pcmBytes)
    }
  }

  companion object {
    private const val SAMPLE_RATE = 44100
  }
}
