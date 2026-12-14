package com.ronansat.mobile.ui.test

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.data.repository.AttemptRepository
import com.ronansat.mobile.domain.PracticeFilter
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Test screen ViewModel. Exposes one immutable [TestUiState] and one channel of one-shot
 * [TestEvent]s so navigation happens exactly once and survives configuration changes.
 *
 * The countdown and active answers are kept in [SavedStateHandle]: rotation or process death
 * restores the same question, answers and remaining seconds.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch7 Lifecycles / SavedStateHandle
 * Syllabus: Ch8 UI architecture
 */
class TestViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val allQuestions: List<Question>,
    private val attemptRepository: AttemptRepository,
) : ViewModel() {

    private val sectionName: String? = savedStateHandle.get("sectionName")
    // Navigation-compose passes arrays as comma-separated strings; Safe Args tests use real arrays.
    private val domainNames: List<String> = savedStateHandle.get<Array<String>>("domainNames")?.toList()
        ?: savedStateHandle.get<String>("domainNames")?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
        ?: emptyList()
    private val difficultyName: String? = savedStateHandle.get("difficultyName")
    private val questionCount: Int = savedStateHandle.get<Int>("questionCount") ?: 10
    private val timed: Boolean = savedStateHandle.get<Boolean>("timed") ?: false

    val questions: List<Question> = run {
        val section = if (sectionName == "BOTH" || sectionName == null) {
            null
        } else {
            runCatching { com.ronansat.mobile.domain.model.Section.valueOf(sectionName!!) }.getOrNull()
        }
        val domains = domainNames
            .mapNotNull { runCatching { com.ronansat.mobile.domain.model.Domain.valueOf(it) }.getOrNull() }
            .toSet()
        val difficulty = difficultyName?.let {
            runCatching { com.ronansat.mobile.domain.model.Difficulty.valueOf(it) }.getOrNull()
        }
        val ids: List<String> = savedStateHandle.get<Array<String>>("questionIds")?.toList()
            ?: savedStateHandle.get<String>("questionIds")?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
            ?: emptyList()
        if (ids.isNotEmpty()) {
            allQuestions.filter { it.id in ids.toSet() }
        } else {
            val filtered = PracticeFilter.filter(allQuestions, section, domains, difficulty, questionCount)
            if (filtered.isEmpty()) allQuestions.take(questionCount) else filtered
        }
    }

    private val initialRemainingSeconds: Int =
        savedStateHandle.get<Int>(KEY_REMAINING_SECONDS)
            ?: if (timed) PracticeFilter.timeLimitSeconds(questions) else 0

    private val _uiState = MutableStateFlow(
        TestUiState(
            questions = questions,
            currentIndex = restoreIndex(),
            answers = restoreAnswers(),
            flags = restoreFlags(),
            remainingSeconds = initialRemainingSeconds,
        ).withSyncedStudentResponse(),
    )

    /** Single source of truth for the test screen. */
    val uiState: StateFlow<TestUiState> = _uiState.asStateFlow()

    private val _events = Channel<TestEvent>(Channel.BUFFERED)

    /** One-shot navigation effects collected by the screen. */
    val events: Flow<TestEvent> = _events.receiveAsFlow()

    val currentQuestion: Question?
        get() = _uiState.value.currentQuestion

    fun setCurrentIndex(index: Int) {
        _uiState.update { state ->
            val persisted = state.withPersistedAnswer()
            val target = index.coerceIn(0, (persisted.questions.size - 1).coerceAtLeast(0))
            persisted.copy(currentIndex = target).withSyncedStudentResponse()
        }
        saveState()
    }

    fun next() {
        _uiState.update { state ->
            val persisted = state.withPersistedAnswer()
            val target = (persisted.currentIndex + 1)
                .coerceAtMost((persisted.questions.size - 1).coerceAtLeast(0))
            persisted.copy(currentIndex = target).withSyncedStudentResponse()
        }
        saveState()
    }

    fun previous() {
        _uiState.update { state ->
            val persisted = state.withPersistedAnswer()
            val target = (persisted.currentIndex - 1).coerceAtLeast(0)
            persisted.copy(currentIndex = target).withSyncedStudentResponse()
        }
        saveState()
    }

    fun toggleFlag() {
        _uiState.update { state ->
            val question = state.currentQuestion ?: return@update state
            val flags = if (question.id in state.flags) {
                state.flags - question.id
            } else {
                state.flags + question.id
            }
            state.copy(flags = flags)
        }
        saveState()
    }

    fun setStudentResponse(value: String) {
        _uiState.update { state ->
            val question = state.currentQuestion
            if (question != null && question.type == QuestionType.STUDENT_RESPONSE) {
                state.copy(
                    studentResponse = value,
                    answers = state.answers + (question.id to value),
                )
            } else {
                state.copy(studentResponse = value)
            }
        }
        saveState()
    }

    /** Persists the latest timer reading so a recreated screen resumes from it. */
    fun onTimerTick(remaining: Int) {
        val safeRemaining = remaining.coerceAtLeast(0)
        savedStateHandle[KEY_REMAINING_SECONDS] = safeRemaining
        _uiState.update { it.copy(remainingSeconds = safeRemaining) }
    }

    /** Stores the selected multiple-choice label for the current question. */
    fun selectChoice(label: String) {
        _uiState.update { state ->
            val question = state.currentQuestion ?: return@update state
            state.copy(answers = state.answers + (question.id to label))
        }
        saveState()
    }

    fun finish() {
        val snapshot = _uiState.value.withPersistedAnswer()
        _uiState.value = snapshot
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val id = attemptRepository.saveAttempt(
                questions = questions,
                answers = snapshot.answers,
                flags = snapshot.flags,
                startedAt = savedStateHandle.get<Long>("startedAt") ?: System.currentTimeMillis(),
                finishedAt = System.currentTimeMillis(),
            )
            _uiState.update { it.copy(isSubmitting = false) }
            _events.trySend(TestEvent.NavigateToResult(id))
        }
    }

    private fun TestUiState.withPersistedAnswer(): TestUiState {
        val question = currentQuestion ?: return this
        if (question.type != QuestionType.STUDENT_RESPONSE) return this
        return copy(answers = answers + (question.id to studentResponse))
    }

    private fun TestUiState.withSyncedStudentResponse(): TestUiState =
        copy(studentResponse = answers[currentQuestion?.id].orEmpty())

    private fun saveState() {
        val state = _uiState.value
        savedStateHandle[KEY_INDEX] = state.currentIndex
        savedStateHandle[KEY_ANSWER_KEYS] = ArrayList(state.answers.keys)
        savedStateHandle[KEY_ANSWER_VALUES] = ArrayList(state.answers.values)
        savedStateHandle[KEY_FLAGS] = ArrayList(state.flags)
    }

    private fun restoreIndex(): Int = savedStateHandle.get<Int>(KEY_INDEX) ?: 0

    private fun restoreAnswers(): Map<String, String> {
        val keys = savedStateHandle.get<ArrayList<String>>(KEY_ANSWER_KEYS) ?: arrayListOf()
        val values = savedStateHandle.get<ArrayList<String>>(KEY_ANSWER_VALUES) ?: arrayListOf()
        return keys.zip(values).toMap()
    }

    private fun restoreFlags(): Set<String> =
        savedStateHandle.get<ArrayList<String>>(KEY_FLAGS)?.toSet() ?: emptySet()

    companion object {
        private const val KEY_INDEX = "index"
        private const val KEY_ANSWER_KEYS = "answer_keys"
        private const val KEY_ANSWER_VALUES = "answer_values"
        private const val KEY_FLAGS = "flags"
        const val KEY_REMAINING_SECONDS = "remaining_seconds"
    }
}
