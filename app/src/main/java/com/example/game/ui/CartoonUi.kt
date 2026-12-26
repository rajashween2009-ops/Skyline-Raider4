package com.example.game.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.InkEspresso

/**
 * Chunky hand-made cartoon button with bold espresso ink outline, extruded drop lip,
 * glossy top specular pill, and bouncy spring press animation.
 * Uses zero default Material button chrome.
 */
@Composable
fun CartoonButton(
    onClick: () -> Unit,
    fillColor: Color,
    shadowColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 18.dp,
    lipHeight: Dp = 5.dp,
    borderWidth: Dp = 3.dp,
    contentPaddingHorizontal: Dp = 18.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "cartoon_btn_scale",
    )
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) lipHeight - 1.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "cartoon_btn_press",
    )

    val shape: Shape = RoundedCornerShape(cornerRadius)
    val actualFill = if (enabled) fillColor else shadowColor.copy(alpha = 0.55f)
    val actualLip = if (enabled) shadowColor else InkEspresso.copy(alpha = 0.35f)

    Box(
        propagateMinConstraints = true,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(bottom = lipHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        // Extruded cartoon shadow lip matches the cap size without driving Box constraints
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = lipHeight)
                .clip(shape)
                .background(actualLip)
                .border(borderWidth, InkEspresso, shape),
        )

        // Main chunky button cap drives intrinsic width when parent is unbounded (e.g. horizontalScroll)
        Box(
            modifier = Modifier
                .offset(y = pressOffset)
                .clip(shape)
                .background(actualFill)
                .border(borderWidth, InkEspresso, shape),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = contentPaddingHorizontal),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content,
            )
        }

        // Glossy cel top highlight stripe overlay matching the exact resolved button cap width
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = pressOffset)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (enabled) 0.34f else 0.12f)),
            )
        }
    }
}

/**
 * Chunky circular/rounded icon button with spring bounce and bold ink outline.
 */
@Composable
fun CartoonIconButton(
    onClick: () -> Unit,
    fillColor: Color,
    shadowColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    cornerRadius: Dp = 14.dp,
    lipHeight: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "cartoon_icon_scale",
    )
    val pressOffset by animateDpAsState(
        targetValue = if (pressed) lipHeight - 1.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "cartoon_icon_press",
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(width = size, height = size + lipHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .offset(y = lipHeight)
                .clip(shape)
                .background(shadowColor)
                .border(2.5.dp, InkEspresso, shape),
        )
        Box(
            modifier = Modifier
                .size(size)
                .offset(y = pressOffset)
                .clip(shape)
                .background(fillColor)
                .border(2.5.dp, InkEspresso, shape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 4.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.34f)),
            )
            content()
        }
    }
}

/**
 * Chunky hand-crafted comic panel card with hard ink outline and solid bottom shadow lip.
 */
@Composable
fun CartoonPanel(
    fillColor: Color,
    shadowColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    lipHeight: Dp = 5.dp,
    borderWidth: Dp = 3.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier.padding(bottom = lipHeight)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = lipHeight)
                .clip(shape)
                .background(shadowColor)
                .border(borderWidth, InkEspresso, shape),
        )
        Box(
            modifier = Modifier
                .clip(shape)
                .background(fillColor)
                .border(borderWidth, InkEspresso, shape),
            content = content,
        )
    }
}

/**
 * Bold rounded pill progress bar with espresso ink border and top gloss highlight.
 */
@Composable
fun CartoonProgressBar(
    fraction: Float,
    fillColor: Color,
    trackColor: Color = InkEspresso.copy(alpha = 0.42f),
    height: Dp = 13.dp,
    modifier: Modifier = Modifier,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val shape = CircleShape
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(trackColor)
            .border(2.2.dp, InkEspresso, shape)
            .padding(2.dp),
    ) {
        if (clamped > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(fillColor),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                        .height(3.dp)
                        .clip(shape)
                        .background(Color.White.copy(alpha = 0.45f)),
                )
            }
        }
    }
}

/**
 * Comic outlined headline text with subtle extruded ink shadow beneath.
 */
@Composable
fun CartoonTitleText(
    text: String,
    fontSize: TextUnit = 42.sp,
    color: Color = CreamHighlight,
    shadowColor: Color = InkEspresso,
    offsetY: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        Text(
            text = text,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = fontSize * 1.05f,
            letterSpacing = 1.2.sp,
            color = shadowColor,
            modifier = Modifier.offset(x = 2.dp, y = offsetY),
        )
        Text(
            text = text,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = fontSize * 1.05f,
            letterSpacing = 1.2.sp,
            color = color,
        )
    }
}

/**
 * Bouncy counter chip for stars, coins, score, or sector progress.
 */
@Composable
fun CartoonChip(
    fillColor: Color,
    shadowColor: Color,
    modifier: Modifier = Modifier,
    pulseScale: Float = 1f,
    content: @Composable RowScope.() -> Unit,
) {
    CartoonPanel(
        fillColor = fillColor,
        shadowColor = shadowColor,
        cornerRadius = 14.dp,
        lipHeight = 3.dp,
        borderWidth = 2.5.dp,
        modifier = modifier.graphicsLayer {
            scaleX = pulseScale
            scaleY = pulseScale
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}

/**
 * Formats large coin amounts with comma separators (e.g. 500000 -> "500,000").
 */
internal fun formatCoins(amount: Int): String =
    String.format(java.util.Locale.US, "%,d", amount)
