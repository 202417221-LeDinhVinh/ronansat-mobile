package com.ronansat.mobile.ui.home

import com.ronansat.mobile.data.repository.HomeStats

/**
 * Immutable snapshot of the home screen.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
data class HomeUiState(
    val displayName: String? = null,
    val greeting: String = "",
    val stats: HomeStats = HomeStats(testsTaken = 0, bestScore = 0, questionCount = 0),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)
