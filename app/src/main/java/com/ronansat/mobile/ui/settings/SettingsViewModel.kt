package com.ronansat.mobile.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import kotlinx.coroutines.launch

/**
 * Settings screen ViewModel.
 * Syllabus: Ch8 UI architecture
 */
class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val session = container.session

    fun setDarkMode(value: Boolean) = viewModelScope.launch { session.setDarkMode(value) }
    fun setShowTimer(value: Boolean) = viewModelScope.launch { session.setShowTimer(value) }
    fun setDailyGoal(value: Int) = viewModelScope.launch { session.setDailyGoalMinutes(value) }
    fun clearData() = viewModelScope.launch { container.attemptRepository.deleteAll() }
}
