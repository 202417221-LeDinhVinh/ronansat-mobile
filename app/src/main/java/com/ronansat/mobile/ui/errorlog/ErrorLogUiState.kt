package com.ronansat.mobile.ui.errorlog

import com.ronansat.mobile.data.local.db.WrongAnswerRow
import com.ronansat.mobile.domain.model.Section

/**
 * Immutable snapshot of the error log, already filtered by the selected section.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
data class ErrorLogUiState(
    val rows: List<WrongAnswerRow> = emptyList(),
    val filter: Section? = null,
    val isLoading: Boolean = true,
) {
    val isEmpty: Boolean
        get() = !isLoading && rows.isEmpty()
}
