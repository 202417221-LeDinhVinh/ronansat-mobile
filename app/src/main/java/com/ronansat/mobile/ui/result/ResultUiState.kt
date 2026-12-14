package com.ronansat.mobile.ui.result

/**
 * Immutable snapshot of the result screen.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
data class ResultUiState(
    val items: List<ResultListItem> = emptyList(),
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
)

/**
 * One-shot effect emitted when the requested attempt cannot be found.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
sealed interface ResultEvent {
    data object AttemptNotFound : ResultEvent
}
