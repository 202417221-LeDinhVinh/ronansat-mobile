package com.ronansat.mobile.ui.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.scoring.ScoreCalculator
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Result screen ViewModel. Loads the saved attempt once and publishes the prepared list as a
 * [ResultUiState]; a missing attempt is reported as a one-shot [ResultEvent].
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch8 UI architecture
 */
class ResultViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val attemptId: Long = savedStateHandle.get<Long>("attemptId") ?: 0L

    private val _uiState = MutableStateFlow(ResultUiState())

    /** Single source of truth for the result screen. */
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()

    private val _events = Channel<ResultEvent>(Channel.BUFFERED)

    /** One-shot effects collected by the screen. */
    val events: Flow<ResultEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val attempt = container.attemptRepository.getById(attemptId)
            if (attempt == null) {
                _uiState.update { it.copy(isLoading = false, hasError = true) }
                _events.trySend(ResultEvent.AttemptNotFound)
            } else {
                val questions = container.questions.filter { it.id in attempt.questionIds }
                val report = ScoreCalculator.score(questions, attempt.answers)
                _uiState.update {
                    it.copy(
                        items = buildItems(report, questions, attempt.answers),
                        isLoading = false,
                        hasError = false,
                    )
                }
            }
        }
    }

    companion object {
        fun buildItems(
            report: com.ronansat.mobile.domain.model.ScoreReport,
            questions: List<Question>,
            answers: Map<String, String>,
        ): List<ResultListItem> {
            val items = mutableListOf<ResultListItem>()
            val accuracy = if (report.totalCount == 0) 0 else (report.correctCount * 100 / report.totalCount)
            items += ResultListItem.ScoreHeader(report.total, report.rwScaled, report.mathScaled, accuracy)
            items += ResultListItem.DomainTable(report.domainScores, accuracy)
            val rwQuestions = questions.filter { it.section == com.ronansat.mobile.domain.model.Section.READING_WRITING }
            if (rwQuestions.isNotEmpty()) {
                items += ResultListItem.SectionHeader("Reading and Writing")
                rwQuestions.forEach { q ->
                    items += ResultListItem.QuestionReview(q, answers[q.id], q.isCorrect(answers[q.id]))
                }
            }
            val mathQuestions = questions.filter { it.section == com.ronansat.mobile.domain.model.Section.MATH }
            if (mathQuestions.isNotEmpty()) {
                items += ResultListItem.SectionHeader("Math")
                mathQuestions.forEach { q ->
                    items += ResultListItem.QuestionReview(q, answers[q.id], q.isCorrect(answers[q.id]))
                }
            }
            items += ResultListItem.Footer
            return items
        }
    }
}
