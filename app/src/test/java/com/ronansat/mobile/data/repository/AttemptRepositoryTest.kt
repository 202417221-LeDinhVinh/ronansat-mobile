package com.ronansat.mobile.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ronansat.mobile.data.local.db.RonanSatDatabase
import com.ronansat.mobile.domain.model.AnswerChoice
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AttemptRepositoryTest {

    private lateinit var db: RonanSatDatabase
    private lateinit var repository: AttemptRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RonanSatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AttemptRepository(db, kotlinx.coroutines.Dispatchers.Unconfined)
    }

    @After
    fun tearDown() = db.close()

    private fun question(id: String, section: Section, answer: String) = Question(
        id = id,
        section = section,
        domain = if (section == Section.MATH) Domain.ALGEBRA else Domain.INFORMATION_AND_IDEAS,
        skill = "skill",
        difficulty = Difficulty.EASY,
        type = QuestionType.MULTIPLE_CHOICE,
        prompt = "Prompt $id",
        correctAnswer = answer,
        explanation = "Explanation",
        choices = listOf(AnswerChoice("A", "A"), AnswerChoice("B", "B")),
    )

    @Test
    fun savingAttemptComputesAndStoresScore() = runTest {
        val questions = listOf(
            question("q1", Section.READING_WRITING, "A"),
            question("q2", Section.MATH, "A"),
        )
        val answers = mapOf("q1" to "A", "q2" to "B")
        val id = repository.saveAttempt(questions, answers, setOf("q2"), 1L, 3L)

        val stored = db.attemptDao().getWithAnswers(id)!!
        assertEquals(2, stored.answers.size)
        assertEquals(1, stored.answers.count { it.correct })
        assertEquals(1, stored.answers.count { it.flagged })
        assertEquals(2, stored.attempt.totalCount)
        assertEquals(1, stored.attempt.correctCount)
        assertEquals(2L, stored.attempt.durationMs)
    }
}
