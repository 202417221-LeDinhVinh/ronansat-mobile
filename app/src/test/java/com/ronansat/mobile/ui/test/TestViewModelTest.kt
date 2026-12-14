package com.ronansat.mobile.ui.test

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ronansat.mobile.data.local.db.RonanSatDatabase
import com.ronansat.mobile.data.repository.AttemptRepository
import com.ronansat.mobile.domain.PracticeFilter
import com.ronansat.mobile.domain.model.AnswerChoice
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies the single [TestUiState] source of truth and the one-shot [TestEvent] channel.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TestViewModelTest {

    private lateinit var db: RonanSatDatabase
    private lateinit var repository: FakeAttemptRepository

    private fun question(id: String, type: QuestionType = QuestionType.MULTIPLE_CHOICE) = Question(
        id = id,
        section = Section.MATH,
        domain = Domain.ALGEBRA,
        skill = "skill",
        difficulty = Difficulty.EASY,
        type = type,
        prompt = "Prompt $id",
        correctAnswer = "A",
        explanation = "Explanation",
        choices = listOf(AnswerChoice("A", "Choice A"), AnswerChoice("B", "Choice B")),
    )

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RonanSatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FakeAttemptRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun handle(): SavedStateHandle = SavedStateHandle(
        mapOf(
            "sectionName" to "MATH",
            "domainNames" to arrayOf<String>(),
            "difficultyName" to null,
            "questionCount" to 3,
            "timed" to false,
        )
    )

    private fun questions() = listOf(question("q1"), question("q2"), question("q3"))

    @Test
    fun selectingChoiceStoresTheAnswerForTheCurrentQuestion() = runTest {
        // Arrange.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val vm = TestViewModel(handle(), questions(), repository)

        // Act.
        vm.selectChoice("B")
        vm.next()
        vm.selectChoice("A")

        // Assert.
        assertEquals("B", vm.uiState.value.answers["q1"])
        assertEquals("A", vm.uiState.value.answers["q2"])
    }

    @Test
    fun nextAndPreviousRespectBothBounds() = runTest {
        // Arrange.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val vm = TestViewModel(handle(), questions(), repository)

        // Act + Assert.
        vm.previous()
        assertEquals(0, vm.uiState.value.currentIndex)
        vm.next()
        assertEquals(1, vm.uiState.value.currentIndex)
        vm.next()
        assertEquals(2, vm.uiState.value.currentIndex)
        vm.next()
        assertEquals(2, vm.uiState.value.currentIndex)
        vm.previous()
        assertEquals(1, vm.uiState.value.currentIndex)
        vm.setCurrentIndex(-5)
        assertEquals(0, vm.uiState.value.currentIndex)
        vm.setCurrentIndex(99)
        assertEquals(2, vm.uiState.value.currentIndex)
    }

    @Test
    fun toggleFlagAddsThenRemovesTheCurrentQuestion() = runTest {
        // Arrange.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val vm = TestViewModel(handle(), questions(), repository)

        // Act + Assert.
        vm.toggleFlag()
        assertTrue(vm.uiState.value.flags.contains("q1"))
        vm.next()
        vm.toggleFlag()
        assertEquals(setOf("q1", "q2"), vm.uiState.value.flags)
        vm.toggleFlag()
        assertEquals(setOf("q1"), vm.uiState.value.flags)
        assertFalse(vm.uiState.value.flags.contains("q2"))
    }

    @Test
    fun studentResponseIsStoredForStudentResponseQuestions() = runTest {
        // Arrange.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val vm = TestViewModel(handle(), listOf(question("sr", QuestionType.STUDENT_RESPONSE)), repository)

        // Act.
        vm.setStudentResponse("2/3")

        // Assert.
        assertEquals("2/3", vm.uiState.value.answers["sr"])
        assertEquals("2/3", vm.uiState.value.studentResponse)
    }

    @Test
    fun savedStateHandleRestoresIndexAnswersAndFlags() = runTest {
        // Arrange.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val state = SavedStateHandle(
            mapOf(
                "sectionName" to "MATH",
                "questionCount" to 3,
                "timed" to false,
                "index" to 1,
                "answer_keys" to arrayListOf("q1", "q2"),
                "answer_values" to arrayListOf("A", "B"),
                "flags" to arrayListOf("q2"),
            )
        )

        // Act.
        val vm = TestViewModel(state, questions(), repository)

        // Assert.
        assertEquals(1, vm.uiState.value.currentIndex)
        assertEquals("B", vm.uiState.value.answers["q2"])
        assertEquals(setOf("q2"), vm.uiState.value.flags)
    }

    @Test
    fun timedTestStartsWithTheFullTimeLimit() = runTest {
        // Arrange.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val state = SavedStateHandle(
            mapOf(
                "sectionName" to "MATH",
                "questionCount" to 3,
                "timed" to true,
            )
        )

        // Act.
        val vm = TestViewModel(state, questions(), repository)

        // Assert.
        assertEquals(3 * PracticeFilter.SECONDS_PER_MATH_QUESTION, vm.uiState.value.remainingSeconds)
    }

    @Test
    fun remainingSecondsAreRestoredFromSavedStateHandle() = runTest {
        // Arrange.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val state = SavedStateHandle(
            mapOf(
                "sectionName" to "MATH",
                "questionCount" to 3,
                "timed" to true,
                TestViewModel.KEY_REMAINING_SECONDS to 42,
            )
        )

        // Act.
        val vm = TestViewModel(state, questions(), repository)

        // Assert.
        assertEquals(42, vm.uiState.value.remainingSeconds)
    }

    @Test
    fun onTimerTickUpdatesRemainingSecondsInSavedStateHandle() = runTest {
        // Arrange.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val state = handle()
        val vm = TestViewModel(state, questions(), repository)

        // Act.
        vm.onTimerTick(17)

        // Assert.
        assertEquals(17, vm.uiState.value.remainingSeconds)
        assertEquals(17, state.get<Int>(TestViewModel.KEY_REMAINING_SECONDS))
    }

    @Test
    fun finishSavesTheAttemptAndEmitsTheSavedId() = runTest {
        // Arrange.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val questions = questions()
        val vm = TestViewModel(handle(), questions, repository)
        vm.selectChoice("A")
        vm.next()
        vm.toggleFlag()
        val pending = async { vm.events.first() }

        // Act.
        vm.finish()
        advanceUntilIdle()

        // Assert.
        val event = pending.await() as TestEvent.NavigateToResult
        assertEquals(99L, event.attemptId)
        assertEquals(questions, repository.savedQuestions)
        assertEquals(setOf("q2"), repository.savedFlags)
        assertEquals("A", repository.savedAnswers["q1"])
    }

    class FakeAttemptRepository(db: RonanSatDatabase) : AttemptRepository(db, Dispatchers.Unconfined) {
        var savedQuestions: List<Question> = emptyList()
        var savedAnswers: Map<String, String> = emptyMap()
        var savedFlags: Set<String> = emptySet()
        override suspend fun saveAttempt(
            questions: List<Question>,
            answers: Map<String, String>,
            flags: Set<String>,
            startedAt: Long,
            finishedAt: Long,
        ): Long {
            savedQuestions = questions
            savedAnswers = answers
            savedFlags = flags
            return 99L
        }
    }
}
