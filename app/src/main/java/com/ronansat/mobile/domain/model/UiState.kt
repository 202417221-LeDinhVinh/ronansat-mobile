package com.ronansat.mobile.domain.model

/**
 * Generic loading state for screens backed by asynchronous data.
 * Syllabus: Ch3 Classes and objects
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val cause: Throwable? = null) : UiState<Nothing>
}
