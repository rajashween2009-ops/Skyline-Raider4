package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.GameViewModel
import com.example.game.data.LevelCatalog
import com.example.game.model.GamePhase
import com.example.game.model.HudState
import com.example.game.model.TutorialStep
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.BerryCoralDeep
import com.example.ui.theme.CanyonVoid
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

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier,
) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val settings = progress.settings
    val frameTick = remember { mutableLongStateOf(0L) }
    val viewportSize = remember { mutableListOf(IntSize(1920, 1080)) }
    val activeSkin = viewModel.activeSkin
    val context = androidx.compose.ui.platform.LocalContext.current
    val lockScreenState = remember { floatArrayOf(0.5f, 0.5f, 0f) }

    val tiltController = remember(context) {
        com.example.game.input.TiltSteeringController(context) { dx, dy ->
            viewModel.onDragDelta(dx, dy)
        }
    }

    androidx.compose.runtime.DisposableEffect(settings.controlMode, hud.isPaused, hud.phase, settings.steeringSensitivity) {
        tiltController.setSensitivity(settings.steeringSensitivity)
        val shouldTilt = settings.controlMode == com.example.game.model.ControlMode.TILT &&
            hud.phase == GamePhase.PLAYING && !hud.isPaused
        if (shouldTilt) tiltController.start() else tiltController.stop()
        onDispose { tiltController.stop() }
    }

    BackHandler {
        if (hud.phase == GamePhase.PLAYING) {
            viewModel.togglePause()
        } else {
            viewModel.openLevelSelect()
        }
    }

    val viewportDesc = stringResource(R.string.cd_game_viewport)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CanyonVoid)
            .onSizeChanged { viewportSize[0] = it }
            .pointerInput(settings.controlMode) {
                if (settings.controlMode == com.example.game.model.ControlMode.DRAG) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val h = viewportSize[0].height.coerceAtLeast(1).toFloat()
                        val focal = h * viewModel.engine.fovFactor
                        val sensitivity = viewModel.steeringSensitivity
                        viewModel.onDragDelta((dragAmount.x / focal) * sensitivity, -(dragAmount.y / focal) * sensitivity)
                    }
                }
            },
    ) {
        com.example.game.render3d.Skyline3DView(
            engine = viewModel.engine,
            skinProvider = { viewModel.activeSkin },
            qualityProvider = { settings.graphicsQuality },
            fogEnabledProvider = { settings.dynamicFogEnabled },
            frameTickProvider = { frameTick.longValue },
            viewportDescription = viewportDesc,
            onStepFrame = { dt, nowNanos ->
                viewModel.stepFrame(dt, nowNanos)
                frameTick.longValue = nowNanos
            },
            onLockScreenPos = { nx, ny, locked ->
                lockScreenState[0] = nx
                lockScreenState[1] = ny
                lockScreenState[2] = if (locked) 1f else 0f
            },
            modifier = Modifier.fillMaxSize(),
        )

        FpvCockpitOverlay(
            cameraBlendFpv = viewModel.engine.player.cameraBlendFpv,
            bankAngleRad = viewModel.engine.player.droneBankRad,
            pitchRad = viewModel.engine.player.dronePitchRad,
            lockNx = lockScreenState[0],
            lockNy = lockScreenState[1],
            isLocked = lockScreenState[2] > 0.5f && hud.phase == GamePhase.PLAYING,
            modifier = Modifier.fillMaxSize(),
        )

        TopHudOverlay(
            hud = hud,
            coinPulseProvider = {
                // Read frameTick inside graphicsLayer so only GPU scale transforms run at 60 FPS
                frameTick.longValue
                viewModel.engine.coinCounterPulse
            },
            onToggleMute = viewModel::toggleSfxQuick,
            onPause = viewModel::togglePause,
            onRestart = viewModel::restartLevel,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
        )

        // Combo multiplier meter
        AnimatedVisibility(
            visible = hud.phase == GamePhase.PLAYING && !hud.isPaused && hud.comboMultiplier > 1,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 14.dp, top = 76.dp),
        ) {
            CartoonComboBadge(hud.comboMultiplier, hud.comboTimerFraction)
        }

        // Boss health bar
        AnimatedVisibility(
            visible = hud.phase == GamePhase.PLAYING && !hud.isPaused && hud.hasActiveBoss,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 68.dp),
        ) {
            CartoonBossHealthBanner(hud.bossName, hud.bossHpFraction)
        }

        // Interactive Tutorial Banner
        if (hud.phase == GamePhase.PLAYING && !hud.isPaused && hud.tutorialStep != TutorialStep.NONE) {
            CartoonTutorialBanner(
                step = hud.tutorialStep,
                onSkip = viewModel::skipTutorial,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 24.dp),
            )
        } else {
            AnimatedVisibility(
                visible = hud.showHint && !hud.isPaused,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 22.dp),
            ) {
                CartoonChip(fillColor = CreamPanel, shadowColor = CreamShadow) {
                    Text(
                        text = stringResource(R.string.hint_drag_autofire),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = InkEspresso,
                    )
                }
            }
        }

        // Cinematic Boss Intro Warning Banner
        AnimatedVisibility(
            visible = hud.phase == GamePhase.PLAYING && !hud.isPaused && hud.bossIntroTimer > 0f,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 110.dp),
        ) {
            CartoonBossIntroBanner(hud.bossIntroName)
        }

        // Bottom-center aviation glass telemetry bar (ALT / SPD / HDG / WIND / GATES)
        if (hud.phase == GamePhase.PLAYING && !hud.isPaused && hud.tutorialStep == TutorialStep.NONE) {
            FlightTelemetryBar(
                hud = hud,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 14.dp),
            )
        }

        // Bottom-start: active power-ups + Barrel Roll + Left Virtual Joystick (when enabled)
        if (hud.phase == GamePhase.PLAYING && !hud.isPaused) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.Start,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 16.dp, bottom = 14.dp),
            ) {
                if (hud.shieldSeconds > 0 || hud.rapidFireSeconds > 0 || hud.coinMagnetSeconds > 0) {
                    ActivePowerUpStrip(
                        shieldSeconds = hud.shieldSeconds,
                        rapidFireSeconds = hud.rapidFireSeconds,
                        coinMagnetSeconds = hud.coinMagnetSeconds,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    if (settings.controlMode == com.example.game.model.ControlMode.JOYSTICK) {
                        VirtualJoystick(
                            onSteeringDelta = { dx, dy ->
                                val s = viewModel.steeringSensitivity
                                viewModel.onDragDelta(dx * s, dy * s)
                            },
                        )
                    }
                    CartoonRollButton(
                        isRolling = hud.isRolling,
                        readyFraction = hud.rollReadyFraction,
                        cooldownSeconds = hud.rollCooldownSeconds,
                        onClick = viewModel::triggerBarrelRoll,
                    )
                }
            }
        }

        // Bottom-end: Camera Switch + Altitude Controls + EMP Special + Boost
        if (hud.phase == GamePhase.PLAYING && !hud.isPaused) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(end = 16.dp, bottom = 14.dp),
            ) {
                CameraToggleButton(
                    mode = hud.cameraMode,
                    onToggle = viewModel::toggleCameraMode,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AltitudeRockerControls(
                        onAltitudeChange = viewModel::setAltitudeInput,
                    )
                    CartoonSpecialButton(
                        chargeFraction = hud.specialChargeFraction,
                        onClick = viewModel::triggerSpecial,
                    )
                    CartoonBoostButton(
                        isBoosting = hud.isBoosting,
                        readyFraction = hud.boostReadyFraction,
                        cooldownSeconds = hud.boostCooldownSeconds,
                        onClick = viewModel::triggerBoost,
                    )
                }
            }
        }

        // Pause Overlay
        AnimatedVisibility(
            visible = hud.isPaused && hud.phase == GamePhase.PLAYING,
            enter = fadeIn() + scaleIn(initialScale = 0.90f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            CartoonPauseCard(
                onResume = viewModel::resumeGame,
                onRetry = viewModel::restartLevel,
                onSettings = { viewModel.openSettings(fromPause = true) },
                onMenu = viewModel::openMainMenu,
            )
        }

        // Results Overlay
        AnimatedVisibility(
            visible = hud.phase != GamePhase.PLAYING,
            enter = fadeIn() + scaleIn(initialScale = 0.90f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val isTutorial = hud.tutorialStep == TutorialStep.COMPLETE
            CartoonResultCard(
                hud = hud,
                isTutorial = isTutorial,
                hasNextLevel = isTutorial || (!hud.isDailyChallenge && !hud.isEndless && !hud.isBossRush && hud.levelNumber < LevelCatalog.TOTAL_LEVELS),
                onNextLevel = viewModel::playNextLevel,
                onRetry = viewModel::restartLevel,
                onLevels = viewModel::openLevelSelect,
            )
        }
    }
}

@Composable
private fun TopHudOverlay(
    hud: HudState,
    coinPulseProvider: () -> Float,
    onToggleMute: () -> Unit,
    onPause: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hpFraction = (hud.hp.toFloat() / hud.maxHp.toFloat()).coerceIn(0f, 1f)
    val hpColor = when {
        hpFraction > 0.50f -> SageGreen
        hpFraction > 0.28f -> SunbeamGold
        else -> BerryCoral
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left: Level badge + chunky Hull bar
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.widthIn(min = 124.dp, max = 192.dp),
        ) {
            CartoonPanel(
                fillColor = CreamPanel,
                shadowColor = CreamShadow,
                cornerRadius = 14.dp,
                lipHeight = 4.dp,
                borderWidth = 2.5.dp,
            ) {
                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = when {
                                hud.tutorialStep != TutorialStep.NONE -> hud.levelTitle.uppercase()
                                hud.isBossRush -> stringResource(R.string.boss_rush_stage_fmt, hud.bossRushStage.coerceAtLeast(1))
                                hud.isDailyChallenge -> hud.levelTitle.uppercase()
                                hud.isEndless -> "${hud.world.shortName} · ENDLESS"
                                else -> "${hud.world.shortName} ${"%02d".format(hud.worldLevelNumber)}"
                            } + if (hud.isAceMode) " · ACE" else "",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = if (hud.isAceMode || hud.isBossRush) BerryCoralDeep else TangerineDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${hud.hp}/${hud.maxHp}",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = InkEspresso,
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    CartoonProgressBar(
                        fraction = hpFraction,
                        fillColor = hpColor,
                        trackColor = InkEspressoSoft.copy(alpha = 0.35f),
                        height = 11.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Center: Progress + Kills + Bouncing Coin Counter
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .weight(1f)
                .widthIn(min = 128.dp, max = 250.dp)
                .padding(horizontal = 6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CartoonChip(fillColor = CreamPanel, shadowColor = CreamShadow) {
                    Text(
                        text = if (hud.isEndless) {
                            stringResource(R.string.hud_wave_fmt, hud.endlessWave)
                        } else {
                            "${(hud.progress * 100).toInt()}%"
                        },
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = InkEspresso,
                    )
                    Text(
                        text = "• ${hud.destroyedCount}",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = SkyTealDeep,
                    )
                }

                // Coin chip bounces on GPU layer each time a flying coin arrives
                CartoonPanel(
                    fillColor = SunbeamGold,
                    shadowColor = SunbeamGoldDeep,
                    cornerRadius = 14.dp,
                    lipHeight = 3.dp,
                    borderWidth = 2.5.dp,
                    modifier = Modifier.graphicsLayer {
                        val s = 1f + coinPulseProvider() * 0.28f
                        scaleX = s
                        scaleY = s
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = stringResource(R.string.hud_coins),
                            tint = InkEspresso,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${hud.coinsRun}",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = InkEspresso,
                        )
                    }
                }
            }
            CartoonProgressBar(
                fraction = if (hud.isEndless) ((hud.elapsedSeconds % 30) / 30f).coerceIn(0f, 1f) else hud.progress.coerceIn(0f, 1f),
                fillColor = if (hud.isEndless) SkyTeal else SunbeamGold,
                trackColor = InkEspresso.copy(alpha = 0.45f),
                height = 10.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Right: Score + Timer + Mute + Retry + Pause
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CartoonChip(fillColor = CreamPanel, shadowColor = CreamShadow) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${hud.score}",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 14.sp,
                        color = InkEspresso,
                    )
                    Text(
                        text = if (hud.isEndless) {
                            stringResource(R.string.hud_best_fmt, maxOf(hud.bestEndlessScore, hud.score))
                        } else {
                            "/ ${hud.targetScore}"
                        },
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        color = InkEspressoSoft,
                    )
                }
                Text(
                    text = formatClock(hud.elapsedSeconds),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TangerineDeep,
                )
            }

            CartoonIconButton(
                onClick = onToggleMute,
                fillColor = if (hud.isSfxEnabled) SkyTeal else CreamShadow,
                shadowColor = if (hud.isSfxEnabled) SkyTealDeep else InkEspressoSoft,
                modifier = Modifier.testTag("mute_toggle_button"),
            ) {
                Icon(
                    imageVector = if (hud.isSfxEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    contentDescription = stringResource(R.string.action_toggle_audio),
                    tint = if (hud.isSfxEnabled) CreamHighlight else InkEspresso,
                    modifier = Modifier.size(22.dp),
                )
            }

            CartoonIconButton(
                onClick = onRestart,
                fillColor = CreamPanel,
                shadowColor = CreamShadow,
                modifier = Modifier.testTag("restart_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.action_restart),
                    tint = InkEspresso,
                    modifier = Modifier.size(22.dp),
                )
            }

            CartoonIconButton(
                onClick = onPause,
                fillColor = SunbeamGold,
                shadowColor = SunbeamGoldDeep,
                modifier = Modifier.testTag("pause_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = stringResource(R.string.action_pause),
                    tint = InkEspresso,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun CartoonTutorialBanner(step: TutorialStep, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val label = when (step) {
        TutorialStep.STEER -> stringResource(R.string.tutorial_step_steer)
        TutorialStep.SHOOT -> stringResource(R.string.tutorial_step_shoot)
        TutorialStep.BOOST -> stringResource(R.string.tutorial_step_boost)
        else -> stringResource(R.string.tutorial_complete_title)
    }
    CartoonPanel(
        fillColor = CreamPanel,
        shadowColor = CreamShadow,
        cornerRadius = 18.dp,
        lipHeight = 5.dp,
        modifier = modifier.testTag("tutorial_banner"),
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = label,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = InkEspresso,
            )
            CartoonButton(
                onClick = onSkip,
                fillColor = SunbeamGold,
                shadowColor = SunbeamGoldDeep,
                cornerRadius = 12.dp,
                lipHeight = 4.dp,
                borderWidth = 2.5.dp,
                contentPaddingHorizontal = 14.dp,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("tutorial_skip_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_skip),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = InkEspresso,
                )
            }
        }
    }
}

@Composable
private fun CartoonPauseCard(
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onSettings: () -> Unit,
    onMenu: () -> Unit,
) {
    CartoonPanel(
        fillColor = CreamPanel,
        shadowColor = CreamShadow,
        cornerRadius = 24.dp,
        lipHeight = 7.dp,
        borderWidth = 3.5.dp,
        modifier = Modifier
            .widthIn(min = 320.dp, max = 396.dp)
            .testTag("pause_card"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CartoonTitleText(
                text = stringResource(R.string.pause_title),
                fontSize = 30.sp,
                color = SunbeamGold,
                shadowColor = InkEspresso,
                offsetY = 3.dp,
            )
            CartoonButton(
                onClick = onResume,
                fillColor = SageGreen,
                shadowColor = SageGreenDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("pause_resume_button"),
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = InkEspresso, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_resume),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = InkEspresso,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CartoonButton(
                    onClick = onRetry,
                    fillColor = SunbeamGold,
                    shadowColor = SunbeamGoldDeep,
                    contentPaddingHorizontal = 10.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("pause_retry_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, null, tint = InkEspresso, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_restart_upper),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = InkEspresso,
                    )
                }
                CartoonButton(
                    onClick = onSettings,
                    fillColor = SkyTeal,
                    shadowColor = SkyTealDeep,
                    contentPaddingHorizontal = 10.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("pause_settings_button"),
                ) {
                    Icon(Icons.Rounded.Settings, null, tint = CreamHighlight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_settings),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = CreamHighlight,
                    )
                }
            }
            CartoonButton(
                onClick = onMenu,
                fillColor = TangerinePop,
                shadowColor = TangerineDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pause_menu_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_menu),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = CreamHighlight,
                )
            }
        }
    }
}

@Composable
private fun CartoonComboBadge(multiplier: Int, timerFraction: Float) {
    CartoonPanel(
        fillColor = SunbeamGold,
        shadowColor = SunbeamGoldDeep,
        cornerRadius = 14.dp,
        lipHeight = 4.dp,
        borderWidth = 2.5.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)) {
            Text(
                text = stringResource(R.string.hud_combo_fmt, multiplier),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = InkEspresso,
            )
            Spacer(Modifier.height(2.dp))
            CartoonProgressBar(
                fraction = timerFraction.coerceIn(0f, 1f),
                fillColor = TangerinePop,
                trackColor = InkEspresso.copy(alpha = 0.3f),
                height = 8.dp,
                modifier = Modifier.width(82.dp),
            )
        }
    }
}

@Composable
private fun CartoonBossHealthBanner(bossName: String, hpFraction: Float) {
    CartoonPanel(
        fillColor = CreamPanel,
        shadowColor = CreamShadow,
        cornerRadius = 16.dp,
        lipHeight = 4.dp,
        borderWidth = 3.dp,
        modifier = Modifier.widthIn(min = 260.dp, max = 380.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = bossName,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = BerryCoralDeep,
                )
                Text(
                    text = "${(hpFraction * 100).toInt()}%",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = InkEspresso,
                )
            }
            Spacer(Modifier.height(4.dp))
            CartoonProgressBar(
                fraction = hpFraction.coerceIn(0f, 1f),
                fillColor = BerryCoral,
                trackColor = InkEspressoSoft.copy(alpha = 0.35f),
                height = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CartoonBoostButton(
    isBoosting: Boolean,
    readyFraction: Float,
    cooldownSeconds: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ready = !isBoosting && cooldownSeconds == 0
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && ready) 0.90f else if (isBoosting) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "boost_scale",
    )
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && ready) 5.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "boost_press",
    )

    val fillColor = when {
        isBoosting -> SunbeamGold
        ready -> SkyTeal
        else -> CreamShadow
    }
    val lipColor = when {
        isBoosting -> SunbeamGoldDeep
        ready -> SkyTealDeep
        else -> InkEspressoSoft
    }
    val contentTint = if (isBoosting || !ready) InkEspresso else CreamHighlight
    val cdText = stringResource(R.string.cd_boost_button)

    Box(
        modifier = modifier
            .size(width = 78.dp, height = 84.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = ready,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = cdText }
            .testTag("boost_button"),
    ) {
        // Extruded cartoon shadow base
        Box(
            modifier = Modifier
                .size(78.dp)
                .offset(y = 6.dp)
                .clip(CircleShape)
                .background(lipColor)
                .border(3.5.dp, InkEspresso, CircleShape),
        )
        // Main chunky circular cap
        Box(
            modifier = Modifier
                .size(78.dp)
                .offset(y = pressOffset)
                .clip(CircleShape)
                .background(fillColor)
                .border(3.5.dp, InkEspresso, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // Charge fill rising from bottom during cooldown
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height((78f * readyFraction.coerceIn(0f, 1f)).dp)
                    .background(if (isBoosting) Color.White.copy(alpha = 0.25f) else SkyTeal.copy(alpha = if (ready) 0.1f else 0.45f)),
            )
            // Glossy top crescent pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .size(width = 36.dp, height = 9.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.36f)),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Bolt, null, tint = contentTint, modifier = Modifier.size(28.dp))
                Text(
                    text = when {
                        isBoosting -> stringResource(R.string.boost_active)
                        cooldownSeconds > 0 -> stringResource(R.string.boost_cooldown_fmt, cooldownSeconds)
                        else -> stringResource(R.string.action_boost)
                    },
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = contentTint,
                )
            }
        }
    }
}

@Composable
private fun ActivePowerUpStrip(
    shieldSeconds: Int,
    rapidFireSeconds: Int,
    coinMagnetSeconds: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier.testTag("powerup_strip"),
    ) {
        if (shieldSeconds > 0) {
            CartoonChip(fillColor = SkyTeal, shadowColor = SkyTealDeep) {
                Icon(Icons.Rounded.Shield, null, tint = CreamHighlight, modifier = Modifier.size(14.dp))
                Text(
                    text = stringResource(R.string.powerup_shield, shieldSeconds),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = CreamHighlight,
                )
            }
        }
        if (rapidFireSeconds > 0) {
            CartoonChip(fillColor = TangerinePop, shadowColor = TangerineDeep) {
                Icon(Icons.Rounded.ElectricBolt, null, tint = CreamHighlight, modifier = Modifier.size(14.dp))
                Text(
                    text = stringResource(R.string.powerup_rapid, rapidFireSeconds),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = CreamHighlight,
                )
            }
        }
        if (coinMagnetSeconds > 0) {
            CartoonChip(fillColor = SunbeamGold, shadowColor = SunbeamGoldDeep) {
                Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(14.dp))
                Text(
                    text = stringResource(R.string.powerup_magnet, coinMagnetSeconds),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = InkEspresso,
                )
            }
        }
    }
}

@Composable
private fun CartoonSpecialButton(
    chargeFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = chargeFraction.coerceIn(0f, 1f)
    val ready = clamped >= 1f
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && ready) 0.90f else if (ready) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "emp_scale",
    )
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && ready) 4.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "emp_press",
    )

    val fillColor = if (ready) BerryCoral else CreamShadow
    val lipColor = if (ready) BerryCoralDeep else InkEspressoSoft
    val contentTint = if (ready) CreamHighlight else InkEspresso
    val cdText = stringResource(R.string.cd_emp_button)

    Box(
        modifier = modifier
            .size(width = 68.dp, height = 74.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = ready,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = cdText }
            .testTag("special_button"),
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .offset(y = 5.dp)
                .clip(CircleShape)
                .background(lipColor)
                .border(3.dp, InkEspresso, CircleShape),
        )
        Box(
            modifier = Modifier
                .size(68.dp)
                .offset(y = pressOffset)
                .clip(CircleShape)
                .background(fillColor)
                .border(3.dp, InkEspresso, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height((68f * clamped).dp)
                    .background(if (ready) SunbeamGold.copy(alpha = 0.25f) else BerryCoral.copy(alpha = 0.55f)),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Radar, null, tint = contentTint, modifier = Modifier.size(23.dp))
                Text(
                    text = if (ready) stringResource(R.string.action_emp) else "${(clamped * 100).toInt()}%",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = contentTint,
                )
            }
        }
    }
}

@Composable
private fun CartoonResultCard(
    hud: HudState,
    isTutorial: Boolean,
    hasNextLevel: Boolean,
    onNextLevel: () -> Unit,
    onRetry: () -> Unit,
    onLevels: () -> Unit,
) {
    val isVictory = hud.phase == GamePhase.VICTORY
    val isEndlessEnd = hud.isEndless && hud.phase == GamePhase.GAME_OVER
    val titleColor = if (isVictory || isEndlessEnd) (if (isVictory) SageGreen else SkyTeal) else BerryCoral
    val stars = hud.starResult

    CartoonPanel(
        fillColor = CreamPanel,
        shadowColor = CreamShadow,
        cornerRadius = 24.dp,
        lipHeight = 7.dp,
        borderWidth = 3.5.dp,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(vertical = 8.dp)
            .widthIn(min = 340.dp, max = 480.dp)
            .testTag("level_result_card"),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 22.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            CartoonTitleText(
                text = when {
                    isTutorial -> stringResource(R.string.tutorial_complete_title)
                    hud.isBossRush && isVictory -> stringResource(R.string.result_boss_rush_victory)
                    isEndlessEnd -> stringResource(R.string.result_endless_title)
                    isVictory -> stringResource(R.string.result_victory_title)
                    else -> stringResource(R.string.result_defeat_title)
                },
                fontSize = 26.sp,
                color = titleColor,
                shadowColor = InkEspresso,
                offsetY = 3.dp,
            )

            if (!isTutorial && !hud.isEndless) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isVictory) {
                        val safeRank = stars.rank ?: com.example.game.data.MissionRank.C
                        val rankColor = when (safeRank) {
                            com.example.game.data.MissionRank.S -> SunbeamGold
                            com.example.game.data.MissionRank.A -> SageGreen
                            com.example.game.data.MissionRank.B -> SkyTeal
                            com.example.game.data.MissionRank.C -> CreamShadow
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(rankColor)
                                .border(3.dp, InkEspresso, CircleShape)
                                .testTag("result_rank_badge"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = safeRank.label,
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = InkEspresso,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (i in 1..3) {
                            val earned = isVictory && i <= stars.starsEarned
                            Box(contentAlignment = Alignment.Center) {
                                if (earned) {
                                    Icon(Icons.Rounded.Star, null, tint = InkEspresso, modifier = Modifier.size(38.dp))
                                    Icon(Icons.Rounded.Star, null, tint = SunbeamGold, modifier = Modifier.size(30.dp))
                                } else {
                                    Icon(Icons.Rounded.StarBorder, null, tint = InkEspressoSoft.copy(alpha = 0.45f), modifier = Modifier.size(32.dp))
                                }
                            }
                        }
                    }
                    if (stars.isAceRun || hud.isAceMode) {
                        CartoonChip(fillColor = BerryCoral, shadowColor = BerryCoralDeep) {
                            Text(
                                text = stringResource(R.string.ace_active_badge),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = CreamHighlight,
                            )
                        }
                    }
                }
            }

            if (stars.streakDay > 0 || stars.critHitsRun > 0 || hud.isBossRush) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hud.isBossRush) {
                        CartoonChip(fillColor = BerryCoral, shadowColor = BerryCoralDeep) {
                            Text(
                                text = stringResource(R.string.boss_rush_stage_fmt, (stars.bossRushStageReached.takeIf { it > 0 } ?: hud.bossRushStage).coerceIn(1, 5)),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = CreamHighlight,
                            )
                        }
                    }
                    if (stars.streakDay > 0) {
                        CartoonChip(fillColor = SunbeamGold, shadowColor = SunbeamGoldDeep) {
                            Text(
                                text = stringResource(R.string.streak_bonus_fmt, stars.streakDay, stars.streakBonusCoins),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = InkEspresso,
                            )
                        }
                    }
                    if (stars.critHitsRun > 0) {
                        CartoonChip(fillColor = TangerinePop, shadowColor = TangerineDeep) {
                            Text(
                                text = stringResource(R.string.crit_hits_fmt, stars.critHitsRun),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = CreamHighlight,
                            )
                        }
                    }
                }
            }

            if ((isVictory || hud.phase == GamePhase.GAME_OVER) && (stars.coinsEarnedTotal > 0 || stars.xpEarnedTotal > 0 || stars.isNewBestScore || stars.leveledUp || stars.droppedGearLabel.isNotBlank())) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (stars.coinsEarnedTotal > 0) {
                        CartoonChip(fillColor = SunbeamGold, shadowColor = SunbeamGoldDeep) {
                            Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(15.dp))
                            Text(
                                text = stringResource(R.string.result_coins_earned_fmt, stars.coinsEarnedTotal),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = InkEspresso,
                            )
                        }
                    }
                    if (stars.xpEarnedTotal > 0) {
                        CartoonChip(fillColor = SkyTeal, shadowColor = SkyTealDeep) {
                            Text(
                                text = stringResource(R.string.result_xp_earned_fmt, stars.xpEarnedTotal),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = CreamHighlight,
                            )
                        }
                    }
                    if (stars.isNewBestScore) {
                        CartoonChip(fillColor = TangerinePop, shadowColor = TangerineDeep) {
                            Text(
                                text = stringResource(R.string.result_new_best),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = CreamHighlight,
                            )
                        }
                    }
                }
                if (stars.leveledUp || stars.droppedGearLabel.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (stars.leveledUp) {
                            CartoonChip(
                                fillColor = SageGreen,
                                shadowColor = SageGreenDeep,
                                modifier = Modifier.testTag("result_level_up_chip"),
                            ) {
                                Text(
                                    text = stringResource(R.string.result_level_up_fmt, stars.newPilotLevel),
                                    fontFamily = FredokaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = InkEspresso,
                                )
                            }
                        }
                        if (stars.droppedGearLabel.isNotBlank()) {
                            val lootText = if (stars.droppedGearWasDuplicate) {
                                stringResource(R.string.result_gear_salvage_fmt, stars.droppedGearLabel, stars.salvageCoins)
                            } else {
                                stringResource(R.string.result_gear_drop_fmt, stars.droppedGearLabel)
                            }
                            CartoonChip(
                                fillColor = if (stars.droppedGearWasDuplicate) CreamPanel else SunbeamGold,
                                shadowColor = if (stars.droppedGearWasDuplicate) CreamShadow else SunbeamGoldDeep,
                                modifier = Modifier.testTag("result_gear_drop_chip"),
                            ) {
                                Text(
                                    text = lootText,
                                    fontFamily = FredokaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = InkEspresso,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (!isTutorial) {
                if (!hud.isEndless) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CreamShadow.copy(alpha = 0.65f))
                            .border(2.dp, InkEspresso, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CartoonStarGoalRow(stringResource(R.string.goal_complete), isVictory && stars.completed)
                        CartoonStarGoalRow(stringResource(R.string.goal_hull), isVictory && stars.aboveHalfHealth)
                        CartoonStarGoalRow(stringResource(R.string.goal_score_fmt, hud.targetScore), isVictory && stars.reachedTargetScore)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CartoonResultStat(stringResource(R.string.stat_score), hud.score.toString())
                    CartoonResultStat(stringResource(R.string.stat_destroyed), hud.destroyedCount.toString())
                    CartoonResultStat(stringResource(R.string.stat_time), formatClock(hud.elapsedSeconds))
                    if (hud.isEndless) {
                        CartoonResultStat("WAVE", hud.endlessWave.toString())
                    } else {
                        val hullPct = ((hud.hp.coerceAtLeast(0) * 100) / hud.maxHp.coerceAtLeast(1)).coerceIn(0, 100)
                        CartoonResultStat(stringResource(R.string.stat_hull_left), "$hullPct%")
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CartoonButton(
                    onClick = onLevels,
                    fillColor = SkyTeal,
                    shadowColor = SkyTealDeep,
                    contentPaddingHorizontal = 8.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("result_levels_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_levels),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = CreamHighlight,
                    )
                }
                if (!isTutorial) {
                    CartoonButton(
                        onClick = onRetry,
                        fillColor = if (isVictory && hasNextLevel) SunbeamGold else TangerinePop,
                        shadowColor = if (isVictory && hasNextLevel) SunbeamGoldDeep else TangerineDeep,
                        contentPaddingHorizontal = 8.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("result_restart_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_restart_upper),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isVictory && hasNextLevel) InkEspresso else CreamHighlight,
                        )
                    }
                }
                if (isVictory && hasNextLevel) {
                    CartoonButton(
                        onClick = onNextLevel,
                        fillColor = SageGreen,
                        shadowColor = SageGreenDeep,
                        contentPaddingHorizontal = 8.dp,
                        modifier = Modifier
                            .weight(1.25f)
                            .height(50.dp)
                            .testTag("result_next_level_button"),
                    ) {
                        Text(
                            text = if (isTutorial) stringResource(R.string.action_play) else stringResource(R.string.action_next_level),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = InkEspresso,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartoonStarGoalRow(label: String, met: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = if (met) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (met) SageGreenDeep else InkEspressoSoft.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = if (met) InkEspresso else InkEspressoSoft,
        )
    }
}

@Composable
private fun CartoonResultStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = InkEspressoSoft,
        )
        Text(
            text = value,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = InkEspresso,
        )
    }
}

@Composable
private fun CartoonBossIntroBanner(bossName: String) {
    CartoonPanel(
        fillColor = BerryCoral,
        shadowColor = BerryCoralDeep,
        cornerRadius = 18.dp,
        lipHeight = 6.dp,
        borderWidth = 3.5.dp,
        modifier = Modifier
            .widthIn(min = 290.dp, max = 480.dp)
            .testTag("boss_intro_banner"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.boss_warning_fmt, bossName.uppercase()),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                letterSpacing = 1.sp,
                color = CreamHighlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CartoonRollButton(
    isRolling: Boolean,
    readyFraction: Float,
    cooldownSeconds: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ready = !isRolling && cooldownSeconds == 0
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && ready) 0.90f else if (isRolling) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "roll_scale",
    )
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && ready) 4.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "roll_press",
    )

    val fillColor = when {
        isRolling -> SunbeamGold
        ready -> SageGreen
        else -> CreamShadow
    }
    val lipColor = when {
        isRolling -> SunbeamGoldDeep
        ready -> SageGreenDeep
        else -> InkEspressoSoft
    }
    val cdText = stringResource(R.string.cd_roll_button)

    Box(
        modifier = modifier
            .size(width = 72.dp, height = 78.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = ready,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = cdText }
            .testTag("roll_button"),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .offset(y = 5.dp)
                .clip(CircleShape)
                .background(lipColor)
                .border(3.5.dp, InkEspresso, CircleShape),
        )
        Box(
            modifier = Modifier
                .size(72.dp)
                .offset(y = pressOffset)
                .clip(CircleShape)
                .background(fillColor)
                .border(3.5.dp, InkEspresso, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height((72f * readyFraction.coerceIn(0f, 1f)).dp)
                    .background(if (isRolling) Color.White.copy(alpha = 0.25f) else SkyTeal.copy(alpha = if (ready) 0.12f else 0.45f)),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.RotateRight, null, tint = InkEspresso, modifier = Modifier.size(25.dp))
                Text(
                    text = if (cooldownSeconds > 0 && !isRolling) {
                        stringResource(R.string.boost_cooldown_fmt, cooldownSeconds)
                    } else {
                        stringResource(R.string.action_roll)
                    },
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = InkEspresso,
                )
            }
        }
    }
}

private fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    return "%02d:%02d".format(safe / 60, safe % 60)
}
