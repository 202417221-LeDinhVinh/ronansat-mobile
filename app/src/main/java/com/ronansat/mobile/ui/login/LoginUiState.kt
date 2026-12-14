package com.ronansat.mobile.ui.login

/**
 * Immutable snapshot of the local sign-in form.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
data class LoginUiState(
    val name: String = "",
    val email: String = "",
    val rememberMe: Boolean = false,
    val isSubmitting: Boolean = false,
)

/**
 * One-shot effect emitted after the local profile has been saved.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
sealed interface LoginEvent {
    data object NavigateToMain : LoginEvent
}
