package com.ronansat.mobile.ui.liveroom

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Owns the MQTT client, keeps the message list for the multi-view-type RecyclerView and posts a
 * background notification for countdowns. The connection is always closed in [onCleared].
 * Syllabus: Ch13 IoT
 * Syllabus: Ch8 UI architecture
 */
class LiveRoomViewModel(private val container: AppContainer) : ViewModel() {

    private val client = container.createLiveRoomClient()
    private val clientScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val messageBuffer = mutableListOf<LiveMessage>()

    private val _items = MutableLiveData<List<LiveMessage>>(emptyList())
    val items: LiveData<List<LiveMessage>> = _items

    private val _status = MutableLiveData<ConnectionState>(ConnectionState.Disconnected)
    val status: LiveData<ConnectionState> = _status

    init {
        clientScope.launch {
            client.state.collect { state -> _status.postValue(state) }
        }
        clientScope.launch {
            client.messages.collect { message ->
                messageBuffer += message
                while (messageBuffer.size > MAX_MESSAGES) messageBuffer.removeAt(0)
                _items.postValue(messageBuffer.toList())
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
