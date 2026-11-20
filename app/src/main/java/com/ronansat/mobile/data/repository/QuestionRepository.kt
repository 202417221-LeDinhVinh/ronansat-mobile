package com.ronansat.mobile.data.repository

import android.content.Context
import com.ronansat.mobile.data.local.QuestionParser
import com.ronansat.mobile.data.local.db.QuestionDao
import com.ronansat.mobile.data.local.db.QuestionEntity
import com.ronansat.mobile.domain.model.Question
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Repository over the question bank, seeding Room from assets on first run.
 * Syllabus: Ch9 Persistence
 */
class QuestionRepository(
    private val questionDao: QuestionDao,
    private val appContext: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    val questions: Flow<List<Question>> = questionDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureSeeded() = withContext(ioDispatcher) {
        if (questionDao.count() == 0) {
            val parsed = QuestionParser.loadFromAssets(appContext)
            questionDao.insertAll(parsed.map { QuestionEntity.fromDomain(it) })
        }
    }

    suspend fun pickForPractice(
        section: com.ronansat.mobile.domain.model.Section?,
        domains: Set<com.ronansat.mobile.domain.model.Domain>,
        difficulty: com.ronansat.mobile.domain.model.Difficulty?,
        count: Int,
    ): List<Question> = withContext(ioDispatcher) {
        ensureSeeded()
        val sectionName = section?.name
        val domainNames = if (domains.isEmpty()) emptyList() else domains.map { it.name }
        val entities = questionDao.filter(
            section = sectionName,
            domains = domainNames,
            domainsEmpty = if (domains.isEmpty()) 1 else 0,
            difficulty = difficulty?.name,
        )
        entities.map { it.toDomain() }.shuffled().take(count)
    }

    suspend fun all(): List<Question> = withContext(ioDispatcher) {
        ensureSeeded()
        questions.first()
    }
}
