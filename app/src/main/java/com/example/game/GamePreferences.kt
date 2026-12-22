package com.example.game

import android.content.Context
import android.content.SharedPreferences

class GamePreferences(context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  var bestScore: Int
    get() = prefs.getInt(KEY_BEST_SCORE, 0)
    set(value) {
      if (value > bestScore) prefs.edit().putInt(KEY_BEST_SCORE, value).apply()
    }

  var bestDistance: Int
    get() = prefs.getInt(KEY_BEST_DISTANCE, 0)
    set(value) {
      if (value > bestDistance) prefs.edit().putInt(KEY_BEST_DISTANCE, value).apply()
    }

  var totalCoins: Int
    get() = prefs.getInt(KEY_TOTAL_COINS, 0)
    set(value) {
      prefs.edit().putInt(KEY_TOTAL_COINS, value.coerceAtLeast(0)).apply()
    }

  var selectedPower: StartingPower
    get() {
      val name = prefs.getString(KEY_SELECTED_POWER, StartingPower.OMNI_START.name)
      return runCatching { StartingPower.valueOf(name ?: "") }
        .getOrDefault(StartingPower.OMNI_START)
    }
    set(value) {
      prefs.edit().putString(KEY_SELECTED_POWER, value.name).apply()
    }

  var selectedSkin: RunnerSkin
    get() {
      val name = prefs.getString(KEY_SELECTED_SKIN, RunnerSkin.VOLT.name)
      return runCatching { RunnerSkin.valueOf(name ?: "") }
        .getOrDefault(RunnerSkin.VOLT)
    }
    set(value) {
      prefs.edit().putString(KEY_SELECTED_SKIN, value.name).apply()
    }

  var unlockedSkins: Set<RunnerSkin>
    get() {
      val raw = prefs.getStringSet(KEY_UNLOCKED_SKINS, null)
      val parsed = raw?.mapNotNull { name ->
        runCatching { RunnerSkin.valueOf(name) }.getOrNull()
      }?.toMutableSet() ?: mutableSetOf()
      parsed.add(RunnerSkin.VOLT)
      return parsed
    }
    set(value) {
      val names = (value + RunnerSkin.VOLT).map { it.name }.toSet()
      prefs.edit().putStringSet(KEY_UNLOCKED_SKINS, names).apply()
    }

  var claimedRanks: Set<RunnerRank>
    get() {
      val raw = prefs.getStringSet(KEY_CLAIMED_RANKS, null) ?: return emptySet()
      return raw.mapNotNull { name ->
        runCatching { RunnerRank.valueOf(name) }.getOrNull()
      }.toSet()
    }
    set(value) {
      val names = value.map { it.name }.toSet()
      prefs.edit().putStringSet(KEY_CLAIMED_RANKS, names).apply()
    }

  var soundEnabled: Boolean
    get() = prefs.getBoolean(KEY_SOUND_ENABLED, true)
    set(value) {
      prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()
    }

  var hapticsEnabled: Boolean
    get() = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
    set(value) {
      prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, value).apply()
    }

  companion object {
    private const val PREFS_NAME = "stride_runner_prefs"
    private const val KEY_BEST_SCORE = "best_score"
    private const val KEY_BEST_DISTANCE = "best_distance"
    private const val KEY_TOTAL_COINS = "total_coins"
    private const val KEY_SELECTED_POWER = "selected_power"
    private const val KEY_SELECTED_SKIN = "selected_skin"
    private const val KEY_UNLOCKED_SKINS = "unlocked_skins"
    private const val KEY_CLAIMED_RANKS = "claimed_ranks"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
  }
}
