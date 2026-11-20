package com.ronansat.mobile.ui.test

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ronansat.mobile.data.local.db.RonanSatDatabase
import com.ronansat.mobile.data.repository.AttemptRepository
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

    private fun question(id: String) = Question(
        id = id,
        section = Section.MATH,
        domain = Domain.ALGEBRA,
        skill = "skill",
        difficulty = Difficulty.EASY,
        type = QuestionType.MULTIPLE_CHOICE,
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
            "questionCount" to 2,
            "timed" to false,
        )
    )

    @Test
    fun answeringNavigatingFlaggingAndFinishing() = runTest {
        val questions = listOf(question("q1"), question("q2"))
        val vm = TestViewModel(handle(), questions, repository)

        vm.selectChoice("A")
        assertEquals("A", vm.answers.value!!["q1"])
        vm.next()
        assertEquals(1, vm.currentIndex.value)
        vm.next()
        assertEquals(1, vm.currentIndex.value)

        vm.toggleFlag()
        assertTrue(vm.flags.value!!.contains("q2"))

        vm.finish()
        advanceUntilIdle()
        assertEquals(99L, vm.navigateToResult.value!!.peekContent())
        assertEquals(2, repository.savedQuestions.size)
    }

    @Test
    fun savedStateHandleRestoresState() = runTest {
        val questions = listOf(question("q1"), question("q2"))
        val state = SavedStateHandle(
            mapOf(
                "sectionName" to "MATH",
                "questionCount" to 2,
                "timed" to false,
                "index" to 1,
                "answer_keys" to arrayListOf("q1", "q2"),
                "answer_values" to arrayListOf("A", "B"),
                "flags" to arrayListOf("q2"),
            )
        )
        val vm = TestViewModel(state, questions, repository)
        assertEquals(1, vm.currentIndex.value)
        assertEquals("B", vm.answers.value!!["q2"])
        assertTrue(vm.flags.value!!.contains("q2"))
    }

    class FakeAttemptRepository(db: RonanSatDatabase) : AttemptRepository(db, Dispatchers.Unconfined) {
        var savedQuestions: List<Question> = emptyList()
        override suspend fun saveAttempt(
            questions: List<Question>,
            answers: Map<String, String>,
            flags: Set<String>,
            startedAt: Long,
            finishedAt: Long,
        ): Long {
            savedQuestions = questions
            return 99L
        }
    }
}
