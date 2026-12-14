package com.ronansat.mobile.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.ui.navigation.RonanSatAppRoot
import com.ronansat.mobile.ui.theme.RonanSatTheme

/**
 * The single activity of the app. Installs the platform splash screen, applies edge to edge,
 * drives [RonanSatTheme] from the DataStore dark-mode preference and hosts the adaptive NavHost.
 * Deep link `ronansat://practice` is declared in the manifest and handled by the practice route.
 *
 * Syllabus: Ch6 Navigation (single activity, deep link)
 * Syllabus: Ch7 Adaptive UI with WindowSizeClass
 * Syllabus: Ch9 DataStore-driven theming
 */
class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as RonanSatApp).container
        setContent {
            val darkMode by container.session.darkMode.collectAsStateWithLifecycle(initialValue = null)
            val widthSizeClass = calculateWindowSizeClass(this).widthSizeClass
            RonanSatTheme(darkTheme = darkMode ?: false) {
                RonanSatAppRoot(widthSizeClass = widthSizeClass)
            }
        }
    }
}
