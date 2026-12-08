package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticEngine(context: Context) {

  private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
    manager?.defaultVibrator
  } else {
    @Suppress("DEPRECATION")
    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
  }

  @Volatile
  var enabled: Boolean = true

  private var lastPulseMs = 0L

  fun impactPulse(intensity: Float) {
    if (!enabled || vibrator == null || !vibrator.hasVibrator()) return
    val now = System.currentTimeMillis()
    if (now - lastPulseMs < 28L) return
    lastPulseMs = now

    val clamped = intensity.coerceIn(0.15f, 1.0f)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val duration = (10 + clamped * 22).toLong()
      val amplitude = (40 + clamped * 190).toInt().coerceIn(1, 255)
      vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
    } else {
      @Suppress("DEPRECATION")
      vibrator.vibrate((12 + clamped * 18).toLong())
    }
  }

  fun clackPulse() {
    if (!enabled || vibrator == null || !vibrator.hasVibrator()) return
    val now = System.currentTimeMillis()
    if (now - lastPulseMs < 25L) return
    lastPulseMs = now

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      vibrator.vibrate(VibrationEffect.createOneShot(12L, 110))
    } else {
      @Suppress("DEPRECATION")
      vibrator.vibrate(12L)
    }
  }

  fun shakePulse() {
    if (!enabled || vibrator == null || !vibrator.hasVibrator()) return
    val now = System.currentTimeMillis()
    if (now - lastPulseMs < 95L) return
    lastPulseMs = now

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      vibrator.vibrate(VibrationEffect.createOneShot(16L, 75))
    } else {
      @Suppress("DEPRECATION")
      vibrator.vibrate(16L)
    }
  }

  fun specialCelebrate() {
    if (!enabled || vibrator == null || !vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val timings = longArrayOf(0L, 28L, 45L, 42L)
      val amplitudes = intArrayOf(0, 140, 0, 220)
      vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
    } else {
      @Suppress("DEPRECATION")
      vibrator.vibrate(longArrayOf(0L, 28L, 45L, 42L), -1)
    }
  }
}
