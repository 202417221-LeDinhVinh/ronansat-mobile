package com.ronansat.mobile.ui.errorlog

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.data.local.db.WrongAnswerRow

/**
 * Error log screen ViewModel.
 * Syllabus: Ch8 UI architecture
 */
class ErrorLogViewModel(private val container: AppContainer) : ViewModel() {
    val wrongAnswers: LiveData<List<WrongAnswerRow>> =
        container.database.answerRecordDao().observeWrongAnswers().asLiveData()
}
