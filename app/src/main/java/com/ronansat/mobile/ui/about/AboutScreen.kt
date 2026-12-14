package com.ronansat.mobile.ui.about

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ronansat.mobile.BuildConfig
import com.ronansat.mobile.R
import com.ronansat.mobile.ui.navigation.LocalSnackbarHost
import com.ronansat.mobile.util.AppLogger
import com.ronansat.mobile.util.KotlinBasics
import kotlinx.coroutines.launch

/**
 * About screen replacing AboutActivity: version/device info, Kotlin concept list and implicit
 * intents (view website, send email) plus a study-photo picker.
 * Syllabus: Ch1 Kotlin basics, Android SDK versions
 * Syllabus: Ch6 Navigation (implicit intents, PickVisualMedia)
 */
@Composable
fun AboutScreen() {
    val context = LocalContext.current
    val snackbar = LocalSnackbarHost.current
    var photoUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val noHandlerMessage = stringResource(R.string.about_no_handler)

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri
    }
    val scope = rememberCoroutineScope()

    fun launchGuarded(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            AppLogger.w("No handler for intent")
            scope.launch { snackbar.showSnackbar(noHandlerMessage) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = stringResource(R.string.about_title), style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        R.string.about_device,
                        Build.VERSION.RELEASE,
                        Build.VERSION.SDK_INT,
                        Build.MODEL,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = {
                    launchGuarded(
                        Intent(Intent.ACTION_VIEW, Uri.parse(WEBSITE_URL)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        },
                    )
                }) {
                    Text(stringResource(R.string.about_open_website))
                }
                OutlinedButton(onClick = {
                    launchGuarded(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$FEEDBACK_EMAIL")).apply {
                            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.about_email_subject))
                        },
                    )
                }) {
                    Text(stringResource(R.string.about_send_email))
                }
            }
            OutlinedButton(onClick = {
                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Text(stringResource(R.string.about_pick_photo))
            }
        }
        if (photoUri != null) {
            item(key = "photo") {
                AsyncImage(
                    model = photoUri,
                    contentDescription = stringResource(R.string.about_pick_photo),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            Text(
                text = stringResource(R.string.about_concepts),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        items(KotlinBasics.describe(), key = { it.chapter to it.title }) { concept ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Ch${concept.chapter} — ${concept.title}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(text = concept.code, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = concept.output,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private const val WEBSITE_URL = "https://learn.ronansat.com"
private const val FEEDBACK_EMAIL = "feedback@ronansat.com"
