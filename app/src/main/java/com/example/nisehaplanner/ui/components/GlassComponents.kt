package com.example.nisehaplanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.nisehaplanner.ui.theme.AmbientDarkBaseBottom
import com.example.nisehaplanner.ui.theme.AmbientDarkBaseTop
import com.example.nisehaplanner.ui.theme.AmbientDarkGoldGlow
import com.example.nisehaplanner.ui.theme.AmbientDarkNavyGlow
import com.example.nisehaplanner.ui.theme.AmbientLightBaseBottom
import com.example.nisehaplanner.ui.theme.AmbientLightBaseTop
import com.example.nisehaplanner.ui.theme.AmbientLightGoldGlow
import com.example.nisehaplanner.ui.theme.AmbientLightNavyGlow
import com.example.nisehaplanner.ui.theme.DarkSecondary
import com.example.nisehaplanner.ui.theme.LightSecondary
import com.example.nisehaplanner.ui.theme.LocalIsDarkTheme

/**
 * Full-screen atmospheric gradient canvas with cool navy and warm amber-gold glows
 * so frosted glass containers naturally catch dual-tone light just like One UI glass.
 */
@Composable
fun GlassAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val baseTop = if (isDark) AmbientDarkBaseTop else AmbientLightBaseTop
    val baseBottom = if (isDark) AmbientDarkBaseBottom else AmbientLightBaseBottom
    val navyGlow = if (isDark) AmbientDarkNavyGlow else AmbientLightNavyGlow
    val goldGlow = if (isDark) AmbientDarkGoldGlow else AmbientLightGoldGlow

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(baseTop, baseBottom)
                    )
                )
                // Upper-right ocean navy atmospheric bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            navyGlow.copy(alpha = if (isDark) 0.72f else 0.75f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.14f),
                        radius = size.maxDimension * 0.65f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = size.maxDimension * 0.65f
                )
                // Bottom-left warm Orthodox gold ambient glow behind glass cards
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            goldGlow.copy(alpha = if (isDark) 0.56f else 0.62f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.78f),
                        radius = size.maxDimension * 0.60f
                    ),
                    center = Offset(size.width * 0.16f, size.height * 0.78f),
                    radius = size.maxDimension * 0.60f
                )
                // Subtle center-right mid highlight
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            navyGlow.copy(alpha = if (isDark) 0.34f else 0.38f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.62f),
                        radius = size.maxDimension * 0.45f
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.62f),
                    radius = size.maxDimension * 0.45f
                )
            },
        content = content
    )
}

@Composable
fun glassFillBrush(
    isDark: Boolean,
    isHighlighted: Boolean = false,
    accentColor: Color? = null
): Brush {
    return when {
        accentColor != null -> Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    accentColor.copy(alpha = 0.28f),
                    Color(0xFF15283C).copy(alpha = 0.64f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.78f),
                    accentColor.copy(alpha = 0.14f)
                )
            }
        )
        isHighlighted -> Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color(0xFF28486A).copy(alpha = 0.56f),
                    Color(0xFF3E351B).copy(alpha = 0.48f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.84f),
                    Color(0xFFFFF4DA).copy(alpha = 0.68f)
                )
            }
        )
        else -> Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color(0xFF233D59).copy(alpha = 0.46f),
                    Color(0xFF142437).copy(alpha = 0.58f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.76f),
                    Color.White.copy(alpha = 0.54f)
                )
            }
        )
    }
}

@Composable
fun glassRimBrush(
    isDark: Boolean,
    isHighlighted: Boolean = false,
    accentColor: Color? = null
): Brush {
    val activeAccent = accentColor ?: if (isDark) DarkSecondary else LightSecondary
    return when {
        accentColor != null || isHighlighted -> Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    activeAccent.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.18f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    activeAccent.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.80f)
                )
            }
        )
        else -> Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.32f),
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.22f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color(0xFFC5D3E4).copy(alpha = 0.50f),
                    Color.White.copy(alpha = 0.78f)
                )
            }
        )
    }
}

/**
 * Frosted glass card matching Samsung One UI glass containers with translucent fill
 * and a subtle diagonal specular light rim.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    isHighlighted: Boolean = false,
    accentColor: Color? = null,
    borderWidth: Dp = 1.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val fillBrush = glassFillBrush(isDark = isDark, isHighlighted = isHighlighted, accentColor = accentColor)
    val rimBrush = glassRimBrush(isDark = isDark, isHighlighted = isHighlighted, accentColor = accentColor)

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .clip(shape)
                .background(fillBrush)
                .border(width = borderWidth, brush = rimBrush, shape = shape),
            content = content
        )
    }
}

/**
 * Box-based translucent glass container for custom bars, pills, and chips.
 */
@Composable
fun GlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    isHighlighted: Boolean = false,
    accentColor: Color? = null,
    borderWidth: Dp = 1.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val fillBrush = glassFillBrush(isDark = isDark, isHighlighted = isHighlighted, accentColor = accentColor)
    val rimBrush = glassRimBrush(isDark = isDark, isHighlighted = isHighlighted, accentColor = accentColor)

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(fillBrush)
                .border(width = borderWidth, brush = rimBrush, shape = shape),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}
