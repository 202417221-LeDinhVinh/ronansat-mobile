package com.ronansat.mobile.ui.liveroom

import androidx.lifecycle.ViewModel
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.mqtt.ConnectionState
import com.ronansat.mobile.mqtt.LiveMessage
import com.ronansat.mobile.mqtt.LiveMessageType
import com.ronansat.mobile.mqtt.LiveRoomNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Owns the MQTT client and folds its status and messages into a single [LiveRoomUiState]. Countdowns
 * still post a background notification when the user allowed it. The connection is always closed in
 * [onCleared].
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 * Syllabus: Ch13 IoT
 * Syllabus: Ch8 UI architecture
 */
class LiveRoomViewModel(private val container: AppContainer) : ViewModel() {

    private val client = container.createLiveRoomClient()
    private val clientScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val messageBuffer = mutableListOf<LiveMessage>()

    private val _uiState = MutableStateFlow(LiveRoomUiState())

    /** Single source of truth for the live room screen. */
    val uiState: StateFlow<LiveRoomUiState> = _uiState.asStateFlow()

    init {
        clientScope.launch {
            client.state.collect { state ->
                _uiState.update { it.copy(status = state) }
            }
        }
        clientScope.launch {
            client.messages.collect { message ->
                messageBuffer += message
                while (messageBuffer.size > MAX_MESSAGES) messageBuffer.removeAt(0)
                val snapshot = messageBuffer.toList()
                _uiState.update { it.copy(messages = snapshot) }
                if (message.type == LiveMessageType.COUNTDOWN && container.session.liveNotifications.first()) {
                    LiveRoomNotifier.post(container.appContext, message)
                }
            }
        }
    }

    fun connect(code: String) {
        clientScope.launch { client.connect(code) }
    }

    fun disconnect() {
        clientScope.launch { client.disconnect() }
    }

    fun publish(text: String) {
        clientScope.launch { client.publish(text) }
    }

    override fun onCleared() {
        client.disconnectNow()
        clientScope.cancel()
        super.onCleared()
    }

    private companion object {
        const val MAX_MESSAGES = 100
    }
}
