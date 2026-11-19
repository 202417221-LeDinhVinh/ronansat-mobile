package com.ronansat.mobile

import android.app.Application

/**
 * Application entry point for RonanSAT Mobile.
 * Syllabus: Ch4 App structure
 */
class RonanSatApp : Application() {
    val container: AppContainer by lazy { AppContainer() }
}

/**
 * Manual dependency injection container, filled in later phases.
 * Syllabus: Ch4 App structure
 */
class AppContainer
