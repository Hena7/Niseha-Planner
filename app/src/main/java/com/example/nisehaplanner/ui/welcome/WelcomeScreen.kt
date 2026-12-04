package com.example.nisehaplanner.ui.welcome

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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nisehaplanner.R
import com.example.nisehaplanner.ui.components.GlassBox
import com.example.nisehaplanner.ui.theme.AmbientDarkBaseBottom
import com.example.nisehaplanner.ui.theme.AmbientDarkBaseTop
import com.example.nisehaplanner.ui.theme.AmbientLightBaseBottom
import com.example.nisehaplanner.ui.theme.AmbientLightBaseTop
import com.example.nisehaplanner.ui.theme.EthiopicSerifFamily
import com.example.nisehaplanner.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Animated launch welcome page featuring the translucent Enda Iyesus church backdrop,
 * glowing frosted-glass Gibi Gubae medallion, and attribution banner.
 */
@Composable
fun WelcomeScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    var showContent by remember { mutableStateOf(false) }

    val backdropAlpha = remember { Animatable(0f) }
    val backdropScale = remember { Animatable(1.09f) }
    val progressRatio = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "welcome_halo")
    val haloPulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )
    val haloPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )

    val medallionScale by animateFloatAsState(
        targetValue = if (showContent) 1f else 0.78f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "medallion_scale"
    )

    LaunchedEffect(Unit) {
        showContent = true
        launch {
            backdropAlpha.animateTo(
                targetValue = if (isDark) 0.36f else 0.34f,
                animationSpec = tween(durationMillis = 1800, easing = FastOutSlowInEasing)
            )
        }
        launch {
            backdropScale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 7450, easing = FastOutSlowInEasing)
            )
        }
        launch {
            progressRatio.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 7300, easing = LinearEasing)
            )
        }
        delay(7450L)
        onFinished()
    }

    val scrimColors = if (isDark) {
        listOf(
            AmbientDarkBaseTop.copy(alpha = 0.54f),
            Color(0xFF0A192B).copy(alpha = 0.16f),
            AmbientDarkBaseBottom.copy(alpha = 0.86f)
        )
    } else {
        listOf(
            AmbientLightBaseTop.copy(alpha = 0.44f),
            Color.White.copy(alpha = 0.12f),
            AmbientLightBaseBottom.copy(alpha = 0.82f)
        )
    }

    val goldAccent = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // Transparent animated church photo layered over the ambient glass backdrop
        Image(
            painter = painterResource(id = R.drawable.bg_enda_iyesus_church),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = backdropScale.value
                    scaleY = backdropScale.value
                }
                .alpha(backdropAlpha.value)
        )

        // Vertical atmospheric scrim so both church dome silhouette and glass foreground stay crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(colors = scrimColors))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Centerpiece: glowing golden halo + frosted-glass Gibi Gubae emblem + app title
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(188.dp)
                ) {
                    // Breathing golden halo glow
                    Box(
                        modifier = Modifier
                            .size(176.dp)
                            .graphicsLayer {
                                scaleX = haloPulseScale
                                scaleY = haloPulseScale
                            }
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            goldAccent.copy(alpha = haloPulseAlpha),
                                            Color.Transparent
                                        )
                                    )
                                )
                            }
                    )

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showContent,
                        enter = fadeIn(tween(750)) + scaleIn(
                            initialScale = 0.84f,
                            animationSpec = tween(800, easing = FastOutSlowInEasing)
                        )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(144.dp)
                                .graphicsLayer {
                                    scaleX = medallionScale
                                    scaleY = medallionScale
                                }
                        ) {
                            GlassBox(
                                shape = CircleShape,
                                isHighlighted = true,
                                accentColor = goldAccent,
                                borderWidth = 1.5.dp,
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_enda_iyesus_gibi_gubae),
                                    contentDescription = stringResource(R.string.branding_org_name),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(7.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedVisibility(
                    visible = showContent,
                    enter = fadeIn(tween(650, delayMillis = 380)) +
                        slideInVertically(tween(650, delayMillis = 380)) { 24 }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = EthiopicSerifFamily
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        HorizontalDivider(
                            modifier = Modifier.width(64.dp),
                            thickness = 1.5.dp,
                            color = goldAccent.copy(alpha = 0.72f)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) {
                                Color.White.copy(alpha = 0.82f)
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Bottom attribution pill + minimal animated progress track
            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn(tween(700, delayMillis = 760)) +
                    slideInVertically(tween(700, delayMillis = 760)) { 22 }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassBox(
                        shape = RoundedCornerShape(50),
                        isHighlighted = true,
                        accentColor = goldAccent,
                        borderWidth = 1.dp,
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(goldAccent)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.welcome_prepared_by),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Subtle modern animated shimmer progress track
                    Box(
                        modifier = Modifier
                            .width(116.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isDark) Color.White.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressRatio.value.coerceIn(0f, 1f))
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            goldAccent
                                        )
                                    )
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val skipColor = if (isDark) {
                        goldAccent.copy(alpha = 0.92f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                    }
                    TextButton(
                        onClick = onFinished,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_skip),
                            style = MaterialTheme.typography.labelLarge.copy(
                                letterSpacing = 0.8.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = skipColor
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = skipColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
