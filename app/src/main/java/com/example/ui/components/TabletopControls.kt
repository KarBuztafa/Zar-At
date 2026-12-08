package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DiceMaterial
import com.example.model.DiceType
import com.example.model.RollPreset
import com.example.model.UserSettings
import com.example.physics.SimulatedDie
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldDark
import com.example.ui.theme.BurnishedGoldLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFeltHighlight
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldSurfaceElevated
import com.example.ui.theme.MutedSage
import com.example.ui.theme.WarmIvory

@Composable
fun TopActionBar(
  settings: UserSettings,
  historyCount: Int,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onToggleShake: () -> Unit,
  onOpenHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(11.dp))
          .background(
            Brush.linearGradient(
              listOf(BurnishedGoldLight, BurnishedGoldDark)
            )
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Casino,
          contentDescription = null,
          tint = EmeraldDeep,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(
          text = "ZAR AT",
          style = MaterialTheme.typography.headlineMedium,
          color = WarmIvory,
        )
        Text(
          text = "${settings.selectedCount} × ${settings.selectedType.label} • ${settings.selectedMaterial.displayName}",
          style = MaterialTheme.typography.bodyMedium,
          color = MutedSage,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      IconButton(
        onClick = onToggleSound,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("toggle_sound_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = if (settings.soundEnabled) EmeraldSurfaceElevated else Color.Transparent,
          contentColor = if (settings.soundEnabled) BurnishedGold else MutedSage,
        ),
      ) {
        Icon(
          imageVector = if (settings.soundEnabled) {
            Icons.AutoMirrored.Rounded.VolumeUp
          } else {
            Icons.AutoMirrored.Rounded.VolumeOff
          },
          contentDescription = stringResource(
            if (settings.soundEnabled) R.string.sound_on else R.string.sound_off
          ),
        )
      }

      IconButton(
        onClick = onToggleHaptics,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("toggle_haptics_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = if (settings.hapticsEnabled) EmeraldSurfaceElevated else Color.Transparent,
          contentColor = if (settings.hapticsEnabled) BurnishedGold else MutedSage,
        ),
      ) {
        Icon(
          imageVector = Icons.Rounded.Vibration,
          contentDescription = stringResource(
            if (settings.hapticsEnabled) R.string.haptics_on else R.string.haptics_off
          ),
        )
      }

      IconButton(
        onClick = onToggleShake,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("toggle_shake_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = if (settings.shakeEnabled) EmeraldSurfaceElevated else Color.Transparent,
          contentColor = if (settings.shakeEnabled) BurnishedGold else MutedSage,
        ),
      ) {
        Icon(
          imageVector = if (settings.shakeEnabled) Icons.Rounded.Sensors else Icons.Rounded.SensorsOff,
          contentDescription = stringResource(
            if (settings.shakeEnabled) R.string.shake_on else R.string.shake_off
          ),
        )
      }

      IconButton(
        onClick = onOpenHistory,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("open_history_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = EmeraldSurfaceElevated,
          contentColor = WarmIvory,
        ),
      ) {
        BadgedBox(
          badge = {
            if (historyCount > 0) {
              Badge(
                containerColor = BurnishedGold,
                contentColor = EmeraldDeep,
              ) {
                Text(
                  text = if (historyCount > 99) "99+" else historyCount.toString(),
                  style = MaterialTheme.typography.labelSmall,
                )
              }
            }
          }
        ) {
          Icon(
            imageVector = Icons.Rounded.BarChart,
            contentDescription = stringResource(R.string.history_title),
          )
        }
      }
    }
  }
}

@Composable
fun ResultSummaryStrip(
  dice: List<SimulatedDie>,
  lastTotal: Int,
  isRolling: Boolean,
  isShaking: Boolean,
  callout: String?,
  onToggleDieLock: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    shape = RoundedCornerShape(18.dp),
    color = EmeraldSurface.copy(alpha = 0.88f),
    border = BorderStroke(
      width = 1.dp,
      color = if (callout != null) BurnishedGold.copy(alpha = 0.75f) else EmeraldFeltHighlight,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(R.string.total_label),
            style = MaterialTheme.typography.labelSmall,
            color = MutedSage,
          )
          AnimatedVisibility(
            visible = callout != null && !isRolling,
            enter = scaleIn(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = scaleOut() + fadeOut(),
          ) {
            if (callout != null) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = BurnishedGold,
              ) {
                Text(
                  text = callout,
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldDeep,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Individual die value chips (tap to lock/unlock between rolls)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          dice.forEach { die ->
            val chipLabel = if (!die.settled && isRolling) "•" else die.targetValue.toString()
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !isRolling) { onToggleDieLock(die.id) }
                .testTag("die_chip_${die.id}"),
              shape = RoundedCornerShape(10.dp),
              color = if (die.isLocked) BurnishedGold.copy(alpha = 0.22f) else EmeraldSurfaceElevated,
              border = BorderStroke(
                width = 1.dp,
                color = if (die.isLocked) BurnishedGold else EmeraldFeltHighlight,
              ),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (die.isLocked) {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Kilitli",
                    tint = BurnishedGold,
                    modifier = Modifier.size(12.dp),
                  )
                }
                Text(
                  text = chipLabel,
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MaterialTheme.typography.displayLarge.fontFamily,
                  ),
                  color = if (die.isLocked) BurnishedGoldLight else WarmIvory,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      AnimatedContent(
        targetState = when {
          isShaking -> "..."
          isRolling -> "••"
          else -> lastTotal.toString()
        },
        transitionSpec = {
          (scaleIn(spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)) + fadeIn()) togetherWith
            fadeOut()
        },
        label = "total_anim",
      ) { valueText ->
        Text(
          text = valueText,
          style = MaterialTheme.typography.displayLarge,
          color = if (callout != null && !isRolling) BurnishedGoldLight else WarmIvory,
          modifier = Modifier.testTag("total_result_text"),
        )
      }
    }
  }
}

@Composable
fun DiceControlDock(
  settings: UserSettings,
  isRolling: Boolean,
  isShaking: Boolean,
  onSelectType: (DiceType) -> Unit,
  onSetCount: (Int) -> Unit,
  onSelectMaterial: (DiceMaterial) -> Unit,
  onApplyPreset: (RollPreset) -> Unit,
  onShakingChanged: (Boolean) -> Unit,
  onRoll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Row 1: Quick Presets
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      RollPreset.entries.forEach { preset ->
        val selected = settings.selectedType == preset.diceType && settings.selectedCount == preset.diceCount
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onApplyPreset(preset) }
            .testTag("preset_${preset.name.lowercase()}"),
          shape = RoundedCornerShape(12.dp),
          color = if (selected) BurnishedGold.copy(alpha = 0.18f) else EmeraldSurface,
          border = BorderStroke(
            width = 1.dp,
            color = if (selected) BurnishedGold else EmeraldFeltHighlight,
          ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = preset.title,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) BurnishedGoldLight else WarmIvory,
            )
            Text(
              text = preset.subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = MutedSage,
            )
          }
        }
      }
    }

    // Row 2: Dice Types (D4..D20) + Count Stepper
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        DiceType.entries.forEach { type ->
          val active = settings.selectedType == type
          Surface(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSelectType(type) }
              .testTag("dice_type_${type.label.lowercase()}"),
            shape = RoundedCornerShape(12.dp),
            color = if (active) BurnishedGold else EmeraldSurfaceElevated,
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = type.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) EmeraldDeep else WarmIvory,
              )
            }
          }
        }
      }

      // Count stepper
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldSurfaceElevated,
        border = BorderStroke(1.dp, EmeraldFeltHighlight),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
          IconButton(
            onClick = { onSetCount(settings.selectedCount - 1) },
            enabled = settings.selectedCount > 1,
            modifier = Modifier
              .size(40.dp)
              .testTag("count_minus_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Remove,
              contentDescription = "Zar azalt",
              tint = if (settings.selectedCount > 1) WarmIvory else MutedSage.copy(alpha = 0.4f),
            )
          }
          Text(
            text = "${settings.selectedCount}",
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = MaterialTheme.typography.displayLarge.fontFamily,
            ),
            color = BurnishedGoldLight,
            modifier = Modifier
              .padding(horizontal = 4.dp)
              .testTag("dice_count_text"),
          )
          IconButton(
            onClick = { onSetCount(settings.selectedCount + 1) },
            enabled = settings.selectedCount < 6,
            modifier = Modifier
              .size(40.dp)
              .testTag("count_plus_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "Zar artır",
              tint = if (settings.selectedCount < 6) WarmIvory else MutedSage.copy(alpha = 0.4f),
            )
          }
        }
      }
    }

    // Row 3: Material Swatches + Primary Roll Button
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Material Swatches
      Row(
        modifier = Modifier
          .weight(1f)
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        DiceMaterial.entries.forEach { mat ->
          val active = settings.selectedMaterial == mat
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(
                  listOf(mat.bodyLight, mat.bodyMid, mat.bodyDark)
                )
              )
              .border(
                width = if (active) 2.5.dp else 1.dp,
                color = if (active) BurnishedGold else Color.White.copy(alpha = 0.22f),
                shape = CircleShape,
              )
              .clickable { onSelectMaterial(mat) }
              .testTag("material_${mat.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            if (active) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(mat.pipOrTextColor),
              )
            }
          }
        }
      }

      // Primary Roll Button (Tap to roll, Hold to shake!)
      val btnScale by animateFloatAsState(
        targetValue = if (isShaking) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "roll_btn_scale",
      )

      Surface(
        modifier = Modifier
          .scale(btnScale)
          .height(54.dp)
          .clip(RoundedCornerShape(16.dp))
          .pointerInput(Unit) {
            detectTapGestures(
              onPress = {
                onShakingChanged(true)
                val released = tryAwaitRelease()
                onShakingChanged(false)
                if (released) {
                  onRoll()
                }
              },
            )
          }
          .testTag("roll_dice_button"),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        shadowElevation = 8.dp,
      ) {
        Box(
          modifier = Modifier
            .background(
              Brush.linearGradient(
                listOf(BurnishedGoldLight, BurnishedGold, BurnishedGoldDark)
              )
            )
            .padding(horizontal = 24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Casino,
              contentDescription = null,
              tint = EmeraldDeep,
              modifier = Modifier.size(22.dp),
            )
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = if (isShaking) "ÇALKALANIYOR..." else stringResource(R.string.roll_dice).uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = EmeraldDeep,
              )
              if (!isShaking) {
                Text(
                  text = stringResource(R.string.hold_to_shake),
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldDeep.copy(alpha = 0.72f),
                )
              }
            }
          }
        }
      }
    }
  }
}
