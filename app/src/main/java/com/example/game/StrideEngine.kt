package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HazardCoral
import com.example.ui.theme.MagnetViolet
import com.example.ui.theme.OmniGold
import com.example.ui.theme.PlasmaMint
import com.example.ui.theme.SolarAmber
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Core straight-line endless runner simulation engine.
 * Completely decoupled from Android Views / Compose so frame stepping is crisp and deterministic.
 */
class StrideEngine(
  private val onSound: (SoundCue, Int) -> Unit,
  private val onHaptic: (HapticCue) -> Unit,
) {
  // Publicly readable live state for the Canvas renderer (read once per frame)
  var phase: GamePhase = GamePhase.MENU
    private set
  var selectedPower: StartingPower = StartingPower.OMNI_START
  var selectedSkin: RunnerSkin = RunnerSkin.VOLT
  var totalCoins: Int = 0

  // Track & runner kinematics (pure straight-line, zero turning)
  var worldScroll: Float = 0f
    private set
  var distanceMeters: Float = 0f
    private set
  var currentSpeed: Float = BASE_SPEED
    private set
  var targetLane: Int = 0
    private set
  var runnerLaneX: Float = 0f
    private set
  var runnerHeight: Float = 0f
    private set
  var runnerVy: Float = 0f
    private set
  var slideTimer: Float = 0f
    private set
  var runnerTilt: Float = 0f
    private set
  var landingSquash: Float = 0f
    private set
  var strideCycle: Float = 0f
    private set
  var invulnTimer: Float = 0f
    private set
  var screenShake: Float = 0f
    private set
  var hitFlashAlpha: Float = 0f
    private set
  var hitstopTimer: Float = 0f
    private set
  var elapsedRunTime: Float = 0f
    private set
  var menuAnimTime: Float = 0f
    private set
  private var slideSparkTimer: Float = 0f
  private var speedMilestoneTriggered: Boolean = false
  private var lastRunRank: RunnerRank = RunnerRank.BRONZE

  // Scoring & stats
  var score: Float = 0f
    private set
  var bestScore: Int = 0
  var bestDistance: Int = 0
  var orbsCollected: Int = 0
    private set
  var dodgesCount: Int = 0
    private set
  var combo: Int = 1
    private set
  var comboTimer: Float = 0f
    private set
  var isNewBest: Boolean = false
    private set

  // Superpowers & Power-ups
  var shieldCharges: Int = 0
    private set
  var doubleScoreTimer: Float = 0f
    private set
  var doubleScoreMax: Float = DOUBLE_SCORE_DURATION
    private set
  var leapTimer: Float = 0f
    private set
  var leapMax: Float = LEAP_DURATION
    private set
  var magnetTimer: Float = 0f
    private set
  var magnetMax: Float = MAGNET_DURATION
    private set
  var surgeTimer: Float = 0f
    private set
  var surgeMax: Float = SURGE_DURATION
    private set
  var phaseTimer: Float = 0f
    private set
  var phaseMax: Float = PHASE_DURATION
    private set
  var skyJetTimer: Float = 0f
    private set
  var skyJetMax: Float = SKY_JET_DURATION
    private set
  var burstCharge: Float = 0.5f
    private set

  // Subtle first-run control hint fades out after player acts or 5.5s
  var playerPerformedAction: Boolean = false
    private set

  // World entities
  val obstacles: MutableList<Obstacle> = mutableListOf()
  val coins: MutableList<Coin> = mutableListOf()
  val powerUps: MutableList<PowerUpPickup> = mutableListOf()
  val particles: MutableList<Particle> = mutableListOf()
  val afterimages: MutableList<Afterimage> = mutableListOf()
  val callouts: MutableList<FloatingCallout> = mutableListOf()

  // Live banner callout for crisp HUD announcement
  var calloutBanner: String? = null
    private set
  var calloutColor: Color = SolarAmber
    private set
  private var calloutBannerTimer: Float = 0f

  private var nextEntityId = 1
  private var spawnCursorZ = 34f
  private var rowsSincePowerUp = 0
  private var jumpBufferTimer = 0f
  private var afterimageTimer = 0f

  private val random = Random(System.nanoTime())

  val isSliding: Boolean get() = slideTimer > 0f && runnerHeight < 0.08f
  val isGrounded: Boolean get() = runnerHeight <= 0.001f && runnerVy <= 0f
  val isSurgeActive: Boolean get() = surgeTimer > 0f
  val isMagnetActive: Boolean get() = magnetTimer > 0f
  val isPhaseActive: Boolean get() = phaseTimer > 0f
  val isSkyJetActive: Boolean get() = skyJetTimer > 0f
  val isLeapActive: Boolean get() = leapTimer > 0f
  val isDoubleScoreActive: Boolean get() = doubleScoreTimer > 0f
  val showControlHint: Boolean get() = phase == GamePhase.RUNNING && (!playerPerformedAction && elapsedRunTime < 6f)

  fun startRun(power: StartingPower = selectedPower) {
    selectedPower = power
    phase = GamePhase.RUNNING
    worldScroll = 0f
    distanceMeters = 0f
    currentSpeed = BASE_SPEED
    targetLane = 0
    runnerLaneX = 0f
    runnerHeight = 0f
    runnerVy = 0f
    slideTimer = 0f
    runnerTilt = 0f
    strideCycle = 0f
    invulnTimer = 0f
    screenShake = 0f
    hitFlashAlpha = 0f
    hitstopTimer = 0f
    elapsedRunTime = 0f
    score = 0f
    orbsCollected = 0
    dodgesCount = 0
    combo = 1
    comboTimer = 0f
    isNewBest = false
    playerPerformedAction = false
    jumpBufferTimer = 0f
    afterimageTimer = 0f

    shieldCharges = 0
    doubleScoreTimer = 0f
    leapTimer = 0f
    magnetTimer = 0f
    surgeTimer = 0f
    phaseTimer = 0f
    skyJetTimer = 0f
    burstCharge = 0.65f
    landingSquash = 0f
    slideSparkTimer = 0f
    speedMilestoneTriggered = false
    lastRunRank = RunnerRank.BRONZE

    obstacles.clear()
    coins.clear()
    powerUps.clear()
    particles.clear()
    afterimages.clear()
    callouts.clear()

    // Apply starting superpowers immediately so every run begins feeling heroic!
    applyStartingPower(power)

    // Pre-populate crisp opening straightaway with inviting orb trail and fair first rows
    spawnCursorZ = 22f
    spawnOrbRibbon(lane = 0, startZ = 10f, count = 6, spacing = 2.6f, height = 0.55f)
    rowsSincePowerUp = 1
    while (spawnCursorZ < SPAWN_HORIZON_Z) {
      spawnNextRow()
    }

    onSound(SoundCue.POWER_UP, 1)
    onHaptic(HapticCue.MEDIUM)
    spawnBurstRing(0f, 0.08f, power.accent)
  }

  private fun applyStartingPower(power: StartingPower) {
    when (power) {
      StartingPower.OMNI_START -> {
        surgeMax = 4.5f
        surgeTimer = 4.5f
        doubleScoreMax = 8.0f
        doubleScoreTimer = 8.0f
        magnetMax = 9.0f
        magnetTimer = 9.0f
        phaseMax = 6.5f
        phaseTimer = 6.5f
        leapMax = 8.0f
        leapTimer = 8.0f
        showBanner("OMNI BOOST · DON'T TOUCH!", OmniGold)
      }
      StartingPower.HYPER_SURGE -> {
        surgeMax = 5.5f
        surgeTimer = 5.5f
        doubleScoreMax = 6.5f
        doubleScoreTimer = 6.5f
        showBanner("TURBO 2× SCORE LAUNCH", SolarAmber)
      }
      StartingPower.AEGIS_SHIELD -> {
        leapMax = 12.0f
        leapTimer = 12.0f
        doubleScoreMax = 6.0f
        doubleScoreTimer = 6.0f
        showBanner("SUPER LEAP ACTIVE", ElectricCyan)
      }
      StartingPower.SOLAR_MAGNET -> {
        magnetMax = 14.0f
        magnetTimer = 14.0f
        doubleScoreMax = 6.0f
        doubleScoreTimer = 6.0f
        showBanner("SOLAR MAGNET ONLINE", MagnetViolet)
      }
      StartingPower.PHASE_CLOAK -> {
        phaseMax = 9.0f
        phaseTimer = 9.0f
        showBanner("FOCUS SLOW-MO ACTIVE", PlasmaMint)
      }
    }
  }

  fun pause() {
    if (phase == GamePhase.RUNNING) {
      phase = GamePhase.PAUSED
    }
  }

  fun resume() {
    if (phase == GamePhase.PAUSED) {
      phase = GamePhase.RUNNING
    }
  }

  fun returnToMenu() {
    phase = GamePhase.MENU
    obstacles.clear()
    coins.clear()
    powerUps.clear()
    afterimages.clear()
    callouts.clear()
    calloutBanner = null
    runnerLaneX = 0f
    targetLane = 0
    runnerHeight = 0f
    runnerVy = 0f
    slideTimer = 0f
    shieldCharges = 0
    doubleScoreTimer = 0f
    leapTimer = 0f
    surgeTimer = 0f
    magnetTimer = 0f
    phaseTimer = 0f
    skyJetTimer = 0f
    screenShake = 0f
    hitFlashAlpha = 0f
  }

  fun moveLeft() {
    if (phase != GamePhase.RUNNING) return
    // Strictly one side move at a time: finish moving into current target lane before another shift
    if (abs(targetLane - runnerLaneX) > 0.22f) return
    val next = (targetLane - 1).coerceAtLeast(-1)
    if (next != targetLane) {
      targetLane = next
      playerPerformedAction = true
      onSound(SoundCue.LANE_SWIPE, combo)
      onHaptic(HapticCue.LIGHT)
      spawnSideSparks(-1f, if (isSurgeActive) SolarAmber else selectedSkin.trailColor)
    }
  }

  fun moveRight() {
    if (phase != GamePhase.RUNNING) return
    // Strictly one side move at a time: finish moving into current target lane before another shift
    if (abs(targetLane - runnerLaneX) > 0.22f) return
    val next = (targetLane + 1).coerceAtMost(1)
    if (next != targetLane) {
      targetLane = next
      playerPerformedAction = true
      onSound(SoundCue.LANE_SWIPE, combo)
      onHaptic(HapticCue.LIGHT)
      spawnSideSparks(1f, if (isSurgeActive) SolarAmber else selectedSkin.trailColor)
    }
  }

  fun steerToLane(lane: Int) {
    if (phase != GamePhase.RUNNING) return
    val clamped = lane.coerceIn(-1, 1)
    if (clamped < targetLane) moveLeft()
    else if (clamped > targetLane) moveRight()
  }

  fun jump() {
    if (phase != GamePhase.RUNNING) return
    playerPerformedAction = true
    if (isSkyJetActive) return
    // Allow instant jump-cancel out of slide or forgiving coyote jump height
    if (isGrounded || runnerHeight < 0.34f || isSliding) {
      executeJump()
    } else {
      jumpBufferTimer = 0.18f
    }
  }

  private fun executeJump() {
    runnerVy = if (isLeapActive) JUMP_VELOCITY * 1.01f else JUMP_VELOCITY
    slideTimer = 0f
    jumpBufferTimer = 0f
    landingSquash = -0.22f // snappy upward stretch on takeoff
    onSound(SoundCue.JUMP, combo)
    onHaptic(HapticCue.LIGHT)
    spawnGroundDust(if (isLeapActive) OmniGold.copy(alpha = 0.8f) else ElectricCyan.copy(alpha = 0.7f))
  }

  fun slide() {
    if (phase != GamePhase.RUNNING) return
    playerPerformedAction = true
    if (isSkyJetActive) return
    if (runnerHeight > 0.06f) {
      // Lightning fast-fall slam straight to deck!
      runnerVy = -38f
    }
    slideTimer = SLIDE_DURATION
    landingSquash = 0.28f
    onSound(SoundCue.SLIDE, combo)
    onHaptic(HapticCue.LIGHT)
    spawnGroundDust(SolarAmber.copy(alpha = 0.85f))
  }

  fun triggerBurst() {
    if (phase != GamePhase.RUNNING || burstCharge < 1f) return
    burstCharge = 0f
    onSound(SoundCue.BURST, combo)
    onHaptic(HapticCue.HEAVY)
    screenShake = (screenShake + 0.55f).coerceAtMost(1f)
    hitFlashAlpha = 0.35f
    spawnBurstRing(runnerLaneX * 0.28f, -0.05f, selectedPower.accent)

    when (selectedPower) {
      StartingPower.OMNI_START -> {
        surgeMax = 4.0f
        surgeTimer = maxOf(surgeTimer, 4.0f)
        doubleScoreMax = 7.0f
        doubleScoreTimer = maxOf(doubleScoreTimer, 7.0f)
        magnetMax = 8.0f
        magnetTimer = maxOf(magnetTimer, 8.0f)
        phaseMax = 6.0f
        phaseTimer = maxOf(phaseTimer, 6.0f)
        leapMax = 7.0f
        leapTimer = maxOf(leapTimer, 7.0f)
        showBanner("OMNI OVERDRIVE", OmniGold)
      }
      StartingPower.HYPER_SURGE -> {
        surgeMax = 5.5f
        surgeTimer = maxOf(surgeTimer, 5.5f)
        doubleScoreMax = 6.5f
        doubleScoreTimer = maxOf(doubleScoreTimer, 6.5f)
        showBanner("TURBO 2× SCORE", SolarAmber)
      }
      StartingPower.AEGIS_SHIELD -> {
        leapMax = 10.0f
        leapTimer = maxOf(leapTimer, 10.0f)
        doubleScoreMax = 6.0f
        doubleScoreTimer = maxOf(doubleScoreTimer, 6.0f)
        showBanner("SUPER LEAP BOOST", ElectricCyan)
      }
      StartingPower.SOLAR_MAGNET -> {
        magnetMax = 12.0f
        magnetTimer = maxOf(magnetTimer, 12.0f)
        skyJetMax = 4.5f
        skyJetTimer = maxOf(skyJetTimer, 4.5f)
        showBanner("MAGNET STORM", MagnetViolet)
      }
      StartingPower.PHASE_CLOAK -> {
        phaseMax = 8.5f
        phaseTimer = maxOf(phaseTimer, 8.5f)
        showBanner("FOCUS SLOW-MO", PlasmaMint)
      }
    }
    score += 100f
    addCallout("BURST +100", runnerLaneX * 0.28f, -0.18f, selectedPower.accent)
  }

  fun step(rawDt: Float) {
    val dt = rawDt.coerceIn(0f, 0.05f)
    if (phase == GamePhase.PAUSED) return

    if (phase == GamePhase.MENU) {
      menuAnimTime += dt
      worldScroll += 16f * dt
      strideCycle += dt * 7.5f
      updateParticles(dt)
      return
    }

    if (phase == GamePhase.GAME_OVER) {
      screenShake = (screenShake - dt * 2.8f).coerceAtLeast(0f)
      hitFlashAlpha = (hitFlashAlpha - dt * 2.2f).coerceAtLeast(0f)
      updateParticles(dt)
      updateCallouts(dt)
      return
    }

    // Brief micro-hitstop for weighty smash / shield break impact
    if (hitstopTimer > 0f) {
      hitstopTimer -= dt
      updateParticles(dt * 0.4f)
      return
    }

    elapsedRunTime += dt

    // Smooth decay of juice timers
    screenShake = (screenShake - dt * 3.4f).coerceAtLeast(0f)
    hitFlashAlpha = (hitFlashAlpha - dt * 2.8f).coerceAtLeast(0f)
    if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
    if (calloutBannerTimer > 0f) {
      calloutBannerTimer -= dt
      if (calloutBannerTimer <= 0f) calloutBanner = null
    }
    if (comboTimer > 0f) {
      comboTimer -= dt
      if (comboTimer <= 0f) combo = 1
    }

    // Active superpower countdowns
    if (doubleScoreTimer > 0f) doubleScoreTimer = (doubleScoreTimer - dt).coerceAtLeast(0f)
    if (leapTimer > 0f) leapTimer = (leapTimer - dt).coerceAtLeast(0f)
    if (magnetTimer > 0f) magnetTimer = (magnetTimer - dt).coerceAtLeast(0f)
    if (surgeTimer > 0f) surgeTimer = (surgeTimer - dt).coerceAtLeast(0f)
    if (phaseTimer > 0f) phaseTimer = (phaseTimer - dt).coerceAtLeast(0f)
    if (skyJetTimer > 0f) skyJetTimer = (skyJetTimer - dt).coerceAtLeast(0f)

    // Fixed speed rule: 40 km/h below 50,000 score, increasing to 60 km/h at 50,000+ score
    val isHighSpeedTier = score >= HIGH_SPEED_SCORE_THRESHOLD
    if (isHighSpeedTier && !speedMilestoneTriggered) {
      speedMilestoneTriggered = true
      showBanner("60 KM/H SPEED!", OmniGold)
      onSound(SoundCue.BURST, combo)
      onHaptic(HapticCue.MEDIUM)
      screenShake = (screenShake + 0.3f).coerceAtMost(1f)
    }
    val speedTarget = if (isHighSpeedTier) MAX_SPEED else BASE_SPEED
    val speedBlend = 1f - exp(-6.5f * dt)
    currentSpeed += (speedTarget - currentSpeed) * speedBlend
    if (abs(speedTarget - currentSpeed) < 0.05f) currentSpeed = speedTarget

    val dz = currentSpeed * dt
    worldScroll += dz
    distanceMeters += dz * 0.68f
    val scoreMult = (if (isDoubleScoreActive || isSurgeActive) 2f else 1f) * (1f + (combo - 1) * 0.1f)
    score += dz * 0.76f * scoreMult
    strideCycle += dt * (currentSpeed * 0.48f)

    // Celebrate live rank promotions as the player crosses score milestones
    val runRank = RunnerRank.forScore(score.toInt())
    if (runRank.ordinal > lastRunRank.ordinal) {
      lastRunRank = runRank
      showBanner("RANK UP: ${runRank.title.uppercase()}!", runRank.accent)
      onSound(SoundCue.POWER_UP, combo)
      onHaptic(HapticCue.MEDIUM)
      spawnBurstRing(runnerLaneX * 0.28f, -0.05f, runRank.accent)
    }

    // Razor-sharp yet silky lateral lane snap (zero sluggishness, zero wobble)
    val targetX = targetLane.toFloat()
    val laneDelta = targetX - runnerLaneX
    val laneBlend = 1f - exp(-32f * dt)
    runnerLaneX += laneDelta * laneBlend
    if (abs(targetX - runnerLaneX) < 0.002f) runnerLaneX = targetX

    val targetTilt = (laneDelta * 1.75f).coerceIn(-1f, 1f)
    runnerTilt += (targetTilt - runnerTilt) * (1f - exp(-24f * dt))
    landingSquash += (0f - landingSquash) * (1f - exp(-18f * dt))

    // Vertical physics: Jump / Fast-Fall / Sky Jet cruise
    if (isSkyJetActive) {
      val hoverHeight = 2.65f + sin(elapsedRunTime * 6.5f) * 0.10f
      runnerHeight += (hoverHeight - runnerHeight) * (1f - exp(-12f * dt))
      runnerVy = 0f
      slideTimer = 0f
    } else {
      if (slideTimer > 0f) {
        slideTimer = (slideTimer - dt).coerceAtLeast(0f)
        // Continuous sparks while sliding low on the track deck!
        slideSparkTimer -= dt
        if (slideSparkTimer <= 0f && runnerHeight < 0.06f) {
          spawnGroundDust(SolarAmber.copy(alpha = 0.78f))
          slideSparkTimer = 0.045f
        }
      }
      if (jumpBufferTimer > 0f) jumpBufferTimer = (jumpBufferTimer - dt).coerceAtLeast(0f)

      if (runnerHeight > 0f || runnerVy > 0f) {
        val gravityBase = if (runnerVy > 0f) GRAVITY_UP else GRAVITY_DOWN
        val gravity = if (isLeapActive) gravityBase * 0.86f else gravityBase
        runnerVy -= gravity * dt
        runnerHeight += runnerVy * dt
        // Strictly cap jump height below the overhead beam top (2.35f)
        if (runnerHeight > MAX_JUMP_HEIGHT) {
          runnerHeight = MAX_JUMP_HEIGHT
          if (runnerVy > 0f) runnerVy = 0f
        }
        if (runnerHeight <= 0f) {
          runnerHeight = 0f
          val impactVel = abs(runnerVy)
          runnerVy = 0f
          if (jumpBufferTimer > 0f) {
            executeJump()
          } else {
            landingSquash = (impactVel / 42f).coerceIn(0.14f, 0.36f)
            spawnGroundDust(Color.White.copy(alpha = 0.55f))
          }
        }
      }
    }

    // Spawn sleek afterimages during Surge / Phase / fast lane switches
    afterimageTimer -= dt
    val fastMove = abs(laneDelta) > 0.22f
    if ((isSurgeActive || isPhaseActive || fastMove) && afterimageTimer <= 0f) {
      val color = when {
        isSurgeActive -> SolarAmber
        isPhaseActive -> PlasmaMint
        else -> selectedSkin.trailColor
      }
      afterimages.add(
        Afterimage(
          laneX = runnerLaneX,
          height = runnerHeight,
          slideAmount = if (isSliding) 1f else 0f,
          tilt = runnerTilt,
          life = 0.18f,
          maxLife = 0.18f,
          color = color,
        ),
      )
      afterimageTimer = if (isSurgeActive) 0.025f else 0.04f
    }

    // Advance world entities toward runner plane (z = 0)
    updateObstacles(dt, dz)
    updateCoins(dz)
    updatePowerUps(dz)
    updateParticles(dt)
    updateAfterimages(dt)
    updateCallouts(dt)

    // Maintain horizon obstacle density
    spawnCursorZ -= dz
    while (spawnCursorZ < SPAWN_HORIZON_Z) {
      spawnNextRow()
    }
  }

  private fun updateObstacles(dt: Float, dz: Float) {
    val iter = obstacles.iterator()
    while (iter.hasNext()) {
      val obs = iter.next()
      obs.z -= dz

      if (obs.kind == ObstacleKind.MOVING_DRONE && !obs.smashed) {
        obs.movePhase += dt * (1.8f + (distanceMeters / 1200f).coerceAtMost(1.4f))
        obs.laneX = sin(obs.movePhase) * 0.98f
      }

      if (obs.smashed) {
        obs.passAlpha = (obs.passAlpha - dt * 4f).coerceAtLeast(0f)
      }

      // Strict collision check matching visual silhouettes: touching ANY obstacle = instant OUT!
      if (!obs.hitProcessed && obs.z in -1.0f..1.18f) {
        val horizontalGap = abs(runnerLaneX - obs.laneX)
        val hitsLane = horizontalGap < (if (obs.kind == ObstacleKind.MOVING_DRONE) 0.64f else 0.62f)
        if (hitsLane) {
          val clearedVertically = when (obs.kind) {
            ObstacleKind.LOW_BARRIER -> runnerHeight > 1.04f
            ObstacleKind.OVERHEAD_BEAM -> isSliding || runnerHeight > 2.48f
            ObstacleKind.FULL_WALL -> runnerHeight > 2.38f
            ObstacleKind.MOVING_DRONE -> runnerHeight > 1.52f
          }
          if (!clearedVertically) {
            handleObstacleContact(obs)
            return
          }
        }
      }

      // Reward clean dodge / near-miss when passing runner plane
      if (!obs.nearMissAwarded && !obs.hitProcessed && obs.z < -1.05f) {
        obs.nearMissAwarded = true
        dodgesCount++
        val dx = abs(runnerLaneX - obs.laneX)
        if (dx in 0.62f..1.25f || (obs.kind == ObstacleKind.LOW_BARRIER && runnerHeight > 1.04f) ||
          (obs.kind == ObstacleKind.OVERHEAD_BEAM && isSliding)
        ) {
          score += 25f
          burstCharge = (burstCharge + 0.055f).coerceAtMost(1f)
          onSound(SoundCue.NEAR_MISS, combo)
          addCallout("DODGE +25", runnerLaneX * 0.25f, -0.15f, ElectricCyan)
        }
      }

      if (obs.z < -8f || obs.passAlpha <= 0f) {
        iter.remove()
      }
    }
  }

  private fun handleObstacleContact(obs: Obstacle) {
    obs.hitProcessed = true
    // Instant one-touch elimination: touching anything makes the runner OUT!
    screenShake = 0.95f
    hitFlashAlpha = 0.68f
    combo = 1
    showBanner("OUT!", HazardCoral)
    onSound(SoundCue.CRASH, 1)
    onHaptic(HapticCue.HEAVY)
    spawnShardBurst(runnerLaneX * 0.26f, -0.03f, HazardCoral, 28)
    addCallout("OUT!", runnerLaneX * 0.24f, -0.16f, HazardCoral)
    finishRun()
  }

  private fun finishRun() {
    phase = GamePhase.GAME_OVER
    val finalScore = score.toInt()
    val finalDist = distanceMeters.toInt()
    if (finalScore > bestScore) {
      bestScore = finalScore
      isNewBest = true
    }
    if (finalDist > bestDistance) {
      bestDistance = finalDist
    }
  }

  private fun updateCoins(dz: Float) {
    val iter = coins.iterator()
    while (iter.hasNext()) {
      val coin = iter.next()
      // Coins stay strictly anchored at their own lane & height — never drifted or moved!
      coin.z -= dz

      val zMax = if (isMagnetActive) 2.2f else 1.4f
      if (!coin.collected && coin.z in -1.2f..zMax) {
        val dx = abs(runnerLaneX - coin.laneX)
        val dy = abs((runnerHeight + 0.65f) - coin.y)
        // Magnet widens collection reach across all 3 lanes without moving coins from their place
        val grabRadius = if (isMagnetActive) 1.7f else 0.68f
        val grabHeight = if (isMagnetActive) 3.0f else 1.48f
        if (dx < grabRadius && dy < grabHeight) {
          coin.collected = true
          orbsCollected++
          totalCoins++
          combo = (combo + 1).coerceAtMost(10)
          comboTimer = 2.6f
          val pts = 10 * (1 + (combo - 1) / 3)
          score += pts
          burstCharge = (burstCharge + 0.032f).coerceAtMost(1f)
          onSound(SoundCue.COIN, combo)
          spawnShardBurst(
            coin.laneX * 0.25f,
            -0.05f - coin.y * 0.04f,
            if (isMagnetActive) MagnetViolet else OmniGold,
            5,
          )
        }
      }

      if (coin.collected || coin.z < -6f) {
        iter.remove()
      }
    }
  }

  private fun updatePowerUps(dz: Float) {
    val iter = powerUps.iterator()
    while (iter.hasNext()) {
      val pickup = iter.next()
      pickup.z -= dz

      if (!pickup.collected && pickup.z in -1.2f..1.5f) {
        val dx = abs(runnerLaneX - pickup.lane.toFloat())
        if (dx < 0.72f) {
          pickup.collected = true
          grantPowerUp(pickup.type)
        }
      }

      if (pickup.collected || pickup.z < -6f) {
        iter.remove()
      }
    }
  }

  private fun grantPowerUp(type: PowerUpType) {
    score += 75f
    burstCharge = (burstCharge + 0.14f).coerceAtMost(1f)
    onSound(SoundCue.POWER_UP, combo)
    onHaptic(HapticCue.MEDIUM)
    spawnBurstRing(runnerLaneX * 0.26f, -0.04f, type.accent)

    when (type) {
      PowerUpType.SHIELD -> {
        doubleScoreMax = DOUBLE_SCORE_DURATION
        doubleScoreTimer = DOUBLE_SCORE_DURATION
        score += 50f
        showBanner("2× SCORE BOOST", ElectricCyan)
      }
      PowerUpType.MAGNET -> {
        magnetMax = MAGNET_DURATION
        magnetTimer = MAGNET_DURATION
        showBanner("SOLAR MAGNET", MagnetViolet)
      }
      PowerUpType.SURGE -> {
        surgeMax = SURGE_DURATION
        surgeTimer = SURGE_DURATION
        doubleScoreMax = DOUBLE_SCORE_DURATION
        doubleScoreTimer = maxOf(doubleScoreTimer, SURGE_DURATION)
        showBanner("TURBO 2× SCORE", SolarAmber)
      }
      PowerUpType.PHASE -> {
        phaseMax = PHASE_DURATION
        phaseTimer = PHASE_DURATION
        showBanner("FOCUS SLOW-MO", PlasmaMint)
      }
      PowerUpType.SKY_JET -> {
        skyJetMax = SKY_JET_DURATION
        skyJetTimer = SKY_JET_DURATION
        spawnOrbRibbon(
          lane = targetLane,
          startZ = 8f,
          count = 9,
          spacing = 3.0f,
          height = 2.65f,
        )
        showBanner("SKY JET LAUNCH", OmniGold)
      }
    }
  }

  private fun spawnNextRow() {
    val difficulty = (distanceMeters / 900f).coerceIn(0f, 1f)
    val rowGap = (22f - difficulty * 6.5f) + random.nextFloat() * 4.5f
    val rowZ = spawnCursorZ
    val lanes = mutableListOf(-1, 0, 1)
    lanes.shuffle(random)

    val safeLane = lanes[0] // ALWAYS guarantee at least 1 open path!
    val pattern = random.nextFloat()

    when {
      distanceMeters > 200f && pattern < 0.18f -> {
        // Moving sweeper drone patrolling across the track!
        val droneLane = lanes[1]
        obstacles.add(
          Obstacle(
            id = nextEntityId++,
            kind = ObstacleKind.MOVING_DRONE,
            lane = droneLane,
            laneX = droneLane.toFloat(),
            z = rowZ,
            movePhase = random.nextFloat() * 6.28f,
          ),
        )
        spawnOrbRibbon(safeLane, rowZ - 4f, count = 4, spacing = 2.6f, height = 0.55f)
      }
      pattern < 0.44f -> {
        // Single low barrier with jumping orb arc + orbs in safe lane
        val blockLane = lanes[1]
        obstacles.add(newObstacle(ObstacleKind.LOW_BARRIER, blockLane, rowZ))
        spawnJumpOrbArc(blockLane, rowZ)
        if (random.nextFloat() < 0.65f) {
          obstacles.add(newObstacle(ObstacleKind.OVERHEAD_BEAM, lanes[2], rowZ))
        }
      }
      pattern < 0.72f -> {
        // Overhead beam + side full wall (safe lane open or slide under beam!)
        val beamLane = lanes[1]
        obstacles.add(newObstacle(ObstacleKind.OVERHEAD_BEAM, beamLane, rowZ))
        spawnOrbRibbon(beamLane, rowZ - 2f, count = 3, spacing = 2.1f, height = 0.35f)
        if (random.nextFloat() < 0.6f + difficulty * 0.25f) {
          obstacles.add(newObstacle(ObstacleKind.FULL_WALL, lanes[2], rowZ))
        }
      }
      else -> {
        // Double armored wall funneling player smoothly into the open lane!
        obstacles.add(newObstacle(ObstacleKind.FULL_WALL, lanes[1], rowZ))
        val secondKind = if (random.nextFloat() < 0.55f) ObstacleKind.FULL_WALL else ObstacleKind.LOW_BARRIER
        obstacles.add(newObstacle(secondKind, lanes[2], rowZ))
        spawnOrbRibbon(safeLane, rowZ - 5f, count = 5, spacing = 2.5f, height = 0.55f)
      }
    }

    // Spawn frequent generous power-up pickups so the game feels super-powered!
    rowsSincePowerUp++
    if (rowsSincePowerUp >= 4 && random.nextFloat() < 0.55f) {
      rowsSincePowerUp = 0
      val type = pickNextPowerUpType()
      powerUps.add(
        PowerUpPickup(
          id = nextEntityId++,
          type = type,
          lane = safeLane,
          z = rowZ + rowGap * 0.5f,
        ),
      )
    }

    spawnCursorZ += rowGap
  }

  private fun pickNextPowerUpType(): PowerUpType {
    val roll = random.nextFloat()
    return when {
      roll < 0.24f -> PowerUpType.SHIELD
      roll < 0.46f -> PowerUpType.MAGNET
      roll < 0.67f -> PowerUpType.SURGE
      roll < 0.85f -> PowerUpType.PHASE
      else -> PowerUpType.SKY_JET
    }
  }

  private fun newObstacle(kind: ObstacleKind, lane: Int, z: Float) = Obstacle(
    id = nextEntityId++,
    kind = kind,
    lane = lane,
    laneX = lane.toFloat(),
    z = z,
  )

  private fun spawnOrbRibbon(lane: Int, startZ: Float, count: Int, spacing: Float, height: Float) {
    for (i in 0 until count) {
      coins.add(
        Coin(
          id = nextEntityId++,
          laneX = lane.toFloat(),
          y = height,
          z = startZ + i * spacing,
        ),
      )
    }
  }

  private fun spawnJumpOrbArc(lane: Int, centerZ: Float) {
    val offsets = listOf(-4.2f to 0.6f, -2.1f to 1.35f, 0f to 1.85f, 2.1f to 1.35f, 4.2f to 0.6f)
    offsets.forEach { (dz, h) ->
      coins.add(
        Coin(
          id = nextEntityId++,
          laneX = lane.toFloat(),
          y = h,
          z = centerZ + dz,
        ),
      )
    }
  }

  private fun showBanner(text: String, color: Color) {
    calloutBanner = text
    calloutColor = color
    calloutBannerTimer = 1.65f
  }

  private fun addCallout(text: String, xBias: Float, yBias: Float, color: Color) {
    callouts.add(
      FloatingCallout(
        id = nextEntityId++,
        text = text,
        screenXBias = xBias,
        screenYBias = yBias,
        life = 0.85f,
        maxLife = 0.85f,
        color = color,
      ),
    )
    if (callouts.size > 6) callouts.removeAt(0)
  }

  private fun spawnBurstRing(x: Float, y: Float, color: Color) {
    particles.add(
      Particle(
        x = x,
        y = y,
        vx = 0f,
        vy = 0f,
        size = 0.08f,
        life = 0.42f,
        maxLife = 0.42f,
        color = color,
        isRing = true,
      ),
    )
  }

  private fun spawnShardBurst(x: Float, y: Float, color: Color, count: Int) {
    repeat(count) {
      val angle = random.nextFloat() * 6.283f
      val speed = 0.16f + random.nextFloat() * 0.52f
      particles.add(
        Particle(
          x = x,
          y = y,
          vx = kotlin.math.cos(angle) * speed,
          vy = kotlin.math.sin(angle) * speed - 0.12f,
          size = 4f + random.nextFloat() * 7f,
          life = 0.35f + random.nextFloat() * 0.28f,
          maxLife = 0.63f,
          color = color,
        ),
      )
    }
  }

  private fun spawnSideSparks(direction: Float, color: Color) {
    repeat(6) {
      particles.add(
        Particle(
          x = runnerLaneX * 0.24f,
          y = 0.02f - runnerHeight * 0.04f,
          vx = -direction * (0.12f + random.nextFloat() * 0.25f),
          vy = (random.nextFloat() - 0.5f) * 0.22f,
          size = 3.5f + random.nextFloat() * 4.5f,
          life = 0.22f + random.nextFloat() * 0.14f,
          maxLife = 0.36f,
          color = color,
        ),
      )
    }
  }

  private fun spawnGroundDust(color: Color) {
    repeat(8) {
      particles.add(
        Particle(
          x = runnerLaneX * 0.24f + (random.nextFloat() - 0.5f) * 0.06f,
          y = 0.04f,
          vx = (random.nextFloat() - 0.5f) * 0.32f,
          vy = -0.05f - random.nextFloat() * 0.14f,
          size = 3.5f + random.nextFloat() * 4f,
          life = 0.26f + random.nextFloat() * 0.16f,
          maxLife = 0.42f,
          color = color,
        ),
      )
    }
  }

  private fun updateParticles(dt: Float) {
    val iter = particles.iterator()
    while (iter.hasNext()) {
      val p = iter.next()
      p.life -= dt
      if (p.isRing) {
        p.size += dt * 1.1f
      } else {
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.vy += 0.55f * dt
      }
      if (p.life <= 0f) iter.remove()
    }
  }

  private fun updateAfterimages(dt: Float) {
    val iter = afterimages.iterator()
    while (iter.hasNext()) {
      val a = iter.next()
      a.life -= dt
      if (a.life <= 0f) iter.remove()
    }
  }

  private fun updateCallouts(dt: Float) {
    val iter = callouts.iterator()
    while (iter.hasNext()) {
      val c = iter.next()
      c.life -= dt
      c.screenYBias -= dt * 0.14f
      if (c.life <= 0f) iter.remove()
    }
  }

  fun buildHudSnapshot(soundEnabled: Boolean, hapticsEnabled: Boolean): HudSnapshot {
    val active = mutableListOf<ActivePowerBadge>()
    if (doubleScoreTimer > 0f) {
      active.add(ActivePowerBadge(PowerUpType.SHIELD, doubleScoreTimer, doubleScoreMax.coerceAtLeast(1f)))
    }
    if (surgeTimer > 0f) {
      active.add(ActivePowerBadge(PowerUpType.SURGE, surgeTimer, surgeMax.coerceAtLeast(1f)))
    }
    if (skyJetTimer > 0f) {
      active.add(ActivePowerBadge(PowerUpType.SKY_JET, skyJetTimer, skyJetMax.coerceAtLeast(1f)))
    }
    if (magnetTimer > 0f) {
      active.add(ActivePowerBadge(PowerUpType.MAGNET, magnetTimer, magnetMax.coerceAtLeast(1f)))
    }
    if (phaseTimer > 0f) {
      active.add(ActivePowerBadge(PowerUpType.PHASE, phaseTimer, phaseMax.coerceAtLeast(1f)))
    }

    return HudSnapshot(
      phase = phase,
      score = score.toInt(),
      bestScore = bestScore,
      distanceMeters = distanceMeters.toInt(),
      bestDistance = bestDistance,
      orbs = orbsCollected,
      totalCoins = totalCoins,
      dodges = dodgesCount,
      combo = combo,
      speedKmh = kotlin.math.round(currentSpeed * KMH_PER_UNIT).toInt(),
      selectedPower = selectedPower,
      selectedSkin = selectedSkin,
      currentRank = RunnerRank.forScore(maxOf(bestScore, score.toInt())),
      activePowers = active,
      shieldCharges = shieldCharges,
      burstCharge = burstCharge,
      burstReady = burstCharge >= 1f,
      isNewBest = isNewBest,
      soundEnabled = soundEnabled,
      hapticsEnabled = hapticsEnabled,
      showControlHint = showControlHint,
      hitFlashAlpha = hitFlashAlpha,
      calloutBanner = calloutBanner,
      calloutColor = calloutColor,
    )
  }

  companion object {
    const val BASE_SPEED = 28.0f // 40 km/h
    const val MAX_SPEED = 42.0f // 60 km/h (unlocked at 50,000 score)
    const val KMH_PER_UNIT = 40f / BASE_SPEED
    const val HIGH_SPEED_SCORE_THRESHOLD = 50_000f
    const val SPAWN_HORIZON_Z = 115f
    const val MAX_JUMP_HEIGHT = 2.28f // strictly below overhead beam height (2.35f)
    const val JUMP_VELOCITY = 13.7f // normal jump apex ~1.92f
    const val GRAVITY_UP = 49f
    const val GRAVITY_DOWN = 72f
    const val SLIDE_DURATION = 0.52f
    const val MAGNET_DURATION = 11.0f
    const val SURGE_DURATION = 4.6f
    const val PHASE_DURATION = 7.2f
    const val SKY_JET_DURATION = 5.2f
    const val DOUBLE_SCORE_DURATION = 7.5f
    const val LEAP_DURATION = 10.0f
  }
}
