package com.ronansat.mobile.ui.questionbank

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.domain.model.Question
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Question bank screen ViewModel.
 * Syllabus: Ch8 UI architecture
 */
class QuestionBankViewModel(private val container: AppContainer) : ViewModel() {
    private val all = container.questions
    private val _items = MutableLiveData<List<Question>>(all)
    val items: LiveData<List<Question>> = _items

    private var searchJob: Job? = null

    fun search(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            val q = query.trim().lowercase()
            _items.value = if (q.isEmpty()) all else all.filter { it.prompt.lowercase().contains(q) }
        }
    }
}
