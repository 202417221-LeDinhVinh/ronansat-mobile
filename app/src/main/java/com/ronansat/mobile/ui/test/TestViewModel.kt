package com.ronansat.mobile.ui.test

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.domain.PracticeFilter
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.scoring.ScoreCalculator
import com.ronansat.mobile.ui.common.Event
import com.ronansat.mobile.data.repository.AttemptRepository
import kotlinx.coroutines.launch

/**
 * Test screen ViewModel.
 * Syllabus: Ch8 UI architecture
 */
class TestViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val allQuestions: List<Question>,
    private val attemptRepository: AttemptRepository,
) : ViewModel() {

    private val sectionName: String? = savedStateHandle.get("sectionName")
    private val domainNames: Array<String>? = savedStateHandle.get<Array<String>>("domainNames")
    private val difficultyName: String? = savedStateHandle.get("difficultyName")
    private val questionCount: Int = savedStateHandle.get<Int>("questionCount") ?: 10
    private val timed: Boolean = savedStateHandle.get<Boolean>("timed") ?: false

    val questions: List<Question> = run {
        val section = if (sectionName == "BOTH" || sectionName == null) null else runCatching { com.ronansat.mobile.domain.model.Section.valueOf(sectionName!!) }.getOrNull()
        val domains = domainNames?.mapNotNull { runCatching { com.ronansat.mobile.domain.model.Domain.valueOf(it) }.getOrNull() }?.toSet() ?: emptySet()
        val difficulty = difficultyName?.let { runCatching { com.ronansat.mobile.domain.model.Difficulty.valueOf(it) }.getOrNull() }
        val ids = savedStateHandle.get<Array<String>>("questionIds")
        if (ids != null && ids.isNotEmpty()) {
            allQuestions.filter { it.id in ids.toSet() }
        } else {
            val filtered = PracticeFilter.filter(allQuestions, section, domains, difficulty, questionCount)
            if (filtered.isEmpty()) allQuestions.take(questionCount) else filtered
        }
    }

    private val _currentIndex = MutableLiveData(restoreIndex())
    val currentIndex: LiveData<Int> = _currentIndex

    private val _answers = MutableLiveData(restoreAnswers())
    val answers: LiveData<Map<String, String>> = _answers

    private val _flags = MutableLiveData(restoreFlags())
    val flags: LiveData<Set<String>> = _flags

    /**
     * Remaining countdown seconds, owned by the ViewModel so rotation does not restart the test.
     * Syllabus: Ch7 Lifecycles / SavedStateHandle
     */
    val remainingSeconds: LiveData<Int> = savedStateHandle.getLiveData(
        KEY_REMAINING_SECONDS,
        if (timed) PracticeFilter.timeLimitSeconds(questions) else 0,
    )

    val studentResponse = MutableLiveData<String>("")

    private val _navigateToResult = MutableLiveData<Event<Long>>()
    val navigateToResult: LiveData<Event<Long>> = _navigateToResult

    init {
        syncStudentResponse()
    }

    val currentQuestion: Question?
        get() = questions.getOrNull(_currentIndex.value ?: 0)

    fun setCurrentIndex(index: Int) {
        persistCurrentResponse()
        _currentIndex.value = index.coerceIn(0, (questions.size - 1).coerceAtLeast(0))
        syncStudentResponse()
        saveState()
    }

    fun next() {
        persistCurrentResponse()
        val cur = _currentIndex.value ?: 0
        if (cur < questions.lastIndex) {
            _currentIndex.value = cur + 1
            syncStudentResponse()
            saveState()
        }
    }

    fun previous() {
        persistCurrentResponse()
        val cur = _currentIndex.value ?: 0
        if (cur > 0) {
            _currentIndex.value = cur - 1
            syncStudentResponse()
            saveState()
        }
    }

    fun toggleFlag() {
        val q = currentQuestion ?: return
        val set = (_flags.value ?: emptySet()).toMutableSet()
        if (set.contains(q.id)) set.remove(q.id) else set.add(q.id)
        _flags.value = set
        saveState()
    }

    fun setStudentResponse(value: String) {
        studentResponse.value = value
        val q = currentQuestion ?: return
        if (q.type == com.ronansat.mobile.domain.model.QuestionType.STUDENT_RESPONSE) {
            val map = (_answers.value ?: emptyMap()).toMutableMap()
            map[q.id] = value
            _answers.value = map
            saveState()
        }
    }

    /** Persists the latest timer reading so a recreated screen resumes from it. */
    fun onTimerTick(remaining: Int) {
        savedStateHandle[KEY_REMAINING_SECONDS] = remaining.coerceAtLeast(0)
    }

    // for multiple choice selection
    fun selectChoice(label: String) {
        val q = currentQuestion ?: return
        val map = (_answers.value ?: emptyMap()).toMutableMap()
        map[q.id] = label
        _answers.value = map
        saveState()
    }

    fun finish() {
        persistCurrentResponse()
        viewModelScope.launch {
            val id = attemptRepository.saveAttempt(
                questions = questions,
                answers = _answers.value ?: emptyMap(),
                flags = _flags.value ?: emptySet(),
                startedAt = savedStateHandle.get<Long>("startedAt") ?: System.currentTimeMillis(),
                finishedAt = System.currentTimeMillis(),
            )
            _navigateToResult.value = Event(id)
        }
    }

    private fun persistCurrentResponse() {
        val q = currentQuestion ?: return
        if (q.type == com.ronansat.mobile.domain.model.QuestionType.STUDENT_RESPONSE) {
            val value = studentResponse.value.orEmpty()
            val map = (_answers.value ?: emptyMap()).toMutableMap()
            map[q.id] = value
            _answers.value = map
        }
    }

    private fun syncStudentResponse() {
        val q = currentQuestion ?: return
        studentResponse.value = (_answers.value ?: emptyMap())[q.id].orEmpty()
    }

    private fun saveState() {
        savedStateHandle[KEY_INDEX] = _currentIndex.value ?: 0
        savedStateHandle[KEY_ANSWER_KEYS] = ArrayList((_answers.value ?: emptyMap()).keys)
        savedStateHandle[KEY_ANSWER_VALUES] = ArrayList((_answers.value ?: emptyMap()).values)
        savedStateHandle[KEY_FLAGS] = ArrayList(_flags.value ?: emptySet())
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
