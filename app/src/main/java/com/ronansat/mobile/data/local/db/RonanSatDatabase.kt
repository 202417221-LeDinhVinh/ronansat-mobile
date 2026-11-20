package com.ronansat.mobile.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import java.util.concurrent.Executors

/**
 * Room database for RonanSAT.
 * Syllabus: Ch9 Persistence
 */
@Database(
    entities = [QuestionEntity::class, AttemptEntity::class, AnswerRecordEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class RonanSatDatabase : RoomDatabase() {

    abstract fun questionDao(): QuestionDao
    abstract fun attemptDao(): AttemptDao
    abstract fun answerRecordDao(): AnswerRecordDao

    companion object {
        @Volatile
        private var instance: RonanSatDatabase? = null

        fun getInstance(context: Context, allowMainThreadQueries: Boolean = false): RonanSatDatabase {
            if (allowMainThreadQueries) return build(context, true)
            return instance ?: synchronized(this) {
                instance ?: build(context, false).also { instance = it }
            }
        }

        private fun build(context: Context, testMode: Boolean): RonanSatDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                RonanSatDatabase::class.java,
                "ronansat.db",
            ).apply {
                if (testMode) {
                    val executor = Executors.newSingleThreadExecutor()
                    setQueryExecutor(executor)
                    setTransactionExecutor(executor)
                }
            }.build()
    }
}
