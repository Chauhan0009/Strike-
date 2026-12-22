package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.HudSnapshot
import com.example.game.RunnerRank
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OmniGold
import com.example.ui.theme.OutlineSteel
import com.example.ui.theme.PanelNavy
import com.example.ui.theme.PanelNavyElevated
import com.example.ui.theme.PlasmaMint
import com.example.ui.theme.PureFrost
import com.example.ui.theme.SoftSlate
import com.example.ui.theme.SolarAmber
import java.text.NumberFormat
import java.util.Locale

internal fun formatRankNumber(amount: Int): String =
  NumberFormat.getNumberInstance(Locale.US).format(amount)

internal fun RunnerRank.icon(): ImageVector = when (this) {
  RunnerRank.BRONZE -> Icons.Rounded.Shield
  RunnerRank.SILVER -> Icons.Rounded.MilitaryTech
  RunnerRank.GOLD -> Icons.Rounded.Star
  RunnerRank.PLATINUM -> Icons.Rounded.WorkspacePremium
  RunnerRank.DIAMOND -> Icons.Rounded.Diamond
  RunnerRank.MASTER -> Icons.Rounded.EmojiEvents
  RunnerRank.GRANDMASTER -> Icons.Rounded.AutoAwesome
  RunnerRank.LEGEND -> Icons.Rounded.EmojiEvents
}

@Composable
fun RanksOverlay(
  hud: HudSnapshot,
  onClaimReward: (RunnerRank) -> Unit,
  onClose: () -> Unit,
) {
  val peakScore = maxOf(hud.bestScore, hud.score)
  val currentRank = hud.currentRank
  val nextRank = RunnerRank.nextAfter(currentRank)

  val progress = if (nextRank != null) {
    val span = (nextRank.minScore - currentRank.minScore).coerceAtLeast(1)
    ((peakScore - currentRank.minScore).toFloat() / span.toFloat()).coerceIn(0f, 1f)
  } else {
    1f
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xD6081426), Color(0xEE06101F)),
        ),
      )
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = PanelNavy.copy(alpha = 0.96f),
      shape = RoundedCornerShape(28.dp),
      border = BorderStroke(1.5.dp, OutlineSteel),
      modifier = Modifier
        .padding(horizontal = 14.dp, vertical = 14.dp)
        .widthIn(max = 540.dp)
        .fillMaxSize(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Header: title + close button
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.label_ranks),
              style = MaterialTheme.typography.headlineMedium,
              color = PureFrost,
            )
            Text(
              text = "Bronze → 500,000 Legend",
              style = MaterialTheme.typography.bodyMedium,
              color = SoftSlate,
            )
          }
          Surface(
            color = PanelNavyElevated,
            shape = CircleShape,
            border = BorderStroke(1.dp, OutlineSteel.copy(alpha = 0.7f)),
          ) {
            IconButton(
              onClick = onClose,
              modifier = Modifier.testTag("close_ranks"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_close_ranks),
                tint = PureFrost,
              )
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        // Current Rank summary card with progress bar
        Surface(
          color = Color.Transparent,
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.5.dp, currentRank.accent.copy(alpha = 0.8f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .background(
                Brush.horizontalGradient(
                  listOf(currentRank.accent.copy(alpha = 0.22f), PanelNavyElevated),
                ),
              )
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  color = DeepNavySurface.copy(alpha = 0.85f),
                  shape = CircleShape,
                  border = BorderStroke(2.dp, currentRank.accent),
                  modifier = Modifier.size(48.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = currentRank.icon(),
                      contentDescription = currentRank.title,
                      tint = currentRank.accent,
                      modifier = Modifier.size(26.dp),
                    )
                  }
                }
                Column {
                  Text(
                    text = currentRank.title.uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 1.2.sp,
                    ),
                    color = currentRank.accent,
                  )
                  Text(
                    text = "${stringResource(R.string.label_best)}: ${formatRankNumber(peakScore)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = PureFrost,
                  )
                }
              }

              Surface(
                color = SolarAmber.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.75f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = stringResource(R.string.cd_coins),
                    tint = OmniGold,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = formatRankNumber(hud.totalCoins),
                    style = MaterialTheme.typography.labelLarge,
                    color = OmniGold,
                  )
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = if (nextRank != null) {
                    "Next: ${nextRank.title}"
                  } else {
                    stringResource(R.string.label_max_rank)
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = SoftSlate,
                )
                Text(
                  text = if (nextRank != null) {
                    "${formatRankNumber(peakScore)} / ${formatRankNumber(nextRank.minScore)}"
                  } else {
                    "500,000+"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = currentRank.accent,
                )
              }
              LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(RoundedCornerShape(50)),
                color = currentRank.accent,
                trackColor = DeepNavySurface,
                strokeCap = StrokeCap.Round,
              )
            }
          }
        }

        if (hud.ranksMessage != null) {
          Spacer(Modifier.height(8.dp))
          Surface(
            color = PlasmaMint.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, PlasmaMint.copy(alpha = 0.7f)),
          ) {
            Text(
              text = hud.ranksMessage,
              style = MaterialTheme.typography.labelMedium,
              color = PlasmaMint,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        }

        Spacer(Modifier.height(12.dp))

        // Scrollable rank ladder
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        ) {
          items(RunnerRank.entries, key = { it.name }) { rank ->
            val unlocked = peakScore >= rank.minScore
            val claimed = rank in hud.claimedRanks
            val isCurrent = rank == currentRank
            RankTierRow(
              rank = rank,
              unlocked = unlocked,
              claimed = claimed,
              isCurrent = isCurrent,
              onClaim = { onClaimReward(rank) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RankTierRow(
  rank: RunnerRank,
  unlocked: Boolean,
  claimed: Boolean,
  isCurrent: Boolean,
  onClaim: () -> Unit,
) {
  val canRedeem = unlocked && !claimed && rank.coinReward > 0
  val borderColor = when {
    canRedeem -> OmniGold
    isCurrent -> rank.accent
    unlocked -> rank.accent.copy(alpha = 0.5f)
    else -> OutlineSteel.copy(alpha = 0.4f)
  }

  Surface(
    color = if (isCurrent) PanelNavyElevated else DeepNavySurface.copy(alpha = 0.85f),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(if (canRedeem || isCurrent) 1.5.dp else 1.dp, borderColor),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("rank_row_${rank.name.lowercase()}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Rank badge icon
      Surface(
        color = if (unlocked) rank.accent.copy(alpha = 0.2f) else PanelNavy,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (unlocked) rank.accent else OutlineSteel.copy(alpha = 0.5f)),
        modifier = Modifier.size(46.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = rank.icon(),
            contentDescription = rank.title,
            tint = if (unlocked) rank.accent else MutedSlate,
            modifier = Modifier.size(24.dp),
          )
        }
      }

      // Rank name, threshold, rewards
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = rank.title.uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.6.sp,
            ),
            color = if (unlocked) PureFrost else SoftSlate,
          )
          if (isCurrent) {
            Surface(
              color = rank.accent.copy(alpha = 0.2f),
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = "NOW",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = rank.accent,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
              )
            }
          }
        }

        Text(
          text = if (rank.minScore == 0) "Start rank" else "${formatRankNumber(rank.minScore)} score",
          style = MaterialTheme.typography.labelSmall,
          color = if (unlocked) ElectricCyan else MutedSlate,
        )

        if (rank.coinReward > 0 || rank.bonusLabel != null) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (rank.coinReward > 0) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.MonetizationOn,
                  contentDescription = null,
                  tint = if (unlocked) OmniGold else OmniGold.copy(alpha = 0.55f),
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = "+${formatRankNumber(rank.coinReward)}",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (unlocked) OmniGold else SoftSlate,
                )
              }
            }
            if (rank.bonusLabel != null) {
              Surface(
                color = rank.accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, rank.accent.copy(alpha = 0.55f)),
              ) {
                Text(
                  text = rank.bonusLabel,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                  color = rank.accent,
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
              }
            }
          }
        }
      }

      // Trailing status / redeem CTA (min 48.dp touch height)
      when {
        canRedeem -> {
          Button(
            onClick = onClaim,
            modifier = Modifier
              .height(48.dp)
              .testTag("redeem_rank_${rank.name.lowercase()}"),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = OmniGold,
              contentColor = DeepNavySurface,
            ),
          ) {
            Text(
              text = stringResource(R.string.action_redeem),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
        claimed -> {
          Surface(
            color = PlasmaMint.copy(alpha = 0.14f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PlasmaMint.copy(alpha = 0.5f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = stringResource(R.string.label_claimed),
                tint = PlasmaMint,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = stringResource(R.string.label_claimed),
                style = MaterialTheme.typography.labelSmall,
                color = PlasmaMint,
              )
            }
          }
        }
        rank.coinReward == 0 -> {
          Surface(
            color = PanelNavyElevated,
            shape = RoundedCornerShape(12.dp),
          ) {
            Text(
              text = "TIER 1",
              style = MaterialTheme.typography.labelSmall,
              color = rank.accent,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
          }
        }
        else -> {
          Surface(
            color = PanelNavy,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, OutlineSteel.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = stringResource(R.string.label_locked),
                tint = MutedSlate,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = stringResource(R.string.label_locked),
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
              )
            }
          }
        }
      }
    }
  }
}
