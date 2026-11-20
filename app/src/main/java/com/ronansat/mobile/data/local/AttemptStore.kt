package com.ronansat.mobile.data.local

import com.ronansat.mobile.domain.model.Attempt

/**
 * In-memory store of finished attempts for phase 2. Phase 3 replaces it with Room behind the same API.
 * Syllabus: Ch9 Persistence
 */
object AttemptStore {

    private val attempts = mutableListOf<Attempt>()
    private var nextId = 1L

    /**
     * Stores an attempt and returns the id it was saved under.
     */
    fun add(attempt: Attempt): Long {
        val stored = attempt.copy(id = nextId)
        nextId += 1
        attempts += stored
        return stored.id
    }

    fun byId(id: Long): Attempt? = attempts.firstOrNull { it.id == id }

    /**
     * Every stored attempt, newest first.
     */
    fun all(): List<Attempt> = attempts.sortedByDescending { it.finishedAt ?: it.startedAt }

    fun clear() {
        attempts.clear()
    }
}
