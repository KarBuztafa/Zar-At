package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DiceMaterial
import com.example.model.DiceType
import com.example.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "dice_preferences")

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val SHAKE_ENABLED = booleanPreferencesKey("shake_enabled")
    val DICE_TYPE = stringPreferencesKey("dice_type")
    val DICE_COUNT = intPreferencesKey("dice_count")
    val DICE_MATERIAL = stringPreferencesKey("dice_material")
  }

  val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
    val type = prefs[Keys.DICE_TYPE]?.let { name ->
      DiceType.entries.firstOrNull { it.name == name }
    } ?: DiceType.D6

    val material = prefs[Keys.DICE_MATERIAL]?.let { name ->
      DiceMaterial.entries.firstOrNull { it.name == name }
    } ?: DiceMaterial.IVORY

    UserSettings(
      soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
      hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
      shakeEnabled = prefs[Keys.SHAKE_ENABLED] ?: true,
      selectedType = type,
      selectedCount = (prefs[Keys.DICE_COUNT] ?: 2).coerceIn(1, 6),
      selectedMaterial = material,
    )
  }

  suspend fun updateSettings(transform: (UserSettings) -> UserSettings, current: UserSettings) {
    val updated = transform(current)
    context.dataStore.edit { prefs ->
      prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
      prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
      prefs[Keys.SHAKE_ENABLED] = updated.shakeEnabled
      prefs[Keys.DICE_TYPE] = updated.selectedType.name
      prefs[Keys.DICE_COUNT] = updated.selectedCount
      prefs[Keys.DICE_MATERIAL] = updated.selectedMaterial.name
    }
  }
}
