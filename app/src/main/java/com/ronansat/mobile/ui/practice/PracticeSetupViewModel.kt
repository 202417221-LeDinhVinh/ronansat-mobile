package com.ronansat.mobile.ui.practice

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.domain.PracticeFilter
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Section
import kotlinx.coroutines.launch

/**
 * Practice setup screen ViewModel.
 * Syllabus: Ch8 UI architecture
 */
class PracticeSetupViewModel(private val container: AppContainer) : ViewModel() {
    val questions = container.questions
    val selectedSection = MutableLiveData<Section?>(null)
    val selectedDomains = MutableLiveData<MutableSet<Domain>>(mutableSetOf())
    val selectedDifficulty = MutableLiveData<Difficulty?>(null)
    val questionCount = MutableLiveData(PracticeFilter.DEFAULT_QUESTION_COUNT)
    val timed = MutableLiveData(true)

    val matches: LiveData<Int> = MutableLiveData(0)

    fun refresh() {
        viewModelScope.launch {
            (matches as MutableLiveData).value =
                PracticeFilter.countMatches(questions, selectedSection.value, selectedDomains.value.orEmpty(), selectedDifficulty.value)
        }
    }
}
