package com.ronansat.mobile.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.ui.common.displayName

/**
 * Home dashboard replacing HomeFragment: greeting, stat tiles, domain rows and quick-start
 * actions. The ViewModel exposes one [HomeUiState]; the layout below only renders it.
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onQuickStart: () -> Unit,
    onCustomPractice: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val app = LocalContext.current.applicationContext as RonanSatApp
    val questions = remember(app) { app.container.questions }
    val domainCounts = remember(questions) { questions.groupingBy { it.domain }.eachCount() }

    HomeContent(
        uiState = uiState,
        domainCounts = domainCounts,
        onQuickStart = onQuickStart,
        onCustomPractice = onCustomPractice,
    )
}

/**
 * Stateless home layout: renders [HomeUiState] plus derived domain counts.
 * Syllabus: Ch5 Basic GUI state hoisting
 */
@Composable
fun HomeContent(
    uiState: HomeUiState,
    domainCounts: Map<Domain, Int>,
    onQuickStart: () -> Unit,
    onCustomPractice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(Modifier.padding(top = 16.dp)) {
                Text(text = uiState.greeting, style = MaterialTheme.typography.headlineLarge)
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                StatTile(
                    value = uiState.stats.testsTaken.toString(),
                    unit = stringResource(R.string.nav_history),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = uiState.stats.bestScore.toString(),
                    unit = stringResource(R.string.result_math_tile),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.home_quick_start_card),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.home_quick_start_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onQuickStart) {
                            Text(stringResource(R.string.home_quick_start_card))
                        }
                        OutlinedButton(onClick = onCustomPractice) {
                            Text(stringResource(R.string.home_custom_practice))
                        }
                    }
                }
            }
        }
        item {
            Text(
                text = stringResource(R.string.home_domains_title),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        items(Domain.entries, key = { it.name }) { domain ->
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                Text(text = domain.displayName(), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = stringResource(R.string.home_domain_count, domainCounts[domain] ?: 0),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatTile(value: String, unit: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(text = value, style = MaterialTheme.typography.displaySmall)
            Text(
                text = unit,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
