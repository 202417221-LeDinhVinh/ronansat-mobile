package com.ronansat.mobile.ui.result

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ronansat.mobile.R
import com.ronansat.mobile.ui.components.ScoreRing
import com.ronansat.mobile.ui.navigation.LocalSnackbarHost
import com.ronansat.mobile.ui.theme.ronanSatExtra

/**
 * Result screen replacing ResultFragment and ResultAdapter: a heterogeneous LazyColumn
 * (score header, domain table, section headers, expandable reviews, footer) driven by one
 * [ResultUiState].
 * Syllabus: Ch6 LazyColumn with heterogeneous items
 * Syllabus: Ch6 AnimatedVisibility for expandable explanations
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
@Composable
fun ResultScreen(
    viewModel: ResultViewModel,
    onPracticeAgain: () -> Unit,
    onReviewMistakes: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHost.current
    val context = LocalContext.current
    val missingMessage = stringResource(R.string.result_missing)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ResultEvent.AttemptNotFound -> snackbar.showSnackbar(missingMessage)
            }
        }
    }

    if (uiState.isLoading) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        return
    }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        uiState.items.forEach { item ->
            when (item) {
                is ResultListItem.ScoreHeader -> item(key = item.id) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) {
                        ScoreRing(score = item.total)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatTile(
                                label = stringResource(R.string.result_rw_tile),
                                value = "${item.rwScaled}",
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                label = stringResource(R.string.result_math_tile),
                                value = "${item.mathScaled}",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text(
                            text = stringResource(R.string.result_accuracy, "${item.accuracy}%"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
                is ResultListItem.DomainTable -> item(key = item.id) {
                    DomainTable(
                        accuracy = item.accuracy,
                        rows = item.domainScores.map { Triple(it.domain.name, it.correct, it.total) },
                    )
                }
                is ResultListItem.SectionHeader -> item(key = item.id) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                is ResultListItem.QuestionReview -> item(key = item.id) {
                    val isOpen = expanded[item.question.id] == true
                    ReviewCard(
                        item = item,
                        expanded = isOpen,
                        onToggle = { expanded[item.question.id] = !isOpen },
                    )
                }
                ResultListItem.Footer -> item(key = item.id) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onPracticeAgain, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.result_practice_again))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onReviewMistakes, modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.result_review_mistakes))
                            }
                            OutlinedButton(
                                onClick = {
                                    val total = uiState.items
                                        .filterIsInstance<ResultListItem.ScoreHeader>()
                                        .firstOrNull()?.total ?: 0
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    context.getString(R.string.share_progress_text, total, 1),
                                                )
                                            },
                                            context.getString(R.string.common_share_chooser),
                                        ),
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.result_share_score))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(text = value, style = MaterialTheme.typography.displaySmall)
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Per-domain breakdown replacing TableLayout: a Column of Rows with weighted columns.
 * Syllabus: Ch5 TableLayout mapping to Column of Rows
 */
@Composable
private fun DomainTable(accuracy: Int, rows: List<Triple<String, Int, Int>>) {
    val extra = MaterialTheme.ronanSatExtra
    Card(
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = stringResource(R.string.result_domain_breakdown),
                style = MaterialTheme.typography.titleMedium,
            )
            TableRow(
                listOf(
                    stringResource(R.string.result_table_domain),
                    stringResource(R.string.result_table_correct),
                    stringResource(R.string.result_table_total),
                    stringResource(R.string.result_table_accuracy),
                ),
                header = true,
            )
            rows.forEach { (domain, correct, total) ->
                val rowAccuracy = if (total == 0) 0 else correct * 100 / total
                TableRow(listOf(domain, "$correct", "$total", "$rowAccuracy%"))
            }
            Text(
                text = stringResource(R.string.result_accuracy, "$accuracy%"),
                style = MaterialTheme.typography.bodySmall,
                color = extra.brandStrong,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun TableRow(cells: List<String>, header: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        cells.forEachIndexed { index, cell ->
            Text(
                text = cell,
                style = if (header) {
                    MaterialTheme.typography.labelMedium
                } else {
                    MaterialTheme.typography.bodySmall
                },
                color = if (header) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(if (index == 0) 2f else 1f),
            )
        }
    }
}

@Composable
private fun ReviewCard(item: ResultListItem.QuestionReview, expanded: Boolean, onToggle: () -> Unit) {
    val extra = MaterialTheme.ronanSatExtra
    Card(
        border = BorderStroke(
            1.dp,
            if (item.correct) extra.success else MaterialTheme.colorScheme.error,
        ),
        modifier = Modifier.fillMaxWidth(),
        onClick = onToggle,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (item.correct) Icons.Filled.Check else Icons.Filled.Close,
                    contentDescription = stringResource(
                        if (item.correct) R.string.result_label_correct else R.string.result_label_wrong,
                    ),
                    tint = if (item.correct) extra.success else MaterialTheme.colorScheme.error,
                )
                Text(
                    text = item.question.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.result_your_answer) + ": ${item.userAnswer ?: "—"}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = stringResource(R.string.result_correct_answer) + ": ${item.question.correctAnswer}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = stringResource(R.string.result_explanation),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        text = item.question.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(onClick = onToggle) {
                Text(
                    if (expanded) {
                        stringResource(R.string.common_show_less)
                    } else {
                        stringResource(R.string.common_show_more)
                    },
                )
            }
        }
    }
}
