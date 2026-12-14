package com.ronansat.mobile.ui.splash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import kotlinx.coroutines.flow.first

/**
 * Gate route replacing SplashActivity: shows the brand on the paper background while the saved
 * session is read, then routes to Home or Login exactly once.
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch9 DataStore session
 */
@Composable
fun SplashScreen(
    onSignedIn: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as RonanSatApp
    LaunchedEffect(app) {
        val signedIn = !app.container.session.displayName.first().isNullOrBlank()
        if (signedIn) onSignedIn() else onSignedOut()
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
        )
        Text(
            text = stringResource(R.string.splash_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
