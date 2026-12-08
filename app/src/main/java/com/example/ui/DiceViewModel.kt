package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.DiceSoundEngine
import com.example.audio.HapticEngine
import com.example.data.PreferencesRepository
import com.example.model.DiceMaterial
import com.example.model.DiceType
import com.example.model.RollPreset
import com.example.model.RollRecord
import com.example.model.UserSettings
import com.example.physics.DicePhysicsSimulation
import com.example.physics.ImpactRipple
import com.example.physics.PhysicsEvent
import com.example.physics.SimulatedDie
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class DiceUiState(
  val settings: UserSettings = UserSettings(),
  val dice: List<SimulatedDie> = emptyList(),
  val ripples: List<ImpactRipple> = emptyList(),
  val isRolling: Boolean = false,
  val isShaking: Boolean = false,
  val lastValues: List<Int> = emptyList(),
  val lastTotal: Int = 0,
  val callout: String? = null,
  val history: List<RollRecord> = emptyList(),
  val frameTick: Long = 0L,
)

class DiceViewModel(application: Application) : AndroidViewModel(application) {

  private val prefsRepo = PreferencesRepository(application)
  val soundEngine = DiceSoundEngine(application)
  val hapticEngine = HapticEngine(application)
  private val simulation = DicePhysicsSimulation()

  private var recordSeq = 0L
  private var lastRollTriggerMs = 0L

  private val _uiState = MutableStateFlow(DiceUiState())
  val uiState: StateFlow<DiceUiState> = _uiState.asStateFlow()

  init {
    simulation.setupInitialDice(DiceType.D6, 2)
    syncSimulationState()

    viewModelScope.launch {
      prefsRepo.settingsFlow.collect { saved ->
        soundEngine.enabled = saved.soundEnabled
        hapticEngine.enabled = saved.hapticsEnabled

        val prev = _uiState.value.settings
        val needsReset = prev.selectedType != saved.selectedType || prev.selectedCount != saved.selectedCount
        _uiState.update { it.copy(settings = saved) }
        if (needsReset && !simulation.isRolling) {
          simulation.setupInitialDice(saved.selectedType, saved.selectedCount)
          syncSimulationState(clearCallout = true)
        }
      }
    }
  }

  fun onAnimationFrame(dtSec: Float) {
    val material = _uiState.value.settings.selectedMaterial
    val events = simulation.step(dtSec, material)

    for (event in events) {
      when (event) {
        is PhysicsEvent.TableImpact -> {
          soundEngine.playTableImpact(material, event.speedNorm, event.panX)
          if (event.speedNorm > 0.22f) {
            hapticEngine.impactPulse(event.speedNorm)
          }
        }
        is PhysicsEvent.RimKnock -> {
          soundEngine.playRimKnock(event.speedNorm, event.panX)
          hapticEngine.impactPulse(event.speedNorm * 0.55f)
        }
        is PhysicsEvent.DiceClack -> {
          soundEngine.playDiceClack(material, event.speedNorm, event.panX)
          hapticEngine.clackPulse()
        }
        is PhysicsEvent.AllSettled -> {
          handleRollCompleted(event.values)
        }
      }
    }

    if (simulation.isRolling || simulation.isShakingInHand ||
      simulation.ripples.isNotEmpty() || simulation.dice.any { it.settleGlow > 0.005f } ||
      events.isNotEmpty()
    ) {
      syncSimulationState()
    }
  }

  fun setShaking(shaking: Boolean) {
    if (simulation.isRolling) return
    simulation.setShaking(shaking)
    if (shaking) {
      soundEngine.playCupShake(0.8f)
      hapticEngine.shakePulse()
    }
    syncSimulationState()
  }

  fun onShakeBurst() {
    if (!_uiState.value.settings.shakeEnabled || simulation.isRolling) return
    simulation.setShaking(true)
    soundEngine.playCupShake(0.88f)
    hapticEngine.shakePulse()
    syncSimulationState()
  }

  fun onShakeReleaseRoll() {
    if (!_uiState.value.settings.shakeEnabled) return
    val now = System.currentTimeMillis()
    if (now - lastRollTriggerMs < 480L) return
    rollDice()
  }

  fun rollDice(throwVx: Float = 0f, throwVy: Float = 0f) {
    val now = System.currentTimeMillis()
    if (now - lastRollTriggerMs < 180L) return
    lastRollTriggerMs = now

    val settings = _uiState.value.settings
    val allLocked = simulation.dice.isNotEmpty() && simulation.dice.all { it.isLocked }
    if (allLocked) {
      // If user locked all dice and presses roll, unlock all automatically so roll isn't a dead tap
      simulation.dice.forEach { simulation.toggleLock(it.id) }
    }

    simulation.launchRoll(
      type = settings.selectedType,
      count = settings.selectedCount,
      material = settings.selectedMaterial,
      throwVx = throwVx,
      throwVy = throwVy,
    )
    soundEngine.playCupShake(0.65f)
    hapticEngine.impactPulse(0.45f)
    syncSimulationState(clearCallout = true)
  }

  fun toggleDieLock(dieId: Int) {
    if (simulation.isRolling) return
    simulation.toggleLock(dieId)
    soundEngine.playUiTick()
    hapticEngine.clackPulse()
    syncSimulationState()
  }

  fun selectDiceType(type: DiceType) {
    val current = _uiState.value.settings
    if (current.selectedType == type) return
    soundEngine.playUiTick()
    hapticEngine.clackPulse()
    viewModelScope.launch {
      prefsRepo.updateSettings({ it.copy(selectedType = type) }, current)
    }
    simulation.setupInitialDice(type, current.selectedCount)
    syncSimulationState(clearCallout = true)
  }

  fun setDiceCount(count: Int) {
    val clamped = count.coerceIn(1, 6)
    val current = _uiState.value.settings
    if (current.selectedCount == clamped) return
    soundEngine.playUiTick()
    hapticEngine.clackPulse()
    viewModelScope.launch {
      prefsRepo.updateSettings({ it.copy(selectedCount = clamped) }, current)
    }
    simulation.setupInitialDice(current.selectedType, clamped)
    syncSimulationState(clearCallout = true)
  }

  fun selectMaterial(material: DiceMaterial) {
    val current = _uiState.value.settings
    if (current.selectedMaterial == material) return
    soundEngine.playDiceClack(material, 0.75f, 0f)
    hapticEngine.clackPulse()
    viewModelScope.launch {
      prefsRepo.updateSettings({ it.copy(selectedMaterial = material) }, current)
    }
  }

  fun applyPreset(preset: RollPreset) {
    val current = _uiState.value.settings
    soundEngine.playUiTick()
    viewModelScope.launch {
      prefsRepo.updateSettings(
        { it.copy(selectedType = preset.diceType, selectedCount = preset.diceCount) },
        current,
      )
    }
    simulation.setupInitialDice(preset.diceType, preset.diceCount)
    rollDice()
  }

  fun toggleSound() {
    val current = _uiState.value.settings
    val next = !current.soundEnabled
    soundEngine.enabled = next
    if (next) soundEngine.playUiTick()
    viewModelScope.launch {
      prefsRepo.updateSettings({ it.copy(soundEnabled = next) }, current)
    }
  }

  fun toggleHaptics() {
    val current = _uiState.value.settings
    val next = !current.hapticsEnabled
    hapticEngine.enabled = next
    if (next) hapticEngine.clackPulse()
    viewModelScope.launch {
      prefsRepo.updateSettings({ it.copy(hapticsEnabled = next) }, current)
    }
  }

  fun toggleShake() {
    val current = _uiState.value.settings
    val next = !current.shakeEnabled
    soundEngine.playUiTick()
    viewModelScope.launch {
      prefsRepo.updateSettings({ it.copy(shakeEnabled = next) }, current)
    }
  }

  fun clearHistory() {
    soundEngine.playUiTick()
    _uiState.update { it.copy(history = emptyList()) }
  }

  private fun handleRollCompleted(values: List<Int>) {
    val type = _uiState.value.settings.selectedType
    val total = values.sum()
    val callout = detectCallout(type, values)
    if (callout != null) {
      soundEngine.playSpecialChime()
      hapticEngine.specialCelebrate()
    }

    val record = RollRecord(
      id = ++recordSeq,
      diceType = type,
      values = values,
      total = total,
      timestampMillis = System.currentTimeMillis(),
      callout = callout,
    )

    _uiState.update { state ->
      state.copy(
        dice = simulation.dice,
        ripples = simulation.ripples,
        isRolling = false,
        isShaking = false,
        lastValues = values,
        lastTotal = total,
        callout = callout,
        history = (listOf(record) + state.history).take(100),
        frameTick = state.frameTick + 1,
      )
    }
  }

  private fun detectCallout(type: DiceType, values: List<Int>): String? {
    if (values.isEmpty()) return null
    if (type == DiceType.D6 && values.size == 2) {
      val a = values[0]
      val b = values[1]
      if (a == b) {
        return when (a) {
          6 -> "DÜŞEŞ! (6-6)"
          5 -> "DÜ BEŞ! (5-5)"
          4 -> "DÖRT CİHAR! (4-4)"
          3 -> "DÜ SE! (3-3)"
          2 -> "DÜ BARA! (2-2)"
          else -> "HEP YEK! (1-1)"
        }
      }
      if ((a == 6 && b == 5) || (a == 5 && b == 6)) {
        return "ŞEŞ BEŞ!"
      }
    }
    if (values.size >= 3 && values.distinct().size == 1) {
      return "HEPSİ AYNI! (${values.first()})"
    }
    if (type == DiceType.D20 && values.contains(20)) {
      return "KRİTİK 20!"
    }
    if (type == DiceType.D20 && values.size == 1 && values[0] == 1) {
      return "KRİTİK 1!"
    }
    return null
  }

  private fun syncSimulationState(clearCallout: Boolean = false) {
    _uiState.update { state ->
      val currentValues = simulation.dice.map { it.targetValue }
      state.copy(
        dice = simulation.dice,
        ripples = simulation.ripples,
        isRolling = simulation.isRolling,
        isShaking = simulation.isShakingInHand,
        lastValues = if (!simulation.isRolling && currentValues.isNotEmpty()) currentValues else state.lastValues,
        lastTotal = if (!simulation.isRolling && currentValues.isNotEmpty()) currentValues.sum() else state.lastTotal,
        callout = if (clearCallout) null else state.callout,
        frameTick = state.frameTick + 1,
      )
    }
  }

  override fun onCleared() {
    super.onCleared()
    soundEngine.release()
  }
}
