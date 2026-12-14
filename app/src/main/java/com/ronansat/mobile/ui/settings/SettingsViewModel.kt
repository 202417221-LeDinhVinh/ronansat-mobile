package com.ronansat.mobile.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Settings screen ViewModel. Merges the four DataStore preference flows into one [SettingsUiState]
 * and writes changes back through the session store.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch9 Flow in repository
 * Syllabus: Ch8 UI architecture
 */
class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    private val session = container.session

    val uiState: StateFlow<SettingsUiState> = combine(
        session.darkMode,
        session.showTimer,
        session.dailyGoalMinutes,
        session.liveNotifications,
    ) { darkMode, showTimer, dailyGoal, liveNotifications ->
        SettingsUiState(
            darkMode = darkMode,
            showTimer = showTimer,
            dailyGoalMinutes = dailyGoal,
            liveNotifications = liveNotifications,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SettingsUiState(),
    )

    fun setDarkMode(value: Boolean) = viewModelScope.launch { session.setDarkMode(value) }
    fun setShowTimer(value: Boolean) = viewModelScope.launch { session.setShowTimer(value) }
    fun setDailyGoal(value: Int) = viewModelScope.launch { session.setDailyGoalMinutes(value) }
    fun setLiveNotifications(value: Boolean) = viewModelScope.launch { session.setLiveNotifications(value) }
    fun clearData() = viewModelScope.launch { container.attemptRepository.deleteAll() }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
