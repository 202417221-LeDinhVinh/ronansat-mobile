package com.ronansat.mobile.ui.questionbank

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.Result
import com.ronansat.mobile.ui.common.Event
import kotlinx.coroutines.launch

/**
 * Question bank ViewModel. The list always comes from Room; the network only refreshes that cache.
 * Syllabus: Ch8 UI architecture
 * Syllabus: Ch11 Internet
 */
class QuestionBankViewModel(private val container: AppContainer) : ViewModel() {

    private val allQuestions = MutableLiveData<List<Question>>(emptyList())
    private val _items = MutableLiveData<List<Question>>(emptyList())
    val items: LiveData<List<Question>> = _items

    private val _syncing = MutableLiveData(false)
    val syncing: LiveData<Boolean> = _syncing

    private val _syncMessage = MutableLiveData<Event<String>>()
    val syncMessage: LiveData<Event<String>> = _syncMessage

    private var query: String = ""

    init {
        viewModelScope.launch {
            container.questionRepository.ensureSeeded()
            container.questionRepository.questions.collect { questions ->
                allQuestions.value = questions
                applyFilter()
            }
        }
    }

    fun search(text: String) {
        query = text.trim().lowercase()
        applyFilter()
    }

    private fun applyFilter() {
        val source = allQuestions.value.orEmpty()
        _items.value = if (query.isEmpty()) source else source.filter { it.prompt.lowercase().contains(query) }
    }

    /** Pull-to-refresh and the toolbar action both call this single entry point. */
    fun sync() {
        if (_syncing.value == true) return
        _syncing.value = true
        viewModelScope.launch {
            when (val outcome = container.questionRepository.refreshFromNetwork()) {
                is Result.Success -> _syncMessage.value = Event(container.questionRepository.syncSuccessMessage(outcome.value))
                is Result.Failure -> _syncMessage.value = Event(outcome.error.message ?: genericErrorMessage())
            }
            _syncing.value = false
        }
    }

    private fun genericErrorMessage(): String = container.questionRepository.genericSyncMessage()
}
