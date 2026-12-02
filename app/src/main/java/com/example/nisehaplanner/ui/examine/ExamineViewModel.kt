package com.example.nisehaplanner.ui.examine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nisehaplanner.data.local.entity.SinItem
import com.example.nisehaplanner.data.repository.PlannerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExamineViewModel(
    private val repository: PlannerRepository
) : ViewModel() {

    val searchQuery = MutableStateFlow("")
    val selectedCategoryId = MutableStateFlow(0) // 0 = All

    val sins: StateFlow<List<SinItem>> = combine(
        repository.allSins,
        searchQuery,
        selectedCategoryId
    ) { allSins, query, categoryId ->
        allSins.filter { sin ->
            val matchesCategory = (categoryId == 0 || sin.categoryId == categoryId)
            val matchesQuery = if (query.isBlank()) {
                true
            } else {
                sin.titleAm.contains(query, ignoreCase = true) ||
                        sin.explanationAm.contains(query, ignoreCase = true) ||
                        sin.reflectionQuestionAm.contains(query, ignoreCase = true) ||
                        sin.verseReferenceAm.contains(query, ignoreCase = true) ||
                        sin.verseTextAm.contains(query, ignoreCase = true)
            }
            matchesCategory && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onCategorySelected(categoryId: Int) {
        selectedCategoryId.value = categoryId
    }

    fun toggleSinSelection(sin: SinItem) {
        viewModelScope.launch {
            repository.updateSinSelection(sin.id, !sin.isSelected)
        }
    }

    fun updatePersonalNote(sinId: Int, note: String) {
        viewModelScope.launch {
            repository.updatePersonalNote(sinId, note)
        }
    }
}

class ExamineViewModelFactory(
    private val repository: PlannerRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ExamineViewModel(repository) as T
    }
}
