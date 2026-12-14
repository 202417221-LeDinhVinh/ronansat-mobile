package com.ronansat.mobile.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ronansat.mobile.R
import com.ronansat.mobile.domain.LoginValidator

/**
 * Local-only sign-in form replacing LoginActivity. The ViewModel owns the single
 * [LoginUiState]; [LoginForm] is stateless and hoists every change back up.
 * Syllabus: Ch5 Basic GUI state hoisting
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoggedIn: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var submitAttempted by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                LoginEvent.NavigateToMain -> onLoggedIn()
            }
        }
    }

    val name = uiState.name
    val email = uiState.email
    val validation = remember(name, email) { LoginValidator.validate(name, email) }
    val showNameError = !validation.isNameValid && (submitAttempted || name.isNotEmpty())
    val showEmailError = !validation.isEmailValid && (submitAttempted || email.isNotEmpty())

    LoginForm(
        state = uiState,
        nameError = if (showNameError) stringResource(R.string.login_name_required) else null,
        emailError = if (showEmailError) stringResource(R.string.login_email_invalid) else null,
        submitEnabled = validation.isValid && !uiState.isSubmitting,
        onNameChanged = viewModel::onNameChanged,
        onEmailChanged = viewModel::onEmailChanged,
        onRememberMeChanged = viewModel::onRememberMeChanged,
        onSubmit = {
            submitAttempted = true
            if (LoginValidator.validate(name, email).isValid) viewModel.submit()
        },
    )
}

/**
 * Stateless sign-in form: every field value and callback is hoisted to the caller.
 * Syllabus: Ch5 Basic GUI state hoisting
 */
@Composable
fun LoginForm(
    state: LoginUiState,
    nameError: String?,
    emailError: String?,
    submitEnabled: Boolean,
    onNameChanged: (String) -> Unit,
    onEmailChanged: (String) -> Unit,
    onRememberMeChanged: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.login_welcome), style = MaterialTheme.typography.headlineLarge)
        Text(
            text = stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = state.name,
            onValueChange = onNameChanged,
            label = { Text(stringResource(R.string.login_name_hint)) },
            isError = nameError != null,
            supportingText = { if (nameError != null) Text(nameError) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.email,
            onValueChange = onEmailChanged,
            label = { Text(stringResource(R.string.login_email_hint)) },
            isError = emailError != null,
            supportingText = { if (emailError != null) Text(emailError) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Checkbox(
                checked = state.rememberMe,
                onCheckedChange = onRememberMeChanged,
            )
            Text(
                text = stringResource(R.string.login_remember_me),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Button(
            onClick = onSubmit,
            enabled = submitEnabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(end = 8.dp),
                    strokeWidth = 2.dp,
                )
            }
            Text(stringResource(R.string.login_submit))
        }
    }
}
