package com.ronansat.mobile.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.data.repository.HomeStats
import kotlinx.coroutines.launch

/**
 * Home screen ViewModel.
 * Syllabus: Ch8 UI architecture
 */
class HomeViewModel(private val container: AppContainer) : ViewModel() {

    private val statsRepository = container.statsRepository

    val stats: LiveData<HomeStats> = statsRepository.stats.asLiveData()

    val statsSummary: LiveData<String> = stats.map { s ->
        "$s.testsTaken tests · best ${s.bestScore}"
    }

    val displayName: LiveData<String?> = container.session.displayName.asLiveData()

    val greeting: MediatorLiveData<String> = MediatorLiveData()

    init {
        viewModelScope.launch {
            container.questionRepository.ensureSeeded()
        }
        greeting.addSource(displayName) { name ->
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            greeting.value = when (hour) {
                in 5..11 -> "Good morning, ${name ?: "Student"}"
                in 12..16 -> "Good afternoon, ${name ?: "Student"}"
                else -> "Good evening, ${name ?: "Student"}"
            }
        }
    }
}
