package com.ronansat.mobile.ui.errorlog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Section
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Error log ViewModel. Combines the Room wrong-answer flow with the selected section filter into a
 * single [ErrorLogUiState].
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch9 Flow in repository
 * Syllabus: Ch8 UI architecture
 */
class ErrorLogViewModel(private val container: AppContainer) : ViewModel() {

    private val filter = MutableStateFlow<Section?>(null)

    val uiState: StateFlow<ErrorLogUiState> = combine(
        container.database.answerRecordDao().observeWrongAnswers(),
        filter,
    ) { rows, section ->
        val visible = rows
            .distinctBy { it.questionId }
            .filter { row ->
                section == null || runCatching { Domain.valueOf(row.domain).section }.getOrNull() == section
            }
        ErrorLogUiState(rows = visible, filter = section, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ErrorLogUiState(),
    )

    /** Applies the section filter; null means all sections. */
    fun setFilter(section: Section?) {
        filter.value = section
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
