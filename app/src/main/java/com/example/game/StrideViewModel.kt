package com.example.game

import android.app.Application
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class StrideViewModel(application: Application) : AndroidViewModel(application) {
  private val prefs = GamePreferences(application)
  private val soundEngine = SoundEngine().apply { enabled = prefs.soundEnabled }

  private val _haptics = MutableSharedFlow<HapticCue>(extraBufferCapacity = 8)
  val haptics: SharedFlow<HapticCue> = _haptics.asSharedFlow()

  private var unlockedSkins: MutableSet<RunnerSkin> = prefs.unlockedSkins.toMutableSet()
  private var claimedRanks: MutableSet<RunnerRank> = prefs.claimedRanks.toMutableSet()
  private var isSkinShopOpen: Boolean = false
  private var shopMessage: String? = null
  private var isRanksOpen: Boolean = false
  private var ranksMessage: String? = null

  val engine = StrideEngine(
    onSound = { cue, combo -> soundEngine.play(cue, combo) },
    onHaptic = { cue -> if (prefs.hapticsEnabled) _haptics.tryEmit(cue) },
  ).apply {
    bestScore = prefs.bestScore
    bestDistance = prefs.bestDistance
    totalCoins = prefs.totalCoins
    selectedPower = prefs.selectedPower
    selectedSkin = prefs.selectedSkin.takeIf { it in unlockedSkins } ?: RunnerSkin.VOLT
  }

  // Invalidated each animation frame so ONLY the Canvas draw scope re-executes at 60/120Hz
  val renderFrameTick = mutableLongStateOf(0L)

  private val _hud = MutableStateFlow(buildSnapshot())
  val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

  private var lastHudSyncNanos = 0L
  private var lastPhase = engine.phase

  fun onFrame(frameNanos: Long, dt: Float) {
    val prevPhase = engine.phase
    val prevCoins = engine.totalCoins
    engine.step(dt)
    renderFrameTick.longValue = frameNanos

    // Persist coin balance immediately when collected or on run end
    if (engine.totalCoins != prevCoins) {
      prefs.totalCoins = engine.totalCoins
    }
    if (prevPhase == GamePhase.RUNNING && engine.phase == GamePhase.GAME_OVER) {
      prefs.bestScore = engine.bestScore
      prefs.bestDistance = engine.bestDistance
      prefs.totalCoins = engine.totalCoins
    }

    // Throttle HUD StateFlow updates (~24Hz) or emit immediately on phase change
    if (engine.phase != lastPhase || frameNanos - lastHudSyncNanos > 40_000_000L) {
      lastPhase = engine.phase
      lastHudSyncNanos = frameNanos
      _hud.value = buildSnapshot()
    }
  }

  fun selectStartingPower(power: StartingPower) {
    engine.selectedPower = power
    prefs.selectedPower = power
    syncHud()
  }

  fun openSkinShop() {
    isRanksOpen = false
    ranksMessage = null
    isSkinShopOpen = true
    shopMessage = null
    syncHud()
  }

  fun closeSkinShop() {
    isSkinShopOpen = false
    shopMessage = null
    syncHud()
  }

  fun openRanks() {
    isSkinShopOpen = false
    shopMessage = null
    isRanksOpen = true
    ranksMessage = null
    syncHud()
  }

  fun closeRanks() {
    isRanksOpen = false
    ranksMessage = null
    syncHud()
  }

  fun claimRankReward(rank: RunnerRank) {
    val peakScore = maxOf(engine.bestScore, engine.score.toInt())
    if (rank.coinReward <= 0 || peakScore < rank.minScore || rank in claimedRanks) {
      return
    }
    claimedRanks.add(rank)
    prefs.claimedRanks = claimedRanks
    engine.totalCoins += rank.coinReward
    prefs.totalCoins = engine.totalCoins
    if (peakScore > engine.bestScore) {
      engine.bestScore = peakScore
      prefs.bestScore = peakScore
    }
    val bonusText = if (rank == RunnerRank.LEGEND && RunnerSkin.APEX_CROWN !in unlockedSkins) {
      unlockedSkins.add(RunnerSkin.APEX_CROWN)
      prefs.unlockedSkins = unlockedSkins
      " + Apex skin!"
    } else {
      ""
    }
    ranksMessage = "+${java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(rank.coinReward)} coins redeemed$bonusText"
    soundEngine.play(SoundCue.BURST, 1)
    if (prefs.hapticsEnabled) _haptics.tryEmit(HapticCue.HEAVY)
    syncHud()
  }

  fun buyOrEquipSkin(skin: RunnerSkin) {
    if (skin in unlockedSkins) {
      engine.selectedSkin = skin
      prefs.selectedSkin = skin
      shopMessage = "${skin.title.uppercase()} equipped"
      soundEngine.play(SoundCue.LANE_SWIPE, 1)
      if (prefs.hapticsEnabled) _haptics.tryEmit(HapticCue.LIGHT)
      syncHud()
      return
    }

    val price = skin.priceCoins
    if (engine.totalCoins >= price) {
      engine.totalCoins -= price
      prefs.totalCoins = engine.totalCoins
      unlockedSkins.add(skin)
      prefs.unlockedSkins = unlockedSkins
      engine.selectedSkin = skin
      prefs.selectedSkin = skin
      shopMessage = "${skin.title.uppercase()} unlocked!"
      soundEngine.play(SoundCue.POWER_UP, 1)
      if (prefs.hapticsEnabled) _haptics.tryEmit(HapticCue.MEDIUM)
    } else {
      val need = price - engine.totalCoins
      shopMessage = "Need $need more coins"
      soundEngine.play(SoundCue.SLIDE, 1)
      if (prefs.hapticsEnabled) _haptics.tryEmit(HapticCue.LIGHT)
    }
    syncHud()
  }

  fun startRun() {
    isSkinShopOpen = false
    shopMessage = null
    isRanksOpen = false
    ranksMessage = null
    engine.startRun(engine.selectedPower)
    syncHud()
  }

  fun pause() {
    engine.pause()
    syncHud()
  }

  fun resume() {
    engine.resume()
    syncHud()
  }

  fun returnToMenu() {
    isSkinShopOpen = false
    shopMessage = null
    isRanksOpen = false
    ranksMessage = null
    engine.returnToMenu()
    syncHud()
  }

  fun toggleSound() {
    val next = !prefs.soundEnabled
    prefs.soundEnabled = next
    soundEngine.enabled = next
    syncHud()
  }

  fun toggleHaptics() {
    val next = !prefs.hapticsEnabled
    prefs.hapticsEnabled = next
    syncHud()
  }

  fun onSwipeLeft() = engine.moveLeft()
  fun onSwipeRight() = engine.moveRight()
  fun onSwipeUp() = engine.jump()
  fun onSwipeDown() = engine.slide()
  fun onLaneTap(lane: Int) = engine.steerToLane(lane)
  fun onBurst() {
    engine.triggerBurst()
    syncHud()
  }

  private fun buildSnapshot(): HudSnapshot {
    val peakScore = maxOf(engine.bestScore, engine.score.toInt())
    val claimableCount = RunnerRank.entries.count { rank ->
      rank.coinReward > 0 && peakScore >= rank.minScore && rank !in claimedRanks
    }
    return engine.buildHudSnapshot(
      soundEnabled = prefs.soundEnabled,
      hapticsEnabled = prefs.hapticsEnabled,
    ).copy(
      unlockedSkins = unlockedSkins.toSet(),
      isSkinShopOpen = isSkinShopOpen,
      shopMessage = shopMessage,
      claimedRanks = claimedRanks.toSet(),
      claimableRanksCount = claimableCount,
      isRanksOpen = isRanksOpen,
      ranksMessage = ranksMessage,
    )
  }

  private fun syncHud() {
    lastPhase = engine.phase
    _hud.value = buildSnapshot()
  }

  override fun onCleared() {
    super.onCleared()
    soundEngine.release()
  }
}
