package com.ronansat.mobile.ui.common

/**
 * In-memory ring buffer of recent lifecycle callback names so the Settings screen can show a live
 * log without Logcat.
 * Syllabus: Ch7 Lifecycles
 */
object LifecycleEventLog {

    private const val MAX_ENTRIES = 100

    private val entries = ArrayDeque<String>()

    fun record(entry: String) {
        synchronized(entries) {
            entries.addLast(entry)
            while (entries.size > MAX_ENTRIES) {
                entries.removeFirst()
            }
        }
    }

    /**
     * Returns the most recent entries, newest last, capped at [count].
     */
    fun latest(count: Int): List<String> = synchronized(entries) {
        if (count <= 0) emptyList() else entries.takeLast(minOf(count, entries.size)).toList()
    }

    fun clear() = synchronized(entries) { entries.clear() }
}
