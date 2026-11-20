package com.ronansat.mobile.ui.history

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.data.local.db.AttemptEntity
import kotlinx.coroutines.launch

/**
 * History screen ViewModel.
 * Syllabus: Ch8 UI architecture
 */
class HistoryViewModel(private val container: AppContainer) : ViewModel() {
    val attempts: LiveData<List<AttemptEntity>> =
        container.attemptRepository.observeAll().asLiveData()

    fun delete(id: Long) = viewModelScope.launch { container.attemptRepository.delete(id) }
}
