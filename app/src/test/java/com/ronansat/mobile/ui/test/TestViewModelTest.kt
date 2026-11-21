package com.ronansat.mobile.ui.test

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TestViewModelTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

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
        Dispatchers.setMain(StandardTestDispatcher())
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
        val vm = TestViewModel(handle(), questions(), repository)
        vm.selectChoice("B")
        assertEquals("B", vm.answers.value!!["q1"])
        vm.next()
        vm.selectChoice("A")
        assertEquals("A", vm.answers.value!!["q2"])
        assertEquals("B", vm.answers.value!!["q1"])
    }

    @Test
    fun nextAndPreviousRespectBothBounds() = runTest {
        val vm = TestViewModel(handle(), questions(), repository)
        vm.previous()
        assertEquals(0, vm.currentIndex.value)
        vm.next()
        assertEquals(1, vm.currentIndex.value)
        vm.next()
        assertEquals(2, vm.currentIndex.value)
        vm.next()
        assertEquals(2, vm.currentIndex.value)
        vm.previous()
        assertEquals(1, vm.currentIndex.value)
        vm.setCurrentIndex(-5)
        assertEquals(0, vm.currentIndex.value)
        vm.setCurrentIndex(99)
        assertEquals(2, vm.currentIndex.value)
    }

    @Test
    fun toggleFlagAddsThenRemovesTheCurrentQuestion() = runTest {
        val vm = TestViewModel(handle(), questions(), repository)
        vm.toggleFlag()
        assertTrue(vm.flags.value!!.contains("q1"))
        vm.next()
        vm.toggleFlag()
        assertEquals(setOf("q1", "q2"), vm.flags.value)
        vm.toggleFlag()
        assertEquals(setOf("q1"), vm.flags.value)
        assertFalse(vm.flags.value!!.contains("q2"))
    }

    @Test
    fun studentResponseIsStoredForStudentResponseQuestions() = runTest {
        val vm = TestViewModel(handle(), listOf(question("sr", QuestionType.STUDENT_RESPONSE)), repository)
        vm.setStudentResponse("2/3")
        assertEquals("2/3", vm.answers.value!!["sr"])
        assertEquals("2/3", vm.studentResponse.value)
    }

    @Test
    fun savedStateHandleRestoresIndexAnswersAndFlags() = runTest {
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
        val vm = TestViewModel(state, questions(), repository)
        assertEquals(1, vm.currentIndex.value)
        assertEquals("B", vm.answers.value!!["q2"])
        assertEquals(setOf("q2"), vm.flags.value)
    }

    @Test
    fun timedTestStartsWithTheFullTimeLimit() = runTest {
        val state = SavedStateHandle(
            mapOf(
                "sectionName" to "MATH",
                "questionCount" to 3,
                "timed" to true,
            )
        )
        val vm = TestViewModel(state, questions(), repository)
        assertEquals(3 * PracticeFilter.SECONDS_PER_MATH_QUESTION, vm.remainingSeconds.value)
    }

    @Test
    fun remainingSecondsAreRestoredFromSavedStateHandle() = runTest {
        val state = SavedStateHandle(
            mapOf(
                "sectionName" to "MATH",
                "questionCount" to 3,
                "timed" to true,
                TestViewModel.KEY_REMAINING_SECONDS to 42,
            )
        )
        val vm = TestViewModel(state, questions(), repository)
        assertEquals(42, vm.remainingSeconds.value)
    }

    @Test
    fun onTimerTickUpdatesRemainingSecondsInSavedStateHandle() = runTest {
        val state = handle()
        val vm = TestViewModel(state, questions(), repository)
        vm.onTimerTick(17)
        assertEquals(17, vm.remainingSeconds.value)
        assertEquals(17, state.get<Int>(TestViewModel.KEY_REMAINING_SECONDS))
    }

    @Test
    fun finishSavesTheAttemptAndEmitsTheSavedId() = runTest {
        val questions = questions()
        val vm = TestViewModel(handle(), questions, repository)
        vm.selectChoice("A")
        vm.next()
        vm.toggleFlag()
        vm.finish()
        advanceUntilIdle()

        assertEquals(99L, vm.navigateToResult.value!!.peekContent())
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
