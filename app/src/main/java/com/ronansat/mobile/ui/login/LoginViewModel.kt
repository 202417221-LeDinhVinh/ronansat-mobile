package com.ronansat.mobile.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Login screen ViewModel. The form is a single [LoginUiState]; successful saves emit a one-shot
 * [LoginEvent.NavigateToMain] consumed once by the screen instead of a sticky live event.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch8 UI architecture
 */
class LoginViewModel(private val container: AppContainer) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())

    /** Single source of truth for the login form. */
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)

    /** One-shot navigation effects collected by the screen. */
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    fun onNameChanged(value: String) {
        _uiState.update { it.copy(name = value) }
    }

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value) }
    }

    fun onRememberMeChanged(value: Boolean) {
        _uiState.update { it.copy(rememberMe = value) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            container.session.save(
                displayName = state.name.trim(),
                email = state.email.trim(),
                rememberMe = state.rememberMe,
            )
            _uiState.update { it.copy(isSubmitting = false) }
            _events.trySend(LoginEvent.NavigateToMain)
        }
    }
}
