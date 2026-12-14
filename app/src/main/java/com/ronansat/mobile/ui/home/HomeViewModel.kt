package com.ronansat.mobile.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.R
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Home screen ViewModel. Combines the Room stats flow with the DataStore session flow into one
 * immutable [HomeUiState]; the greeting string is resolved from resources so copy stays localised.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch9 Flow in repository
 * Syllabus: Ch8 UI architecture
 */
class HomeViewModel(private val container: AppContainer) : ViewModel() {

    init {
        viewModelScope.launch {
            container.questionRepository.ensureSeeded()
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        container.statsRepository.stats,
        container.session.displayName,
    ) { stats, name ->
        val displayName = name?.takeIf { it.isNotBlank() }
        HomeUiState(
            displayName = displayName,
            greeting = buildGreeting(displayName),
            stats = stats,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HomeUiState(),
    )

    private fun buildGreeting(name: String?): String {
        val who = name ?: container.appContext.getString(R.string.home_student_fallback)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val template = when (hour) {
            in 5..11 -> R.string.home_greeting_morning
            in 12..16 -> R.string.home_greeting_afternoon
            else -> R.string.home_greeting_evening
        }
        return container.appContext.getString(template, who)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
