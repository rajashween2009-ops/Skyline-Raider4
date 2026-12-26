package com.example.game.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.assets.GameAssetIds
import com.example.game.assets.WorldId
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.BerryCoralDeep
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.CreamPanel
import com.example.ui.theme.CreamShadow
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.InkEspressoSoft
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SkyTealDeep
import com.example.ui.theme.SunbeamGold
import com.example.ui.theme.SunbeamGoldDeep
import com.example.ui.theme.TangerineDeep
import com.example.ui.theme.TangerinePop

/**
 * Store tab listing all 5 world sceneries — players can buy any scenery immediately
 * with coins or equip it for free once unlocked through campaign stars.
 */
@Composable
internal fun SceneryStoreContent(
    ownedWorlds: Set<WorldId>,
    selectedScenery: WorldId,
    coins: Int,
    onBuyOrSelect: (WorldId) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 175.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("store_scenery_grid"),
    ) {
        items(WorldId.entries, key = { it.name }) { world ->
            SceneryStoreCard(
                world = world,
                owned = world in ownedWorlds,
                active = world == selectedScenery,
                coins = coins,
                onAction = { onBuyOrSelect(world) },
            )
        }
    }
}

@Composable
private fun SceneryStoreCard(
    world: WorldId,
    owned: Boolean,
    active: Boolean,
    coins: Int,
    onAction: () -> Unit,
) {
    val canBuy = owned || coins >= world.sceneryCostCoins
    val accent = when (world) {
        WorldId.DESERT_CANYON -> TangerinePop
        WorldId.NEON_CITY -> SkyTeal
        WorldId.SNOWY_MOUNTAINS -> SageGreen
        WorldId.ROADWAYS -> SunbeamGold
        WorldId.SPACE -> BerryCoral
    }
    val accentDeep = when (world) {
        WorldId.DESERT_CANYON -> TangerineDeep
        WorldId.NEON_CITY -> SkyTealDeep
        WorldId.SNOWY_MOUNTAINS -> SageGreenDeep
        WorldId.ROADWAYS -> SunbeamGoldDeep
        WorldId.SPACE -> BerryCoralDeep
    }

    CartoonPanel(
        fillColor = if (active) SageGreen.copy(alpha = 0.25f) else CreamPanel,
        shadowColor = if (active) SageGreenDeep else CreamShadow,
        cornerRadius = 16.dp,
        lipHeight = 4.dp,
        modifier = Modifier
            .height(218.dp)
            .testTag("store_scenery_card_${world.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(2.dp, InkEspresso, RoundedCornerShape(12.dp)),
            ) {
                Image(
                    painter = painterResource(GameAssetIds.horizonFor(world)),
                    contentDescription = world.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (owned) 1f else 0.72f),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(if (owned) SageGreen else accent)
                        .border(1.8.dp, InkEspresso, CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    if (owned) {
                        Text(
                            text = if (active) {
                                stringResource(R.string.scenery_active)
                            } else {
                                stringResource(R.string.scenery_owned)
                            },
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            color = InkEspresso,
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = InkEspresso,
                                modifier = Modifier.size(10.dp),
                            )
                            Text(
                                text = stringResource(R.string.scenery_star_alt_fmt, world.starsRequired),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.5.sp,
                                color = if (world == WorldId.ROADWAYS || world == WorldId.SNOWY_MOUNTAINS) InkEspresso else CreamHighlight,
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = world.displayName,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = InkEspresso,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = world.sceneryTagline,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = InkEspressoSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            CartoonButton(
                onClick = onAction,
                enabled = !active && canBuy,
                fillColor = when {
                    active -> SageGreen
                    owned -> SkyTeal
                    else -> SunbeamGold
                },
                shadowColor = when {
                    active -> SageGreenDeep
                    owned -> SkyTealDeep
                    else -> SunbeamGoldDeep
                },
                cornerRadius = 12.dp,
                lipHeight = 3.dp,
                borderWidth = 2.2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("store_scenery_button_${world.name.lowercase()}"),
            ) {
                when {
                    active -> {
                        Icon(Icons.Rounded.Check, null, tint = InkEspresso, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.scenery_active),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = InkEspresso,
                        )
                    }
                    owned -> Text(
                        text = stringResource(R.string.scenery_apply),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = CreamHighlight,
                    )
                    else -> {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formatCoins(world.sceneryCostCoins),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = InkEspresso,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
