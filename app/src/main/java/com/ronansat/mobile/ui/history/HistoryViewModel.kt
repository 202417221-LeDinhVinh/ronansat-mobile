package com.ronansat.mobile.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.data.local.db.AttemptWithAnswers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * History screen ViewModel. Converts the Room attempt flow into a [HistoryUiState] and exposes
 * swipe-to-delete with an undo event.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch9 Flow in repository
 * Syllabus: Ch8 UI architecture
 */
class HistoryViewModel(private val container: AppContainer) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = container.attemptRepository.observeAll()
        .map { attempts -> HistoryUiState(attempts = attempts, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = HistoryUiState(),
        )

    private val _events = Channel<HistoryEvent>(Channel.BUFFERED)

    /** One-shot effects collected by the screen. */
    val events: Flow<HistoryEvent> = _events.receiveAsFlow()

    /** Removes an attempt and emits the deleted snapshot so the screen can offer undo. */
    fun deleteWithUndo(id: Long) {
        viewModelScope.launch {
            val repository = container.attemptRepository
            val backup = repository.getWithAnswers(id)
            repository.delete(id)
            if (backup != null) _events.trySend(HistoryEvent.ShowUndo(backup))
        }
    }

    /** Restores a previously deleted attempt. */
    fun restore(backup: AttemptWithAnswers) {
        viewModelScope.launch {
            container.attemptRepository.restore(backup.attempt, backup.answers)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
