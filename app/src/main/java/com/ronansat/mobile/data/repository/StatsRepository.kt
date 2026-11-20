package com.ronansat.mobile.data.repository

import com.ronansat.mobile.data.local.db.RonanSatDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Aggregate stats for the Home screen.
 * Syllabus: Ch9 Persistence
 */
data class HomeStats(
    val testsTaken: Int,
    val bestScore: Int,
    val questionCount: Int,
)

class StatsRepository(
    private val database: RonanSatDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    val stats: Flow<HomeStats> = combine(
        database.attemptDao().observeAll(),
        database.questionDao().observeAll(),
    ) { attempts, questions ->
        coroutineScope {
            val testsDeferred = async(ioDispatcher) { attempts.size }
            val bestDeferred = async(ioDispatcher) { attempts.maxOfOrNull { it.total } ?: 0 }
            val countDeferred = async(ioDispatcher) { questions.size }
            HomeStats(
                testsTaken = testsDeferred.await(),
                bestScore = bestDeferred.await(),
                questionCount = countDeferred.await(),
            )
        }
    }
}
