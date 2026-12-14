package com.ronansat.mobile.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ronansat.mobile.R
import com.ronansat.mobile.domain.PracticeFilter
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Section
import com.ronansat.mobile.ui.common.displayName

/**
 * Practice setup replacing PracticeSetupFragment. The ViewModel owns the single
 * [PracticeSetupUiState] including derived match count and time limit; [PracticeSetupForm]
 * is stateless and hoists every change.
 * Syllabus: Ch5 Basic GUI state hoisting
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
@Composable
fun PracticeSetupScreen(
    viewModel: PracticeSetupViewModel,
    onStartTest: (section: String?, domains: List<String>, difficulty: String?, count: Int, timed: Boolean) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PracticeSetupForm(
        state = uiState,
        onSectionSelected = viewModel::onSectionSelected,
        onToggleDomain = viewModel::toggleDomain,
        onDifficultySelected = viewModel::onDifficultySelected,
        onQuestionCountChanged = viewModel::onQuestionCountChanged,
        onTimedChanged = viewModel::onTimedChanged,
        onStartTest = {
            onStartTest(
                uiState.section?.name,
                uiState.domains.map { it.name },
                uiState.difficulty?.name,
                uiState.questionCount,
                uiState.timed,
            )
        },
    )
}

/**
 * Stateless practice setup form.
 * Syllabus: Ch5 Basic GUI (RadioButton, Checkbox, FilterChip, Slider, Switch)
 */
@Composable
fun PracticeSetupForm(
    state: PracticeSetupUiState,
    onSectionSelected: (Section?) -> Unit,
    onToggleDomain: (Domain) -> Unit,
    onDifficultySelected: (Difficulty?) -> Unit,
    onQuestionCountChanged: (Int) -> Unit,
    onTimedChanged: (Boolean) -> Unit,
    onStartTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(text = stringResource(R.string.practice_setup_title), style = MaterialTheme.typography.headlineLarge)
        Text(
            text = stringResource(R.string.practice_setup_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(text = stringResource(R.string.practice_section), style = MaterialTheme.typography.titleMedium)
        Column {
            SectionOption(
                label = stringResource(R.string.section_both),
                selected = state.section == null,
                onClick = { onSectionSelected(null) },
            )
            SectionOption(
                label = stringResource(R.string.section_reading_writing),
                selected = state.section == Section.READING_WRITING,
                onClick = { onSectionSelected(Section.READING_WRITING) },
            )
            SectionOption(
                label = stringResource(R.string.section_math),
                selected = state.section == Section.MATH,
                onClick = { onSectionSelected(Section.MATH) },
            )
        }

        Text(text = stringResource(R.string.practice_domains), style = MaterialTheme.typography.titleMedium)
        Column {
            state.availableDomains.forEach { domain ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = domain in state.domains,
                        onCheckedChange = { onToggleDomain(domain) },
                    )
                    Text(text = domain.displayName(), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Text(text = stringResource(R.string.practice_difficulty), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.difficulty == null,
                onClick = { onDifficultySelected(null) },
                label = { Text(stringResource(R.string.difficulty_any)) },
            )
            Difficulty.entries.forEach { difficulty ->
                FilterChip(
                    selected = state.difficulty == difficulty,
                    onClick = { onDifficultySelected(difficulty) },
                    label = { Text(difficulty.displayName()) },
                )
            }
        }

        Text(text = stringResource(R.string.practice_question_count), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.practice_count_value, state.questionCount),
            style = MaterialTheme.typography.bodyMedium,
        )
        Slider(
            value = state.questionCount.toFloat(),
            onValueChange = { onQuestionCountChanged(it.toInt()) },
            valueRange = PracticeFilter.MIN_QUESTION_COUNT.toFloat()..PracticeFilter.MAX_QUESTION_COUNT.toFloat(),
            steps = PracticeFilter.MAX_QUESTION_COUNT - PracticeFilter.MIN_QUESTION_COUNT - 1,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.practice_timed), style = MaterialTheme.typography.titleMedium)
            Switch(checked = state.timed, onCheckedChange = onTimedChanged)
        }
        Text(
            text = if (state.timed) {
                stringResource(R.string.practice_time_limit, formatSeconds(state.timeLimitSeconds))
            } else {
                stringResource(R.string.practice_unlimited)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = if (state.canStart) {
                stringResource(R.string.practice_matches, state.matches)
            } else {
                stringResource(R.string.practice_no_match)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onStartTest,
            enabled = state.canStart,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.practice_start))
        }
    }
}

@Composable
private fun SectionOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatSeconds(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
