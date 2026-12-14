package com.ronansat.mobile.ui.test

import com.ronansat.mobile.domain.model.Question

/**
 * Immutable snapshot of the test screen. Every field the screen renders lives here so the UI can
 * stay stateless and simply collect [TestViewModel.uiState].
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
data class TestUiState(
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val answers: Map<String, String> = emptyMap(),
    val flags: Set<String> = emptySet(),
    val remainingSeconds: Int = 0,
    val studentResponse: String = "",
    val isSubmitting: Boolean = false,
) {
    /** Question currently shown on screen. */
    val currentQuestion: Question?
        get() = questions.getOrNull(currentIndex)

    /** True when the current question is the last one in the test. */
    val isLastQuestion: Boolean
        get() = questions.isNotEmpty() && currentIndex >= questions.lastIndex
}

/**
 * One-shot effects emitted by [TestViewModel] and consumed once by the screen.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
sealed interface TestEvent {
    data class NavigateToResult(val attemptId: Long) : TestEvent
}
