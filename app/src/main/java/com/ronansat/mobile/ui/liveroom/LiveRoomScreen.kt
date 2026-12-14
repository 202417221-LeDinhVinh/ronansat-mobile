package com.ronansat.mobile.ui.liveroom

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ronansat.mobile.R
import com.ronansat.mobile.mqtt.ConnectionState
import com.ronansat.mobile.mqtt.LiveMessage
import com.ronansat.mobile.mqtt.LiveMessageType

/**
 * Live room replacing LiveRoomFragment: join a room topic, receive announcements and
 * countdowns, publish chat, driven by one [LiveRoomUiState].
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch13 IoT (MQTT)
 */
@Composable
fun LiveRoomScreen(viewModel: LiveRoomViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var roomCode by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var roomError by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.live_room_title), style = MaterialTheme.typography.headlineLarge)
        Text(
            text = stringResource(R.string.live_room_explainer),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = roomCode,
            onValueChange = { roomCode = it; roomError = false },
            label = { Text(stringResource(R.string.live_room_room_hint)) },
            isError = roomError,
            supportingText = {
                if (roomError) Text(stringResource(R.string.live_room_join_error))
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (roomCode.isBlank()) {
                    roomError = true
                } else {
                    viewModel.connect(roomCode)
                }
            }) {
                Text(stringResource(R.string.live_connect))
            }
            OutlinedButton(onClick = viewModel::disconnect) {
                Text(stringResource(R.string.live_disconnect))
            }
            FilterChip(
                selected = uiState.status is ConnectionState.Connected,
                onClick = {},
                label = { Text(statusText(uiState.status)) },
            )
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            items(uiState.messages, key = { it.sentAt }) { liveMessage ->
                LiveMessageCard(message = liveMessage)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text(stringResource(R.string.live_message_hint)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = {
                if (message.isNotBlank()) {
                    viewModel.publish(message)
                    message = ""
                }
            }) {
                Text(stringResource(R.string.live_send))
            }
        }
    }
}

@Composable
private fun statusText(status: ConnectionState): String = when (status) {
    ConnectionState.Disconnected -> stringResource(R.string.live_state_disconnected)
    ConnectionState.Connecting -> stringResource(R.string.live_state_connecting)
    ConnectionState.Connected -> stringResource(R.string.live_state_connected)
    is ConnectionState.Error -> stringResource(R.string.live_state_error, status.message)
}

@Composable
private fun LiveMessageCard(message: LiveMessage) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.live_announcement_sender, message.sender),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = when (message.type) {
                    LiveMessageType.COUNTDOWN -> message.text.toIntOrNull()?.let {
                        stringResource(R.string.live_countdown_minutes, it)
                    } ?: message.text
                    LiveMessageType.ANNOUNCEMENT,
                    LiveMessageType.CHAT,
                    -> message.text
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
