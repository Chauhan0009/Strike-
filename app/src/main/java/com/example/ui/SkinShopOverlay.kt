package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.HudSnapshot
import com.example.game.RunnerSkin
import com.example.game.drawSkinPreviewRunner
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

@Composable
fun SkinShopOverlay(
  hud: HudSnapshot,
  onBuyOrEquip: (RunnerSkin) -> Unit,
  onClose: () -> Unit,
) {
  val strideTransition = rememberInfiniteTransition(label = "preview_stride")
  val previewStride by strideTransition.animateFloat(
    initialValue = 0f,
    targetValue = 6.283f,
    animationSpec = infiniteRepeatable(
      animation = tween(820, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "stride_phase",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xD6081426), Color(0xEC06101F)),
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
        .padding(horizontal = 16.dp, vertical = 18.dp)
        .widthIn(max = 520.dp)
        .fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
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
              text = stringResource(R.string.label_skin_shop),
              style = MaterialTheme.typography.headlineMedium,
              color = PureFrost,
            )
            Text(
              text = "Collect coins in runs to unlock skins",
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
              modifier = Modifier.testTag("close_skin_shop"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_close_shop),
                tint = PureFrost,
              )
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        // Live coins wallet bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = SolarAmber.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.5.dp, SolarAmber),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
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
                text = "${hud.totalCoins} ${stringResource(R.string.label_cells)}",
                style = MaterialTheme.typography.labelLarge,
                color = OmniGold,
              )
            }
          }

          if (hud.shopMessage != null) {
            Text(
              text = hud.shopMessage,
              style = MaterialTheme.typography.labelMedium,
              color = ElectricCyan,
              modifier = Modifier.padding(start = 8.dp),
            )
          }
        }

        Spacer(Modifier.height(14.dp))

        // 2-column grid of all 6 runner skins with live preview + coin price
        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          contentPadding = PaddingValues(bottom = 6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false),
        ) {
          items(RunnerSkin.entries, key = { it.name }) { skin ->
            val owned = skin in hud.unlockedSkins
            val equipped = hud.selectedSkin == skin
            val canAfford = hud.totalCoins >= skin.priceCoins
            SkinCard(
              skin = skin,
              stride = previewStride,
              owned = owned,
              equipped = equipped,
              canAfford = canAfford,
              onClick = { onBuyOrEquip(skin) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SkinCard(
  skin: RunnerSkin,
  stride: Float,
  owned: Boolean,
  equipped: Boolean,
  canAfford: Boolean,
  onClick: () -> Unit,
) {
  val borderColor = when {
    equipped -> skin.accentColor
    owned -> OutlineSteel
    canAfford -> SolarAmber.copy(alpha = 0.7f)
    else -> OutlineSteel.copy(alpha = 0.4f)
  }

  Surface(
    color = PanelNavyElevated,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(if (equipped) 2.dp else 1.dp, borderColor),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("skin_card_${skin.name.lowercase()}"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Live mini runner preview matching the real in-game character
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(92.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            Brush.verticalGradient(
              colors = listOf(Color(0xFF0C1A33), skin.accentColor.copy(alpha = 0.16f)),
            ),
          ),
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawSkinPreviewRunner(skin = skin, stride = stride)
        }
        if (equipped) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = stringResource(R.string.label_equipped),
            tint = PlasmaMint,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(6.dp)
              .size(20.dp),
          )
        } else if (!owned) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = if (canAfford) OmniGold else MutedSlate,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(6.dp)
              .size(18.dp),
          )
        }
      }

      Spacer(Modifier.height(8.dp))

      Text(
        text = skin.title.uppercase(),
        style = MaterialTheme.typography.titleMedium.copy(
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.8.sp,
        ),
        color = PureFrost,
      )

      Spacer(Modifier.height(6.dp))

      Button(
        onClick = onClick,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("skin_action_${skin.name.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = when {
            equipped -> PlasmaMint.copy(alpha = 0.2f)
            owned -> skin.accentColor
            canAfford -> SolarAmber
            else -> DeepNavySurface
          },
          contentColor = when {
            equipped -> PlasmaMint
            owned -> DeepNavySurface
            canAfford -> DeepNavySurface
            else -> MutedSlate
          },
        ),
      ) {
        when {
          equipped -> {
            Text(
              text = stringResource(R.string.label_equipped),
              style = MaterialTheme.typography.labelMedium,
            )
          }
          owned -> {
            Text(
              text = stringResource(R.string.action_equip),
              style = MaterialTheme.typography.labelMedium,
            )
          }
          else -> {
            Icon(
              imageVector = Icons.Rounded.MonetizationOn,
              contentDescription = null,
              tint = if (canAfford) DeepNavySurface else OmniGold.copy(alpha = 0.65f),
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = "${skin.priceCoins}",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}
