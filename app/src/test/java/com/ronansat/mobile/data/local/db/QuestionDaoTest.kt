package com.ronansat.mobile.data.local.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuestionDaoTest {

    private lateinit var db: RonanSatDatabase
    private lateinit var dao: QuestionDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RonanSatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.questionDao()
    }

    @After
    fun tearDown() = db.close()

    private fun question(id: String, section: Section, domain: Domain, difficulty: Difficulty = Difficulty.EASY) =
        Question(
            id = id,
            section = section,
            domain = domain,
            skill = "skill",
            difficulty = difficulty,
            type = QuestionType.MULTIPLE_CHOICE,
            prompt = "Prompt $id",
            correctAnswer = "A",
            explanation = "Explanation",
            choices = listOf(com.ronansat.mobile.domain.model.AnswerChoice("A", "Choice A")),
        )

    @Test
    fun insertCountObserveAndFilter() = runTest {
        val questions = listOf(
            question("q1", Section.READING_WRITING, Domain.INFORMATION_AND_IDEAS),
            question("q2", Section.MATH, Domain.ALGEBRA, Difficulty.HARD),
        )
        dao.insertAll(questions.map { QuestionEntity.fromDomain(it) })

        assertEquals(2, dao.count())
        assertEquals(2, dao.observeAll().first().size)
        assertEquals("Prompt q1", dao.observeById("q1").first { it != null }?.prompt)
        assertEquals(listOf("q2"), dao.getByIds(listOf("q2")).map { it.id })

        val filtered = dao.filter(Section.MATH.name, emptyList(), 1, Difficulty.HARD.name)
        assertEquals(listOf("q2"), filtered.map { it.id })

        val byDomain = dao.filter(null, listOf(Domain.ALGEBRA.name), 0, null)
        assertEquals(listOf("q2"), byDomain.map { it.id })
        assertTrue(byDomain.first().choices?.first()?.label == "A")
    }
}
