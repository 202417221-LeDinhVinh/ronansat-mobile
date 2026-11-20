package com.ronansat.mobile.mqtt

import android.content.Context
import com.ronansat.mobile.R
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallback
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttException
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

/** Connection states exposed to the live room UI. Syllabus: Ch13 IoT */
sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data object Connecting : ConnectionState()
    data object Connected : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}

/**
 * Wraps Eclipse Paho's async client: clean session, in-memory persistence, a random client id and
 * a single `ronansat/live/<roomCode>` topic. Paho callbacks are bridged into coroutine flows and
 * every network call runs on [ioDispatcher].
 * Syllabus: Ch13 IoT
 */
class LiveRoomClient(
    private val appContext: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<LiveMessage>(extraBufferCapacity = 64)
    val messages: SharedFlow<LiveMessage> = _messages.asSharedFlow()

    private var client: MqttAsyncClient? = null
    private var roomCode: String = ""

    /** Connects to the broker and subscribes to the room once the handshake succeeds. */
    suspend fun connect(code: String) = withContext(ioDispatcher) {
        disconnectInternal()
        roomCode = code.trim()
        _state.value = ConnectionState.Connecting
        try {
            val options = MqttConnectOptions().apply {
                isCleanSession = true
                keepAliveInterval = KEEP_ALIVE_SECONDS
                connectionTimeout = CONNECTION_TIMEOUT_SECONDS
            }
            val mqtt = MqttAsyncClient(BROKER_URI, MqttClient.generateClientId(), MemoryPersistence())
            mqtt.setCallback(object : MqttCallback {
                override fun connectionLost(cause: Throwable?) {
                    _state.value = ConnectionState.Error(appContext.getString(R.string.live_error_lost))
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    val payload = message?.payload?.toString(Charsets.UTF_8).orEmpty()
                    LiveMessage.parse(payload)?.let { _messages.tryEmit(it) }
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
            })
            client = mqtt
            mqtt.connect(options, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    _state.value = ConnectionState.Connected
                    subscribeInternal(mqtt)
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    _state.value = ConnectionState.Error(appContext.getString(R.string.live_error_connect))
                }
            })
        } catch (_: MqttException) {
            _state.value = ConnectionState.Error(appContext.getString(R.string.live_error_connect))
        } catch (_: Exception) {
            _state.value = ConnectionState.Error(appContext.getString(R.string.live_error_connect))
        }
    }

    /** Subscribes to the room topic. Syllabus: Ch13 IoT */
    private fun subscribeInternal(mqtt: MqttAsyncClient) {
        try {
            mqtt.subscribe(topic(), QOS, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) = Unit
                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    _state.value = ConnectionState.Error(appContext.getString(R.string.live_error_subscribe))
                }
            })
        } catch (_: MqttException) {
            _state.value = ConnectionState.Error(appContext.getString(R.string.live_error_subscribe))
        }
    }

    /** Publishes a chat message to the room. Syllabus: Ch13 IoT */
    suspend fun publish(text: String) = withContext(ioDispatcher) {
        val active = client ?: return@withContext
        if (text.isBlank()) return@withContext
        val message = LiveMessage(
            type = LiveMessageType.CHAT,
            text = text.trim(),
            sender = appContext.getString(R.string.live_sender_you),
            sentAt = System.currentTimeMillis(),
        )
        try {
            active.publish(topic(), MqttMessage(message.toJson().toByteArray(Charsets.UTF_8)))
        } catch (_: MqttException) {
            _state.value = ConnectionState.Error(appContext.getString(R.string.live_error_publish))
        }
    }

    suspend fun disconnect() = withContext(ioDispatcher) { disconnectInternal() }

    /** Non-suspend teardown used from ViewModel.onCleared. */
    fun disconnectNow() = disconnectInternal()

    private fun disconnectInternal() {
        try {
            client?.disconnect()
            client?.close()
        } catch (_: Exception) {
            Unit
        }
        client = null
        _state.value = ConnectionState.Disconnected
    }

    private fun topic(): String = "ronansat/live/$roomCode"

    private companion object {
        const val BROKER_URI = "tcp://broker.hivemq.com:1883"
        const val QOS = 0
        const val KEEP_ALIVE_SECONDS = 30
        const val CONNECTION_TIMEOUT_SECONDS = 15
    }
}
