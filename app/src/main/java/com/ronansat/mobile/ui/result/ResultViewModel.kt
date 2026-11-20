package com.ronansat.mobile.ui.result

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.scoring.ScoreCalculator
import kotlinx.coroutines.launch

/**
 * Result screen ViewModel.
 * Syllabus: Ch8 UI architecture
 */
class ResultViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _items = MutableLiveData<List<ResultListItem>>(emptyList())
    val items: LiveData<List<ResultListItem>> = _items

    private val attemptId: Long = savedStateHandle.get<Long>("attemptId") ?: 0L

    init {
        viewModelScope.launch {
            val attempt = container.attemptRepository.getById(attemptId)
            if (attempt != null) {
                val questions = container.questions.filter { it.id in attempt.questionIds }
                val report = ScoreCalculator.score(questions, attempt.answers)
                _items.value = buildItems(report, questions, attempt.answers)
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
            report.domainScores.forEach { ds ->
                items += ResultListItem.DomainRow(ds.domain, ds.correct, ds.total, (ds.accuracy * 100).toInt())
            }
            items += ResultListItem.SectionHeader("Reading and Writing")
            questions.filter { it.section == com.ronansat.mobile.domain.model.Section.READING_WRITING }.forEach { q ->
                items += ResultListItem.QuestionReview(q, answers[q.id], q.isCorrect(answers[q.id]))
            }
            items += ResultListItem.SectionHeader("Math")
            questions.filter { it.section == com.ronansat.mobile.domain.model.Section.MATH }.forEach { q ->
                items += ResultListItem.QuestionReview(q, answers[q.id], q.isCorrect(answers[q.id]))
            }
            return items
        }
    }
}
