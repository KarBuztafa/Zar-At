package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.sensor.ShakeDetector
import com.example.ui.components.DiceArenaCanvas
import com.example.ui.components.DiceControlDock
import com.example.ui.components.HistoryBottomSheet
import com.example.ui.components.ResultSummaryStrip
import com.example.ui.components.TopActionBar
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyHighlight
import com.example.ui.theme.MahoganyRich
import com.example.ui.theme.WarmIvory
import kotlin.math.hypot
import kotlin.math.min

@Composable
fun DiceTableScreen(
  viewModel: DiceViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var showHistory by remember { mutableStateOf(false) }

  // 60/120fps physics & audio/haptic loop
  LaunchedEffect(Unit) {
    var lastNanos = withFrameNanos { it }
    while (true) {
      val now = withFrameNanos { it }
      val dt = (now - lastNanos) / 1_000_000_000f
      lastNanos = now
      viewModel.onAnimationFrame(dt)
    }
  }

  // Accelerometer shake-to-roll lifecycle management
  val shakeDetector = remember(context) {
    ShakeDetector(
      context = context,
      onShakeBurst = { viewModel.onShakeBurst() },
      onShakeRollTrigger = { viewModel.onShakeReleaseRoll() },
    )
  }

  DisposableEffect(lifecycleOwner, uiState.settings.shakeEnabled) {
    if (uiState.settings.shakeEnabled) {
      shakeDetector.start()
    } else {
      shakeDetector.stop()
    }
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> if (uiState.settings.shakeEnabled) shakeDetector.start()
        Lifecycle.Event.ON_PAUSE -> shakeDetector.stop()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      shakeDetector.stop()
    }
  }

  Scaffold(
    containerColor = EmeraldDeep,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(EmeraldDeep, Color(0xFF0E2219), EmeraldDeep)
          )
        )
        .padding(innerPadding),
    ) {
      val isWide = maxWidth >= 680.dp

      if (isWide) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          DiceTableArena(
            uiState = uiState,
            onTapRoll = { viewModel.rollDice() },
            onFlingRoll = { vx, vy -> viewModel.rollDice(vx, vy) },
            onToggleDieLock = { viewModel.toggleDieLock(it) },
            modifier = Modifier
              .weight(1.15f)
              .fillMaxHeight(),
          )
          Column(
            modifier = Modifier
              .weight(0.85f)
              .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            TopActionBar(
              settings = uiState.settings,
              historyCount = uiState.history.size,
              onToggleSound = viewModel::toggleSound,
              onToggleHaptics = viewModel::toggleHaptics,
              onToggleShake = viewModel::toggleShake,
              onOpenHistory = { showHistory = true },
            )
            ResultSummaryStrip(
              dice = uiState.dice,
              lastTotal = uiState.lastTotal,
              isRolling = uiState.isRolling,
              isShaking = uiState.isShaking,
              callout = uiState.callout,
              onToggleDieLock = viewModel::toggleDieLock,
            )
            DiceControlDock(
              settings = uiState.settings,
              isRolling = uiState.isRolling,
              isShaking = uiState.isShaking,
              onSelectType = viewModel::selectDiceType,
              onSetCount = viewModel::setDiceCount,
              onSelectMaterial = viewModel::selectMaterial,
              onApplyPreset = viewModel::applyPreset,
              onShakingChanged = viewModel::setShaking,
              onRoll = { viewModel.rollDice() },
            )
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TopActionBar(
            settings = uiState.settings,
            historyCount = uiState.history.size,
            onToggleSound = viewModel::toggleSound,
            onToggleHaptics = viewModel::toggleHaptics,
            onToggleShake = viewModel::toggleShake,
            onOpenHistory = { showHistory = true },
          )

          ResultSummaryStrip(
            dice = uiState.dice,
            lastTotal = uiState.lastTotal,
            isRolling = uiState.isRolling,
            isShaking = uiState.isShaking,
            callout = uiState.callout,
            onToggleDieLock = viewModel::toggleDieLock,
          )

          DiceTableArena(
            uiState = uiState,
            onTapRoll = { viewModel.rollDice() },
            onFlingRoll = { vx, vy -> viewModel.rollDice(vx, vy) },
            onToggleDieLock = { viewModel.toggleDieLock(it) },
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          )

          DiceControlDock(
            settings = uiState.settings,
            isRolling = uiState.isRolling,
            isShaking = uiState.isShaking,
            onSelectType = viewModel::selectDiceType,
            onSetCount = viewModel::setDiceCount,
            onSelectMaterial = viewModel::selectMaterial,
            onApplyPreset = viewModel::applyPreset,
            onShakingChanged = viewModel::setShaking,
            onRoll = { viewModel.rollDice() },
          )
        }
      }
    }

    if (showHistory) {
      HistoryBottomSheet(
        history = uiState.history,
        selectedType = uiState.settings.selectedType,
        onClearHistory = viewModel::clearHistory,
        onDismiss = { showHistory = false },
      )
    }
  }
}

@Composable
private fun DiceTableArena(
  uiState: DiceUiState,
  onTapRoll: () -> Unit,
  onFlingRoll: (Float, Float) -> Unit,
  onToggleDieLock: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var arenaSize by remember { mutableStateOf(IntSize.Zero) }
  val latestDice by androidx.compose.runtime.rememberUpdatedState(uiState.dice)
  val latestRolling by androidx.compose.runtime.rememberUpdatedState(uiState.isRolling)

  // Mahogany wooden tray frame with brass inlay and felt tabletop
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(28.dp))
      .background(
        Brush.linearGradient(
          listOf(MahoganyHighlight, MahoganyRich, MahoganyDark)
        )
      )
      .border(
        width = 1.5.dp,
        brush = Brush.linearGradient(listOf(BurnishedGold, BurnishedGoldDark)),
        shape = RoundedCornerShape(28.dp),
      )
      .padding(10.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clip(RoundedCornerShape(20.dp))
        .border(
          width = 1.dp,
          color = BurnishedGold.copy(alpha = 0.35f),
          shape = RoundedCornerShape(20.dp),
        )
        .onSizeChanged { arenaSize = it }
        .pointerInput(Unit) {
          detectTapGestures { tapOffset ->
            if (!latestRolling && arenaSize.width > 0 && arenaSize.height > 0) {
              val w = arenaSize.width.toFloat()
              val h = arenaSize.height.toFloat()
              val halfW = w * 0.44f
              val halfH = h * 0.44f
              val hitRadius = min(w, h) * 0.16f

              val hitDie = latestDice.firstOrNull { die ->
                val dx = (w * 0.5f + die.x * halfW) - tapOffset.x
                val dy = (h * 0.5f + die.y * halfH) - tapOffset.y
                hypot(dx, dy) <= hitRadius
              }
              if (hitDie != null) {
                onToggleDieLock(hitDie.id)
              } else {
                onTapRoll()
              }
            } else {
              onTapRoll()
            }
          }
        }
        .pointerInput(Unit) {
          val tracker = VelocityTracker()
          detectDragGestures(
            onDragStart = {
              tracker.resetTracking()
            },
            onDrag = { change, _ ->
              change.consume()
              tracker.addPosition(change.uptimeMillis, change.position)
            },
            onDragEnd = {
              val vel = tracker.calculateVelocity()
              val normVx = (vel.x / 950f).coerceIn(-2.8f, 2.8f)
              val normVy = (vel.y / 950f).coerceIn(-2.8f, 2.8f)
              if (hypot(normVx, normVy) > 0.35f) {
                onFlingRoll(normVx, normVy)
              } else {
                onTapRoll()
              }
            },
          )
        }
        .testTag("dice_arena"),
    ) {
      // Woven emerald felt texture
      Image(
        painter = painterResource(id = R.drawable.img_felt_table_1796730414052),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )

      // Subtle inner rail shadow vignette
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = listOf(
                Color.Transparent,
                Color.Black.copy(alpha = 0.36f),
              ),
            )
          ),
      )

      // 3D Projected Dice & Physics Effects Canvas
      DiceArenaCanvas(
        dice = uiState.dice,
        ripples = uiState.ripples,
        material = uiState.settings.selectedMaterial,
        highlightGold = BurnishedGold,
        modifier = Modifier.fillMaxSize(),
      )

      // Bottom subtle hint pill when idle
      if (!uiState.isRolling && !uiState.isShaking) {
        Surface(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 10.dp),
          shape = RoundedCornerShape(999.dp),
          color = EmeraldDeep.copy(alpha = 0.62f),
          border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.28f)),
        ) {
          Text(
            text = stringResource(R.string.tap_or_swipe_hint),
            style = MaterialTheme.typography.labelSmall,
            color = WarmIvory.copy(alpha = 0.78f),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }
    }
  }
}
