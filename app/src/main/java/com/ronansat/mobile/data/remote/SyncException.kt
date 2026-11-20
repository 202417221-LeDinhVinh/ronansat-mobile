package com.ronansat.mobile.data.remote

import java.io.IOException

/**
 * Carries a user-friendly sync failure message from the repository to the screen.
 * Syllabus: Ch11 Internet
 */
class SyncException(message: String, cause: Throwable? = null) : IOException(message, cause)
