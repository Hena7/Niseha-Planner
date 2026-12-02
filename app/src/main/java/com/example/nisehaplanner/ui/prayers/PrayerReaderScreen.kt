package com.example.nisehaplanner.ui.prayers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.prayers.ConfessionalPrayersCatalog

@Composable
fun PrayerReaderScreen(
    prayerId: String,
    onSelectPrayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val prayers = ConfessionalPrayersCatalog.prayers
    val prayer = ConfessionalPrayersCatalog.findById(prayerId)
    val currentIndex = prayers.indexOfFirst { it.id == prayer.id }.coerceAtLeast(0)
    val previousPrayer = prayers.getOrNull(currentIndex - 1)
    val nextPrayer = prayers.getOrNull(currentIndex + 1)

    val scrollState = rememberScrollState()
    LaunchedEffect(prayer.id) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 22.dp, vertical = 24.dp)
    ) {
        Text(
            text = prayer.titleAm,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        if (!prayer.subtitleAm.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = prayer.subtitleAm,
                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        val paragraphGap = if (prayer.isPsalm) 10.dp else 16.dp
        prayer.paragraphsAm.forEachIndexed { index, paragraph ->
            Text(
                text = paragraph,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 1.75.em),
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
                TextButton(onClick = { onSelectPrayer(previousPrayer.id) }) {
                    Text(
                        text = "← ${stringResource(R.string.prayer_previous)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Spacer(modifier = Modifier)
            }

            if (nextPrayer != null) {
                TextButton(onClick = { onSelectPrayer(nextPrayer.id) }) {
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
