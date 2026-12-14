package com.ronansat.mobile.ui.questionbank

import com.ronansat.mobile.domain.model.Question

/**
 * Immutable snapshot of the question bank browser.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
data class QuestionBankUiState(
    val items: List<Question> = emptyList(),
    val query: String = "",
    val syncing: Boolean = false,
    val isLoading: Boolean = true,
) {
    val isEmpty: Boolean
        get() = !isLoading && items.isEmpty()
}

/**
 * One-shot sync feedback consumed by the screen's Snackbar.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
sealed interface QuestionBankEvent {
    data class ShowSyncMessage(val message: String) : QuestionBankEvent
}
