package com.ronansat.mobile.ui.test

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.ui.navigation.LocalSnackbarHost
import com.ronansat.mobile.ui.theme.RonanSatReadingStyle

/**
 * Timed test replacing TestFragment. Owns the countdown through [TestTimer] attached to the
 * host lifecycle, confirms leaving via [BackHandler], and navigates exactly once through
 * [TestEvent] collected in [LaunchedEffect].
 * Syllabus: Ch5 Basic GUI (RadioButton, TextField, grid navigator)
 * Syllabus: Ch6 Navigation (BackHandler leave confirmation)
 * Syllabus: Ch7 Lifecycles (DefaultLifecycleObserver timer) and UDF with StateFlow
 * Syllabus: Ch8 Coil AsyncImage
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestScreen(
    viewModel: TestViewModel,
    onFinished: (attemptId: Long) -> Unit,
    onLeave: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val app = LocalContext.current.applicationContext as RonanSatApp
    val showTimer by app.container.session.showTimer.collectAsStateWithLifecycle(initialValue = true)
    var showLeaveDialog by rememberSaveable { mutableStateOf(false) }
    var showSubmitDialog by rememberSaveable { mutableStateOf(false) }
    var showNavigator by rememberSaveable { mutableStateOf(false) }
    var timerFinished by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is TestEvent.NavigateToResult -> onFinished(event.attemptId)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val timer = remember(uiState.questions) {
        TestTimer(
            totalSeconds = com.ronansat.mobile.domain.PracticeFilter.timeLimitSeconds(uiState.questions),
            onTick = viewModel::onTimerTick,
            initialSeconds = uiState.remainingSeconds,
            onFinish = {
                if (!timerFinished) {
                    timerFinished = true
                    viewModel.finish()
                }
            },
        )
    }
    DisposableEffect(lifecycleOwner, timer) {
        lifecycleOwner.lifecycle.addObserver(timer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(timer) }
    }

    BackHandler(enabled = true) { showLeaveDialog = true }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text(stringResource(R.string.test_leave_title)) },
            text = { Text(stringResource(R.string.test_leave_message)) },
            confirmButton = {
                TextButton(onClick = { showLeaveDialog = false; onLeave() }) {
                    Text(stringResource(R.string.common_leave))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text(stringResource(R.string.common_stay))
                }
            },
        )
    }

    if (showSubmitDialog) {
        val unanswered = uiState.questions.count { it.id !in uiState.answers }
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text(stringResource(R.string.test_submit_title)) },
            text = {
                Text(
                    if (unanswered == 0) {
                        stringResource(R.string.test_submit_all_answered)
                    } else {
                        stringResource(R.string.test_submit_message, unanswered)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { showSubmitDialog = false; viewModel.finish() }) {
                    Text(stringResource(R.string.test_finish))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showNavigator) {
        ModalBottomSheet(onDismissRequest = { showNavigator = false }) {
            QuestionNavigator(
                state = uiState,
                onSelect = { index -> viewModel.setCurrentIndex(index); showNavigator = false },
            )
        }
    }

    val question = uiState.currentQuestion
    if (question == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LinearProgressIndicator()
        }
        return
    }
    TestContent(
        state = uiState,
        question = question,
        showTimer = showTimer == true && uiState.remainingSeconds > 0,
        onSelectChoice = viewModel::selectChoice,
        onStudentResponseChanged = viewModel::setStudentResponse,
        onToggleFlag = viewModel::toggleFlag,
        onPrevious = viewModel::previous,
        onNext = viewModel::next,
        onOpenNavigator = { showNavigator = true },
        onSubmit = { showSubmitDialog = true },
    )
}

/**
 * Stateless test layout: renders one [Question] from [TestUiState] and hoists every event.
 * Syllabus: Ch5 Basic GUI state hoisting
 */
@Composable
fun TestContent(
    state: TestUiState,
    question: Question,
    showTimer: Boolean,
    onSelectChoice: (String) -> Unit,
    onStudentResponseChanged: (String) -> Unit,
    onToggleFlag: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenNavigator: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(
                    R.string.test_question_of,
                    state.currentIndex + 1,
                    state.questions.size,
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            if (showTimer) {
                val minutes = state.remainingSeconds / 60
                val seconds = state.remainingSeconds % 60
                Text(
                    text = "%d:%02d".format(minutes, seconds),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.remainingSeconds < 60) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
        if (question.passage != null) {
            Card {
                Text(
                    text = question.passage,
                    style = RonanSatReadingStyle,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        Text(text = question.prompt, style = RonanSatReadingStyle)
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
        if (question.type == QuestionType.MULTIPLE_CHOICE) {
            question.choices.orEmpty().forEach { choice ->
                val selected = state.answers[question.id] == choice.label
                Card(
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    ),
                    modifier = Modifier.fillMaxWidth().clickable { onSelectChoice(choice.label) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = choice.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                        Text(
                            text = choice.text,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = state.studentResponse,
                onValueChange = onStudentResponseChanged,
                label = { Text(stringResource(R.string.test_numeric_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = question.id in state.flags,
                onClick = onToggleFlag,
                label = {
                    Text(
                        if (question.id in state.flags) {
                            stringResource(R.string.test_marked)
                        } else {
                            stringResource(R.string.test_mark_review)
                        },
                    )
                },
            )
            OutlinedButton(onClick = onOpenNavigator) {
                Text(stringResource(R.string.test_grid_navigator))
            }
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(onClick = onPrevious, enabled = state.currentIndex > 0) {
                Text(stringResource(R.string.test_previous))
            }
            if (state.isLastQuestion) {
                Button(onClick = onSubmit, enabled = !state.isSubmitting) {
                    Text(stringResource(R.string.test_finish))
                }
            } else {
                Button(onClick = onNext) {
                    Text(stringResource(R.string.test_next))
                }
            }
        }
    }
}

/**
 * Test question navigator grid replacing GridLayoutManager + SpanSizeLookup.
 * Syllabus: Ch6 LazyVerticalGrid
 */
@Composable
fun QuestionNavigator(
    state: TestUiState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().padding(16.dp),
    ) {
        items(state.questions.size, key = { index -> state.questions[index].id }) { index ->
            val q = state.questions[index]
            val answered = q.id in state.answers
            val current = index == state.currentIndex
            val flagged = q.id in state.flags
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        current -> MaterialTheme.colorScheme.primary
                        answered -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surface
                    },
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.clickable { onSelect(index) },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                ) {
                    Text(
                        text = "${index + 1}${if (flagged) " •" else ""}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (current) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}
