package com.ronansat.mobile.ui.errorlog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.ronansat.mobile.data.local.db.WrongAnswerRow
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Section
import com.ronansat.mobile.ui.common.displayName

/**
 * Error log replacing ErrorLogFragment: section filter chips plus a LazyColumn grouped by
 * domain with expandable rows, driven by one [ErrorLogUiState].
 * Syllabus: Ch6 LazyColumn with heterogeneous items and AnimatedVisibility
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch8 Coil AsyncImage
 */
@Composable
fun ErrorLogScreen(
    viewModel: ErrorLogViewModel,
    onPracticeQuestions: (List<String>) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedRow: WrongAnswerRow? by remember { mutableStateOf(null) }

    selectedRow?.let { row ->
        AlertDialog(
            onDismissRequest = { selectedRow = null },
            title = { Text(row.prompt, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (row.imageUrl != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(row.imageUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = stringResource(R.string.test_image_description),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text(
                        text = row.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    selectedRow = null
                    onPracticeQuestions(listOf(row.questionId))
                }) {
                    Text(stringResource(R.string.error_practice_these))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRow = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            text = stringResource(R.string.error_log_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(top = 16.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            FilterChip(
                selected = uiState.filter == null,
                onClick = { viewModel.setFilter(null) },
                label = { Text(stringResource(R.string.error_filter_all)) },
            )
            FilterChip(
                selected = uiState.filter == Section.READING_WRITING,
                onClick = { viewModel.setFilter(Section.READING_WRITING) },
                label = { Text(stringResource(R.string.error_filter_rw)) },
            )
            FilterChip(
                selected = uiState.filter == Section.MATH,
                onClick = { viewModel.setFilter(Section.MATH) },
                label = { Text(stringResource(R.string.error_filter_math)) },
            )
        }
        if (uiState.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            return@Column
        }
        if (uiState.isEmpty) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.error_log_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }
        val grouped = remember(uiState.rows) {
            uiState.rows.groupBy { runCatching { Domain.valueOf(it.domain) }.getOrNull() }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            grouped.forEach { (domain, rows) ->
                if (domain != null) {
                    item(key = "header_${domain.name}") {
                        Text(
                            text = domain.displayName(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
                items(rows, key = { it.questionId + it.attemptId }) { row ->
                    ErrorRow(
                        row = row,
                        onClick = { selectedRow = row },
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorRow(row: WrongAnswerRow, onClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = row.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClick) {
                    Text(stringResource(R.string.error_practice_these))
                }
            }
            AnimatedVisibility(visible = expanded) {
                Text(
                    text = row.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
