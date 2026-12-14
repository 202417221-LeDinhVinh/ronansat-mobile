package com.ronansat.mobile.ui.nativelab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.data.local.db.AttemptEntity
import com.ronansat.mobile.nativelib.NativeScore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Native lab replacing NativeLabFragment: benchmarks the JNI implementation against the Kotlin
 * reference on the student's real past attempt totals, rendered as a Column of Rows.
 * Syllabus: Ch5 TableLayout mapping to Column of Rows
 * Syllabus: Ch12 NDK/JNI
 */
@Composable
fun NativeLabScreen() {
    val app = LocalContext.current.applicationContext as RonanSatApp
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<BenchmarkRow>>(emptyList()) }
    var hello by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    val meanLabel = stringResource(R.string.native_lab_row_mean)
    val stdDevLabel = stringResource(R.string.native_lab_row_std_dev)
    val unavailableLabel = stringResource(R.string.native_lab_c_unavailable)
    val naLabel = stringResource(R.string.native_lab_na)
    val attemptFormat = LocalContext.current.getString(R.string.native_lab_attempt)

    suspend fun refresh() {
        loading = true
        val attempts = withContext(app.container.ioDispatcher) {
            app.container.attemptRepository.observeAll().first()
        }
        hello = if (NativeScore.isAvailable) NativeScore.helloFromC() else NativeScore.helloFromKotlin()
        rows = withContext(Dispatchers.Default) {
            computeRows(attempts, meanLabel, stdDevLabel, unavailableLabel, naLabel, attemptFormat)
        }
        loading = false
    }

    LaunchedEffect(app) { refresh() }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.native_lab_title), style = MaterialTheme.typography.headlineLarge)
        Text(text = hello, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = stringResource(R.string.native_lab_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                BenchmarkTableRow(
                    cells = listOf(
                        stringResource(R.string.native_lab_col_metric),
                        stringResource(R.string.native_lab_col_c),
                        stringResource(R.string.native_lab_col_kotlin),
                    ),
                    header = true,
                )
                rows.forEach { row ->
                    BenchmarkTableRow(cells = listOf(row.label, row.c, row.kotlin))
                }
                if (rows.isEmpty() && !loading) {
                    Text(
                        text = stringResource(R.string.native_lab_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Button(onClick = { scope.launch { refresh() } }) {
            Text(stringResource(R.string.native_lab_run))
        }
    }
}

private data class BenchmarkRow(val label: String, val c: String, val kotlin: String)

private fun computeRows(
    attempts: List<AttemptEntity>,
    meanLabel: String,
    stdDevLabel: String,
    unavailableLabel: String,
    naLabel: String,
    attemptFormat: String,
): List<BenchmarkRow> {
    val available = NativeScore.isAvailable
    fun format(value: Double): String = if (value.isNaN()) naLabel else "%.1f".format(value)
    val rows = mutableListOf<BenchmarkRow>()
    val values = if (attempts.isEmpty()) intArrayOf(0) else attempts.map { it.total }.toIntArray()
    val statsC = if (available) NativeScore.meanAndStdDev(values) else doubleArrayOf(Double.NaN, Double.NaN)
    val statsK = NativeScore.meanAndStdDevKotlin(values)
    rows += BenchmarkRow(meanLabel, if (available) format(statsC[0]) else unavailableLabel, format(statsK[0]))
    rows += BenchmarkRow(stdDevLabel, if (available) format(statsC[1]) else unavailableLabel, format(statsK[1]))
    attempts.forEachIndexed { index, attempt ->
        rows += BenchmarkRow(
            label = attemptFormat.format(index + 1),
            c = if (available) {
                NativeScore.scaleSection(attempt.correctCount, attempt.totalCount).toString()
            } else {
                unavailableLabel
            },
            kotlin = NativeScore.scaleSectionKotlin(attempt.correctCount, attempt.totalCount).toString(),
        )
    }
    return rows
}

@Composable
private fun BenchmarkTableRow(cells: List<String>, header: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        cells.forEachIndexed { index, cell ->
            Text(
                text = cell,
                style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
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
