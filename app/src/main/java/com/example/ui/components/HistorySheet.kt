package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DiceType
import com.example.model.RollRecord
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFeltHighlight
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldSurfaceElevated
import com.example.ui.theme.MutedSage
import com.example.ui.theme.WarmIvory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryBottomSheet(
  history: List<RollRecord>,
  selectedType: DiceType,
  onClearHistory: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale("tr")) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = EmeraldSurface,
    contentColor = WarmIvory,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.history_title),
          style = MaterialTheme.typography.headlineMedium,
          color = WarmIvory,
        )
        if (history.isNotEmpty()) {
          TextButton(
            onClick = onClearHistory,
            modifier = Modifier.testTag("clear_history_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = null,
              tint = BurnishedGold,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = " ${stringResource(R.string.clear_history)}",
              color = BurnishedGold,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      if (history.isEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            imageVector = Icons.Rounded.Casino,
            contentDescription = null,
            tint = MutedSage.copy(alpha = 0.6f),
            modifier = Modifier.size(48.dp),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = stringResource(R.string.no_rolls_yet),
            style = MaterialTheme.typography.titleMedium,
            color = MutedSage,
          )
        }
      } else {
        // Summary Stats Row
        val avg = history.map { it.total }.average()
        val highest = history.maxOf { it.total }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          StatTile(
            label = "Atış Sayısı",
            value = history.size.toString(),
            modifier = Modifier.weight(1f),
          )
          StatTile(
            label = "Ortalama",
            value = String.format(Locale("tr"), "%.1f", avg),
            modifier = Modifier.weight(1f),
          )
          StatTile(
            label = "En Yüksek",
            value = highest.toString(),
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Frequency Bar Chart for currently selected dice type
        val matchingValues = history.filter { it.diceType == selectedType }.flatMap { it.values }
        if (matchingValues.isNotEmpty()) {
          FaceDistributionChart(
            sides = selectedType.sides,
            values = matchingValues,
            diceLabel = selectedType.label,
          )
          Spacer(modifier = Modifier.height(12.dp))
        }

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(280.dp),
          contentPadding = PaddingValues(bottom = 20.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(history, key = { it.id }) { item ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = EmeraldSurfaceElevated,
              border = BorderStroke(
                width = 1.dp,
                color = if (item.callout != null) BurnishedGold.copy(alpha = 0.55f) else EmeraldFeltHighlight,
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "${item.values.size}×${item.diceType.label}",
                      style = MaterialTheme.typography.labelLarge,
                      color = BurnishedGold,
                    )
                    Text(
                      text = timeFormat.format(Date(item.timestampMillis)),
                      style = MaterialTheme.typography.labelSmall,
                      color = MutedSage,
                    )
                    if (item.callout != null) {
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BurnishedGold,
                      ) {
                        Text(
                          text = item.callout,
                          style = MaterialTheme.typography.labelSmall,
                          color = EmeraldDeep,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = item.values.joinToString(" + "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmIvory,
                  )
                }

                Text(
                  text = item.total.toString(),
                  style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = MaterialTheme.typography.displayLarge.fontFamily,
                  ),
                  color = BurnishedGoldLight,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = EmeraldSurfaceElevated,
    border = BorderStroke(1.dp, EmeraldFeltHighlight),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium.copy(
          fontFamily = MaterialTheme.typography.displayLarge.fontFamily,
        ),
        color = BurnishedGoldLight,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MutedSage,
      )
    }
  }
}

@Composable
private fun FaceDistributionChart(
  sides: Int,
  values: List<Int>,
  diceLabel: String,
) {
  val counts = remember(sides, values) {
    IntArray(sides) { sideIdx -> values.count { it == sideIdx + 1 } }
  }
  val maxCount = counts.maxOrNull()?.coerceAtLeast(1) ?: 1

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = EmeraldSurfaceElevated,
    border = BorderStroke(1.dp, EmeraldFeltHighlight),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
    ) {
      Text(
        text = "$diceLabel Dağılımı (${values.size} zar)",
        style = MaterialTheme.typography.labelSmall,
        color = MutedSage,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(64.dp),
      ) {
        val barSlot = size.width / sides
        val barWidth = (barSlot * 0.62f).coerceAtLeast(4f)
        val xPad = (barSlot - barWidth) * 0.5f

        for (i in 0 until sides) {
          val frac = counts[i].toFloat() / maxCount.toFloat()
          val h = (size.height - 6f) * frac
          val left = i * barSlot + xPad
          drawRoundRect(
            color = Color.White.copy(alpha = 0.08f),
            topLeft = Offset(left, 0f),
            size = Size(barWidth, size.height),
            cornerRadius = CornerRadius(4f, 4f),
          )
          if (h > 1f) {
            drawRoundRect(
              color = BurnishedGold,
              topLeft = Offset(left, size.height - h),
              size = Size(barWidth, h),
              cornerRadius = CornerRadius(4f, 4f),
            )
          }
        }
      }
    }
  }
}
