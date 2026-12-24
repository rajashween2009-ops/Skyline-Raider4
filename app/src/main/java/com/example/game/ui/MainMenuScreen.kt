package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.ProgressSnapshot
import com.example.ui.theme.CloudLavender
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.CreamPanel
import com.example.ui.theme.CreamShadow
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SkyTealDeep
import com.example.ui.theme.SunbeamGold
import com.example.ui.theme.SunbeamGoldDeep
import com.example.ui.theme.TangerineDeep
import com.example.ui.theme.TangerinePop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hand-made cartoon Main Menu with live animated clouds, mesas, cacti, bobbing drone,
 * bold espresso ink outlines, Fredoka rounded type, and chunky bouncing buttons.
 */
@Composable
fun MainMenuScreen(
    progress: ProgressSnapshot,
    onPlay: () -> Unit,
    onDailyChallenge: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartTutorial: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val frameTick = remember { mutableLongStateOf(0L) }
    val reusablePath = remember { Path() }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { now -> frameTick.longValue = now }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Live hand-crafted cartoon desert backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = frameTick.longValue * 0.000_000_001f
            drawCartoonMenuBackdrop(t, reusablePath)
        }

        // Top-right chunky Pilot Level, Star & Coin badges
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 22.dp, vertical = 16.dp),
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
                    modifier = Modifier.width(56.dp),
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
            CartoonChip(
                fillColor = CreamPanel,
                shadowColor = CreamShadow,
            ) {
                Icon(Icons.Rounded.Star, null, tint = SunbeamGold, modifier = Modifier.size(20.dp))
                Text(
                    text = stringResource(R.string.stars_total_fmt, progress.totalStars, progress.maxStars),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = InkEspresso,
                )
            }
            CartoonChip(
                fillColor = SunbeamGold,
                shadowColor = SunbeamGoldDeep,
            ) {
                Icon(Icons.Rounded.MonetizationOn, null, tint = InkEspresso, modifier = Modifier.size(20.dp))
                Text(
                    text = "${progress.coins}",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = InkEspresso,
                )
            }
        }

        // Left-aligned hero logo + chunky cartoon buttons
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 34.dp, vertical = 18.dp)
                .widthIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CartoonChip(
                fillColor = SkyTeal,
                shadowColor = SkyTealDeep,
            ) {
                Text(
                    text = stringResource(R.string.menu_subtitle),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    color = CreamHighlight,
                )
            }

            CartoonTitleText(
                text = stringResource(R.string.app_name).uppercase(),
                fontSize = 46.sp,
                color = CreamHighlight,
                shadowColor = InkEspresso,
                offsetY = 5.dp,
            )

            Spacer(Modifier.height(2.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CartoonButton(
                    onClick = onPlay,
                    fillColor = TangerinePop,
                    shadowColor = TangerineDeep,
                    cornerRadius = 20.dp,
                    lipHeight = 6.dp,
                    modifier = Modifier
                        .height(62.dp)
                        .width(196.dp)
                        .testTag("menu_play_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = CreamHighlight, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_play),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        letterSpacing = 1.sp,
                        color = CreamHighlight,
                    )
                }

                CartoonButton(
                    onClick = onDailyChallenge,
                    fillColor = if (progress.dailyCompletedToday) CreamPanel else SunbeamGold,
                    shadowColor = if (progress.dailyCompletedToday) CreamShadow else SunbeamGoldDeep,
                    cornerRadius = 20.dp,
                    lipHeight = 6.dp,
                    modifier = Modifier
                        .height(62.dp)
                        .testTag("menu_daily_button"),
                ) {
                    Icon(Icons.Rounded.CalendarToday, null, tint = InkEspresso, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = stringResource(R.string.action_daily),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = InkEspresso,
                        )
                        Text(
                            text = if (progress.dailyCompletedToday) stringResource(R.string.status_claimed) else stringResource(R.string.status_daily_ready),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (progress.dailyCompletedToday) SageGreenDeep else TangerineDeep,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CartoonButton(
                    onClick = onOpenGarage,
                    fillColor = CreamPanel,
                    shadowColor = CreamShadow,
                    cornerRadius = 16.dp,
                    lipHeight = 5.dp,
                    contentPaddingHorizontal = 14.dp,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("menu_garage_button"),
                ) {
                    Icon(Icons.Rounded.Build, null, tint = TangerinePop, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_garage),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = InkEspresso,
                    )
                }

                CartoonButton(
                    onClick = onOpenSettings,
                    fillColor = SkyTeal,
                    shadowColor = SkyTealDeep,
                    cornerRadius = 16.dp,
                    lipHeight = 5.dp,
                    contentPaddingHorizontal = 14.dp,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("menu_settings_button"),
                ) {
                    Icon(Icons.Rounded.Settings, null, tint = CreamHighlight, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_settings),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = CreamHighlight,
                    )
                }

                CartoonButton(
                    onClick = onStartTutorial,
                    fillColor = SageGreen,
                    shadowColor = SageGreenDeep,
                    cornerRadius = 16.dp,
                    lipHeight = 5.dp,
                    contentPaddingHorizontal = 14.dp,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("menu_tutorial_button"),
                ) {
                    Icon(Icons.Rounded.School, null, tint = InkEspresso, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_tutorial),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = InkEspresso,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCartoonMenuBackdrop(t: Float, path: Path) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.62f

    // 1. Hand-painted warm teal -> peach -> cream cartoon sky
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF42C2D4), Color(0xFF91DCE0), Color(0xFFFFD8A6), Color(0xFFFFB570)),
            startY = 0f,
            endY = horizonY + h * 0.08f,
        ),
        size = Size(w, horizonY + h * 0.1f),
    )

    // 2. Stylized rotating cartoon sun rays + outlined sun disc
    val sunCenter = Offset(w * 0.74f, h * 0.34f)
    rotate(degrees = t * 7f, pivot = sunCenter) {
        val rayCount = 12
        for (i in 0 until rayCount) {
            val a = (i.toFloat() / rayCount) * (2f * PI.toFloat())
            drawLine(
                color = CreamHighlight.copy(alpha = 0.25f),
                start = Offset(sunCenter.x + cos(a) * h * 0.15f, sunCenter.y + sin(a) * h * 0.15f),
                end = Offset(sunCenter.x + cos(a) * h * 0.62f, sunCenter.y + sin(a) * h * 0.62f),
                strokeWidth = 22f,
                cap = StrokeCap.Round,
            )
        }
    }
    drawCircle(SunbeamGold, radius = h * 0.13f, center = sunCenter)
    drawCircle(CreamHighlight.copy(alpha = 0.55f), radius = h * 0.095f, center = Offset(sunCenter.x - h * 0.02f, sunCenter.y - h * 0.02f))
    drawCircle(InkEspresso, radius = h * 0.13f, center = sunCenter, style = Stroke(width = 5f))

    // 3. Puffy moving cartoon clouds with bold ink outlines & two-tone cel shading
    drawMenuCloud(w = w, xFrac = (0.14f + t * 0.018f) % 1.32f - 0.16f, y = h * 0.19f, scale = h * 0.0014f)
    drawMenuCloud(w = w, xFrac = (0.56f + t * 0.012f) % 1.32f - 0.16f, y = h * 0.13f, scale = h * 0.00115f)
    drawMenuCloud(w = w, xFrac = (0.86f + t * 0.022f) % 1.32f - 0.16f, y = h * 0.29f, scale = h * 0.00155f)
    drawMenuCloud(w = w, xFrac = (0.38f + t * 0.009f) % 1.32f - 0.16f, y = h * 0.42f, scale = h * 0.00095f)

    // 4. Far rounded canyon mesas
    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(-20f, horizonY - h * 0.05f)
    path.lineTo(w * 0.10f, horizonY - h * 0.05f)
    path.lineTo(w * 0.16f, horizonY - h * 0.16f)
    path.lineTo(w * 0.30f, horizonY - h * 0.16f)
    path.lineTo(w * 0.35f, horizonY - h * 0.03f)
    path.lineTo(w * 0.49f, horizonY - h * 0.03f)
    path.lineTo(w * 0.56f, horizonY - h * 0.20f)
    path.lineTo(w * 0.72f, horizonY - h * 0.20f)
    path.lineTo(w * 0.78f, horizonY - h * 0.06f)
    path.lineTo(w * 0.88f, horizonY - h * 0.14f)
    path.lineTo(w + 20f, horizonY - h * 0.14f)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, color = Color(0xFFE9965E))
    drawPath(path, color = InkEspresso, style = Stroke(width = 4.5f, join = StrokeJoin.Round))

    // 5. Rolling mid desert dune & foreground canyon floor
    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(-20f, horizonY + h * 0.02f)
    path.quadraticTo(w * 0.26f, horizonY - h * 0.04f, w * 0.55f, horizonY + h * 0.05f)
    path.quadraticTo(w * 0.82f, horizonY + h * 0.11f, w + 20f, horizonY + h * 0.01f)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, color = Color(0xFFF3C37D))
    drawPath(path, color = InkEspresso, style = Stroke(width = 5f, join = StrokeJoin.Round))

    // Soft cel shadow ground band
    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(-20f, h * 0.82f)
    path.quadraticTo(w * 0.35f, h * 0.77f, w * 0.68f, h * 0.85f)
    path.quadraticTo(w * 0.88f, h * 0.88f, w + 20f, h * 0.80f)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, color = Color(0xFFD67844))
    drawPath(path, color = InkEspresso, style = Stroke(width = 4.5f, join = StrokeJoin.Round))

    // 6. Small desert details: cute cartoon saguaro cacti & pebbles
    drawMenuCactus(Offset(w * 0.60f, h * 0.82f), scale = h * 0.0014f)
    drawMenuCactus(Offset(w * 0.89f, h * 0.80f), scale = h * 0.00175f)
    drawMenuCactus(Offset(w * 0.46f, h * 0.76f), scale = h * 0.0009f)

    // Drifting playful desert dust puffs
    for (i in 0 until 6) {
        val px = ((i * 0.21f + t * (0.05f + i * 0.006f)) % 1.15f - 0.08f) * w
        val py = h * (0.66f + (i % 3) * 0.08f) + sin(t * 2.5f + i) * 6f
        val pr = 5f + (i % 2) * 3f
        drawCircle(CreamHighlight.copy(alpha = 0.55f), pr, Offset(px, py))
    }

    // 7. Hero cartoon combat drone bobbing & tilting joyfully on the right side
    val droneX = w * 0.73f + sin(t * 1.4f) * 16f
    val droneY = h * 0.50f + cos(t * 2.3f) * 14f
    val droneTilt = sin(t * 1.8f) * 9f
    val ds = h * 0.0022f

    // Exhaust cartoon puffs trailing behind the drone
    for (i in 0 until 4) {
        val age = ((t * 2.6f + i * 0.25f) % 1f)
        val ex = droneX - ds * (36f + age * 70f)
        val ey = droneY + ds * (8f + sin(t * 5f + i) * 4f)
        val er = ds * (14f * (1f - age * 0.55f))
        drawCircle(CreamHighlight.copy(alpha = (1f - age) * 0.85f), er, Offset(ex, ey))
        drawCircle(InkEspresso.copy(alpha = (1f - age) * 0.75f), er, Offset(ex, ey), style = Stroke(3f))
    }

    rotate(degrees = droneTilt, pivot = Offset(droneX, droneY)) {
        // Chunky wings
        path.reset()
        path.moveTo(droneX - ds * 42f, droneY - ds * 12f)
        path.lineTo(droneX + ds * 16f, droneY - ds * 24f)
        path.lineTo(droneX + ds * 56f, droneY + ds * 6f)
        path.lineTo(droneX + ds * 8f, droneY + ds * 24f)
        path.lineTo(droneX - ds * 46f, droneY + ds * 16f)
        path.close()
        drawPath(path, SkyTeal)
        drawPath(path, InkEspresso, style = Stroke(width = 5f, join = StrokeJoin.Round))

        // Orange comic wing stripe
        path.reset()
        path.moveTo(droneX - ds * 16f, droneY - ds * 14f)
        path.lineTo(droneX + ds * 14f, droneY - ds * 18f)
        path.lineTo(droneX + ds * 26f, droneY + ds * 10f)
        path.lineTo(droneX - ds * 8f, droneY + ds * 18f)
        path.close()
        drawPath(path, TangerinePop)
        drawPath(path, InkEspresso, style = Stroke(width = 4f, join = StrokeJoin.Round))

        // Rounded glossy cockpit canopy bubble
        drawOval(
            color = CreamHighlight,
            topLeft = Offset(droneX + ds * 2f, droneY - ds * 22f),
            size = Size(ds * 34f, ds * 22f),
        )
        drawOval(
            color = SunbeamGold,
            topLeft = Offset(droneX + ds * 6f, droneY - ds * 19f),
            size = Size(ds * 26f, ds * 15f),
        )
        drawOval(
            color = CreamHighlight.copy(alpha = 0.85f),
            topLeft = Offset(droneX + ds * 10f, droneY - ds * 17f),
            size = Size(ds * 11f, ds * 5f),
        )
        drawOval(
            color = InkEspresso,
            topLeft = Offset(droneX + ds * 2f, droneY - ds * 22f),
            size = Size(ds * 34f, ds * 22f),
            style = Stroke(width = 4.5f),
        )

        // Glowing rear thruster nozzle
        val flicker = 0.85f + sin(t * 28f) * 0.15f
        drawCircle(SunbeamGold, ds * 13f * flicker, Offset(droneX - ds * 44f, droneY + ds * 3f))
        drawCircle(CreamHighlight, ds * 7f * flicker, Offset(droneX - ds * 44f, droneY + ds * 3f))
        drawCircle(InkEspresso, ds * 13f * flicker, Offset(droneX - ds * 44f, droneY + ds * 3f), style = Stroke(4f))
    }
}

private fun DrawScope.drawMenuCloud(w: Float, xFrac: Float, y: Float, scale: Float) {
    val cx = w * xFrac
    val s = scale * 46f
    // Outer espresso ink silhouette drawn cleanly behind circles for crisp single-outline puffy cloud!
    drawRoundRect(InkEspresso, Offset(cx - s * 1.4f - 3f, y - s * 0.15f - 3f), Size(s * 2.8f + 6f, s * 0.9f + 6f), CornerRadius(s * 0.48f, s * 0.48f))
    drawCircle(InkEspresso, s * 0.68f + 3f, Offset(cx - s * 0.45f, y - s * 0.25f))
    drawCircle(InkEspresso, s * 0.82f + 3f, Offset(cx + s * 0.25f, y - s * 0.36f))

    // Cel lavender lower shadow fill
    drawRoundRect(CloudLavender, Offset(cx - s * 1.4f, y - s * 0.15f), Size(s * 2.8f, s * 0.9f), CornerRadius(s * 0.45f, s * 0.45f))
    drawCircle(CreamHighlight, s * 0.68f, Offset(cx - s * 0.45f, y - s * 0.25f))
    drawCircle(CreamHighlight, s * 0.82f, Offset(cx + s * 0.25f, y - s * 0.36f))
    // Soft cream top fill covering lower seam
    drawRoundRect(CreamHighlight, Offset(cx - s * 1.32f, y - s * 0.12f), Size(s * 2.64f, s * 0.64f), CornerRadius(s * 0.38f, s * 0.38f))
    // Tiny cute corner shine dot
    drawCircle(Color.White, s * 0.14f, Offset(cx + s * 0.48f, y - s * 0.62f))
}

private fun DrawScope.drawMenuCactus(base: Offset, scale: Float) {
    val s = scale * 42f
    // Main trunk
    drawRoundRect(SageGreen, Offset(base.x - s * 0.22f, base.y - s * 1.35f), Size(s * 0.44f, s * 1.4f), CornerRadius(s * 0.22f, s * 0.22f))
    drawRoundRect(SageGreenDeep, Offset(base.x + s * 0.02f, base.y - s * 1.25f), Size(s * 0.18f, s * 1.25f), CornerRadius(s * 0.12f, s * 0.12f))
    drawRoundRect(InkEspresso, Offset(base.x - s * 0.22f, base.y - s * 1.35f), Size(s * 0.44f, s * 1.4f), CornerRadius(s * 0.22f, s * 0.22f), style = Stroke(3.8f))
    // Left arm
    drawRoundRect(SageGreen, Offset(base.x - s * 0.62f, base.y - s * 0.96f), Size(s * 0.30f, s * 0.56f), CornerRadius(s * 0.15f, s * 0.15f))
    drawRoundRect(InkEspresso, Offset(base.x - s * 0.62f, base.y - s * 0.96f), Size(s * 0.30f, s * 0.56f), CornerRadius(s * 0.15f, s * 0.15f), style = Stroke(3.5f))
    // Right arm
    drawRoundRect(SageGreen, Offset(base.x + s * 0.32f, base.y - s * 0.80f), Size(s * 0.28f, s * 0.48f), CornerRadius(s * 0.14f, s * 0.14f))
    drawRoundRect(InkEspresso, Offset(base.x + s * 0.32f, base.y - s * 0.80f), Size(s * 0.28f, s * 0.48f), CornerRadius(s * 0.14f, s * 0.14f), style = Stroke(3.5f))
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
