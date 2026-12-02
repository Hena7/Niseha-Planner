package com.example.nisehaplanner.ui.planprayers

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.local.entity.PenanceNote
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val BEFORE_CONFESSION_PRAYER = """አምላኬና ፈጣሪዬ እግዚአብሔር ሆይ! በፊቴ የተከፈተውን የኃጢአቴን መዝገብ አይተህ እንዳትፈርደብኝ፥ በፍጹም ልቤና በንስሐ አቅም ወደ እናንተ እቀርባለሁ።

አቤቱ! የበደልኩህን በደል ሁሉ ይቅር ትል ዘንድ፥ በሐሳብ፥ በቃል፥ በግብርም የሠራሁትን ኃጢአት አምኜ እንድናገር አእምሮዬን አብርራህ። የልቤን ፍርሃትና ድንጋጤ አስወግደህ፥ በንስሐ አባቴ ፊት እውነተኛውን የሕይወት ቃል እንድናገር አብቃኝ።

አቤቱ አምላኬ ሆይ! ይቅር ባይህና መሐሪህ እግዚአብሔር ነህና፥ እንደ ቸርነትህ ብዛት ኃጢአቴን ደምስስልኝ፤ ንጹሕ ልብንም ፍጠርልኝ፥ የተሰበረውን መንፈሴንም አድስልኝ። አሜን።"""

const val AFTER_CONFESSION_PRAYER = """አቤቱ ቸሩ አምላኬ ሆይ! ከከበደኝ የኃጢአት ዕዳና እስራት ስለ ፈታኸኝ፥ ስምህን አከብራለሁ፥ አመሰግናለሁም።

በንስሐ አባቴ በኩል የሰጠኸኝን የቀኖና ትእዛዝ በትዕግሥትና በፍቅር እንድፈጽም ኃይልንና ብርሃንን ስጠኝ። ከዛሬ ጀምሬ ወደ ቀደመው በደሌና ኃጢአቴ እንዳልመለስ፥ በቅዱስ መንፈስህ ጠብቀኝ።

የሕይወቴን ዘመን ሁሉ ለአንተ ክብር፥ ለባልንጀራዬ ፍቅር፥ ለነፍሴም ድኅነት እንድኖር አብቃኝ። የቅዱሳን አምላክ እግዚአብሔር ሆይ! ምስጋናህ ለዘላለም ይሁን። አሜን።"""

@Composable
fun PlanPrayersScreen(
    viewModel: PlanPrayersViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val latestConfession by viewModel.latestConfession.collectAsStateWithLifecycle()
    val daysSince by viewModel.daysSinceLastConfession.collectAsStateWithLifecycle()
    val penanceNotes by viewModel.penanceNotes.collectAsStateWithLifecycle()
    val isReminderEnabled by viewModel.isReminderEnabled.collectAsStateWithLifecycle()

    var newPenanceTitle by remember { mutableStateOf("") }
    var isBeforePrayerExpanded by remember { mutableStateOf(false) }
    var isAfterPrayerExpanded by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setReminderEnabled(true, context)
        } else {
            viewModel.setReminderEnabled(false, context)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
    ) {
        // Days Since Last Confession Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.days_since_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        val daysText = when {
                            daysSince == null -> stringResource(R.string.no_confession_history)
                            daysSince == 0L -> stringResource(R.string.days_since_today)
                            else -> stringResource(R.string.days_since_format, daysSince!!)
                        }
                        Text(
                            text = daysText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        latestConfession?.let { history ->
                            val dateFormat = SimpleDateFormat("MMM dd, yyyy - HH:mm", Locale.getDefault())
                            val formattedDate = dateFormat.format(Date(history.completedAt))
                            Text(
                                text = stringResource(R.string.last_confession_date, formattedDate),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }

        // Reminder Scheduler Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.reminder_settings),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.enable_reminder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = isReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!hasPermission) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.setReminderEnabled(true, context)
                                    }
                                } else {
                                    viewModel.setReminderEnabled(true, context)
                                }
                            } else {
                                viewModel.setReminderEnabled(false, context)
                            }
                        }
                    )
                }
            }
        }

        // Penance & Plan Checklist Section
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.penance_section_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newPenanceTitle,
                    onValueChange = { newPenanceTitle = it },
                    placeholder = { Text(stringResource(R.string.penance_placeholder)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (newPenanceTitle.isNotBlank()) {
                            viewModel.addPenanceNote(newPenanceTitle.trim())
                            newPenanceTitle = ""
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_penance),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (penanceNotes.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.penance_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(penanceNotes, key = { it.id }) { penance ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = penance.isCompleted,
                            onCheckedChange = { viewModel.togglePenanceCompletion(penance) }
                        )
                        Text(
                            text = penance.titleAm,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                textDecoration = if (penance.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (penance.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.deletePenanceNote(penance) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }

        // Prayers Section Header
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.prayers_section_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // Before Confession Prayer Card
        item {
            PrayerCard(
                title = stringResource(R.string.prayer_before_title),
                prayerText = BEFORE_CONFESSION_PRAYER,
                isExpanded = isBeforePrayerExpanded,
                onToggleExpand = { isBeforePrayerExpanded = !isBeforePrayerExpanded }
            )
        }

        // After Confession Prayer Card
        item {
            PrayerCard(
                title = stringResource(R.string.prayer_after_title),
                prayerText = AFTER_CONFESSION_PRAYER,
                isExpanded = isAfterPrayerExpanded,
                onToggleExpand = { isAfterPrayerExpanded = !isAfterPrayerExpanded }
            )
        }
    }
}

@Composable
fun PrayerCard(
    title: String,
    prayerText: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(onClick = onToggleExpand) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = prayerText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 1.6.em
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}
