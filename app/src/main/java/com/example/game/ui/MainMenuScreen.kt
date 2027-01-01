package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.assets.DroneSkin
import com.example.game.assets.GameAssetIds
import com.example.game.assets.WorldId
import com.example.game.data.DailyStreakCatalog
import com.example.game.data.ProgressSnapshot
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
 * Hand-made cartoon Main Menu with live animated scenery backdrops (Desert, Neon,
 * Snow Land, Roadways, Space), active equipped drone preview, direct Drones & Scenery
 * access buttons, bold espresso ink outlines, and chunky bouncing buttons.
 */
@Composable
fun MainMenuScreen(
    progress: ProgressSnapshot,
    selectedScenery: WorldId,
    activeSkin: DroneSkin,
    onPlay: () -> Unit,
    onDailyChallenge: () -> Unit,
    onBossRush: () -> Unit,
    onOpenDrones: () -> Unit,
    onOpenGarage: () -> Unit,
    onSelectScenery: (WorldId) -> Unit,
    onOpenSettings: () -> Unit,
    onStartTutorial: () -> Unit,
    onFreeFlight: () -> Unit = {},
    onTimeTrial: () -> Unit = {},
    onObstacleCourse: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val frameTick = remember { mutableLongStateOf(0L) }
    val reusablePath = remember { Path() }
    val reusableStripePath = remember { Path() }
    var showSceneryPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { now -> frameTick.longValue = now }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Live themed cartoon backdrop with the currently equipped drone
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = frameTick.longValue * 0.000_000_001f
            drawMenuSceneryBackdrop(
                world = selectedScenery,
                activeSkin = activeSkin,
                t = t,
                path = reusablePath,
                stripePath = reusableStripePath,
            )
        }

        // Top-right chunky Pilot Level, Star & Coin badges
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val pilot = progress.pilotLevelInfo
            CartoonChip(
                fillColor = CreamPanel,
                shadowColor = CreamShadow,
                modifier = Modifier.testTag("menu_pilot_level_chip"),
            ) {
                Text(
                    text = stringResource(R.string.pilot_level_fmt, pilot.level),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = SkyTealDeep,
                )
                CartoonProgressBar(
                    fraction = pilot.fraction,
                    fillColor = SkyTeal,
                    height = 9.dp,
                    modifier = Modifier.width(54.dp),
                )
                if (pilot.skillPointsAvailable > 0) {
                    Text(
                        text = stringResource(R.string.skill_points_fmt, pilot.skillPointsAvailable),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = TangerineDeep,
                    )
                }
            }
            CartoonChip(fillColor = CreamPanel, shadowColor = CreamShadow) {
                Icon(Icons.Rounded.Star, null, tint = SunbeamGold, modifier = Modifier.size(19.dp))
                Text(
                    text = stringResource(R.string.stars_total_fmt, progress.totalStars, progress.maxStars),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = InkEspresso,
                )
            }
            CartoonChip(fillColor = SunbeamGold, shadowColor = SunbeamGoldDeep) {
                Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(19.dp))
                Text(
                    text = formatCoins(progress.coins),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = InkEspresso,
                )
            }
        }

        // Left-aligned hero logo + chunky cartoon buttons (scroll-safe on compact landscape heights)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 10.dp)
                .widthIn(max = 470.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CartoonChip(fillColor = SkyTeal, shadowColor = SkyTealDeep) {
                    Text(
                        text = selectedScenery.displayName,
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = CreamHighlight,
                    )
                }
                CartoonChip(fillColor = CreamPanel, shadowColor = CreamShadow) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(activeSkin.laserColor)
                            .border(1.5.dp, InkEspresso, CircleShape),
                    )
                    Text(
                        text = activeSkin.name.uppercase(),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = InkEspresso,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("menu_logo_emblem"),
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(top = 3.dp)
                            .clip(CircleShape)
                            .background(InkEspresso),
                    )
                    Image(
                        painter = painterResource(R.drawable.img_skyline_raider_logo),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(53.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, SunbeamGold, CircleShape)
                            .border(1.dp, InkEspresso, CircleShape),
                    )
                }
                CartoonTitleText(
                    text = stringResource(R.string.app_name).uppercase(),
                    fontSize = 36.sp,
                    color = CreamHighlight,
                    shadowColor = InkEspresso,
                    offsetY = 4.dp,
                )
            }

            // Primary actions: PLAY + STORE + DAILY (always visible above the fold)
            val nextStreakDay = if (progress.dailyStreakDays >= 7) 1 else progress.dailyStreakDays + 1
            val nextStreakCoins = DailyStreakCatalog.coinsForDay(nextStreakDay)
            val rushCd = stringResource(R.string.cd_boss_rush_button)
            val storeCd = stringResource(R.string.cd_store_button)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                CartoonButton(
                    onClick = onPlay,
                    fillColor = TangerinePop,
                    shadowColor = TangerineDeep,
                    cornerRadius = 18.dp,
                    lipHeight = 5.dp,
                    contentPaddingHorizontal = 14.dp,
                    modifier = Modifier
                        .height(54.dp)
                        .width(136.dp)
                        .testTag("menu_play_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = CreamHighlight, modifier = Modifier.size(25.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = stringResource(R.string.action_play),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        letterSpacing = 0.6.sp,
                        color = CreamHighlight,
                    )
                }

                CartoonButton(
                    onClick = onOpenDrones,
                    fillColor = SunbeamGold,
                    shadowColor = SunbeamGoldDeep,
                    cornerRadius = 18.dp,
                    lipHeight = 5.dp,
                    contentPaddingHorizontal = 12.dp,
                    modifier = Modifier
                        .height(54.dp)
                        .semantics { contentDescription = storeCd }
                        .testTag("menu_store_button"),
                ) {
                    Icon(Icons.Rounded.Storefront, null, tint = InkEspresso, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.action_store),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = InkEspresso,
                    )
                }

                CartoonButton(
                    onClick = onDailyChallenge,
                    fillColor = if (progress.dailyCompletedToday) CreamPanel else SkyTeal,
                    shadowColor = if (progress.dailyCompletedToday) CreamShadow else SkyTealDeep,
                    cornerRadius = 18.dp,
                    lipHeight = 5.dp,
                    contentPaddingHorizontal = 11.dp,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("menu_daily_button"),
                ) {
                    Icon(
                        Icons.Rounded.CalendarToday,
                        null,
                        tint = if (progress.dailyCompletedToday) InkEspresso else CreamHighlight,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = stringResource(R.string.action_daily),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (progress.dailyCompletedToday) InkEspresso else CreamHighlight,
                        )
                        Text(
                            text = if (progress.dailyCompletedToday) {
                                stringResource(R.string.status_claimed) + if (progress.dailyStreakDays > 0) " · D${progress.dailyStreakDays}" else ""
                            } else {
                                "D$nextStreakDay · +$nextStreakCoins"
                            },
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = if (progress.dailyCompletedToday) SageGreenDeep else SunbeamGold,
                        )
                    }
                }
            }

            // 3D Flight Modes row: BOSS RUSH + FREE FLIGHT + TIME TRIAL + OBSTACLES
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                CartoonButton(
                    onClick = onBossRush,
                    fillColor = BerryCoral,
                    shadowColor = BerryCoralDeep,
                    cornerRadius = 15.dp,
                    lipHeight = 4.dp,
                    contentPaddingHorizontal = 12.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .semantics { contentDescription = rushCd }
                        .testTag("menu_boss_rush_button"),
                ) {
                    Icon(Icons.Rounded.Whatshot, null, tint = SunbeamGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.action_boss_rush),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = CreamHighlight,
                    )
                }

                CartoonButton(
                    onClick = onFreeFlight,
                    fillColor = SageGreen,
                    shadowColor = SageGreenDeep,
                    cornerRadius = 15.dp,
                    lipHeight = 4.dp,
                    contentPaddingHorizontal = 12.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("menu_free_flight_button"),
                ) {
                    Icon(Icons.Rounded.Flight, null, tint = InkEspresso, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "FREE FLIGHT",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = InkEspresso,
                    )
                }

                CartoonButton(
                    onClick = onTimeTrial,
                    fillColor = SkyTeal,
                    shadowColor = SkyTealDeep,
                    cornerRadius = 15.dp,
                    lipHeight = 4.dp,
                    contentPaddingHorizontal = 12.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("menu_time_trial_button"),
                ) {
                    Text(
                        text = "TIME TRIAL",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = CreamHighlight,
                    )
                }

                CartoonButton(
                    onClick = onObstacleCourse,
                    fillColor = TangerinePop,
                    shadowColor = TangerineDeep,
                    cornerRadius = 15.dp,
                    lipHeight = 4.dp,
                    contentPaddingHorizontal = 12.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("menu_obstacle_course_button"),
                ) {
                    Text(
                        text = "OBSTACLES",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = CreamHighlight,
                    )
                }
            }

            // Direct access row: DRONES + SCENERY + GARAGE
            val dronesCd = stringResource(R.string.cd_drones_button)
            val sceneryCd = stringResource(R.string.cd_scenery_button)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                CartoonButton(
                    onClick = onOpenDrones,
                    fillColor = BerryCoral,
                    shadowColor = BerryCoralDeep,
                    cornerRadius = 15.dp,
                    lipHeight = 5.dp,
                    contentPaddingHorizontal = 11.dp,
                    modifier = Modifier
                        .height(50.dp)
                        .semantics { contentDescription = dronesCd }
                        .testTag("menu_drones_button"),
                ) {
                    Icon(Icons.Rounded.Flight, null, tint = CreamHighlight, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.action_drones),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = CreamHighlight,
                    )
                }

                CartoonButton(
                    onClick = { showSceneryPicker = true },
                    fillColor = SkyTeal,
                    shadowColor = SkyTealDeep,
                    cornerRadius = 15.dp,
                    lipHeight = 5.dp,
                    contentPaddingHorizontal = 11.dp,
                    modifier = Modifier
                        .height(50.dp)
                        .semantics { contentDescription = sceneryCd }
                        .testTag("menu_scenery_button"),
                ) {
                    Icon(Icons.Rounded.Landscape, null, tint = CreamHighlight, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.action_scenery),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = CreamHighlight,
                    )
                }

                CartoonButton(
                    onClick = onOpenGarage,
                    fillColor = CreamPanel,
                    shadowColor = CreamShadow,
                    cornerRadius = 15.dp,
                    lipHeight = 5.dp,
                    contentPaddingHorizontal = 13.dp,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("menu_garage_button"),
                ) {
                    Icon(Icons.Rounded.Build, null, tint = TangerinePop, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.action_garage),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = InkEspresso,
                    )
                    if (progress.claimableAchievementsCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SunbeamGold)
                                .border(2.dp, InkEspresso, CircleShape)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                .testTag("menu_garage_claim_badge"),
                        ) {
                            Text(
                                text = "${progress.claimableAchievementsCount}",
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = InkEspresso,
                            )
                        }
                    }
                }
            }

            // Utility row: SETTINGS + TUTORIAL
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                CartoonButton(
                    onClick = onOpenSettings,
                    fillColor = CreamPanel,
                    shadowColor = CreamShadow,
                    cornerRadius = 14.dp,
                    lipHeight = 4.dp,
                    contentPaddingHorizontal = 13.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("menu_settings_button"),
                ) {
                    Icon(Icons.Rounded.Settings, null, tint = SkyTealDeep, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.action_settings),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = InkEspresso,
                    )
                }

                CartoonButton(
                    onClick = onStartTutorial,
                    fillColor = SageGreen,
                    shadowColor = SageGreenDeep,
                    cornerRadius = 14.dp,
                    lipHeight = 4.dp,
                    contentPaddingHorizontal = 13.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("menu_tutorial_button"),
                ) {
                    Icon(Icons.Rounded.School, null, tint = InkEspresso, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.action_tutorial),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = InkEspresso,
                    )
                }
            }
        }

        // Scenery Picker Modal — keeps worlds strictly locked until required stars are earned
        AnimatedVisibility(
            visible = showSceneryPicker,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)),
        ) {
            BackHandler { showSceneryPicker = false }
            SceneryPickerOverlay(
                progress = progress,
                selectedScenery = selectedScenery,
                onSelect = { world ->
                    onSelectScenery(world)
                    showSceneryPicker = false
                },
                onClose = { showSceneryPicker = false },
            )
        }
    }
}

@Composable
private fun SceneryPickerOverlay(
    progress: ProgressSnapshot,
    selectedScenery: WorldId,
    onSelect: (WorldId) -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkEspresso.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CartoonPanel(
            fillColor = CreamPanel,
            shadowColor = CreamShadow,
            cornerRadius = 22.dp,
            lipHeight = 6.dp,
            borderWidth = 3.dp,
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .testTag("scenery_picker_overlay"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.scenery_picker_title),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = InkEspresso,
                        )
                        Text(
                            text = stringResource(R.string.scenery_picker_subtitle),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = InkEspressoSoft,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CartoonChip(fillColor = CreamHighlight, shadowColor = CreamShadow) {
                            Icon(Icons.Rounded.Star, null, tint = SunbeamGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = stringResource(R.string.stars_total_fmt, progress.totalStars, progress.maxStars),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = InkEspresso,
                            )
                        }
                        CartoonChip(fillColor = SunbeamGold, shadowColor = SunbeamGoldDeep) {
                            Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(16.dp))
                            Text(
                                text = formatCoins(progress.coins),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = InkEspresso,
                            )
                        }
                        CartoonIconButton(
                            onClick = onClose,
                            fillColor = BerryCoral,
                            shadowColor = BerryCoralDeep,
                            modifier = Modifier.testTag("scenery_picker_close_button"),
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_scenery),
                                tint = CreamHighlight,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (world in WorldId.entries) {
                        val owned = world in progress.ownedSceneryWorlds
                        val active = world == selectedScenery
                        SceneryCard(
                            world = world,
                            owned = owned,
                            active = active,
                            coins = progress.coins,
                            onSelect = { onSelect(world) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SceneryCard(
    world: WorldId,
    owned: Boolean,
    active: Boolean,
    coins: Int,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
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
        fillColor = if (active) accent.copy(alpha = 0.24f) else CreamHighlight,
        shadowColor = if (active) accentDeep else CreamShadow,
        cornerRadius = 15.dp,
        lipHeight = 4.dp,
        borderWidth = if (active) 3.dp else 2.2.dp,
        modifier = modifier
            .height(184.dp)
            .testTag("scenery_card_${world.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(2.dp, InkEspresso, RoundedCornerShape(10.dp)),
            ) {
                Image(
                    painter = painterResource(GameAssetIds.horizonFor(world)),
                    contentDescription = world.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (owned) 1f else 0.7f),
                )
                if (!owned) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(InkEspresso.copy(alpha = 0.78f))
                            .border(1.5.dp, SunbeamGold, CircleShape)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.scenery_star_alt_fmt, world.starsRequired),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            color = SunbeamGold,
                        )
                    }
                }
            }

            Text(
                text = world.displayName,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = InkEspresso,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            CartoonButton(
                onClick = onSelect,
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
                cornerRadius = 11.dp,
                lipHeight = 3.dp,
                borderWidth = 2.dp,
                contentPaddingHorizontal = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("scenery_select_${world.name.lowercase()}"),
            ) {
                when {
                    active -> {
                        Icon(Icons.Rounded.Check, null, tint = InkEspresso, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.scenery_active),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = InkEspresso,
                        )
                    }
                    owned -> {
                        Text(
                            text = stringResource(R.string.scenery_apply),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = CreamHighlight,
                        )
                    }
                    else -> {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatCoins(world.sceneryCostCoins),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = InkEspresso,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compatibility helper retained for secondary screens during staged cartoon restyle.
 */
@Composable
internal fun CurrencyChip(
    icon: @Composable () -> Unit,
    text: String,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    CartoonChip(
        fillColor = CreamPanel,
        shadowColor = CreamShadow,
        modifier = modifier,
    ) {
        icon()
        Text(
            text = text,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = InkEspresso,
        )
    }
}
