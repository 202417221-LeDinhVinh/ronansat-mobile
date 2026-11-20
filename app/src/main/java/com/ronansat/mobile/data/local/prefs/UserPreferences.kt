package com.ronansat.mobile.data.local.prefs

import android.content.Context
import com.ronansat.mobile.data.local.SessionStore
import com.ronansat.mobile.data.local.DataStoreSessionStore
import kotlinx.coroutines.CoroutineDispatcher

/**
 * DataStore-backed preferences, exposed as the [SessionStore] implementation.
 * Syllabus: Ch9 Persistence
 */
class UserPreferences(
    context: Context,
    ioDispatcher: CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO,
) : SessionStore by DataStoreSessionStore(context, ioDispatcher)
