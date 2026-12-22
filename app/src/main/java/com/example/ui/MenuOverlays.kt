package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ActivePowerBadge
import com.example.game.HudSnapshot
import com.example.game.PowerUpType
import com.example.game.StartingPower
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OmniGold
import com.example.ui.theme.OutlineSteel
import com.example.ui.theme.PanelNavy
import com.example.ui.theme.PanelNavyElevated
import com.example.ui.theme.PureFrost
import com.example.ui.theme.SoftSlate
import com.example.ui.theme.SolarAmber

private fun StartingPower.icon(): ImageVector = when (this) {
  StartingPower.OMNI_START -> Icons.Rounded.AutoAwesome
  StartingPower.HYPER_SURGE -> Icons.Rounded.Bolt
  StartingPower.AEGIS_SHIELD -> Icons.Rounded.Flight
  StartingPower.SOLAR_MAGNET -> Icons.Rounded.Waves
  StartingPower.PHASE_CLOAK -> Icons.Rounded.BlurOn
}

private fun PowerUpType.icon(): ImageVector = when (this) {
  PowerUpType.SHIELD -> Icons.Rounded.Stars
  PowerUpType.MAGNET -> Icons.Rounded.Waves
  PowerUpType.SURGE -> Icons.Rounded.Bolt
  PowerUpType.PHASE -> Icons.Rounded.BlurOn
  PowerUpType.SKY_JET -> Icons.Rounded.Flight
}

@Composable
fun StartOverlay(
  hud: HudSnapshot,
  onSelectPower: (StartingPower) -> Unit,
  onStart: () -> Unit,
  onOpenSkins: () -> Unit,
  onOpenRanks: () -> Unit,
  onToggleSound: () -> Unit,
) {
  val pulseTransition = rememberInfiniteTransition(label = "run_pulse")
  val runScale by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = 1.035f,
    animationSpec = infiniteRepeatable(
      animation = tween(950, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "run_scale",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top bar: Coins wallet pill (tappable -> Skins shop) + Best score + Sound toggle
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier
          .weight(1f, fill = false)
          .padding(end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = PanelNavy.copy(alpha = 0.82f),
          shape = RoundedCornerShape(50),
          border = BorderStroke(1.5.dp, OmniGold.copy(alpha = 0.65f)),
          modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onOpenSkins)
            .testTag("coins_wallet_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MonetizationOn,
              contentDescription = stringResource(R.string.cd_coins),
              tint = OmniGold,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "${hud.totalCoins}",
              style = MaterialTheme.typography.labelLarge,
              color = OmniGold,
            )
          }
        }

        Surface(
          color = PanelNavy.copy(alpha = 0.82f),
          shape = RoundedCornerShape(50),
          border = BorderStroke(
            width = if (hud.claimableRanksCount > 0) 1.5.dp else 1.dp,
            color = if (hud.claimableRanksCount > 0) OmniGold else hud.currentRank.accent.copy(alpha = 0.65f),
          ),
          modifier = Modifier
            .weight(1f, fill = false)
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onOpenRanks)
            .testTag("open_ranks_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = stringResource(R.string.action_ranks),
              tint = hud.currentRank.accent,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = hud.currentRank.title.uppercase(),
              style = MaterialTheme.typography.labelMedium,
              color = PureFrost,
              maxLines = 1,
              softWrap = false,
              overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (hud.claimableRanksCount > 0) {
              Surface(
                color = OmniGold,
                shape = CircleShape,
              ) {
                Text(
                  text = "${hud.claimableRanksCount}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = DeepNavySurface,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                )
              }
            }
          }
        }
      }

      Surface(
        color = PanelNavy.copy(alpha = 0.72f),
        shape = CircleShape,
        border = BorderStroke(1.dp, OutlineSteel.copy(alpha = 0.6f)),
      ) {
        IconButton(
          onClick = onToggleSound,
          modifier = Modifier.testTag("sound_toggle_menu"),
        ) {
          Icon(
            imageVector = if (hud.soundEnabled) {
              Icons.AutoMirrored.Rounded.VolumeUp
            } else {
              Icons.AutoMirrored.Rounded.VolumeOff
            },
            contentDescription = stringResource(R.string.cd_sound_toggle),
            tint = if (hud.soundEnabled) ElectricCyan else MutedSlate,
          )
        }
      }
    }

    // Center-upper heroic title cleanly framed in open sunset sky
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 72.dp, start = 24.dp, end = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = stringResource(R.string.app_name).uppercase(),
        style = MaterialTheme.typography.displayLarge.copy(
          fontSize = 62.sp,
          letterSpacing = 8.sp,
        ),
        color = PureFrost,
      )
      Spacer(Modifier.height(6.dp))
      Surface(
        color = DeepNavySurface.copy(alpha = 0.56f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
      ) {
        Text(
          text = stringResource(R.string.tagline).uppercase(),
          style = MaterialTheme.typography.labelMedium,
          color = ElectricCyan,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
        )
      }
    }

    // Bottom launcher dock: Starting Superpower selector + RUN CTA
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .widthIn(max = 560.dp)
        .padding(horizontal = 18.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        color = DeepNavySurface.copy(alpha = 0.84f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, OutlineSteel.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = SolarAmber,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.label_starting_power),
              style = MaterialTheme.typography.labelMedium,
              color = SoftSlate,
            )
          }

          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            StartingPower.entries.forEach { power ->
              StartingPowerChip(
                power = power,
                selected = hud.selectedPower == power,
                onClick = { onSelectPower(power) },
              )
            }
          }

          Spacer(Modifier.height(10.dp))

          Text(
            text = hud.selectedPower.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = hud.selectedPower.accent,
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onOpenSkins,
          modifier = Modifier
            .height(60.dp)
            .testTag("open_skins_button"),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.5.dp, hud.selectedSkin.accentColor),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = PanelNavy.copy(alpha = 0.88f),
            contentColor = hud.selectedSkin.accentColor,
          ),
          contentPadding = PaddingValues(horizontal = 18.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Checkroom,
            contentDescription = stringResource(R.string.action_skins),
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_skins),
            style = MaterialTheme.typography.labelLarge,
          )
        }

        Button(
          onClick = onStart,
          modifier = Modifier
            .weight(1f)
            .height(60.dp)
            .scale(runScale)
            .testTag("start_run_button"),
          shape = RoundedCornerShape(20.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = SolarAmber,
            contentColor = DeepNavySurface,
          ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_run),
            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 3.sp),
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      Text(
        text = stringResource(R.string.hint_controls),
        style = MaterialTheme.typography.labelSmall,
        color = SoftSlate.copy(alpha = 0.85f),
      )
    }
  }
}

@Composable
private fun StartingPowerChip(
  power: StartingPower,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val bg = if (selected) power.accent.copy(alpha = 0.22f) else PanelNavy.copy(alpha = 0.8f)
  val border = if (selected) power.accent else OutlineSteel.copy(alpha = 0.45f)

  Surface(
    color = bg,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(if (selected) 2.dp else 1.dp, border),
    modifier = Modifier
      .width(88.dp)
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("power_chip_${power.name.lowercase()}"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = power.icon(),
        contentDescription = power.title,
        tint = if (selected) power.accent else SoftSlate,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = power.title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) PureFrost else SoftSlate,
        maxLines = 1,
      )
      Text(
        text = power.shortTag,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = power.accent,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun RunningHudOverlay(
  hud: HudSnapshot,
  onPause: () -> Unit,
  onToggleSound: () -> Unit,
  onBurst: () -> Unit,
) {
  val pulseTransition = rememberInfiniteTransition(label = "burst_pulse")
  val burstPulse by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = if (hud.burstReady) 1.09f else 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(550, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "burst_scale",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top telemetry row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      // Left: Score, Distance, Orbs
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
          color = DeepNavySurface.copy(alpha = 0.68f),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, OutlineSteel.copy(alpha = 0.5f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column {
              Text(
                text = "${hud.score}",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                color = PureFrost,
              )
              Text(
                text = "${hud.distanceMeters}m · ${hud.speedKmh} km/h",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
              )
            }
            if (hud.combo > 1) {
              Surface(
                color = SolarAmber.copy(alpha = 0.22f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SolarAmber),
              ) {
                Text(
                  text = "×${hud.combo}",
                  style = MaterialTheme.typography.labelLarge,
                  color = OmniGold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }
        }

        // Compact orb counter pill
        Surface(
          color = DeepNavySurface.copy(alpha = 0.62f),
          shape = RoundedCornerShape(50),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MonetizationOn,
              contentDescription = stringResource(R.string.cd_coins),
              tint = OmniGold,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "${hud.orbs}",
              style = MaterialTheme.typography.labelLarge,
              color = OmniGold,
            )
          }
        }

        // Active superpower timers directly visible while running
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
          hud.activePowers.forEach { badge ->
            ActivePowerPill(badge)
          }
        }
      }

      // Right: Sound + Pause (48dp touch targets)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          color = DeepNavySurface.copy(alpha = 0.68f),
          shape = CircleShape,
          border = BorderStroke(1.dp, OutlineSteel.copy(alpha = 0.48f)),
        ) {
          IconButton(
            onClick = onToggleSound,
            modifier = Modifier.testTag("sound_toggle_hud"),
          ) {
            Icon(
              imageVector = if (hud.soundEnabled) {
                Icons.AutoMirrored.Rounded.VolumeUp
              } else {
                Icons.AutoMirrored.Rounded.VolumeOff
              },
              contentDescription = stringResource(R.string.cd_sound_toggle),
              tint = if (hud.soundEnabled) ElectricCyan else MutedSlate,
            )
          }
        }
        Surface(
          color = DeepNavySurface.copy(alpha = 0.68f),
          shape = CircleShape,
          border = BorderStroke(1.dp, OutlineSteel.copy(alpha = 0.48f)),
        ) {
          IconButton(
            onClick = onPause,
            modifier = Modifier.testTag("pause_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Pause,
              contentDescription = stringResource(R.string.cd_pause),
              tint = PureFrost,
            )
          }
        }
      }
    }

    // Center-top power announcement banner
    AnimatedVisibility(
      visible = hud.calloutBanner != null,
      enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.85f),
      exit = fadeOut(tween(240)),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 86.dp),
    ) {
      Surface(
        color = DeepNavySurface.copy(alpha = 0.86f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.5.dp, hud.calloutColor),
      ) {
        Text(
          text = hud.calloutBanner.orEmpty(),
          style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
          color = hud.calloutColor,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
        )
      }
    }

    // Subtle fading first-run gesture guide
    AnimatedVisibility(
      visible = hud.showControlHint,
      enter = fadeIn(tween(250)),
      exit = fadeOut(tween(450)),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 26.dp, start = 20.dp, end = 104.dp),
    ) {
      Surface(
        color = DeepNavySurface.copy(alpha = 0.7f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
      ) {
        Text(
          text = stringResource(R.string.hint_controls),
          style = MaterialTheme.typography.labelSmall,
          color = PureFrost.copy(alpha = 0.92f),
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
      }
    }

    // Bottom-right rechargeable Superpower Burst button
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 18.dp, bottom = 20.dp)
        .scale(burstPulse),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator(
        progress = { hud.burstCharge.coerceIn(0f, 1f) },
        modifier = Modifier.size(72.dp),
        color = if (hud.burstReady) hud.selectedPower.accent else ElectricCyan.copy(alpha = 0.85f),
        trackColor = DeepNavySurface.copy(alpha = 0.55f),
        strokeWidth = 5.dp,
        strokeCap = StrokeCap.Round,
      )
      Surface(
        color = if (hud.burstReady) {
          hud.selectedPower.accent
        } else {
          PanelNavy.copy(alpha = 0.82f)
        },
        shape = CircleShape,
        border = BorderStroke(
          width = if (hud.burstReady) 2.dp else 1.dp,
          color = if (hud.burstReady) Color.White else OutlineSteel,
        ),
        modifier = Modifier
          .size(58.dp)
          .clip(CircleShape)
          .clickable(enabled = hud.burstReady, onClick = onBurst)
          .testTag("burst_button"),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = hud.selectedPower.icon(),
            contentDescription = stringResource(R.string.cd_burst),
            tint = if (hud.burstReady) DeepNavySurface else SoftSlate,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = if (hud.burstReady) {
              stringResource(R.string.action_burst)
            } else {
              "${(hud.burstCharge * 100).toInt()}%"
            },
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = if (hud.burstReady) DeepNavySurface else SoftSlate,
          )
        }
      }
    }
  }
}

@Composable
private fun ActivePowerPill(badge: ActivePowerBadge) {
  Surface(
    color = DeepNavySurface.copy(alpha = 0.72f),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, badge.type.accent.copy(alpha = 0.65f)),
  ) {
    Row(
      modifier = Modifier
        .width(126.dp)
        .padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = badge.type.icon(),
        contentDescription = badge.type.label,
        tint = badge.type.accent,
        modifier = Modifier.size(16.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = badge.type.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = PureFrost,
          )
          Text(
            text = if (badge.charges > 0) "×${badge.charges}" else "${badge.remainingSeconds.toInt() + 1}s",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = badge.type.accent,
          )
        }
        Spacer(Modifier.height(2.dp))
        LinearProgressIndicator(
          progress = { (badge.remainingSeconds / badge.maxSeconds).coerceIn(0f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(50)),
          color = badge.type.accent,
          trackColor = PanelNavyElevated,
        )
      }
    }
  }
}

@Composable
fun PauseOverlay(
  hud: HudSnapshot,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onMenu: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0x99060E1C))
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = PanelNavy.copy(alpha = 0.96f),
      shape = RoundedCornerShape(28.dp),
      border = BorderStroke(1.dp, OutlineSteel),
      modifier = Modifier
        .padding(horizontal = 24.dp)
        .widthIn(max = 380.dp)
        .fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = stringResource(R.string.label_paused),
          style = MaterialTheme.typography.headlineLarge,
          color = PureFrost,
        )

        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          SettingPill(
            label = stringResource(R.string.label_sound),
            enabled = hud.soundEnabled,
            icon = if (hud.soundEnabled) {
              Icons.AutoMirrored.Rounded.VolumeUp
            } else {
              Icons.AutoMirrored.Rounded.VolumeOff
            },
            onClick = onToggleSound,
            modifier = Modifier
              .weight(1f)
              .testTag("pause_sound_toggle"),
          )
          SettingPill(
            label = stringResource(R.string.label_haptics),
            enabled = hud.hapticsEnabled,
            icon = Icons.Rounded.Vibration,
            onClick = onToggleHaptics,
            modifier = Modifier
              .weight(1f)
              .testTag("pause_haptics_toggle"),
          )
        }

        Button(
          onClick = onResume,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("resume_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = SolarAmber,
            contentColor = DeepNavySurface,
          ),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_resume),
            style = MaterialTheme.typography.labelLarge,
          )
        }

        OutlinedButton(
          onClick = onRestart,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("restart_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ElectricCyan)
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_restart),
            style = MaterialTheme.typography.labelLarge,
            color = ElectricCyan,
          )
        }

        OutlinedButton(
          onClick = onMenu,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("menu_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, OutlineSteel),
        ) {
          Icon(Icons.Rounded.Home, contentDescription = null, tint = SoftSlate)
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_menu),
            style = MaterialTheme.typography.labelLarge,
            color = SoftSlate,
          )
        }
      }
    }
  }
}

@Composable
private fun SettingPill(
  label: String,
  enabled: Boolean,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = if (enabled) ElectricCyan.copy(alpha = 0.16f) else PanelNavyElevated,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, if (enabled) ElectricCyan else OutlineSteel),
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (enabled) ElectricCyan else MutedSlate,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (enabled) PureFrost else MutedSlate,
      )
    }
  }
}

@Composable
fun GameOverOverlay(
  hud: HudSnapshot,
  onSelectPower: (StartingPower) -> Unit,
  onOpenSkins: () -> Unit,
  onOpenRanks: () -> Unit,
  onPlayAgain: () -> Unit,
  onMenu: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0x99050C18), Color(0xCC060F1E)),
        ),
      )
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    AnimatedVisibility(
      visible = true,
      enter = fadeIn(tween(220)) + slideInVertically { it / 6 },
    ) {
      Surface(
        color = PanelNavy.copy(alpha = 0.96f),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.5.dp, if (hud.isNewBest) SolarAmber else OutlineSteel),
        modifier = Modifier
          .padding(horizontal = 20.dp)
          .widthIn(max = 420.dp)
          .fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(22.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (hud.isNewBest) {
            Surface(
              color = SolarAmber.copy(alpha = 0.22f),
              shape = RoundedCornerShape(50),
              border = BorderStroke(1.dp, SolarAmber),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.EmojiEvents,
                  contentDescription = null,
                  tint = SolarAmber,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = stringResource(R.string.label_new_best),
                  style = MaterialTheme.typography.labelMedium,
                  color = OmniGold,
                )
              }
            }
            Spacer(Modifier.height(10.dp))
          }

          Text(
            text = stringResource(R.string.label_run_over),
            style = MaterialTheme.typography.headlineLarge,
            color = PureFrost,
          )
          Text(
            text = "${hud.score}",
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 52.sp),
            color = SolarAmber,
          )

          Spacer(Modifier.height(14.dp))

          // 2x2 run stats grid
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StatTile(stringResource(R.string.label_best), "${hud.bestScore}", Modifier.weight(1f))
            StatTile(stringResource(R.string.label_distance), "${hud.distanceMeters}m", Modifier.weight(1f))
          }
          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StatTile(stringResource(R.string.label_cells), "+${hud.orbs}", Modifier.weight(1f), OmniGold)
            StatTile(stringResource(R.string.label_dodges), "${hud.dodges}", Modifier.weight(1f), ElectricCyan)
          }

          Spacer(Modifier.height(16.dp))

          Text(
            text = stringResource(R.string.label_starting_power),
            style = MaterialTheme.typography.labelSmall,
            color = SoftSlate,
          )
          Spacer(Modifier.height(8.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            StartingPower.entries.forEach { power ->
              StartingPowerChip(
                power = power,
                selected = hud.selectedPower == power,
                onClick = { onSelectPower(power) },
              )
            }
          }

          Spacer(Modifier.height(18.dp))

          Button(
            onClick = onPlayAgain,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("run_again_button"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = SolarAmber,
              contentColor = DeepNavySurface,
            ),
            contentPadding = PaddingValues(horizontal = 20.dp),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_run_again),
              style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.sp),
            )
          }

          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = onOpenRanks,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("gameover_ranks_button"),
              shape = RoundedCornerShape(16.dp),
              contentPadding = PaddingValues(horizontal = 8.dp),
              border = BorderStroke(
                width = if (hud.claimableRanksCount > 0) 1.5.dp else 1.dp,
                color = if (hud.claimableRanksCount > 0) OmniGold else hud.currentRank.accent.copy(alpha = 0.7f),
              ),
            ) {
              Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = if (hud.claimableRanksCount > 0) OmniGold else hud.currentRank.accent,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = if (hud.claimableRanksCount > 0) "CLAIM" else stringResource(R.string.action_ranks),
                style = MaterialTheme.typography.labelMedium,
                color = if (hud.claimableRanksCount > 0) OmniGold else PureFrost,
                maxLines = 1,
              )
            }
            OutlinedButton(
              onClick = onOpenSkins,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("gameover_skins_button"),
              shape = RoundedCornerShape(16.dp),
              contentPadding = PaddingValues(horizontal = 8.dp),
              border = BorderStroke(1.dp, OmniGold.copy(alpha = 0.7f)),
            ) {
              Icon(
                imageVector = Icons.Rounded.Checkroom,
                contentDescription = null,
                tint = OmniGold,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.action_skins),
                style = MaterialTheme.typography.labelMedium,
                color = OmniGold,
                maxLines = 1,
              )
            }
            OutlinedButton(
              onClick = onMenu,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("gameover_menu_button"),
              shape = RoundedCornerShape(16.dp),
              contentPadding = PaddingValues(horizontal = 8.dp),
              border = BorderStroke(1.dp, OutlineSteel),
            ) {
              Icon(
                imageVector = Icons.Rounded.Home,
                contentDescription = null,
                tint = SoftSlate,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.action_menu),
                style = MaterialTheme.typography.labelMedium,
                color = SoftSlate,
                maxLines = 1,
              )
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
  valueColor: Color = PureFrost,
) {
  Surface(
    color = PanelNavyElevated,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, OutlineSteel.copy(alpha = 0.55f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = SoftSlate,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = valueColor,
      )
    }
  }
}
