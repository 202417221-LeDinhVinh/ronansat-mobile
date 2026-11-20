package com.ronansat.mobile.ui.common

/**
 * One-shot event wrapper for LiveData.
 * Syllabus: Ch8 UI architecture
 */
open class Event<out T>(private val content: T) {
    private var hasBeenHandled = false
    fun getContentIfNotHandled(): T? =
        if (hasBeenHandled) null else {
            hasBeenHandled = true
            content
        }

    fun peekContent(): T = content
}
