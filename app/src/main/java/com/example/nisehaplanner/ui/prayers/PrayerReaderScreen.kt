package com.example.nisehaplanner.ui.prayers

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.prayers.ConfessionalPrayer
import com.example.nisehaplanner.data.prayers.ConfessionalPrayersCatalog
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.example.nisehaplanner.ui.components.StaggeredEntrance
import com.example.nisehaplanner.ui.components.rememberScreenVisible
import com.example.nisehaplanner.ui.theme.EthiopicSerifFamily

@Composable
fun PrayerReaderScreen(
    prayerId: String,
    appLanguage: AppLanguage = AppLanguage.AMHARIC,
    onSelectPrayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val prayers = ConfessionalPrayersCatalog.getPrayers(appLanguage)
    val visible = rememberScreenVisible()
    val targetIndex = prayers.indexOfFirst { it.id == prayerId }.coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = targetIndex,
        pageCount = { prayers.size }
    )

    // Sync external prayer selection (e.g. from Drawer or Prev/Next buttons) -> Pager
    LaunchedEffect(targetIndex) {
        if (pagerState.currentPage != targetIndex) {
            pagerState.animateScrollToPage(targetIndex)
        }
    }

    // Sync swipe gestures in Pager -> TopBar & Drawer active state
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { settled ->
            val settledPrayer = prayers.getOrNull(settled) ?: return@collect
            if (settledPrayer.id != prayerId) {
                onSelectPrayer(settledPrayer.id)
            }
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxSize()
    ) { page ->
        val prayer = prayers[page]
        val previousPrayer = prayers.getOrNull(page - 1)
        val nextPrayer = prayers.getOrNull(page + 1)

        PrayerPageContent(
            prayer = prayer,
            previousPrayer = previousPrayer,
            nextPrayer = nextPrayer,
            visible = visible,
            onNavigateToPrayer = onSelectPrayer
        )
    }
}

@Composable
private fun PrayerPageContent(
    prayer: ConfessionalPrayer,
    previousPrayer: ConfessionalPrayer?,
    nextPrayer: ConfessionalPrayer?,
    visible: Boolean,
    onNavigateToPrayer: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    val rawProgress = if (scrollState.maxValue > 0) {
        (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val smoothProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(100),
        label = "prayer_read_progress"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        if (scrollState.maxValue > 0) {
            LinearProgressIndicator(
                progress = { smoothProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                strokeCap = StrokeCap.Butt
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp, vertical = 24.dp)
        ) {
            StaggeredEntrance(visible = visible, index = 0) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = prayer.titleAm,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = EthiopicSerifFamily
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!prayer.subtitleAm.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = prayer.subtitleAm,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = EthiopicSerifFamily,
                                fontStyle = FontStyle.Italic
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                }
            }

            StaggeredEntrance(visible = visible, index = 1) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val paragraphGap = if (prayer.isPsalm) 10.dp else 16.dp
                    prayer.paragraphsAm.forEachIndexed { index, paragraph ->
                        Text(
                            text = paragraph,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = EthiopicSerifFamily,
                                lineHeight = 1.8.em
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (index < prayer.paragraphsAm.lastIndex) {
                            Spacer(modifier = Modifier.height(paragraphGap))
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (previousPrayer != null) {
                            TextButton(onClick = { onNavigateToPrayer(previousPrayer.id) }) {
                                Text(
                                    text = "← ${stringResource(R.string.prayer_previous)}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier)
                        }

                        if (nextPrayer != null) {
                            TextButton(onClick = { onNavigateToPrayer(nextPrayer.id) }) {
                                Text(
                                    text = "${stringResource(R.string.prayer_next)} →",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
