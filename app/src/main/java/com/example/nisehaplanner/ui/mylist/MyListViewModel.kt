package com.example.nisehaplanner.ui.mylist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nisehaplanner.data.local.entity.SinItem
import com.example.nisehaplanner.data.repository.PlannerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MyListViewModel(
    private val repository: PlannerRepository
) : ViewModel() {

    val selectedSins: StateFlow<List<SinItem>> = repository.selectedSins.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isConfessionMode = MutableStateFlow(false)
    val isConfessionMode: StateFlow<Boolean> = _isConfessionMode.asStateFlow()

    fun toggleConfessionMode() {
        _isConfessionMode.value = !_isConfessionMode.value
    }

    fun setConfessionMode(enabled: Boolean) {
        _isConfessionMode.value = enabled
    }

    fun toggleSinSelection(sin: SinItem) {
        viewModelScope.launch {
            repository.updateSinSelection(sin.id, !sin.isSelected)
        }
    }

    fun addCustomSin(titleAm: String, categoryId: Int, categoryNameAm: String, note: String) {
        viewModelScope.launch {
            repository.addCustomSin(
                titleAm = titleAm,
                categoryId = categoryId,
                categoryNameAm = categoryNameAm,
                personalNote = note
            )
        }
    }

    fun updatePersonalNote(sinId: Int, note: String) {
        viewModelScope.launch {
            repository.updatePersonalNote(sinId, note)
        }
    }

    fun completeAndClearConfession() {
        viewModelScope.launch {
            repository.completeAndClearConfession()
            _isConfessionMode.value = false
        }
    }
}

class MyListViewModelFactory(
    private val repository: PlannerRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MyListViewModel(repository) as T
    }
}
