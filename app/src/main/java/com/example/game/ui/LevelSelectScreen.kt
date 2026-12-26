package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.assets.DesertCanyonPalette
import com.example.game.assets.GameAssetIds
import com.example.game.assets.WorldId
import com.example.game.data.LevelCatalog
import com.example.game.data.LevelConfig
import com.example.game.data.LevelRecord
import com.example.game.data.ProgressSnapshot
import com.example.game.data.RpgCatalog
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
import kotlin.math.roundToInt

/**
 * Interactive World Map with a connected winding route of 10 story missions per world
 * plus a right-side Story Mission Briefing panel showing chapter info, bonus XP, loot hints, and launch button.
 */
@Composable
fun LevelSelectScreen(
    selectedWorld: WorldId,
    progress: ProgressSnapshot,
    onSelectWorld: (WorldId) -> Unit,
    onSelectLevel: (Int) -> Unit,
    onStartEndless: (WorldId) -> Unit,
    onToggleAceMode: () -> Unit,
    onOpenDrones: () -> Unit,
    onOpenGarage: () -> Unit,
    onBackToMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToMenu)
    val recordMap = remember(progress.records) { progress.records.associateBy { it.levelNumber } }
    val worldLevels = remember(selectedWorld) { LevelCatalog.levelsForWorld(selectedWorld) }
    val worldUnlocked = selectedWorld in progress.unlockedWorlds
    val worldPalette = DesertCanyonPalette.paletteFor(selectedWorld)

    // Pick highest unlocked mission in this world by default
    var focusedLevelNumber by remember(selectedWorld) {
        mutableIntStateOf(
            worldLevels.lastOrNull { (recordMap[it.number]?.isUnlocked == true) }?.number
                ?: worldLevels.first().number,
        )
    }
    LaunchedEffect(selectedWorld, progress.records) {
        if (worldLevels.none { it.number == focusedLevelNumber }) {
            focusedLevelNumber = worldLevels.lastOrNull { recordMap[it.number]?.isUnlocked == true }?.number
                ?: worldLevels.first().number
        }
    }

    val focusedConfig = worldLevels.firstOrNull { it.number == focusedLevelNumber } ?: worldLevels.first()
    val focusedRecord = recordMap[focusedConfig.number] ?: LevelRecord(focusedConfig.number)
    val focusedBrief = remember(focusedConfig.number) { RpgCatalog.storyBriefingFor(focusedConfig.number) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(worldPalette.skyTop),
    ) {
        Image(
            painter = painterResource(GameAssetIds.horizonFor(selectedWorld)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.55f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x882A1A14),
                            Color(0x382A1A14),
                            Color(0x882A1A14),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top bar: Back, World tabs, Stars, Coins, Garage
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    CartoonIconButton(
                        onClick = onBackToMenu,
                        fillColor = CreamPanel,
                        shadowColor = CreamShadow,
                        modifier = Modifier.testTag("level_select_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = InkEspresso,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        for (w in WorldId.entries) {
                            val unlocked = w in progress.unlockedWorlds
                            val isSelected = w == selectedWorld
                            val accent = when (w) {
                                WorldId.DESERT_CANYON -> TangerinePop
                                WorldId.NEON_CITY -> SkyTeal
                                WorldId.SNOWY_MOUNTAINS -> SageGreen
                                WorldId.ROADWAYS -> SunbeamGold
                                WorldId.SPACE -> BerryCoral
                            }
                            val accentDeep = when (w) {
                                WorldId.DESERT_CANYON -> TangerineDeep
                                WorldId.NEON_CITY -> SkyTealDeep
                                WorldId.SNOWY_MOUNTAINS -> SageGreenDeep
                                WorldId.ROADWAYS -> SunbeamGoldDeep
                                WorldId.SPACE -> BerryCoralDeep
                            }
                            val activeTextCol = if (w == WorldId.ROADWAYS) InkEspresso else CreamHighlight
                            CartoonButton(
                                onClick = { onSelectWorld(w) },
                                fillColor = if (isSelected) accent else CreamPanel,
                                shadowColor = if (isSelected) accentDeep else CreamShadow,
                                cornerRadius = 14.dp,
                                lipHeight = 4.dp,
                                borderWidth = 2.5.dp,
                                contentPaddingHorizontal = 9.dp,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("world_tab_${w.name.lowercase()}"),
                            ) {
                                if (!unlocked) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        null,
                                        tint = if (isSelected) activeTextCol else InkEspressoSoft,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(Modifier.width(3.dp))
                                }
                                Text(
                                    text = if (unlocked) w.shortName else "${w.shortName} ${w.starsRequired}★",
                                    fontFamily = FredokaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (isSelected) activeTextCol else InkEspresso,
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CartoonChip(fillColor = CreamPanel, shadowColor = CreamShadow) {
                        Icon(Icons.Rounded.Star, null, tint = SunbeamGold, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(R.string.stars_total_fmt, progress.totalStars, progress.maxStars),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = InkEspresso,
                        )
                    }
                    CartoonChip(fillColor = SunbeamGold, shadowColor = SunbeamGoldDeep) {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(16.dp))
                        Text(
                            text = formatCoins(progress.coins),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = InkEspresso,
                        )
                    }
                    CartoonButton(
                        onClick = onOpenDrones,
                        fillColor = BerryCoral,
                        shadowColor = BerryCoralDeep,
                        cornerRadius = 14.dp,
                        lipHeight = 4.dp,
                        borderWidth = 2.5.dp,
                        contentPaddingHorizontal = 9.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("level_select_drones_button"),
                    ) {
                        Icon(Icons.Rounded.Flight, null, tint = CreamHighlight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_drones),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = CreamHighlight,
                        )
                    }
                    CartoonButton(
                        onClick = onOpenGarage,
                        fillColor = SunbeamGold,
                        shadowColor = SunbeamGoldDeep,
                        cornerRadius = 14.dp,
                        lipHeight = 4.dp,
                        borderWidth = 2.5.dp,
                        contentPaddingHorizontal = 9.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("level_select_garage_button"),
                    ) {
                        Icon(Icons.Rounded.Storefront, null, tint = InkEspresso, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_store),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = InkEspresso,
                        )
                    }
                }
            }

            if (!worldUnlocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(InkEspresso.copy(alpha = 0.62f))
                        .border(3.dp, CreamHighlight.copy(alpha = 0.65f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, null, tint = SunbeamGold, modifier = Modifier.size(48.dp))
                        Text(
                            text = selectedWorld.displayName,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = CreamHighlight,
                        )
                        Text(
                            text = "Earn ${selectedWorld.starsRequired} stars to unlock (${progress.totalStars}/${selectedWorld.starsRequired})",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = SunbeamGold,
                        )
                        CartoonButton(
                            onClick = onOpenGarage,
                            fillColor = SunbeamGold,
                            shadowColor = SunbeamGoldDeep,
                            cornerRadius = 15.dp,
                            lipHeight = 4.dp,
                            borderWidth = 2.5.dp,
                            contentPaddingHorizontal = 14.dp,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("locked_world_open_store_button"),
                        ) {
                            Icon(Icons.Rounded.Storefront, null, tint = InkEspresso, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_store),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = InkEspresso,
                            )
                        }
                    }
                }
            } else {
                // World Map (left 63%) + Story Mission Briefing Card (right 37%)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Connected winding route map
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1.65f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0x442A1A14))
                            .border(3.dp, InkEspresso, RoundedCornerShape(22.dp))
                            .testTag("level_grid"),
                    ) {
                        val mapW = constraints.maxWidth.toFloat()
                        val mapH = constraints.maxHeight.toFloat()
                        val nodeFracs = remember { MAP_NODE_COORDS }

                        // Dashed flight path spline
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val route = Path()
                            nodeFracs.forEachIndexed { i, (fx, fy) ->
                                val pt = Offset(size.width * fx, size.height * fy)
                                if (i == 0) {
                                    route.moveTo(pt.x, pt.y)
                                } else {
                                    val prev = Offset(size.width * nodeFracs[i - 1].first, size.height * nodeFracs[i - 1].second)
                                    val midX = (prev.x + pt.x) * 0.5f
                                    route.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                                }
                            }
                            drawPath(
                                path = route,
                                color = InkEspresso,
                                style = Stroke(width = 11f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 16f))),
                            )
                            drawPath(
                                path = route,
                                color = CreamHighlight,
                                style = Stroke(width = 5.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 16f))),
                            )
                        }

                        // 10 clickable mission nodes along the route
                        worldLevels.forEachIndexed { idx, config ->
                            val (fx, fy) = nodeFracs[idx]
                            val record = recordMap[config.number] ?: LevelRecord(config.number)
                            val nodeSizeDp = if (config.hasMiniBoss) 58.dp else 52.dp
                            val nodePx = (if (config.hasMiniBoss) 58 else 52) * androidx.compose.ui.platform.LocalDensity.current.density
                            val ox = (mapW * fx - nodePx * 0.5f).roundToInt()
                            val oy = (mapH * fy - nodePx * 0.5f).roundToInt()

                            MapMissionNode(
                                config = config,
                                record = record,
                                bestRank = progress.bestRanks[config.number],
                                aceCleared = config.number in progress.aceClearedLevels,
                                selected = config.number == focusedLevelNumber,
                                onClick = {
                                    if (focusedLevelNumber == config.number && record.isUnlocked) {
                                        onSelectLevel(config.number)
                                    } else {
                                        focusedLevelNumber = config.number
                                    }
                                },
                                modifier = Modifier
                                    .offset { IntOffset(ox, oy) }
                                    .size(nodeSizeDp),
                            )
                        }
                    }

                    // Story Mission Briefing Panel
                    CartoonPanel(
                        fillColor = CreamPanel,
                        shadowColor = CreamShadow,
                        cornerRadius = 22.dp,
                        lipHeight = 6.dp,
                        borderWidth = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("story_briefing_panel"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = focusedBrief.chapterTitle,
                                        fontFamily = FredokaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = TangerineDeep,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(R.string.level_card_number_fmt, focusedConfig.worldLevelNumber),
                                        fontFamily = FredokaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = SkyTealDeep,
                                    )
                                }
                                Text(
                                    text = focusedBrief.codename,
                                    fontFamily = FredokaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = InkEspresso,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = focusedBrief.brief,
                                    fontFamily = FredokaFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.5.sp,
                                    color = InkEspressoSoft,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        for (s in 1..3) {
                                            val earned = focusedRecord.isUnlocked && s <= focusedRecord.bestStars
                                            Icon(
                                                imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                contentDescription = null,
                                                tint = if (earned) SunbeamGold else InkEspressoSoft.copy(alpha = 0.45f),
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    CartoonChip(fillColor = SkyTeal, shadowColor = SkyTealDeep) {
                                        Icon(Icons.Rounded.AutoAwesome, null, tint = CreamHighlight, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = stringResource(R.string.story_bonus_xp_fmt, focusedBrief.bonusXp),
                                            fontFamily = FredokaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = CreamHighlight,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = focusedBrief.lootHint,
                                        fontFamily = FredokaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = SageGreenDeep,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    val aceOn = progress.aceModeEnabled
                                    val aceCd = stringResource(R.string.cd_ace_mode_toggle)
                                    CartoonButton(
                                        onClick = onToggleAceMode,
                                        fillColor = if (aceOn) BerryCoral else CreamShadow,
                                        shadowColor = if (aceOn) BerryCoralDeep else InkEspressoSoft,
                                        cornerRadius = 11.dp,
                                        lipHeight = 3.dp,
                                        borderWidth = 2.dp,
                                        contentPaddingHorizontal = 8.dp,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .semantics { contentDescription = aceCd }
                                            .testTag("ace_mode_toggle"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Whatshot,
                                            null,
                                            tint = if (aceOn) SunbeamGold else InkEspressoSoft,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = if (aceOn) stringResource(R.string.action_ace) else stringResource(R.string.action_ace_off),
                                            fontFamily = FredokaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = if (aceOn) CreamHighlight else InkEspresso,
                                        )
                                    }
                                }

                                val bestEndless = progress.endlessBestScores[selectedWorld] ?: 0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CartoonButton(
                                        onClick = { onSelectLevel(focusedConfig.number) },
                                        enabled = focusedRecord.isUnlocked,
                                        fillColor = if (focusedConfig.hasMiniBoss) BerryCoral else SageGreen,
                                        shadowColor = if (focusedConfig.hasMiniBoss) BerryCoralDeep else SageGreenDeep,
                                        cornerRadius = 15.dp,
                                        lipHeight = 5.dp,
                                        contentPaddingHorizontal = 8.dp,
                                        modifier = Modifier
                                            .weight(1.15f)
                                            .height(52.dp)
                                            .testTag("story_launch_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (focusedRecord.isUnlocked) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = if (focusedConfig.hasMiniBoss) CreamHighlight else InkEspresso,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = if (focusedRecord.isUnlocked) stringResource(R.string.story_play_mission) else stringResource(R.string.status_locked),
                                            fontFamily = FredokaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (focusedConfig.hasMiniBoss) CreamHighlight else InkEspresso,
                                        )
                                    }

                                    CartoonButton(
                                        onClick = { onStartEndless(selectedWorld) },
                                        fillColor = SkyTeal,
                                        shadowColor = SkyTealDeep,
                                        cornerRadius = 15.dp,
                                        lipHeight = 5.dp,
                                        contentPaddingHorizontal = 6.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("endless_launch_button"),
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AllInclusive,
                                                    contentDescription = null,
                                                    tint = CreamHighlight,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = stringResource(R.string.action_endless),
                                                    fontFamily = FredokaFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = CreamHighlight,
                                                    maxLines = 1,
                                                )
                                            }
                                            if (bestEndless > 0) {
                                                Text(
                                                    text = stringResource(R.string.hud_best_fmt, bestEndless),
                                                    fontFamily = FredokaFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 9.sp,
                                                    color = SunbeamGold,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapMissionNode(
    config: LevelConfig,
    record: LevelRecord,
    bestRank: com.example.game.data.MissionRank?,
    aceCleared: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unlocked = record.isUnlocked
    val fill = when {
        !unlocked -> CreamShadow.copy(alpha = 0.85f)
        config.hasMiniBoss -> BerryCoral
        config.isBreather -> SageGreen
        record.bestStars >= 3 -> SunbeamGold
        else -> CreamPanel
    }
    val borderColor = if (selected) SunbeamGold else if (aceCleared) BerryCoralDeep else InkEspresso
    val borderW = if (selected) 3.5.dp else 2.5.dp
    val cd = if (unlocked) {
        stringResource(R.string.cd_level_unlocked, config.worldLevelNumber, config.title)
    } else {
        stringResource(R.string.cd_level_locked, config.worldLevelNumber)
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(fill)
                .border(borderW, borderColor, CircleShape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = cd }
                .testTag("level_card_${config.number}"),
            contentAlignment = Alignment.Center,
        ) {
            if (!unlocked) {
                Icon(Icons.Rounded.Lock, null, tint = InkEspressoSoft, modifier = Modifier.size(20.dp))
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (config.hasMiniBoss) {
                        Icon(Icons.Rounded.Whatshot, null, tint = CreamHighlight, modifier = Modifier.size(16.dp))
                    } else if (config.isBreather) {
                        Icon(Icons.Rounded.CardGiftcard, null, tint = InkEspresso, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        text = "${config.worldLevelNumber}",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (config.hasMiniBoss || config.isBreather) 13.sp else 16.sp,
                        color = if (config.hasMiniBoss) CreamHighlight else InkEspresso,
                        lineHeight = 14.sp,
                    )
                    if (record.bestStars > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                            for (s in 1..record.bestStars.coerceAtMost(3)) {
                                Icon(
                                    Icons.Rounded.Star,
                                    null,
                                    tint = if (record.bestStars >= 3) InkEspresso else SunbeamGold,
                                    modifier = Modifier.size(9.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        if (unlocked && bestRank != null) {
            val rankBg = when (bestRank) {
                com.example.game.data.MissionRank.S -> SunbeamGold
                com.example.game.data.MissionRank.A -> SageGreen
                com.example.game.data.MissionRank.B -> SkyTeal
                com.example.game.data.MissionRank.C -> CreamPanel
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(rankBg)
                    .border(1.8.dp, InkEspresso, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = bestRank.label,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = InkEspresso,
                    lineHeight = 10.sp,
                )
            }
        }
        if (unlocked && aceCleared) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-3).dp, y = (-3).dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(BerryCoral)
                    .border(1.5.dp, InkEspresso, CircleShape),
            )
        }
    }
}

private val MAP_NODE_COORDS = listOf(
    0.10f to 0.72f,
    0.22f to 0.44f,
    0.34f to 0.68f,
    0.45f to 0.30f,
    0.54f to 0.58f, // Lv 5 breather
    0.64f to 0.25f,
    0.72f to 0.64f,
    0.81f to 0.34f,
    0.89f to 0.68f,
    0.90f to 0.22f, // Lv 10 boss
)
