package com.example.nisehaplanner.ui.examine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nisehaplanner.data.local.entity.SinItem
import com.example.nisehaplanner.data.repository.PlannerRepository
import com.example.nisehaplanner.util.AmharicNormalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GuideScope(
    val over18: Boolean,
    val married: Boolean,
    val servant: Boolean
)

data class ExamineProfileFilter(
    val categoryId: Int,
    val guideScope: GuideScope?
)

class ExamineViewModel(
    private val repository: PlannerRepository
) : ViewModel() {

    val searchQuery = MutableStateFlow("")
    val selectedCategoryId = MutableStateFlow(0) // 0 = All
    val guideScope = MutableStateFlow<GuideScope?>(null)

    private val sinsFlow = repository.allSins
    private val profileFlow = combine(selectedCategoryId, guideScope) { categoryId, scope ->
        ExamineProfileFilter(categoryId = categoryId, guideScope = scope)
    }

    val sins: StateFlow<List<SinItem>> = combine(
        sinsFlow,
        profileFlow,
        searchQuery
    ) { allSins, profile, query ->
        filterSins(
            allSins = allSins,
            profile = profile,
            query = query
        )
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

    fun setGuideScope(over18: Boolean, married: Boolean, servant: Boolean) {
        guideScope.value = GuideScope(over18 = over18, married = married, servant = servant)
        selectedCategoryId.value = 0
    }

    fun clearGuideScope() {
        guideScope.value = null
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

    companion object {
        fun filterSins(
            allSins: List<SinItem>,
            profile: ExamineProfileFilter,
            query: String
        ): List<SinItem> {
            val normalizedQuery = AmharicNormalizer.normalizeAmharic(query)
            return allSins.filter { sin ->
                val matchesScope = if (profile.guideScope == null || sin.isCustom) {
                    true
                } else {
                    when (sin.guideTag) {
                        "OVER_18" -> profile.guideScope.over18
                        "MARRIED" -> profile.guideScope.married
                        "SERVANT" -> profile.guideScope.servant
                        else -> true
                    }
                }
                val matchesCategory = (profile.categoryId == 0 || sin.categoryId == profile.categoryId)
                val matchesQuery = if (normalizedQuery.isEmpty()) {
                    true
                } else {
                    sinMatchesQuery(sin, normalizedQuery)
                }
                matchesScope && matchesCategory && matchesQuery
            }
        }

        fun sinMatchesQuery(sin: SinItem, normalizedQuery: String): Boolean {
            if (normalizedQuery.isEmpty()) return true
            val fields = listOf(
                sin.titleAm,
                sin.reflectionQuestionAm,
                sin.explanationAm,
                sin.verseReferenceAm,
                sin.verseTextAm,
                sin.categoryNameAm
            )
            return fields.any { field ->
                AmharicNormalizer.normalizeAmharic(field).contains(normalizedQuery)
            }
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
