package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MagnetViolet
import com.example.ui.theme.OmniGold
import com.example.ui.theme.PlasmaMint
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCoral

enum class GamePhase {
  MENU,
  RUNNING,
  PAUSED,
  GAME_OVER,
}

enum class SkinTier(
  val label: String,
  val accent: Color,
) {
  STANDARD("STANDARD", ElectricCyan),
  EPIC("EPIC", MagnetViolet),
  LEGENDARY("LEGENDARY", OmniGold),
}

enum class RunnerRank(
  val title: String,
  val minScore: Int,
  val coinReward: Int,
  val accent: Color,
  val bonusLabel: String? = null,
) {
  BRONZE("Bronze", 0, 0, Color(0xFFD08C60)),
  SILVER("Silver", 5_000, 100, Color(0xFFC8D6E5)),
  GOLD("Gold", 15_000, 250, SolarAmber),
  PLATINUM("Platinum", 35_000, 500, ElectricCyan),
  DIAMOND("Diamond", 50_000, 800, Color(0xFF7BF1FF), "60 km/h"),
  MASTER("Master", 120_000, 1_500, MagnetViolet),
  GRANDMASTER("Grandmaster", 250_000, 3_000, SolarCoral),
  LEGEND("Legend", 500_000, 10_000, OmniGold, "Apex Skin");

  companion object {
    fun forScore(score: Int): RunnerRank =
      entries.lastOrNull { score >= it.minScore } ?: BRONZE

    fun nextAfter(rank: RunnerRank): RunnerRank? =
      entries.getOrNull(rank.ordinal + 1)
  }
}

enum class RunnerSkin(
  val title: String,
  val tier: SkinTier,
  val priceCoins: Int,
  val bodyColor: Color,
  val accentColor: Color,
  val visorColor: Color,
  val trailColor: Color,
) {
  // STANDARD TIER (0 - 340 coins)
  VOLT(
    title = "Volt",
    tier = SkinTier.STANDARD,
    priceCoins = 0,
    bodyColor = Color(0xFF16243E),
    accentColor = ElectricCyan,
    visorColor = Color(0xFFFFFFFF),
    trailColor = ElectricCyan,
  ),
  SOLAR_FLARE(
    title = "Solar",
    tier = SkinTier.STANDARD,
    priceCoins = 120,
    bodyColor = Color(0xFF4B1F0A),
    accentColor = SolarAmber,
    visorColor = OmniGold,
    trailColor = SolarAmber,
  ),
  EMERALD_PULSE(
    title = "Emerald",
    tier = SkinTier.STANDARD,
    priceCoins = 220,
    bodyColor = Color(0xFF0B352D),
    accentColor = PlasmaMint,
    visorColor = Color(0xFFE0FFF4),
    trailColor = PlasmaMint,
  ),
  STEEL_DRIFT(
    title = "Steel",
    tier = SkinTier.STANDARD,
    priceCoins = 340,
    bodyColor = Color(0xFF2B3A4D),
    accentColor = Color(0xFFA6D8FF),
    visorColor = Color(0xFFFFFFFF),
    trailColor = Color(0xFFA6D8FF),
  ),

  // EPIC TIER (900 - 2,000 coins)
  PHANTOM_VIOLET(
    title = "Phantom",
    tier = SkinTier.EPIC,
    priceCoins = 900,
    bodyColor = Color(0xFF281642),
    accentColor = MagnetViolet,
    visorColor = Color(0xFFF3DEFF),
    trailColor = MagnetViolet,
  ),
  CRIMSON_APEX(
    title = "Crimson",
    tier = SkinTier.EPIC,
    priceCoins = 1250,
    bodyColor = Color(0xFF3E121B),
    accentColor = SolarCoral,
    visorColor = Color(0xFFFFD8D6),
    trailColor = SolarCoral,
  ),
  FROST_SHARD(
    title = "Frost",
    tier = SkinTier.EPIC,
    priceCoins = 1600,
    bodyColor = Color(0xFF0E2B4D),
    accentColor = Color(0xFF7BF1FF),
    visorColor = Color(0xFFEBFBFF),
    trailColor = Color(0xFF7BF1FF),
  ),
  VIPER_NEON(
    title = "Viper",
    tier = SkinTier.EPIC,
    priceCoins = 2000,
    bodyColor = Color(0xFF17261E),
    accentColor = Color(0xFF8CFF4D),
    visorColor = Color(0xFFF0FFE3),
    trailColor = Color(0xFF8CFF4D),
  ),

  // LEGENDARY TIER (4,000 - 9,500 coins)
  CELESTIAL_GOLD(
    title = "Gold",
    tier = SkinTier.LEGENDARY,
    priceCoins = 4000,
    bodyColor = Color(0xFF5A420C),
    accentColor = OmniGold,
    visorColor = Color(0xFFFFFFFF),
    trailColor = OmniGold,
  ),
  NOVA_FLARE(
    title = "Nova",
    tier = SkinTier.LEGENDARY,
    priceCoins = 5500,
    bodyColor = Color(0xFF1D1040),
    accentColor = Color(0xFFFF8833),
    visorColor = OmniGold,
    trailColor = Color(0xFFFF8833),
  ),
  CYBER_ROSE(
    title = "Cyber",
    tier = SkinTier.LEGENDARY,
    priceCoins = 7200,
    bodyColor = Color(0xFF1A1026),
    accentColor = Color(0xFFFF3DA5),
    visorColor = Color(0xFF66F7FF),
    trailColor = Color(0xFFFF3DA5),
  ),
  APEX_CROWN(
    title = "Apex",
    tier = SkinTier.LEGENDARY,
    priceCoins = 9500,
    bodyColor = Color(0xFFEAF2FF),
    accentColor = Color(0xFFFFBE2E),
    visorColor = Color(0xFF0C182D),
    trailColor = OmniGold,
  ),
}

enum class StartingPower(
  val title: String,
  val shortTag: String,
  val summary: String,
  val accent: Color,
) {
  OMNI_START(
    title = "Omni",
    shortTag = "ALL 4",
    summary = "Turbo, Magnet, Focus & High Jump — one hit ends it",
    accent = OmniGold,
  ),
  HYPER_SURGE(
    title = "Turbo",
    shortTag = "2× PTS",
    summary = "High speed & double score — dodge every obstacle",
    accent = SolarAmber,
  ),
  AEGIS_SHIELD(
    title = "Leap",
    shortTag = "HIGH",
    summary = "Super-high float jumps to clear barriers",
    accent = ElectricCyan,
  ),
  SOLAR_MAGNET(
    title = "Magnet",
    shortTag = "14s",
    summary = "Wide coin pickup reach across all lanes",
    accent = MagnetViolet,
  ),
  PHASE_CLOAK(
    title = "Focus",
    shortTag = "SLOW",
    summary = "Slow-motion precision dodging for 9s",
    accent = PlasmaMint,
  ),
}

enum class PowerUpType(
  val label: String,
  val accent: Color,
) {
  SHIELD("2× PTS", ElectricCyan),
  MAGNET("MAGNET", MagnetViolet),
  SURGE("TURBO", SolarAmber),
  PHASE("FOCUS", PlasmaMint),
  SKY_JET("SKY JET", OmniGold),
}

enum class ObstacleKind {
  LOW_BARRIER,
  OVERHEAD_BEAM,
  FULL_WALL,
  MOVING_DRONE,
}

enum class SoundCue {
  LANE_SWIPE,
  JUMP,
  SLIDE,
  COIN,
  POWER_UP,
  SHIELD_BLOCK,
  OBSTACLE_SMASH,
  BURST,
  NEAR_MISS,
  CRASH,
}

enum class HapticCue {
  LIGHT,
  MEDIUM,
  HEAVY,
}

data class Obstacle(
  val id: Int,
  val kind: ObstacleKind,
  var lane: Int, // -1, 0, 1
  var laneX: Float, // smooth lane coordinate [-1f..1f]
  var z: Float, // world distance ahead of runner (0 = runner plane)
  var movePhase: Float = 0f,
  var smashed: Boolean = false,
  var hitProcessed: Boolean = false,
  var nearMissAwarded: Boolean = false,
  var phasedThrough: Boolean = false,
  var passAlpha: Float = 1f,
)

data class Coin(
  val id: Int,
  val laneX: Float, // fixed lane position — never moves!
  val y: Float, // fixed height above deck — never moves!
  var z: Float,
  var collected: Boolean = false,
)

data class PowerUpPickup(
  val id: Int,
  val type: PowerUpType,
  val lane: Int,
  var z: Float,
  var collected: Boolean = false,
)

data class Particle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var size: Float,
  var life: Float,
  val maxLife: Float,
  val color: Color,
  val isRing: Boolean = false,
)

data class Afterimage(
  val laneX: Float,
  val height: Float,
  val slideAmount: Float,
  val tilt: Float,
  var life: Float,
  val maxLife: Float,
  val color: Color,
)

data class FloatingCallout(
  val id: Int,
  val text: String,
  var screenYBias: Float,
  var screenXBias: Float,
  var life: Float,
  val maxLife: Float,
  val color: Color,
)

data class ActivePowerBadge(
  val type: PowerUpType,
  val remainingSeconds: Float,
  val maxSeconds: Float,
  val charges: Int = 0,
)

data class HudSnapshot(
  val phase: GamePhase = GamePhase.MENU,
  val score: Int = 0,
  val bestScore: Int = 0,
  val distanceMeters: Int = 0,
  val bestDistance: Int = 0,
  val orbs: Int = 0,
  val totalCoins: Int = 0,
  val dodges: Int = 0,
  val combo: Int = 1,
  val speedKmh: Int = 0,
  val selectedPower: StartingPower = StartingPower.OMNI_START,
  val selectedSkin: RunnerSkin = RunnerSkin.VOLT,
  val unlockedSkins: Set<RunnerSkin> = setOf(RunnerSkin.VOLT),
  val isSkinShopOpen: Boolean = false,
  val shopMessage: String? = null,
  val currentRank: RunnerRank = RunnerRank.BRONZE,
  val claimedRanks: Set<RunnerRank> = emptySet(),
  val claimableRanksCount: Int = 0,
  val isRanksOpen: Boolean = false,
  val ranksMessage: String? = null,
  val activePowers: List<ActivePowerBadge> = emptyList(),
  val shieldCharges: Int = 0,
  val burstCharge: Float = 0.65f,
  val burstReady: Boolean = false,
  val isNewBest: Boolean = false,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val showControlHint: Boolean = true,
  val hitFlashAlpha: Float = 0f,
  val calloutBanner: String? = null,
  val calloutColor: Color = SolarAmber,
)
