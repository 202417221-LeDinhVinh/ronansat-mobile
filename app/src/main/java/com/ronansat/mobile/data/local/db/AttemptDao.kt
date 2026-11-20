package com.ronansat.mobile.data.local.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Data access for attempts.
 * Syllabus: Ch9 Persistence
 */
@Dao
interface AttemptDao {

    @Insert
    suspend fun insert(attempt: AttemptEntity): Long

    @Query("SELECT * FROM attempts ORDER BY finishedAt DESC")
    fun observeAll(): Flow<List<AttemptEntity>>

    @Transaction
    @Query("SELECT * FROM attempts WHERE id = :id")
    fun observeWithAnswers(id: Long): Flow<AttemptWithAnswers?>

    @Transaction
    @Query("SELECT * FROM attempts WHERE id = :id")
    suspend fun getWithAnswers(id: Long): AttemptWithAnswers?

    @Delete
    suspend fun delete(attempt: AttemptEntity)

    @Query("DELETE FROM attempts")
    suspend fun deleteAll()

    @Query("SELECT MAX(total) FROM attempts")
    suspend fun bestTotal(): Int?

    @Query("SELECT COUNT(*) FROM attempts")
    suspend fun count(): Int
}
