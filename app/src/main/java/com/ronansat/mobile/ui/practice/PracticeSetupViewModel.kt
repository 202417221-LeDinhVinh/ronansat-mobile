package com.ronansat.mobile.ui.practice

import androidx.lifecycle.ViewModel
import com.ronansat.mobile.domain.PracticeFilter
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.Section
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Practice setup ViewModel. Owns every form field in one [PracticeSetupUiState] and recomputes the
 * derived match count, time limit and start-enabled flag on each atomic update.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch5 Basic GUI state hoisting
 * Syllabus: Ch8 UI architecture
 */
class PracticeSetupViewModel(
    private val questions: List<Question>,
) : ViewModel() {

    private val _uiState = MutableStateFlow(recalculate(PracticeSetupUiState()))

    /** Single source of truth for the practice setup form. */
    val uiState: StateFlow<PracticeSetupUiState> = _uiState.asStateFlow()

    fun onSectionSelected(section: Section?) {
        update {
            it.copy(
                section = section,
                domains = it.domains.filter { domain -> section == null || domain.section == section }.toSet(),
            )
        }
    }

    fun toggleDomain(domain: Domain) {
        update {
            val domains = if (domain in it.domains) it.domains - domain else it.domains + domain
            it.copy(domains = domains)
        }
    }

    fun onDifficultySelected(difficulty: Difficulty?) {
        update { it.copy(difficulty = difficulty) }
    }

    fun onQuestionCountChanged(count: Int) {
        update { it.copy(questionCount = count.coerceIn(PracticeFilter.MIN_QUESTION_COUNT, PracticeFilter.MAX_QUESTION_COUNT)) }
    }

    fun onTimedChanged(timed: Boolean) {
        update { it.copy(timed = timed) }
    }

    private fun update(transform: (PracticeSetupUiState) -> PracticeSetupUiState) {
        _uiState.update { recalculate(transform(it)) }
    }

    private fun recalculate(state: PracticeSetupUiState): PracticeSetupUiState {
        val availableDomains = Domain.entries.filter { state.section == null || it.section == state.section }
        val matches = PracticeFilter.countMatches(questions, state.section, state.domains, state.difficulty)
        val filtered = PracticeFilter.filter(questions, state.section, state.domains, state.difficulty, state.questionCount)
        val timeLimitSeconds = if (state.timed) PracticeFilter.timeLimitSeconds(filtered) else 0
        return state.copy(
            availableDomains = availableDomains,
            matches = matches,
            timeLimitSeconds = timeLimitSeconds,
            canStart = filtered.isNotEmpty(),
        )
    }
}
