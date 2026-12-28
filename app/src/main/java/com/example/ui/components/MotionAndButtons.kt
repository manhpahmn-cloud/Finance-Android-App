package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FinanceTheme
import kotlinx.coroutines.delay

/**
 * Adds a bouncy spring scale-down press effect for tactile fintech feedback.
 */
@Composable
fun Modifier.bouncyPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )
    return this.scale(scale)
}

/**
 * Staggered entrance animation (fade + gentle upward slide) for dashboard cards and sections.
 */
@Composable
fun StaggeredFadeSlideIn(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
        )
    }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        offsetY.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value
        }
    ) {
        content()
    }
}

/**
 * Modern gradient button with subtle elevation, crisp rounded shape, and bouncy press feedback.
 */
@Composable
fun FintechGradientButton(
    text: String,
    onClick: () -> Unit,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    cornerRadius: Dp = 16.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(cornerRadius)
    val brush = if (enabled) {
        Brush.horizontalGradient(gradientColors)
    } else {
        Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
    val contentColor = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val shadowColor = gradientColors.firstOrNull()?.copy(alpha = if (enabled) 0.32f else 0f) ?: Color.Transparent

    Box(
        modifier = modifier
            .height(height)
            .bouncyPressScale(interactionSource, pressedScale = 0.95f)
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(brush)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Sleek tinted pill button for secondary actions like "+ Nạp tiền" or quick card actions.
 */
@Composable
fun FintechTintedButton(
    text: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    cornerRadius: Dp = 12.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        modifier = modifier
            .bouncyPressScale(interactionSource, pressedScale = 0.95f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        shape = shape,
        color = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (enabled) contentColor.copy(alpha = 0.2f) else Color.Transparent)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) contentColor else FinanceTheme.colors.subtleText,
                maxLines = 1
            )
        }
    }
}

/**
 * Clean outlined pill button with bouncy press feedback.
 */
@Composable
fun FintechOutlinedPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    borderColor: Color = FinanceTheme.colors.cardBorder,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    cornerRadius: Dp = 16.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        modifier = modifier
            .height(height)
            .bouncyPressScale(interactionSource, pressedScale = 0.96f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else contentColor.copy(alpha = 0.4f),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.4f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Animated Speed Dial FAB with rotating '+' icon and staggered floating action pills.
 */
@Composable
fun QuickAddSpeedDialFab(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onAddManual: () -> Unit,
    onAddWithAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = FinanceTheme.colors
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fab_rotation"
    )
    val mainInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180)) +
                slideInVertically(initialOffsetY = { it / 2 }) +
                scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(140)) +
                slideOutVertically(targetOffsetY = { it / 2 }) +
                scaleOut(targetScale = 0.85f)
        ) {
            FintechGradientButton(
                text = "Nhập bằng AI",
                icon = Icons.Rounded.AutoAwesome,
                gradientColors = listOf(financeColors.aiAccent, financeColors.aiAccentSecondary),
                height = 46.dp,
                cornerRadius = 24.dp,
                onClick = {
                    onToggleExpanded()
                    onAddWithAi()
                },
                modifier = Modifier.testTag("fab_ai_input")
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(140)) +
                slideInVertically(initialOffsetY = { it / 2 }) +
                scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(120)) +
                slideOutVertically(targetOffsetY = { it / 2 }) +
                scaleOut(targetScale = 0.85f)
        ) {
            FintechGradientButton(
                text = "Giao dịch mới",
                icon = Icons.Rounded.EditNote,
                gradientColors = listOf(financeColors.income, Color(0xFF059669)),
                height = 46.dp,
                cornerRadius = 24.dp,
                onClick = {
                    onToggleExpanded()
                    onAddManual()
                },
                modifier = Modifier.testTag("fab_manual_add")
            )
        }

        // Main circular FAB
        Box(
            modifier = Modifier
                .size(58.dp)
                .bouncyPressScale(mainInteraction, pressedScale = 0.91f)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = financeColors.income.copy(alpha = 0.45f),
                    spotColor = financeColors.aiAccent.copy(alpha = 0.45f)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        if (expanded) listOf(Color(0xFF475569), Color(0xFF334155))
                        else listOf(financeColors.income, financeColors.aiAccent)
                    )
                )
                .clickable(
                    interactionSource = mainInteraction,
                    indication = null,
                    onClick = onToggleExpanded
                )
                .testTag("quick_add_fab"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = if (expanded) "Đóng menu thêm nhanh" else "Thêm nhanh",
                tint = Color.White,
                modifier = Modifier
                    .size(28.dp)
                    .rotate(rotation)
            )
        }
    }
}

/**
 * Smooth animated shimmer sweep for AI loading skeletons.
 */
fun Modifier.shimmerEffect(
    baseColor: Color? = null,
    highlightColor: Color? = null
): Modifier = composed {
    val financeColors = FinanceTheme.colors
    val base = baseColor ?: if (financeColors.isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
    val highlight = highlightColor ?: if (financeColors.isDark) Color(0xFF334155) else Color(0xFFF8FAFC)

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    this.background(
        brush = Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(translate, 0f),
            end = Offset(translate + 320f, 160f)
        )
    )
}

/**
 * Friendly 3-dot bouncing wave indicator for AI Coach typing state.
 */
@Composable
fun TypingDotsIndicator(
    dotColor: Color = FinanceTheme.colors.aiAccent,
    dotSize: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val delays = listOf(0, 140, 280)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        delays.forEachIndexed { idx, delayMs ->
            val anim by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 650,
                        delayMillis = delayMs,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_$idx"
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .offset(y = (-5f * anim).dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.45f + 0.55f * anim))
            )
        }
    }
}

/**
 * Soft pulsing status dot (e.g. online AI indicator).
 */
@Composable
fun PulsingStatusDot(
    color: Color = Color(0xFF10B981),
    size: Dp = 9.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "pulse_dot")
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    Box(modifier = modifier.size(size * 1.8f), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size)
                .scale(pulse)
                .clip(CircleShape)
                .background(color.copy(alpha = alpha))
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}
