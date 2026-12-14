package com.ronansat.mobile.ui.questionbank

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ronansat.mobile.R
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.Section
import com.ronansat.mobile.ui.common.displayName
import com.ronansat.mobile.ui.navigation.LocalSnackbarHost

/**
 * Question bank replacing QuestionBankFragment: search, list/grid toggle, pull-to-refresh sync
 * and Coil images, driven by one [QuestionBankUiState] with one-shot sync snackbars.
 * Syllabus: Ch6 LazyColumn, LazyVerticalGrid and PullToRefreshBox
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch8 Coil AsyncImage
 * Syllabus: Ch11 Internet (offline-first sync)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionBankScreen(viewModel: QuestionBankViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHost.current
    var gridMode by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is QuestionBankEvent.ShowSyncMessage -> snackbar.showSnackbar(event.message)
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = viewModel::search,
                label = { Text(stringResource(R.string.common_search)) },
                singleLine = true,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            )
            IconButton(onClick = { gridMode = !gridMode }) {
                Icon(
                    imageVector = if (gridMode) Icons.Filled.ViewList else Icons.Filled.GridView,
                    contentDescription = stringResource(
                        if (gridMode) {
                            R.string.question_bank_toggle_list
                        } else {
                            R.string.question_bank_toggle_grid
                        },
                    ),
                )
            }
            IconButton(onClick = viewModel::sync) {
                Icon(Icons.Filled.Sync, contentDescription = stringResource(R.string.question_bank_sync))
            }
        }
        if (uiState.syncing || uiState.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        PullToRefreshBox(
            isRefreshing = uiState.syncing,
            onRefresh = viewModel::sync,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (uiState.isEmpty) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.error_log_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (gridMode) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(160.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(uiState.items, key = { it.id }) { question ->
                        QuestionCard(question = question)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.items, key = { it.id }) { question ->
                        QuestionCard(question = question)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionCard(question: Question) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = question.section.displayName(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = question.prompt,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
            )
            if (question.imageUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(question.imageUrl)
                        .placeholder(R.drawable.ic_image_placeholder)
                        .error(R.drawable.ic_image_placeholder)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.test_image_description),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = question.domain.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
