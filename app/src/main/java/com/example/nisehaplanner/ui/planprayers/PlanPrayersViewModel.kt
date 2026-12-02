package com.example.nisehaplanner.ui.planprayers

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nisehaplanner.data.local.entity.ConfessionHistory
import com.example.nisehaplanner.data.local.entity.PenanceNote
import com.example.nisehaplanner.data.preferences.ReminderSchedule
import com.example.nisehaplanner.data.repository.PlannerRepository
import com.example.nisehaplanner.worker.ReminderType
import com.example.nisehaplanner.worker.ReminderWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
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

    val confessionReminder: StateFlow<ReminderSchedule> =
        repository.userPreferencesRepository.confessionReminder.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReminderSchedule(
                enabled = false,
                dayOfWeek = Calendar.SATURDAY,
                hour = 9,
                minute = 0
            )
        )

    val prayerReminder: StateFlow<ReminderSchedule> =
        repository.userPreferencesRepository.prayerReminder.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReminderSchedule(
                enabled = false,
                dayOfWeek = 0,
                hour = 6,
                minute = 0
            )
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

    fun updateReminderSchedule(
        type: ReminderType,
        schedule: ReminderSchedule,
        context: Context
    ) {
        viewModelScope.launch {
            when (type) {
                ReminderType.CONFESSION -> repository.userPreferencesRepository.setConfessionReminder(schedule)
                ReminderType.PRAYER -> repository.userPreferencesRepository.setPrayerReminder(schedule)
            }
            if (schedule.enabled) {
                ReminderWorker.scheduleReminder(context, type, schedule)
            } else {
                ReminderWorker.cancelReminder(context, type)
            }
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
