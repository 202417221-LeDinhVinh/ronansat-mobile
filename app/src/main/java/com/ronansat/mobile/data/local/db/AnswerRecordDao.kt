package com.ronansat.mobile.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data access for answer records.
 * Syllabus: Ch9 Persistence
 */
@Dao
interface AnswerRecordDao {

    @Insert
    suspend fun insertAll(records: List<AnswerRecordEntity>)

    @Query(
        """
        SELECT ar.attemptId AS attemptId,
               ar.questionId AS questionId,
               ar.answer AS answer,
               ar.correct AS correct,
               ar.flagged AS flagged,
               q.section AS section,
               q.domain AS domain,
               q.skill AS skill,
               q.difficulty AS difficulty,
               q.type AS type,
               q.prompt AS prompt,
               q.correctAnswer AS correctAnswer,
               q.explanation AS explanation,
               q.passage AS passage,
               q.choices AS choices,
               q.imageUrl AS imageUrl
        FROM answer_records ar
        INNER JOIN questions q ON q.id = ar.questionId
        WHERE ar.correct = 0
        """
    )
    fun observeWrongAnswers(): Flow<List<WrongAnswerRow>>
}
