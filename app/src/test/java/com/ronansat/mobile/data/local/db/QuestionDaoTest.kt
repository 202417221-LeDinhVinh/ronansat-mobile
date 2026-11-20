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

    private suspend fun seed() = dao.insertAll(
        listOf(
            question("rw1", Section.READING_WRITING, Domain.INFORMATION_AND_IDEAS),
            question("rw2", Section.READING_WRITING, Domain.CRAFT_AND_STRUCTURE, Difficulty.HARD),
            question("m1", Section.MATH, Domain.ALGEBRA, Difficulty.MEDIUM),
            question("m2", Section.MATH, Domain.ALGEBRA, Difficulty.HARD),
        ).map { QuestionEntity.fromDomain(it) }
    )

    @Test
    fun insertAllIncreasesCountAndObserveAllEmitsEveryRow() = runTest {
        assertEquals(0, dao.count())
        seed()
        assertEquals(4, dao.count())
        val observed = dao.observeAll().first()
        assertEquals(setOf("rw1", "rw2", "m1", "m2"), observed.map { it.id }.toSet())
        assertTrue(observed.first().choices?.first()?.label == "A")
    }

    @Test
    fun filterBySectionAndDifficultyReturnsOnlyMatchingRows() = runTest {
        seed()
        val hardMath = dao.filter(Section.MATH.name, emptyList(), 1, Difficulty.HARD.name)
        assertEquals(listOf("m2"), hardMath.map { it.id })
        val easyRw = dao.filter(Section.READING_WRITING.name, emptyList(), 1, Difficulty.EASY.name)
        assertEquals(listOf("rw1"), easyRw.map { it.id })
    }

    @Test
    fun filterByDomainAndDifficultyCombinesPredicates() = runTest {
        seed()
        val algebra = dao.filter(null, listOf(Domain.ALGEBRA.name), 0, null)
        assertEquals(setOf("m1", "m2"), algebra.map { it.id }.toSet())
        val hardAlgebra = dao.filter(Section.MATH.name, listOf(Domain.ALGEBRA.name), 0, Difficulty.HARD.name)
        assertEquals(listOf("m2"), hardAlgebra.map { it.id })
        assertTrue(dao.filter(null, listOf(Domain.CRAFT_AND_STRUCTURE.name), 0, null).single().id == "rw2")
    }

    @Test
    fun getByIdsReturnsOnlyRequestedRowsInAnyOrder() = runTest {
        seed()
        val found = dao.getByIds(listOf("m2", "rw1", "missing"))
        assertEquals(setOf("m2", "rw1"), found.map { it.id }.toSet())
        assertEquals(2, found.size)
        assertTrue(dao.getByIds(listOf("missing")).isEmpty())
    }

    @Test
    fun observeByIdEmitsInsertedRowThenReplacement() = runTest {
        seed()
        val initial = dao.observeById("rw1").first { it != null }
        assertEquals("Prompt rw1", initial!!.prompt)

        dao.insertAll(listOf(QuestionEntity.fromDomain(question("rw1", Section.READING_WRITING, Domain.INFORMATION_AND_IDEAS, Difficulty.HARD)).copy(prompt = "Updated prompt")))
        val updated = dao.observeById("rw1").first { it?.prompt == "Updated prompt" }
        assertEquals(Difficulty.HARD, updated!!.difficulty)
        assertEquals(4, dao.count())
    }
}
