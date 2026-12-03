package com.example.nisehaplanner.ui.planprayers

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nisehaplanner.data.local.entity.ConfessionHistory
import com.example.nisehaplanner.data.local.entity.PenanceNote
import com.example.nisehaplanner.data.preferences.CustomReminder
import com.example.nisehaplanner.data.preferences.UserPreferencesRepository
import com.example.nisehaplanner.data.repository.PlannerRepository
import com.example.nisehaplanner.worker.ReminderWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class PlanPrayersViewModel(
    private val repository: PlannerRepository
) : ViewModel() {

    val latestConfession: StateFlow<ConfessionHistory?> = repository.latestConfession.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val daysSinceLastConfession: StateFlow<Long?> = latestConfession.map { history ->
        history?.let {
            val diffMillis = System.currentTimeMillis() - it.completedAt
            TimeUnit.MILLISECONDS.toDays(diffMillis)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val penanceNotes: StateFlow<List<PenanceNote>> = repository.penanceNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val customReminders: StateFlow<List<CustomReminder>> =
        repository.userPreferencesRepository.customReminders.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addPenanceNote(titleAm: String) {
        if (titleAm.isBlank()) return
        viewModelScope.launch {
            repository.addPenanceNote(titleAm)
        }
    }

    fun togglePenanceCompletion(penanceNote: PenanceNote) {
        viewModelScope.launch {
            repository.updatePenanceCompletionStatus(penanceNote.id, !penanceNote.isCompleted)
        }
    }

    fun deletePenanceNote(penanceNote: PenanceNote) {
        viewModelScope.launch {
            repository.deletePenanceNote(penanceNote)
        }
    }

    fun saveCustomReminder(reminder: CustomReminder, context: Context) {
        viewModelScope.launch {
            val current = repository.userPreferencesRepository.getCustomRemindersSnapshot()
            val savedReminder = if (reminder.id <= 0) {
                reminder.copy(id = UserPreferencesRepository.nextCustomReminderId(current))
            } else {
                reminder
            }
            val exists = current.any { it.id == savedReminder.id }
            val updated = if (exists) {
                current.map { if (it.id == savedReminder.id) savedReminder else it }
            } else {
                current + savedReminder
            }
            repository.userPreferencesRepository.saveCustomReminders(updated)
            ReminderWorker.scheduleReminder(context, savedReminder)
        }
    }

    fun toggleReminderEnabled(reminder: CustomReminder, enabled: Boolean, context: Context) {
        saveCustomReminder(reminder.copy(enabled = enabled), context)
    }

    fun deleteCustomReminder(reminderId: Int, context: Context) {
        if (reminderId == CustomReminder.DEFAULT_REMINDER_ID) return
        viewModelScope.launch {
            val current = repository.userPreferencesRepository.getCustomRemindersSnapshot()
            val updated = current.filterNot { it.id == reminderId }
            repository.userPreferencesRepository.saveCustomReminders(updated)
            ReminderWorker.cancelReminder(context, reminderId)
        }
    }
}

class PlanPrayersViewModelFactory(
    private val repository: PlannerRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return PlanPrayersViewModel(repository) as T
    }
}
