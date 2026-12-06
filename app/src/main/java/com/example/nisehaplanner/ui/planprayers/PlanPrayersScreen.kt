package com.example.nisehaplanner.ui.planprayers

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.prayers.ConfessionalPrayersCatalog
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.example.nisehaplanner.data.preferences.CustomReminder
import com.example.nisehaplanner.ui.components.GlassCard
import com.example.nisehaplanner.ui.components.StaggeredEntrance
import com.example.nisehaplanner.ui.components.rememberScreenVisible
import com.example.nisehaplanner.ui.theme.LocalIsDarkTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun PlanPrayersScreen(
    viewModel: PlanPrayersViewModel,
    appLanguage: AppLanguage = AppLanguage.AMHARIC,
    onOpenPrayer: (String) -> Unit,
    onProtectAction: (() -> Unit) -> Unit = { it() },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val visible = rememberScreenVisible()
    val latestConfession by viewModel.latestConfession.collectAsStateWithLifecycle()
    val daysSince by viewModel.daysSinceLastConfession.collectAsStateWithLifecycle()
    val penanceNotes by viewModel.penanceNotes.collectAsStateWithLifecycle()
    val customReminders by viewModel.customReminders.collectAsStateWithLifecycle()

    var newPenanceTitle by remember { mutableStateOf("") }
    var editingReminder by remember { mutableStateOf<CustomReminder?>(null) }
    var pendingPermissionReminder by remember { mutableStateOf<CustomReminder?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val pending = pendingPermissionReminder
        pendingPermissionReminder = null
        if (pending != null) {
            viewModel.saveCustomReminder(
                reminder = pending.copy(enabled = isGranted),
                context = context
            )
        }
    }

    fun applyReminderWithPermissionCheck(reminder: CustomReminder) {
        if (!reminder.enabled) {
            viewModel.saveCustomReminder(reminder, context)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                pendingPermissionReminder = reminder
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        viewModel.saveCustomReminder(reminder, context)
    }

    editingReminder?.let { target ->
        CustomReminderDialog(
            initialReminder = target,
            onDismiss = { editingReminder = null },
            onSave = { updated ->
                editingReminder = null
                applyReminderWithPermissionCheck(updated.copy(enabled = true))
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Days Since Last Confession Hero Card (Glass)
        item {
            StaggeredEntrance(visible = visible, index = 0) {
                GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                isHighlighted = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventAvailable,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.days_since_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        val daysText = when (daysSince) {
                            null -> stringResource(R.string.no_confession_history)
                            0L -> stringResource(R.string.days_since_today)
                            1L -> stringResource(R.string.days_since_one)
                            else -> stringResource(R.string.days_since_format, daysSince!!)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = daysText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        latestConfession?.let { history ->
                            Spacer(modifier = Modifier.height(4.dp))
                            val dateFormat = SimpleDateFormat("MMM dd, yyyy - HH:mm", Locale.getDefault())
                            val formattedDate = dateFormat.format(Date(history.completedAt))
                            Text(
                                text = stringResource(R.string.last_confession_date, formattedDate),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }
            }
        }

        // Customizable Notification Scheduler Section
        item {
            StaggeredEntrance(visible = visible, index = 1) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.reminder_settings),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                TextButton(
                    onClick = {
                        editingReminder = CustomReminder(
                            id = 0,
                            name = "",
                            message = "",
                            enabled = true,
                            dayOfWeek = Calendar.SATURDAY,
                            hour = 9,
                            minute = 0
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.add_custom_reminder),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (customReminders.isEmpty()) {
                        Text(
                            text = stringResource(R.string.reminder_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        customReminders.forEachIndexed { index, reminder ->
                            CustomReminderRow(
                                reminder = reminder,
                                onToggle = { enabled ->
                                    applyReminderWithPermissionCheck(reminder.copy(enabled = enabled))
                                },
                                onEdit = { editingReminder = reminder },
                                onDelete = { viewModel.deleteCustomReminder(reminder.id, context) }
                            )
                            if (index < customReminders.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
                }
            }
        }

        // Penance & Plan Checklist Section
        item {
            StaggeredEntrance(visible = visible, index = 2) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.penance_section_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newPenanceTitle,
                    onValueChange = { newPenanceTitle = it },
                    placeholder = { Text(stringResource(R.string.penance_placeholder)) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.56f),
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = {
                        if (newPenanceTitle.isNotBlank()) {
                            val titleToSave = newPenanceTitle.trim()
                            onProtectAction {
                                viewModel.addPenanceNote(titleToSave)
                                newPenanceTitle = ""
                            }
                        }
                    },
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.add_penance)
                    )
                }
            }
                }
            }
        }

        if (penanceNotes.isEmpty()) {
            item {
                StaggeredEntrance(visible = visible, index = 3) {
                    Text(
                        text = stringResource(R.string.penance_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                }
            }
        } else {
            items(penanceNotes, key = { it.id }) { penance ->
                StaggeredEntrance(visible = visible, index = 3) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = penance.isCompleted,
                                onCheckedChange = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.togglePenanceCompletion(penance)
                                }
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
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cancel),
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Prayers Section Header
        item {
            StaggeredEntrance(visible = visible, index = 4) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.prayers_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // Prayers List Card (All 9 Amharic Confessional Prayers & Psalms)
        item {
            StaggeredEntrance(visible = visible, index = 5) {
                GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val prayers = ConfessionalPrayersCatalog.getPrayers(appLanguage)
                    prayers.forEachIndexed { index, prayer ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPrayer(prayer.id) }
                                .padding(horizontal = 18.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = prayer.titleAm,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (index < prayers.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun CustomReminderRow(
    reminder: CustomReminder,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val dayLabel = reminderDayLabel(reminder.dayOfWeek, context)
    val timeLabel = formatReminderTime(reminder.hour, reminder.minute, context)
    val displayTitle = reminder.name.ifBlank { stringResource(R.string.default_reminder_name) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (reminder.message.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = reminder.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (reminder.enabled) {
                    "$dayLabel • $timeLabel"
                } else {
                    "$dayLabel • $timeLabel (${stringResource(R.string.reminder_off)})"
                },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (reminder.enabled) FontWeight.SemiBold else FontWeight.Normal,
                color = if (reminder.enabled) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.reminder_edit_schedule),
                    style = MaterialTheme.typography.labelMedium.copy(
                        textDecoration = TextDecoration.Underline
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onEdit() }
                )
                if (reminder.isRemovable) {
                    Text(
                        text = stringResource(R.string.reminder_delete),
                        style = MaterialTheme.typography.labelMedium.copy(
                            textDecoration = TextDecoration.Underline
                        ),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.clickable { onDelete() }
                    )
                }
            }
        }

        Switch(
            checked = reminder.enabled,
            onCheckedChange = onToggle
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CustomReminderDialog(
    initialReminder: CustomReminder,
    onDismiss: () -> Unit,
    onSave: (CustomReminder) -> Unit
) {
    val context = LocalContext.current
    var name by remember(initialReminder) { mutableStateOf(initialReminder.name) }
    var message by remember(initialReminder) { mutableStateOf(initialReminder.message) }
    var showNameError by remember { mutableStateOf(false) }
    var selectedDay by remember(initialReminder) { mutableIntStateOf(initialReminder.dayOfWeek) }
    var useTextInput by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState(
        initialHour = initialReminder.hour,
        initialMinute = initialReminder.minute,
        is24Hour = DateFormat.is24HourFormat(context)
    )

    val dayOptions = listOf(
        0 to R.string.reminder_daily,
        Calendar.SUNDAY to R.string.reminder_day_sunday,
        Calendar.MONDAY to R.string.reminder_day_monday,
        Calendar.TUESDAY to R.string.reminder_day_tuesday,
        Calendar.WEDNESDAY to R.string.reminder_day_wednesday,
        Calendar.THURSDAY to R.string.reminder_day_thursday,
        Calendar.FRIDAY to R.string.reminder_day_friday,
        Calendar.SATURDAY to R.string.reminder_day_saturday
    )

    val dialogTitle = if (initialReminder.id <= 0) {
        stringResource(R.string.reminder_dialog_add_title)
    } else {
        stringResource(R.string.reminder_dialog_edit_title)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (showNameError && it.isNotBlank()) {
                            showNameError = false
                        }
                    },
                    label = { Text(stringResource(R.string.reminder_name_label)) },
                    placeholder = { Text(stringResource(R.string.reminder_name_placeholder)) },
                    isError = showNameError,
                    supportingText = if (showNameError) {
                        { Text(stringResource(R.string.reminder_name_required)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(stringResource(R.string.reminder_message_label)) },
                    placeholder = { Text(stringResource(R.string.reminder_message_placeholder)) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.reminder_select_day),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    dayOptions.forEach { (dayCode, labelRes) ->
                        FilterChip(
                            selected = selectedDay == dayCode,
                            onClick = { selectedDay = dayCode },
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.reminder_select_time),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = { useTextInput = !useTextInput }) {
                        Icon(
                            imageVector = if (useTextInput) Icons.Rounded.Schedule else Icons.Rounded.Keyboard,
                            contentDescription = stringResource(R.string.reminder_select_time)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (useTextInput) {
                        TimeInput(state = timePickerState)
                    } else {
                        TimePicker(state = timePickerState)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isBlank()) {
                        showNameError = true
                        return@Button
                    }
                    onSave(
                        initialReminder.copy(
                            name = trimmedName,
                            message = message.trim(),
                            dayOfWeek = selectedDay,
                            hour = timePickerState.hour,
                            minute = timePickerState.minute
                        )
                    )
                }
            ) {
                Text(stringResource(R.string.reminder_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun reminderDayLabel(dayOfWeek: Int, context: Context): String {
    val resId = when (dayOfWeek) {
        Calendar.SUNDAY -> R.string.reminder_day_sunday
        Calendar.MONDAY -> R.string.reminder_day_monday
        Calendar.TUESDAY -> R.string.reminder_day_tuesday
        Calendar.WEDNESDAY -> R.string.reminder_day_wednesday
        Calendar.THURSDAY -> R.string.reminder_day_thursday
        Calendar.FRIDAY -> R.string.reminder_day_friday
        Calendar.SATURDAY -> R.string.reminder_day_saturday
        else -> R.string.reminder_daily
    }
    return context.getString(resId)
}

private fun formatReminderTime(hour: Int, minute: Int, context: Context): String {
    if (DateFormat.is24HourFormat(context)) {
        return String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
    }
    val hour12 = when {
        hour % 12 == 0 -> 12
        else -> hour % 12
    }
    val period = when {
        hour < 12 -> context.getString(R.string.reminder_time_morning)
        hour < 18 -> context.getString(R.string.reminder_time_afternoon)
        else -> context.getString(R.string.reminder_time_evening)
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, period)
}
