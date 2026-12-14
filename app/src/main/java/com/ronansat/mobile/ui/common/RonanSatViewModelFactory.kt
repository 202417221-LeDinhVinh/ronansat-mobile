package com.ronansat.mobile.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.createSavedStateHandle
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.data.repository.AttemptRepository
import com.ronansat.mobile.data.repository.QuestionRepository
import com.ronansat.mobile.data.repository.StatsRepository

/**
 * Shared factory reading from [com.ronansat.mobile.AppContainer].
 * Syllabus: Ch8 UI architecture
 */
class RonanSatViewModelFactory(
    private val container: com.ronansat.mobile.AppContainer,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val app = container
        return when (modelClass) {
            com.ronansat.mobile.ui.home.HomeViewModel::class.java ->
                com.ronansat.mobile.ui.home.HomeViewModel(app) as T
            com.ronansat.mobile.ui.practice.PracticeSetupViewModel::class.java ->
                com.ronansat.mobile.ui.practice.PracticeSetupViewModel(app.questions) as T
            com.ronansat.mobile.ui.test.TestViewModel::class.java ->
                com.ronansat.mobile.ui.test.TestViewModel(
                    extras.createSavedStateHandle(),
                    app.questions,
                    app.attemptRepository,
                ) as T
            com.ronansat.mobile.ui.result.ResultViewModel::class.java ->
                com.ronansat.mobile.ui.result.ResultViewModel(app, extras.createSavedStateHandle()) as T
            com.ronansat.mobile.ui.history.HistoryViewModel::class.java ->
                com.ronansat.mobile.ui.history.HistoryViewModel(app) as T
            com.ronansat.mobile.ui.errorlog.ErrorLogViewModel::class.java ->
                com.ronansat.mobile.ui.errorlog.ErrorLogViewModel(app) as T
            com.ronansat.mobile.ui.questionbank.QuestionBankViewModel::class.java ->
                com.ronansat.mobile.ui.questionbank.QuestionBankViewModel(app) as T
            com.ronansat.mobile.ui.liveroom.LiveRoomViewModel::class.java ->
                com.ronansat.mobile.ui.liveroom.LiveRoomViewModel(app) as T
            com.ronansat.mobile.ui.settings.SettingsViewModel::class.java ->
                com.ronansat.mobile.ui.settings.SettingsViewModel(app) as T
            com.ronansat.mobile.ui.login.LoginViewModel::class.java ->
                com.ronansat.mobile.ui.login.LoginViewModel(app) as T
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
