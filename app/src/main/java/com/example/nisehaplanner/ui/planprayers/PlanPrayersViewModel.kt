package com.example.nisehaplanner.ui.planprayers

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nisehaplanner.data.local.entity.ConfessionHistory
import com.example.nisehaplanner.data.local.entity.PenanceNote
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

    val isReminderEnabled: StateFlow<Boolean> = repository.userPreferencesRepository.isReminderEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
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

    fun setReminderEnabled(enabled: Boolean, context: Context) {
        viewModelScope.launch {
            repository.userPreferencesRepository.setReminderEnabled(enabled)
            if (enabled) {
                ReminderWorker.scheduleWeeklyReminder(context)
            } else {
                ReminderWorker.cancelWeeklyReminder(context)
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
