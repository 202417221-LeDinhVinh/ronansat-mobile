package com.ronansat.mobile.ui.history

import com.ronansat.mobile.data.local.db.AttemptEntity
import com.ronansat.mobile.data.local.db.AttemptWithAnswers

/**
 * Immutable snapshot of the history screen, backed by a Room flow.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
data class HistoryUiState(
    val attempts: List<AttemptEntity> = emptyList(),
    val isLoading: Boolean = true,
) {
    val isEmpty: Boolean
        get() = !isLoading && attempts.isEmpty()
}

/**
 * One-shot effect that lets the screen offer an undo after a swipe-to-delete.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
sealed interface HistoryEvent {
    data class ShowUndo(val backup: AttemptWithAnswers) : HistoryEvent
}
