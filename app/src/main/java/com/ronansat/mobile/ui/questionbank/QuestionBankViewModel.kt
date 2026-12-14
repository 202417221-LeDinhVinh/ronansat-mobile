package com.ronansat.mobile.ui.questionbank

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.domain.model.Result
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Question bank ViewModel. The list always comes from the Room flow; the network only refreshes
 * that cache and reports its outcome through a one-shot [QuestionBankEvent].
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch9 Flow in repository
 * Syllabus: Ch11 Internet
 * Syllabus: Ch8 UI architecture
 */
class QuestionBankViewModel(private val container: AppContainer) : ViewModel() {

    private val query = MutableStateFlow("")
    private val syncing = MutableStateFlow(false)

    val uiState: StateFlow<QuestionBankUiState> = combine(
        container.questionRepository.questions,
        query,
        syncing,
    ) { questions, searchText, isSyncing ->
        val needle = searchText.trim().lowercase()
        val items = if (needle.isEmpty()) {
            questions
        } else {
            questions.filter { it.prompt.lowercase().contains(needle) }
        }
        QuestionBankUiState(items = items, query = searchText, syncing = isSyncing, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = QuestionBankUiState(),
    )

    private val _events = Channel<QuestionBankEvent>(Channel.BUFFERED)

    /** One-shot sync messages collected by the screen. */
    val events: Flow<QuestionBankEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            container.questionRepository.ensureSeeded()
        }
    }

    fun search(text: String) {
        query.value = text.trim()
    }

    /** Pull-to-refresh and the toolbar action both call this single entry point. */
    fun sync() {
        if (syncing.value) return
        syncing.value = true
        viewModelScope.launch {
            try {
                when (val outcome = container.questionRepository.refreshFromNetwork()) {
                    is Result.Success ->
                        _events.trySend(
                            QuestionBankEvent.ShowSyncMessage(
                                container.questionRepository.syncSuccessMessage(outcome.value),
                            ),
                        )
                    is Result.Failure ->
                        _events.trySend(
                            QuestionBankEvent.ShowSyncMessage(
                                outcome.error.message ?: container.questionRepository.genericSyncMessage(),
                            ),
                        )
                }
            } finally {
                syncing.value = false
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
