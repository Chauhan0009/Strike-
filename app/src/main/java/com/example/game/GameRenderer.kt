package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.DroneViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HazardCoral
import com.example.ui.theme.HazardCrimson
import com.example.ui.theme.HazardSteel
import com.example.ui.theme.HazardSteelLight
import com.example.ui.theme.MagnetViolet
import com.example.ui.theme.OmniGold
import com.example.ui.theme.OverheadAmber
import com.example.ui.theme.PlasmaMint
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TrackDeckDark
import com.example.ui.theme.TrackDeckLight
import com.example.ui.theme.TrackLaneLine
import com.example.ui.theme.TrackRailCyan
import com.example.ui.theme.TrackRailGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val FOCAL = 11.2f
private const val MAX_RENDER_Z = 108f

private data class Projected(var x: Float = 0f, var y: Float = 0f, var scale: Float = 1f)

// Reusable scratch buffers to keep 60/120Hz Canvas draws completely GC-smooth
private val deckPathScratch = Path()
private val bandPathScratch = Path()
private val activeLanePathScratch = Path()
private val torsoPathScratch = Path()
private val wingLeftScratch = Path()
private val wingRightScratch = Path()

// Reusable depth-sort parallel arrays: type (0=obs, 1=coin, 2=pickup)
private const val MAX_SORT_ITEMS = 256
private val sortZ = FloatArray(MAX_SORT_ITEMS)
private val sortType = IntArray(MAX_SORT_ITEMS)
private val sortIdx = IntArray(MAX_SORT_ITEMS)

private val calloutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
  textAlign = Paint.Align.CENTER
  typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
  setShadowLayer(8f, 0f, 3f, android.graphics.Color.argb(180, 0, 0, 0))
}

/**
 * Pure Jetpack Compose Canvas 3D-perspective renderer for Stride.
 * Uses DrawScope dimensions dynamically so phones, foldables, and tablets render cleanly.
 */
fun DrawScope.renderStrideWorld(engine: StrideEngine) {
  val w = size.width
  val h = size.height
  if (w <= 0f || h <= 0f) return

  // Compute subtle camera shake + dynamic banking horizon sway on lane snaps
  val shakeAmp = engine.screenShake * w * 0.014f
  val shakeX = if (shakeAmp > 0.2f) sin(engine.elapsedRunTime * 91f) * shakeAmp else 0f
  val shakeY = if (shakeAmp > 0.2f) cos(engine.elapsedRunTime * 77f) * shakeAmp else 0f
  val bankOffsetX = -engine.runnerTilt * w * 0.015f

  val horizonY = h * 0.43f + shakeY
  val trackNearY = h * 0.96f + shakeY
  val centerX = w * 0.5f + shakeX + bankOffsetX
  // Scale track width cleanly for both portrait phones and wide tablets
  val nearHalfWidth = (w * 0.47f).coerceAtMost(h * 0.34f)
  val laneUnit = nearHalfWidth / 1.5f // each lane = 1.0 unit; rails at ±1.5f
  val runnerScreenY = h * 0.785f + shakeY
  val heightUnit = (h * 0.095f).coerceAtMost(w * 0.16f)

  fun project(worldX: Float, worldY: Float, worldZ: Float): Projected {
    val safeZ = worldZ.coerceAtLeast(-2.5f)
    val depthFactor = FOCAL / (safeZ + FOCAL + 3.2f)
    // Slight perspective curve from runner plane to horizon
    val t = depthFactor.coerceIn(0f, 1.35f)
    val sx = centerX + worldX * laneUnit * (t * 1.18f)
    val sy = horizonY + (runnerScreenY - horizonY) * (t * 1.18f) - worldY * heightUnit * t
    return Projected(sx, sy, t)
  }

  // 1. Subtle horizon glow vignette blending our sunset skyway image into the deck
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(
        Color(0x3308152B),
        Color(0x18153057),
        Color(0x88101C32),
        Color(0xEE0B1426),
      ),
      startY = 0f,
      endY = h,
    ),
  )

  // Glowing solar atmospheric mist right at the horizon vanishing point
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(
        Color(0x55FFD166),
        Color(0x22FF8844),
        Color.Transparent,
      ),
      center = Offset(centerX, horizonY),
      radius = w * 0.42f,
    ),
    center = Offset(centerX, horizonY),
    radius = w * 0.42f,
  )

  // 2. Straight-line 3-lane perspective highway deck
  drawTrackDeck(
    engine = engine,
    centerX = centerX,
    horizonY = horizonY,
    trackNearY = trackNearY,
    nearHalfWidth = nearHalfWidth,
    project = ::project,
  )

  // 3. Sweeping perspective side pylons for rich speed sensation
  drawSidePylons(
    engine = engine,
    project = ::project,
  )

  // 4. Zero-allocation depth-sorted world entities (back-to-front painter's algorithm)
  var sortCount = 0
  val obsList = engine.obstacles
  for (i in obsList.indices) {
    val obs = obsList[i]
    if (obs.z in -3f..MAX_RENDER_Z && sortCount < MAX_SORT_ITEMS) {
      sortZ[sortCount] = obs.z
      sortType[sortCount] = 0
      sortIdx[sortCount] = i
      sortCount++
    }
  }
  val coinList = engine.coins
  for (i in coinList.indices) {
    val coin = coinList[i]
    if (!coin.collected && coin.z in -2.5f..MAX_RENDER_Z && sortCount < MAX_SORT_ITEMS) {
      sortZ[sortCount] = coin.z
      sortType[sortCount] = 1
      sortIdx[sortCount] = i
      sortCount++
    }
  }
  val pickupList = engine.powerUps
  for (i in pickupList.indices) {
    val pickup = pickupList[i]
    if (!pickup.collected && pickup.z in -2.5f..MAX_RENDER_Z && sortCount < MAX_SORT_ITEMS) {
      sortZ[sortCount] = pickup.z
      sortType[sortCount] = 2
      sortIdx[sortCount] = i
      sortCount++
    }
  }

  // Fast insertion sort descending by z (nearly sorted every frame, zero allocations!)
  for (i in 1 until sortCount) {
    val keyZ = sortZ[i]
    val keyT = sortType[i]
    val keyI = sortIdx[i]
    var j = i - 1
    while (j >= 0 && sortZ[j] < keyZ) {
      sortZ[j + 1] = sortZ[j]
      sortType[j + 1] = sortType[j]
      sortIdx[j + 1] = sortIdx[j]
      j--
    }
    sortZ[j + 1] = keyZ
    sortType[j + 1] = keyT
    sortIdx[j + 1] = keyI
  }

  for (i in 0 until sortCount) {
    when (sortType[i]) {
      0 -> drawObstacle(obsList[sortIdx[i]], engine.elapsedRunTime, ::project, laneUnit, heightUnit)
      1 -> drawCoin(coinList[sortIdx[i]], ::project, laneUnit)
      2 -> drawPowerUpPickup(pickupList[sortIdx[i]], engine.elapsedRunTime, ::project, laneUnit)
    }
  }

  // 5. Afterimages (Hyper Surge / Phase Cloak / snappy lane switches)
  engine.afterimages.forEach { img ->
    val p = project(img.laneX, img.height, 0f)
    val alpha = (img.life / img.maxLife).coerceIn(0f, 1f) * 0.36f
    drawRunnerBody(
      baseX = p.x,
      baseY = p.y,
      scale = p.scale * 1.15f,
      tilt = img.tilt,
      stride = engine.strideCycle - 0.5f,
      slideAmount = img.slideAmount,
      squash = 0f,
      alpha = alpha,
      bodyColor = img.color,
      accentColor = Color.White,
      isShadowOnly = false,
      heightUnit = heightUnit,
    )
  }

  // 6. Player runner + active superpower VFX
  val runnerP = project(engine.runnerLaneX, engine.runnerHeight, 0f)
  val shadowP = project(engine.runnerLaneX, 0f, 0f)
  val shadowScale = (1f - engine.runnerHeight * 0.22f).coerceIn(0.32f, 1f)

  // Contact shadow
  drawOval(
    color = Color(0x88040914),
    topLeft = Offset(
      shadowP.x - laneUnit * 0.36f * shadowScale,
      shadowP.y - laneUnit * 0.08f * shadowScale,
    ),
    size = Size(
      laneUnit * 0.72f * shadowScale,
      laneUnit * 0.16f * shadowScale,
    ),
  )

  val slideAmount = if (engine.isSliding) 1f else 0f
  val runnerAlpha = if (engine.phase == GamePhase.GAME_OVER) 0.52f else 1f
  val skin = engine.selectedSkin
  val primaryBody = when {
    engine.isSurgeActive -> SolarAmber
    engine.isPhaseActive -> PlasmaMint
    else -> skin.bodyColor
  }
  val accentTrim = when {
    engine.isSurgeActive -> Color(0xFFFF5E5B)
    engine.isPhaseActive -> Color(0xFFE0FFF4)
    engine.isMagnetActive -> MagnetViolet
    else -> skin.accentColor
  }

  // Sky Jet wings behind runner
  if (engine.isSkyJetActive) {
    drawSkyJetWings(runnerP.x, runnerP.y - heightUnit * 1.15f, runnerP.scale, engine.elapsedRunTime, laneUnit)
  }

  // Magnet pulsing radar rings
  if (engine.isMagnetActive) {
    val pulse = (engine.elapsedRunTime * 2.2f) % 1f
    val ringR = laneUnit * (0.45f + pulse * 1.15f)
    drawCircle(
      color = MagnetViolet.copy(alpha = (1f - pulse) * 0.58f),
      radius = ringR,
      center = Offset(runnerP.x, runnerP.y - heightUnit * 0.9f),
      style = Stroke(width = 4.5f),
    )
    val pulse2 = (pulse + 0.5f) % 1f
    drawCircle(
      color = MagnetViolet.copy(alpha = (1f - pulse2) * 0.42f),
      radius = laneUnit * (0.45f + pulse2 * 1.15f),
      center = Offset(runnerP.x, runnerP.y - heightUnit * 0.9f),
      style = Stroke(width = 3f),
    )
  }

  // Runner figure
  drawRunnerBody(
    baseX = runnerP.x,
    baseY = runnerP.y,
    scale = runnerP.scale * 1.16f,
    tilt = engine.runnerTilt,
    stride = engine.strideCycle,
    slideAmount = slideAmount,
    squash = engine.landingSquash,
    alpha = runnerAlpha,
    bodyColor = primaryBody,
    accentColor = accentTrim,
    isShadowOnly = false,
    heightUnit = heightUnit,
  )

  // Hyper Surge rocket flare around feet/shoulders
  if (engine.isSurgeActive) {
    val flareAlpha = 0.65f + sin(engine.elapsedRunTime * 38f) * 0.2f
    drawOval(
      brush = Brush.radialGradient(
        colors = listOf(
          OmniGold.copy(alpha = flareAlpha),
          SolarAmber.copy(alpha = flareAlpha * 0.55f),
          Color.Transparent,
        ),
      ),
      topLeft = Offset(runnerP.x - laneUnit * 0.48f, runnerP.y - heightUnit * 1.8f),
      size = Size(laneUnit * 0.96f, heightUnit * 2.1f),
    )
  }

  // Super Leap glowing lift ring beneath feet
  if (engine.isLeapActive) {
    val liftPulse = 0.85f + sin(engine.elapsedRunTime * 11f) * 0.15f
    drawOval(
      color = ElectricCyan.copy(alpha = 0.72f * liftPulse),
      topLeft = Offset(runnerP.x - laneUnit * 0.42f, runnerP.y - heightUnit * 0.1f),
      size = Size(laneUnit * 0.84f, heightUnit * 0.2f),
      style = Stroke(width = 3.5f),
    )
  }

  // Focus Slow-Mo subtle time-control halo ring behind runner
  if (engine.isPhaseActive) {
    val focusR = laneUnit * (0.58f + sin(engine.elapsedRunTime * 4f) * 0.05f)
    val fc = Offset(runnerP.x, runnerP.y - heightUnit * (if (engine.isSliding) 0.55f else 0.92f))
    drawCircle(
      color = PlasmaMint.copy(alpha = 0.42f),
      radius = focusR,
      center = fc,
      style = Stroke(width = 2.8f),
    )
  }

  // 7. Kinetic speed lines along screen edges (intensify during Hyper Surge & high speed)
  val speedNorm = ((engine.currentSpeed - StrideEngine.BASE_SPEED) / (StrideEngine.MAX_SPEED - StrideEngine.BASE_SPEED))
    .coerceIn(0f, 1.3f)
  if (engine.phase == GamePhase.RUNNING && (speedNorm > 0.2f || engine.isSurgeActive)) {
    drawSpeedLines(
      centerX = centerX,
      horizonY = horizonY,
      w = w,
      h = h,
      scroll = engine.worldScroll,
      intensity = if (engine.isSurgeActive) 1f else speedNorm * 0.75f,
      color = if (engine.isSurgeActive) OmniGold else Color.White,
    )
  }

  // 8. Particles & shockwave rings
  engine.particles.forEach { p ->
    val ratio = (p.life / p.maxLife).coerceIn(0f, 1f)
    val px = centerX + p.x * w
    val py = runnerScreenY + p.y * h
    if (p.isRing) {
      drawCircle(
        color = p.color.copy(alpha = ratio * 0.78f),
        radius = p.size * w * 0.55f,
        center = Offset(px, py - heightUnit * 0.5f),
        style = Stroke(width = (10f * ratio).coerceAtLeast(1.5f)),
      )
    } else {
      drawCircle(
        color = p.color.copy(alpha = ratio),
        radius = p.size * (0.4f + ratio * 0.6f),
        center = Offset(px, py),
      )
    }
  }

  // 9. Floating crisp score/dodge callouts
  engine.callouts.forEach { c ->
    val ratio = (c.life / c.maxLife).coerceIn(0f, 1f)
    calloutPaint.textSize = (w * 0.046f).coerceIn(28f, 44f)
    calloutPaint.color = c.color.copy(alpha = ratio).toArgb()
    drawContext.canvas.nativeCanvas.drawText(
      c.text,
      centerX + c.screenXBias * w,
      runnerScreenY + c.screenYBias * h,
      calloutPaint,
    )
  }

  // 10. Impact / Surge screen edge flash
  if (engine.hitFlashAlpha > 0.01f) {
    drawRect(
      color = (if (engine.phase == GamePhase.GAME_OVER) HazardCoral else ElectricCyan)
        .copy(alpha = engine.hitFlashAlpha * 0.5f),
    )
  }
}

private fun DrawScope.drawTrackDeck(
  engine: StrideEngine,
  centerX: Float,
  horizonY: Float,
  trackNearY: Float,
  nearHalfWidth: Float,
  project: (Float, Float, Float) -> Projected,
) {
  val farHalfWidth = nearHalfWidth * 0.075f

  // Main deck silhouette trapezoid (reusable Path)
  deckPathScratch.reset()
  deckPathScratch.moveTo(centerX - farHalfWidth, horizonY)
  deckPathScratch.lineTo(centerX + farHalfWidth, horizonY)
  deckPathScratch.lineTo(centerX + nearHalfWidth * 1.12f, trackNearY + 40f)
  deckPathScratch.lineTo(centerX - nearHalfWidth * 1.12f, trackNearY + 40f)
  deckPathScratch.close()
  drawPath(
    path = deckPathScratch,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFF1D2E4D), TrackDeckDark, Color(0xFF0A1120)),
      startY = horizonY,
      endY = trackNearY,
    ),
  )

  // Alternating perspective deck bands creating smooth forward motion
  val bandSpacing = 6.5f
  val scrollOffset = engine.worldScroll % (bandSpacing * 2f)
  var z = -2f + (bandSpacing * 2f - scrollOffset)
  var index = 0
  while (z < MAX_RENDER_Z) {
    val zNext = (z + bandSpacing).coerceAtMost(MAX_RENDER_Z)
    if (zNext > z && index % 2 == 0) {
      val fl = project(-1.5f, 0f, zNext)
      val fr = project(1.5f, 0f, zNext)
      val nr = project(1.5f, 0f, z)
      val nl = project(-1.5f, 0f, z)
      bandPathScratch.reset()
      bandPathScratch.moveTo(fl.x, fl.y)
      bandPathScratch.lineTo(fr.x, fr.y)
      bandPathScratch.lineTo(nr.x, nr.y)
      bandPathScratch.lineTo(nl.x, nl.y)
      bandPathScratch.close()
      val fade = (1f - (z / MAX_RENDER_Z)).coerceIn(0f, 1f)
      drawPath(bandPathScratch, color = TrackDeckLight.copy(alpha = 0.52f * fade))
    }
    z += bandSpacing
    index++
  }

  // Subtle active-lane highlight ribbon straight ahead for crisp spatial awareness
  val laneHighlightColor = when {
    engine.isSurgeActive -> SolarAmber.copy(alpha = 0.16f)
    engine.isPhaseActive -> PlasmaMint.copy(alpha = 0.14f)
    else -> ElectricCyan.copy(alpha = 0.10f)
  }
  val activeL = engine.runnerLaneX - 0.48f
  val activeR = engine.runnerLaneX + 0.48f
  val alFarL = project(activeL, 0f, 65f)
  val alFarR = project(activeR, 0f, 65f)
  val alNearR = project(activeR, 0f, -2.2f)
  val alNearL = project(activeL, 0f, -2.2f)
  activeLanePathScratch.reset()
  activeLanePathScratch.moveTo(alFarL.x, alFarL.y)
  activeLanePathScratch.lineTo(alFarR.x, alFarR.y)
  activeLanePathScratch.lineTo(alNearR.x, alNearR.y)
  activeLanePathScratch.lineTo(alNearL.x, alNearL.y)
  activeLanePathScratch.close()
  drawPath(
    path = activeLanePathScratch,
    brush = Brush.verticalGradient(
      colors = listOf(Color.Transparent, laneHighlightColor),
      startY = horizonY,
      endY = trackNearY,
    ),
  )

  // Glowing scrolling chevrons on the active deck centerline
  val chevStep = 14f
  val chevOffset = engine.worldScroll % chevStep
  var cz = chevStep - chevOffset
  while (cz < 80f) {
    val tip = project(engine.runnerLaneX, 0.02f, cz + 1.5f)
    val left = project(engine.runnerLaneX - 0.24f, 0.02f, cz)
    val right = project(engine.runnerLaneX + 0.24f, 0.02f, cz)
    val fade = (1f - cz / 80f).coerceIn(0f, 1f)
    drawLine(
      color = (if (engine.isSurgeActive) SolarAmber else ElectricCyan).copy(alpha = fade * 0.24f),
      start = Offset(left.x, left.y),
      end = Offset(tip.x, tip.y),
      strokeWidth = (tip.scale * 4f).coerceAtLeast(1.2f),
      cap = StrokeCap.Round,
    )
    drawLine(
      color = (if (engine.isSurgeActive) SolarAmber else ElectricCyan).copy(alpha = fade * 0.24f),
      start = Offset(right.x, right.y),
      end = Offset(tip.x, tip.y),
      strokeWidth = (tip.scale * 4f).coerceAtLeast(1.2f),
      cap = StrokeCap.Round,
    )
    cz += chevStep
  }

  // Crisp lane dividers between lanes (-0.5f and +0.5f)
  val dashLen = 4.2f
  val dashGap = 4.2f
  val dashPeriod = dashLen + dashGap
  val dashOff = engine.worldScroll % dashPeriod
  for (laneDiv in listOf(-0.5f, 0.5f)) {
    var dz = -2f + (dashPeriod - dashOff)
    while (dz < MAX_RENDER_Z) {
      val p1 = project(laneDiv, 0f, dz)
      val p2 = project(laneDiv, 0f, (dz + dashLen).coerceAtMost(MAX_RENDER_Z))
      val fade = (1f - dz / MAX_RENDER_Z).coerceIn(0f, 1f)
      drawLine(
        color = TrackLaneLine.copy(alpha = 0.72f * fade),
        start = Offset(p1.x, p1.y),
        end = Offset(p2.x, p2.y),
        strokeWidth = (p1.scale * 4.2f).coerceAtLeast(1f),
        cap = StrokeCap.Round,
      )
      dz += dashPeriod
    }
  }

  // Luminous outer safety rails
  val railColor = if (engine.isSurgeActive) TrackRailGold else TrackRailCyan
  for (side in listOf(-1.52f, 1.52f)) {
    val farRail = project(side, 0f, MAX_RENDER_Z)
    val nearRail = project(side, 0f, -2.2f)
    drawLine(
      color = railColor.copy(alpha = 0.3f),
      start = Offset(farRail.x, farRail.y),
      end = Offset(nearRail.x, nearRail.y),
      strokeWidth = 14f,
    )
    drawLine(
      color = railColor.copy(alpha = 0.92f),
      start = Offset(farRail.x, farRail.y),
      end = Offset(nearRail.x, nearRail.y),
      strokeWidth = 4.2f,
    )
  }
}

private fun DrawScope.drawSidePylons(
  engine: StrideEngine,
  project: (Float, Float, Float) -> Projected,
) {
  val spacing = 18f
  val offset = engine.worldScroll % spacing
  var z = spacing - offset
  while (z < MAX_RENDER_Z) {
    val fade = (1f - z / MAX_RENDER_Z).coerceIn(0f, 1f)
    for (side in listOf(-1.82f, 1.82f)) {
      val base = project(side, 0f, z)
      val top = project(side * 0.96f, 2.75f, z)
      drawLine(
        color = Color(0xFF284168).copy(alpha = fade * 0.85f),
        start = Offset(base.x, base.y),
        end = Offset(top.x, top.y),
        strokeWidth = (base.scale * 8f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
      )
      drawCircle(
        color = (if (engine.isSurgeActive) SolarAmber else ElectricCyan).copy(alpha = fade * 0.95f),
        radius = (base.scale * 6.5f).coerceAtLeast(1.8f),
        center = Offset(top.x, top.y),
      )
    }
    z += spacing
  }
}

private fun DrawScope.drawObstacle(
  obs: Obstacle,
  time: Float,
  project: (Float, Float, Float) -> Projected,
  laneUnit: Float,
  heightUnit: Float,
) {
  val alpha = if (obs.phasedThrough) obs.passAlpha.coerceAtMost(0.42f) else obs.passAlpha
  if (alpha <= 0.02f) return

  val pBase = project(obs.laneX, 0f, obs.z)
  val objW = laneUnit * 0.84f * pBase.scale * 1.16f

  // Contact shadow
  drawOval(
    color = Color(0x70040914).copy(alpha = alpha * 0.65f),
    topLeft = Offset(pBase.x - objW * 0.55f, pBase.y - objW * 0.08f),
    size = Size(objW * 1.1f, objW * 0.16f),
  )

  when (obs.kind) {
    ObstacleKind.LOW_BARRIER -> {
      val hBar = heightUnit * 0.95f * pBase.scale * 1.12f
      val left = pBase.x - objW * 0.5f
      val top = pBase.y - hBar
      // Barrier steel body
      drawRoundRect(
        color = HazardSteel.copy(alpha = alpha),
        topLeft = Offset(left, top),
        size = Size(objW, hBar),
        cornerRadius = CornerRadius(objW * 0.08f),
      )
      // Top glowing coral hazard bar (signals JUMP!)
      drawRoundRect(
        color = HazardCoral.copy(alpha = alpha),
        topLeft = Offset(left - objW * 0.04f, top),
        size = Size(objW * 1.08f, hBar * 0.30f),
        cornerRadius = CornerRadius(objW * 0.07f),
      )
      // Crisp bright upward chevron hint
      val cx = pBase.x
      val cy = top + hBar * 0.66f
      val ch = hBar * 0.18f
      drawLine(
        color = Color(0xFFFFB7A3).copy(alpha = alpha * 0.92f),
        start = Offset(cx - objW * 0.16f, cy + ch),
        end = Offset(cx, cy - ch * 0.5f),
        strokeWidth = (pBase.scale * 4f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color(0xFFFFB7A3).copy(alpha = alpha * 0.92f),
        start = Offset(cx + objW * 0.16f, cy + ch),
        end = Offset(cx, cy - ch * 0.5f),
        strokeWidth = (pBase.scale * 4f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
      )
    }

    ObstacleKind.OVERHEAD_BEAM -> {
      val pTop = project(obs.laneX, 2.35f, obs.z)
      val totalH = (pBase.y - pTop.y).coerceAtLeast(10f)
      val beamH = totalH * 0.42f
      val pillarW = objW * 0.13f
      val left = pBase.x - objW * 0.5f
      val right = pBase.x + objW * 0.5f

      // Side gantry legs leaving a super clear gap underneath (= SLIDE!)
      drawRect(
        color = HazardSteelLight.copy(alpha = alpha),
        topLeft = Offset(left, pTop.y),
        size = Size(pillarW, totalH),
      )
      drawRect(
        color = HazardSteelLight.copy(alpha = alpha),
        topLeft = Offset(right - pillarW, pTop.y),
        size = Size(pillarW, totalH),
      )
      // Overhead cross-beam
      drawRoundRect(
        color = HazardSteel.copy(alpha = alpha),
        topLeft = Offset(left - objW * 0.04f, pTop.y),
        size = Size(objW * 1.08f, beamH),
        cornerRadius = CornerRadius(objW * 0.08f),
      )
      // Glowing amber bottom lip pulsing gently
      val glow = 0.8f + sin(time * 9f + obs.id) * 0.2f
      drawRoundRect(
        color = OverheadAmber.copy(alpha = alpha * glow),
        topLeft = Offset(left - objW * 0.04f, pTop.y + beamH * 0.68f),
        size = Size(objW * 1.08f, beamH * 0.34f),
        cornerRadius = CornerRadius(objW * 0.06f),
      )
      // Downward chevron on beam signaling SLIDE UNDER
      val cx = pBase.x
      val cy = pTop.y + beamH * 0.36f
      val ch = beamH * 0.22f
      drawLine(
        color = Color(0xFFFFE5B0).copy(alpha = alpha),
        start = Offset(cx - objW * 0.16f, cy - ch * 0.5f),
        end = Offset(cx, cy + ch),
        strokeWidth = (pBase.scale * 4f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color(0xFFFFE5B0).copy(alpha = alpha),
        start = Offset(cx + objW * 0.16f, cy - ch * 0.5f),
        end = Offset(cx, cy + ch),
        strokeWidth = (pBase.scale * 4f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
      )
    }

    ObstacleKind.FULL_WALL -> {
      val wallH = heightUnit * 2.25f * pBase.scale * 1.12f
      val left = pBase.x - objW * 0.5f
      val top = pBase.y - wallH
      drawRoundRect(
        brush = Brush.verticalGradient(
          colors = listOf(Color(0xFF42597E).copy(alpha = alpha), Color(0xFF1D2B42).copy(alpha = alpha)),
          startY = top,
          endY = pBase.y,
        ),
        topLeft = Offset(left, top),
        size = Size(objW, wallH),
        cornerRadius = CornerRadius(objW * 0.09f),
      )
      // Illuminated crimson hazard frame
      drawRoundRect(
        color = HazardCrimson.copy(alpha = alpha * 0.95f),
        topLeft = Offset(left + 3f, top + 3f),
        size = Size(objW - 6f, wallH - 6f),
        cornerRadius = CornerRadius(objW * 0.08f),
        style = Stroke(width = (pBase.scale * 5f).coerceAtLeast(1.6f)),
      )
      // Diagonal X cross warning mark
      val padX = objW * 0.24f
      val padY = wallH * 0.25f
      drawLine(
        color = HazardCoral.copy(alpha = alpha * 0.85f),
        start = Offset(left + padX, top + padY),
        end = Offset(left + objW - padX, pBase.y - padY),
        strokeWidth = (pBase.scale * 4.5f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
      )
      drawLine(
        color = HazardCoral.copy(alpha = alpha * 0.85f),
        start = Offset(left + objW - padX, top + padY),
        end = Offset(left + padX, pBase.y - padY),
        strokeWidth = (pBase.scale * 4.5f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
      )
    }

    ObstacleKind.MOVING_DRONE -> {
      val bob = sin(time * 7f + obs.id) * 0.16f
      val pDrone = project(obs.laneX, 0.95f + bob, obs.z)
      val droneW = objW * 0.92f
      val droneH = droneW * 0.42f
      // Laser wings
      drawLine(
        color = DroneViolet.copy(alpha = alpha * 0.9f),
        start = Offset(pDrone.x - droneW * 0.62f, pDrone.y),
        end = Offset(pDrone.x + droneW * 0.62f, pDrone.y),
        strokeWidth = (pDrone.scale * 7f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
      )
      // Hover pod body
      drawOval(
        color = Color(0xFF28193B).copy(alpha = alpha),
        topLeft = Offset(pDrone.x - droneW * 0.44f, pDrone.y - droneH * 0.55f),
        size = Size(droneW * 0.88f, droneH * 1.1f),
      )
      drawOval(
        color = DroneViolet.copy(alpha = alpha),
        topLeft = Offset(pDrone.x - droneW * 0.44f, pDrone.y - droneH * 0.55f),
        size = Size(droneW * 0.88f, droneH * 1.1f),
        style = Stroke(width = (pDrone.scale * 3.8f).coerceAtLeast(1.4f)),
      )
      // Central sensor eye
      drawCircle(
        color = Color(0xFFFFD1EB).copy(alpha = alpha),
        radius = droneH * 0.24f,
        center = Offset(pDrone.x, pDrone.y),
      )
    }
  }
}

private fun DrawScope.drawCoin(
  coin: Coin,
  project: (Float, Float, Float) -> Projected,
  laneUnit: Float,
) {
  // Coin sits fixed on its exact lane & height without bobbing or moving
  val p = project(coin.laneX, coin.y, coin.z)
  val radius = (laneUnit * 0.21f * p.scale * 1.16f).coerceAtLeast(2.4f)

  // Subtle fixed outer glow
  drawCircle(
    color = OmniGold.copy(alpha = 0.24f),
    radius = radius * 1.48f,
    center = Offset(p.x, p.y),
  )
  // Crisp stationary gold coin body
  drawCircle(
    color = SolarAmber,
    radius = radius,
    center = Offset(p.x, p.y),
  )
  // Rim highlight
  drawCircle(
    color = OmniGold,
    radius = radius * 0.82f,
    center = Offset(p.x, p.y),
    style = Stroke(width = (radius * 0.16f).coerceAtLeast(1f)),
  )
  // Bright inner center gleam
  drawCircle(
    color = Color(0xFFFFF3C4),
    radius = radius * 0.44f,
    center = Offset(p.x, p.y),
  )
}

private fun DrawScope.drawPowerUpPickup(
  pickup: PowerUpPickup,
  time: Float,
  project: (Float, Float, Float) -> Projected,
  laneUnit: Float,
) {
  val bob = sin(time * 4.5f + pickup.id) * 0.16f
  val pGround = project(pickup.lane.toFloat(), 0f, pickup.z)
  val pOrb = project(pickup.lane.toFloat(), 1.05f + bob, pickup.z)
  val r = (laneUnit * 0.34f * pOrb.scale * 1.18f).coerceAtLeast(4f)
  val accent = pickup.type.accent

  // Vertical light beacon beam
  drawLine(
    brush = Brush.verticalGradient(
      colors = listOf(Color.Transparent, accent.copy(alpha = 0.48f)),
      startY = pOrb.y - r * 3.5f,
      endY = pGround.y,
    ),
    start = Offset(pGround.x, pOrb.y - r * 3.5f),
    end = Offset(pGround.x, pGround.y),
    strokeWidth = r * 1.15f,
  )

  // Halo pulse
  val pulse = 1.25f + sin(time * 7f) * 0.14f
  drawCircle(
    color = accent.copy(alpha = 0.30f),
    radius = r * pulse,
    center = Offset(pOrb.x, pOrb.y),
  )
  // Outer ring
  drawCircle(
    color = Color(0xFF0E1B33),
    radius = r,
    center = Offset(pOrb.x, pOrb.y),
  )
  drawCircle(
    color = accent,
    radius = r,
    center = Offset(pOrb.x, pOrb.y),
    style = Stroke(width = (pOrb.scale * 5f).coerceAtLeast(2f)),
  )

  // Distinct icon glyph inside each orb
  when (pickup.type) {
    PowerUpType.SHIELD -> {
      val s = r * 0.56f
      val shield = Path().apply {
        moveTo(pOrb.x, pOrb.y - s)
        lineTo(pOrb.x + s * 0.85f, pOrb.y - s * 0.45f)
        lineTo(pOrb.x + s * 0.65f, pOrb.y + s * 0.45f)
        lineTo(pOrb.x, pOrb.y + s)
        lineTo(pOrb.x - s * 0.65f, pOrb.y + s * 0.45f)
        lineTo(pOrb.x - s * 0.85f, pOrb.y - s * 0.45f)
        close()
      }
      drawPath(shield, color = accent)
    }
    PowerUpType.SURGE -> {
      val s = r * 0.6f
      val bolt = Path().apply {
        moveTo(pOrb.x + s * 0.18f, pOrb.y - s)
        lineTo(pOrb.x - s * 0.45f, pOrb.y + s * 0.08f)
        lineTo(pOrb.x + s * 0.06f, pOrb.y + s * 0.08f)
        lineTo(pOrb.x - s * 0.22f, pOrb.y + s)
        lineTo(pOrb.x + s * 0.48f, pOrb.y - s * 0.12f)
        lineTo(pOrb.x - s * 0.04f, pOrb.y - s * 0.12f)
        close()
      }
      drawPath(bolt, color = accent)
    }
    PowerUpType.MAGNET -> {
      drawArc(
        color = accent,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(pOrb.x - r * 0.45f, pOrb.y - r * 0.35f),
        size = Size(r * 0.9f, r * 0.85f),
        style = Stroke(width = (r * 0.24f).coerceAtLeast(2f), cap = StrokeCap.Round),
      )
    }
    PowerUpType.PHASE -> {
      val d = r * 0.56f
      val diamond = Path().apply {
        moveTo(pOrb.x, pOrb.y - d)
        lineTo(pOrb.x + d * 0.82f, pOrb.y)
        lineTo(pOrb.x, pOrb.y + d)
        lineTo(pOrb.x - d * 0.82f, pOrb.y)
        close()
      }
      drawPath(diamond, color = accent)
    }
    PowerUpType.SKY_JET -> {
      val wWing = r * 0.65f
      val wings = Path().apply {
        moveTo(pOrb.x, pOrb.y - r * 0.35f)
        lineTo(pOrb.x + wWing, pOrb.y + r * 0.28f)
        lineTo(pOrb.x, pOrb.y + r * 0.02f)
        lineTo(pOrb.x - wWing, pOrb.y + r * 0.28f)
        close()
      }
      drawPath(wings, color = accent)
    }
  }
}

private fun DrawScope.drawSkyJetWings(
  x: Float,
  y: Float,
  scale: Float,
  time: Float,
  laneUnit: Float,
) {
  val span = laneUnit * 0.72f * scale * 1.1f
  val flutter = sin(time * 24f) * 6f
  wingLeftScratch.reset()
  wingLeftScratch.moveTo(x - span * 0.14f, y)
  wingLeftScratch.lineTo(x - span, y - span * 0.26f + flutter)
  wingLeftScratch.lineTo(x - span * 0.68f, y + span * 0.22f)
  wingLeftScratch.close()
  wingRightScratch.reset()
  wingRightScratch.moveTo(x + span * 0.14f, y)
  wingRightScratch.lineTo(x + span, y - span * 0.26f + flutter)
  wingRightScratch.lineTo(x + span * 0.68f, y + span * 0.22f)
  wingRightScratch.close()
  drawPath(wingLeftScratch, color = OmniGold.copy(alpha = 0.9f))
  drawPath(wingRightScratch, color = OmniGold.copy(alpha = 0.9f))
  // Twin downward thruster glow
  drawOval(
    color = ElectricCyan.copy(alpha = 0.85f),
    topLeft = Offset(x - span * 0.34f, y + span * 0.14f),
    size = Size(span * 0.16f, span * 0.42f + flutter),
  )
  drawOval(
    color = ElectricCyan.copy(alpha = 0.85f),
    topLeft = Offset(x + span * 0.18f, y + span * 0.14f),
    size = Size(span * 0.16f, span * 0.42f + flutter),
  )
}

private fun DrawScope.drawRunnerBody(
  baseX: Float,
  baseY: Float,
  scale: Float,
  tilt: Float,
  stride: Float,
  slideAmount: Float,
  squash: Float,
  alpha: Float,
  bodyColor: Color,
  accentColor: Color,
  isShadowOnly: Boolean,
  heightUnit: Float,
) {
  if (isShadowOnly) return
  val unit = heightUnit * scale
  val bodyH = unit * (1f - slideAmount * 0.46f) * (1f - squash * 0.42f)
  val shoulderSpread = 1f + squash * 0.28f
  val bob = if (slideAmount > 0.5f) 0f else abs(sin(stride)) * unit * 0.1f
  val legSwing = sin(stride) * unit * 0.36f
  val armSwing = -sin(stride) * unit * 0.30f

  rotate(degrees = tilt * 16f, pivot = Offset(baseX, baseY - bodyH * 0.4f)) {
    val hipY = baseY - bodyH * 0.48f - bob
    val shoulderY = baseY - bodyH * 1.18f - bob
    val headY = shoulderY - unit * 0.28f

    // Legs (pumping stride!)
    drawLine(
      color = bodyColor.copy(alpha = alpha),
      start = Offset(baseX - unit * 0.13f, hipY),
      end = Offset(baseX - unit * 0.18f, baseY - (legSwing.coerceAtLeast(0f) * 0.55f)),
      strokeWidth = unit * 0.19f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = bodyColor.copy(alpha = alpha),
      start = Offset(baseX + unit * 0.13f, hipY),
      end = Offset(baseX + unit * 0.18f, baseY - ((-legSwing).coerceAtLeast(0f) * 0.55f)),
      strokeWidth = unit * 0.19f,
      cap = StrokeCap.Round,
    )
    // Glowing speed boots
    drawCircle(
      color = accentColor.copy(alpha = alpha),
      radius = unit * 0.10f,
      center = Offset(baseX - unit * 0.18f, baseY - (legSwing.coerceAtLeast(0f) * 0.55f)),
    )
    drawCircle(
      color = accentColor.copy(alpha = alpha),
      radius = unit * 0.10f,
      center = Offset(baseX + unit * 0.18f, baseY - ((-legSwing).coerceAtLeast(0f) * 0.55f)),
    )

    // Arms
    drawLine(
      color = bodyColor.copy(alpha = alpha),
      start = Offset(baseX - unit * 0.26f * shoulderSpread, shoulderY + unit * 0.08f),
      end = Offset(baseX - unit * 0.36f * shoulderSpread, hipY + armSwing * 0.45f),
      strokeWidth = unit * 0.14f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = bodyColor.copy(alpha = alpha),
      start = Offset(baseX + unit * 0.26f * shoulderSpread, shoulderY + unit * 0.08f),
      end = Offset(baseX + unit * 0.36f * shoulderSpread, hipY - armSwing * 0.45f),
      strokeWidth = unit * 0.14f,
      cap = StrokeCap.Round,
    )

    // Aerodynamic torso jacket (reusable Path)
    torsoPathScratch.reset()
    torsoPathScratch.moveTo(baseX - unit * 0.30f * shoulderSpread, shoulderY)
    torsoPathScratch.lineTo(baseX + unit * 0.30f * shoulderSpread, shoulderY)
    torsoPathScratch.lineTo(baseX + unit * 0.20f * shoulderSpread, hipY + unit * 0.06f)
    torsoPathScratch.lineTo(baseX - unit * 0.20f * shoulderSpread, hipY + unit * 0.06f)
    torsoPathScratch.close()
    drawPath(torsoPathScratch, color = bodyColor.copy(alpha = alpha))
    drawPath(
      torsoPathScratch,
      color = accentColor.copy(alpha = alpha * 0.85f),
      style = Stroke(width = unit * 0.055f, join = StrokeJoin.Round),
    )

    // Kinetic spine chevron stripe
    drawLine(
      color = accentColor.copy(alpha = alpha),
      start = Offset(baseX, shoulderY + unit * 0.10f),
      end = Offset(baseX, hipY - unit * 0.05f),
      strokeWidth = unit * 0.09f,
      cap = StrokeCap.Round,
    )

    // Sleek helmet / head with glowing rim
    drawCircle(
      color = bodyColor.copy(alpha = alpha),
      radius = unit * 0.23f,
      center = Offset(baseX, headY),
    )
    drawCircle(
      color = accentColor.copy(alpha = alpha * 0.9f),
      radius = unit * 0.23f,
      center = Offset(baseX, headY),
      style = Stroke(width = unit * 0.055f),
    )
    drawArc(
      color = Color.White.copy(alpha = alpha * 0.88f),
      startAngle = 210f,
      sweepAngle = 120f,
      useCenter = false,
      topLeft = Offset(baseX - unit * 0.18f, headY - unit * 0.18f),
      size = Size(unit * 0.36f, unit * 0.36f),
      style = Stroke(width = unit * 0.06f, cap = StrokeCap.Round),
    )
  }
}

/**
 * Renders a matching miniature preview of any [RunnerSkin] inside the Skins Shop cards.
 */
fun DrawScope.drawSkinPreviewRunner(skin: RunnerSkin, stride: Float = 0.4f) {
  val cx = size.width * 0.5f
  val baseY = size.height * 0.88f
  val unit = size.height * 0.44f
  // Tier aura behind Epic & Legendary skins
  if (skin.tier == SkinTier.LEGENDARY) {
    drawCircle(
      color = OmniGold.copy(alpha = 0.24f),
      radius = unit * 1.05f,
      center = Offset(cx, baseY - unit * 0.85f),
    )
    drawCircle(
      color = skin.accentColor.copy(alpha = 0.55f),
      radius = unit * 0.92f,
      center = Offset(cx, baseY - unit * 0.85f),
      style = Stroke(width = 3f),
    )
  } else if (skin.tier == SkinTier.EPIC) {
    drawCircle(
      color = skin.accentColor.copy(alpha = 0.20f),
      radius = unit * 0.88f,
      center = Offset(cx, baseY - unit * 0.85f),
    )
  }
  // Subtle glow pedestal beneath runner
  drawOval(
    color = skin.accentColor.copy(alpha = 0.30f),
    topLeft = Offset(cx - unit * 0.65f, baseY - unit * 0.11f),
    size = Size(unit * 1.3f, unit * 0.22f),
  )
  drawRunnerBody(
    baseX = cx,
    baseY = baseY,
    scale = 1f,
    tilt = 0.06f,
    stride = stride,
    slideAmount = 0f,
    squash = 0f,
    alpha = 1f,
    bodyColor = skin.bodyColor,
    accentColor = skin.accentColor,
    isShadowOnly = false,
    heightUnit = unit,
  )
}

private fun DrawScope.drawSpeedLines(
  centerX: Float,
  horizonY: Float,
  w: Float,
  h: Float,
  scroll: Float,
  intensity: Float,
  color: Color,
) {
  val lineCount = 12
  for (i in 0 until lineCount) {
    val phase = ((scroll * 0.06f + i * 0.37f) % 1f)
    val side = if (i % 2 == 0) -1f else 1f
    val spread = 0.28f + (i % 4) * 0.16f
    val startR = (0.35f + phase * 0.65f)
    val endR = (startR + 0.20f).coerceAtMost(1.3f)
    val sx = centerX + side * spread * w * startR * 0.68f
    val sy = horizonY + (h - horizonY) * startR * 0.92f
    val ex = centerX + side * spread * w * endR * 0.68f
    val ey = horizonY + (h - horizonY) * endR * 0.92f
    drawLine(
      color = color.copy(alpha = (1f - phase) * intensity * 0.36f),
      start = Offset(sx, sy),
      end = Offset(ex, ey),
      strokeWidth = 2.6f,
      cap = StrokeCap.Round,
    )
  }
}
