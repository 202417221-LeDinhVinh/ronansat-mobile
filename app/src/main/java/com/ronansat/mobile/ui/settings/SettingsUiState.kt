package com.ronansat.mobile.ui.settings

/**
 * Immutable snapshot of the settings screen, driven by DataStore flows.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
data class SettingsUiState(
    val darkMode: Boolean = false,
    val showTimer: Boolean = true,
    val dailyGoalMinutes: Int = 30,
    val liveNotifications: Boolean = true,
    val isLoading: Boolean = true,
)
