package com.example.nisehaplanner.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Triggers a single screen-enter visibility transition on initial composition of each page.
 */
@Composable
fun rememberScreenVisible(): Boolean {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
    }
    return visible
}

/**
 * Staggered fade + subtle upward slide matching the Home screen card reveal choreography.
 */
@Composable
fun StaggeredEntrance(
    visible: Boolean,
    index: Int,
    modifier: Modifier = Modifier,
    baseDelayMillis: Int = 55,
    durationMillis: Int = 260,
    content: @Composable AnimatedVisibilityScope.() -> Unit
) {
    val safeIndex = index.coerceAtLeast(0)
    val delayMillis = (safeIndex * baseDelayMillis).coerceAtMost(260)
    val slideOffsetPx = (18 + safeIndex * 2).coerceAtMost(28)

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(durationMillis = durationMillis, delayMillis = delayMillis)) +
            slideInVertically(tween(durationMillis = durationMillis, delayMillis = delayMillis)) {
                slideOffsetPx
            },
        content = content
    )
}

/**
 * Interactive frosted glass card with gentle tactile press-down scaling.
 */
@Composable
fun PressScaleCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    isHighlighted: Boolean = false,
    accentColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = tween(120),
        label = "card_press_scale"
    )

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = shape,
        isHighlighted = isHighlighted,
        accentColor = accentColor,
        content = content
    )
}
