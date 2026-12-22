package com.example.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.GamePhase
import com.example.game.HapticCue
import com.example.game.StrideViewModel
import com.example.game.renderStrideWorld
import kotlin.math.abs

@Composable
fun StrideGameScreen(viewModel: StrideViewModel) {
  val hud by viewModel.hud.collectAsStateWithLifecycle()
  val view = LocalView.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val density = LocalDensity.current
  val swipeThresholdPx = with(density) { 14.dp.toPx() }

  // Crisp hardware haptic cues
  LaunchedEffect(viewModel) {
    viewModel.haptics.collect { cue ->
      val constant = when (cue) {
        HapticCue.LIGHT -> HapticFeedbackConstants.CLOCK_TICK
        HapticCue.MEDIUM -> HapticFeedbackConstants.VIRTUAL_KEY
        HapticCue.HEAVY -> HapticFeedbackConstants.LONG_PRESS
      }
      view.performHapticFeedback(constant)
    }
  }

  // Smooth 60/120Hz frame loop synchronized to vsync with light jitter smoothing
  LaunchedEffect(viewModel) {
    var lastFrameNanos = 0L
    var smoothedDt = 1f / 60f
    while (true) {
      withFrameNanos { now ->
        if (lastFrameNanos != 0L) {
          val rawDt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
          smoothedDt = smoothedDt * 0.35f + rawDt * 0.65f
          viewModel.onFrame(now, smoothedDt)
        }
        lastFrameNanos = now
      }
    }
  }

  // Auto-pause if app goes to background mid-run
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE && viewModel.engine.phase == GamePhase.RUNNING) {
        viewModel.pause()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Clean Back navigation for shop, ranks, and in-game states
  BackHandler(enabled = hud.isSkinShopOpen || hud.isRanksOpen || hud.phase != GamePhase.MENU) {
    when {
      hud.isRanksOpen -> viewModel.closeRanks()
      hud.isSkinShopOpen -> viewModel.closeSkinShop()
      hud.phase == GamePhase.RUNNING -> viewModel.pause()
      hud.phase == GamePhase.PAUSED -> viewModel.resume()
      hud.phase == GamePhase.GAME_OVER -> viewModel.returnToMenu()
      else -> Unit
    }
  }

  val lastTapTimeMs = remember { longArrayOf(0L) }

  Box(modifier = Modifier.fillMaxSize()) {
    // Generated sunset coastal skyway backdrop anchoring the horizon vanishing point
    Image(
      painter = painterResource(id = R.drawable.img_skyway_backdrop),
      contentDescription = stringResource(R.string.cd_backdrop),
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop,
    )

    // Full-screen live 3D-perspective Canvas + ultra-responsive touch layer
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(hud.phase, swipeThresholdPx) {
          if (hud.phase != GamePhase.RUNNING) return@pointerInput
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
            val startPos = down.position
            var totalDx = 0f
            var totalDy = 0f
            var triggeredHorizontal = false
            var triggeredVertical = false
            var prevPos = startPos

            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Main)
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              if (!change.pressed) {
                // Quick tap (no drag): direct lane steering + double-tap superpower Burst!
                if (!triggeredHorizontal && !triggeredVertical) {
                  val nowMs = System.currentTimeMillis()
                  if (nowMs - lastTapTimeMs[0] in 40L..290L && viewModel.engine.burstCharge >= 1f) {
                    viewModel.onBurst()
                    lastTapTimeMs[0] = 0L
                  } else {
                    lastTapTimeMs[0] = nowMs
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val tapLane = when {
                      startPos.x < width * 0.34f -> -1
                      startPos.x > width * 0.66f -> 1
                      else -> 0
                    }
                    viewModel.onLaneTap(tapLane)
                  }
                }
                break
              }

              val stepDx = change.position.x - prevPos.x
              val stepDy = change.position.y - prevPos.y
              prevPos = change.position
              totalDx += stepDx
              totalDy += stepDy

              // Strictly one side move per swipe gesture (lift finger before swiping again)
              if (!triggeredHorizontal && abs(totalDx) >= swipeThresholdPx && abs(totalDx) >= abs(totalDy) * 0.78f) {
                if (totalDx > 0f) viewModel.onSwipeRight() else viewModel.onSwipeLeft()
                triggeredHorizontal = true
                totalDx = 0f
                totalDy = 0f
                change.consume()
              } else if (!triggeredVertical && abs(totalDy) >= swipeThresholdPx * 0.95f &&
                abs(totalDy) > abs(totalDx) * 1.08f
              ) {
                if (totalDy < 0f) viewModel.onSwipeUp() else viewModel.onSwipeDown()
                triggeredVertical = true
                totalDy = 0f
                totalDx = 0f
                change.consume()
              }
            }
          }
        },
    ) {
      // Read frame tick so ONLY the draw phase updates at 60/120Hz
      @Suppress("UNUSED_EXPRESSION")
      viewModel.renderFrameTick.longValue
      renderStrideWorld(viewModel.engine)
    }

    // State-driven minimal UI overlays
    when (hud.phase) {
      GamePhase.MENU -> StartOverlay(
        hud = hud,
        onSelectPower = viewModel::selectStartingPower,
        onStart = viewModel::startRun,
        onOpenSkins = viewModel::openSkinShop,
        onOpenRanks = viewModel::openRanks,
        onToggleSound = viewModel::toggleSound,
      )
      GamePhase.RUNNING -> RunningHudOverlay(
        hud = hud,
        onPause = viewModel::pause,
        onToggleSound = viewModel::toggleSound,
        onBurst = viewModel::onBurst,
      )
      GamePhase.PAUSED -> PauseOverlay(
        hud = hud,
        onResume = viewModel::resume,
        onRestart = viewModel::startRun,
        onMenu = viewModel::returnToMenu,
        onToggleSound = viewModel::toggleSound,
        onToggleHaptics = viewModel::toggleHaptics,
      )
      GamePhase.GAME_OVER -> GameOverOverlay(
        hud = hud,
        onSelectPower = viewModel::selectStartingPower,
        onOpenSkins = viewModel::openSkinShop,
        onOpenRanks = viewModel::openRanks,
        onPlayAgain = viewModel::startRun,
        onMenu = viewModel::returnToMenu,
      )
    }

    if (hud.isSkinShopOpen) {
      SkinShopOverlay(
        hud = hud,
        onBuyOrEquip = viewModel::buyOrEquipSkin,
        onClose = viewModel::closeSkinShop,
      )
    }

    if (hud.isRanksOpen) {
      RanksOverlay(
        hud = hud,
        onClaimReward = viewModel::claimRankReward,
        onClose = viewModel::closeRanks,
      )
    }
  }
}
