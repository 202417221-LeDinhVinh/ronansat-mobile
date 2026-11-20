package com.ronansat.mobile.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Data access for question bank.
 * Syllabus: Ch9 Persistence
 */
@Dao
interface QuestionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(questions: List<QuestionEntity>)

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun count(): Int

    @Query("SELECT * FROM questions")
    fun observeAll(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<QuestionEntity>

    @Query(
        """
        SELECT * FROM questions
        WHERE (:section IS NULL OR section = :section)
        AND (:difficulty IS NULL OR difficulty = :difficulty)
        AND (CASE WHEN :domainsEmpty = 1 THEN 1 ELSE domain IN (:domains) END)
        """
    )
    suspend fun filter(
        section: String?,
        domains: List<String>,
        domainsEmpty: Int,
        difficulty: String?,
    ): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id = :id")
    fun observeById(id: String): Flow<QuestionEntity?>
}
