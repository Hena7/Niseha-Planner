package com.example.nisehaplanner.ui.assessment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nisehaplanner.data.local.entity.SinItem
import com.example.nisehaplanner.data.repository.PlannerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AssessmentMode {
    GUIDED,
    CHECKLIST
}

class SelfAssessmentViewModel(
    private val repository: PlannerRepository
) : ViewModel() {

    private val _assessmentMode = MutableStateFlow(AssessmentMode.GUIDED)
    val assessmentMode: StateFlow<AssessmentMode> = _assessmentMode.asStateFlow()

    private val _includeOver18 = MutableStateFlow(true)
    val includeOver18: StateFlow<Boolean> = _includeOver18.asStateFlow()

    private val _includeMarried = MutableStateFlow(false)
    val includeMarried: StateFlow<Boolean> = _includeMarried.asStateFlow()

    private val _includeServant = MutableStateFlow(false)
    val includeServant: StateFlow<Boolean> = _includeServant.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _reviewedIds = MutableStateFlow<Set<Int>>(emptySet())
    val reviewedIds: StateFlow<Set<Int>> = _reviewedIds.asStateFlow()

    val questions: StateFlow<List<SinItem>> = combine(
        repository.allSins,
        _includeOver18,
        _includeMarried,
        _includeServant
    ) { allSins, over18, married, servant ->
        allSins
            .filter { sin ->
                !sin.isCustom && when (sin.guideTag) {
                    "OVER_18" -> over18
                    "MARRIED" -> married
                    "SERVANT" -> servant
                    else -> true
                }
            }
            .sortedWith(compareBy<SinItem> { it.questionnairePart }.thenBy { it.id })
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val partCounts: StateFlow<Triple<Int, Int, Int>> = questions.map { list ->
        Triple(
            list.count { it.questionnairePart == 1 },
            list.count { it.questionnairePart == 2 },
            list.count { it.questionnairePart == 3 }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Triple(0, 0, 0)
    )

    fun setAssessmentMode(mode: AssessmentMode) {
        _assessmentMode.value = mode
    }

    fun setIncludeOver18(enabled: Boolean) {
        _includeOver18.value = enabled
    }

    fun setIncludeMarried(enabled: Boolean) {
        _includeMarried.value = enabled
    }

    fun setIncludeServant(enabled: Boolean) {
        _includeServant.value = enabled
    }

    fun startNewSession(startPart: Int = 1) {
        val list = questions.value
        val targetIndex = list.indexOfFirst { it.questionnairePart == startPart }.coerceAtLeast(0)
        _currentQuestionIndex.value = targetIndex
        _reviewedIds.value = emptySet()
    }

    fun markRighteous(sin: SinItem) {
        _reviewedIds.value = _reviewedIds.value + sin.id
        viewModelScope.launch {
            repository.updateSinSelection(sin.id, false)
        }
    }

    fun markRepenting(sin: SinItem) {
        _reviewedIds.value = _reviewedIds.value + sin.id
        viewModelScope.launch {
            repository.updateSinSelection(sin.id, true)
        }
    }

    fun updatePersonalNote(sinId: Int, note: String) {
        viewModelScope.launch {
            repository.updatePersonalNote(sinId, note)
        }
    }

    fun nextQuestion() {
        val maxIndex = (questions.value.size - 1).coerceAtLeast(0)
        if (_currentQuestionIndex.value < maxIndex) {
            _currentQuestionIndex.value += 1
        }
    }

    fun previousQuestion() {
        if (_currentQuestionIndex.value > 0) {
            _currentQuestionIndex.value -= 1
        }
    }
}

class SelfAssessmentViewModelFactory(
    private val repository: PlannerRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SelfAssessmentViewModel(repository) as T
    }
}
