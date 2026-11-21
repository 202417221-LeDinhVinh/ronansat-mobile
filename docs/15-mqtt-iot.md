# Chapter 13: IoT with MQTT (Eclipse Paho)

This chapter explains the IoT concepts used here — broker, topic, publish/subscribe, QoS, clean
session and client id — then walks the app's MQTT integration: the `LiveRoomClient` (Paho), the
`LiveMessage` JSON format, `LiveRoomViewModel`, the Live room screen, notifications, and a
step-by-step laptop/device demo guide. The library is Eclipse Paho
`org.eclipse.paho.client.mqttv3:1.2.5` (`gradle/libs.versions.toml:22, 64`) and the broker is
`tcp://broker.hivemq.com:1883` (`app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:145`).

## 1. IoT and MQTT concepts

- **IoT (Internet of Things)** is the idea of small electronic devices — sensors, timers,
  controllers — connected to a network so they can talk to apps, other devices or people. The app
  uses it for the classroom live room: a server somewhere sends announcements and countdowns, and
  the phones of students join and receive them.
- **Broker** is the server in an MQTT network. Everyone connects *to* the broker (in this app:
  `tcp://broker.hivemq.com:1883`); the broker accepts connections, forwards messages and keeps
  state about subscriptions. This app never connects to another device directly — the broker is
  the meeting point.
- **Topic** is the string address messages are routed by, for example `ronansat/live/<roomCode>`
  (`LiveRoomClient.kt:142`). Topics are hierarchical (`/` separates levels) and wildcards exist,
  but the app uses a simple literal topic.
- **Publish / subscribe.** A client *publishes* a message to a topic: the broker stores/forwards
  it. A client *subscribes* to a topic: the broker delivers every matching message to it. The app
  subscribes to `ronansat/live/<roomCode>` and publishes its chat messages to the same topic — see
  section 2 and 4.
- **QoS (Quality of Service)** levels trade latency against reliability: QoS 0 = "at most once"
  (the message is sent once and lost if the network drops), QoS 1 = "at least once", QoS 2 =
  "exactly once". This app uses QoS 0 (`LiveRoomClient.kt:146`), which is fine for a live room:
  a countdown or a chat line that is occasionally missed matters less than never blocking the
  user interface, and the next message will carry the next state.
- **Clean session.** The app sets `isCleanSession = true` (`LiveRoomClient.kt:60`): the broker
  discards any stored state (unacked messages, subscriptions) when the client disconnects, and the
  next connection starts fresh. Paho also keeps the session in memory (`MemoryPersistence`,
  `LiveRoomClient.kt:64`).
- **Client id.** Every connection passes `MqttClient.generateClientId()` — a random id generated
  by Paho per connection (`LiveRoomClient.kt:64`). The broker uses it to tell connections apart.
  There is no "user identity" in the protocol here; identity is just the text in the `sender`
  field of each message.

## 2. LiveRoomClient — the Paho wrapper, method by method

`LiveRoomClient` wraps Eclipse Paho's `MqttAsyncClient`. Paho's callback style (what to do when a
connection is lost, a message arrives...) is bridged into coroutine flows, and all network calls
run on `Dispatchers.IO`. The class doc and fields are at
`app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:33-51`:

- `state: StateFlow<ConnectionState>` (lines 44-45) — the connection state machine
  (`Disconnected`, `Connecting`, `Connected`, `Error(message)`, `LiveRoomClient.kt:26-31`).
- `messages: SharedFlow<LiveMessage>` (lines 47-48) — every received, parsed message.
- `client: MqttAsyncClient?` (line 50) — the current Paho client, null when not connected.
- `roomCode: String` (line 51) — the joined room code, used by `topic()`.

### 2.1 connect(code) — connect and subscribe once the handshake succeeds

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:54-93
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
```

Step by step:

1. **Teardown first.** `disconnectInternal()` disconnects and closes any previous client and resets the
   state to `Disconnected` — connecting twice never stacks two connections.
2. **Store the room code** (trimmed) and publish `ConnectionState.Connecting`.
3. **Connection options.** Clean session on, keep-alive 30 s (`KEEP_ALIVE_SECONDS`, line 147),
   connection timeout 15 s (`CONNECTION_TIMEOUT_SECONDS`, line 148).
4. **Create the client.** `MqttAsyncClient(BROKER_URI, generateClientId(), MemoryPersistence())`
   (line 64): the broker URI, the random client id, and in-memory persistence (nothing survives a
   process restart; combined with a clean session the broker has nothing to remember).
5. **Install the callback.** Paho calls `messageArrived` on a thread when a message arrives: the
   payload bytes are decoded as UTF-8, passed to `LiveMessage.parse` (section 3), and valid messages
   are pushed into the `messages` SharedFlow with `tryEmit`. Malformed payloads parse to null and are
   dropped. `connectionLost` sets `Error("Connection to the live room was lost.")`
   (`R.string.live_error_lost`). `deliveryComplete` is a no-op (fire-and-forget at QoS 0).
6. **Connect.** `mqtt.connect(options, null, actionListener)`: on success the state becomes
   `Connected` and `subscribeInternal(mqtt)` is called; on failure the state becomes
   `Error("Could not connect to the live room.")` (`R.string.live_error_connect`). Exceptions are
   caught and mapped to the same error state.

### 2.2 subscribeInternal(mqtt) — subscribe to the room topic

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:96-107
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
```

The app subscribes to `topic()` with QoS 0. A subscription failure surfaces as
`Error("Could not subscribe to the room.")` (`R.string.live_error_subscribe`).

### 2.3 publish(text) — publish a chat message to the room

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:110-124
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
```

The app always sends CHAT messages from its own device. The sender is the localised string "You"
(`R.string.live_sender_you`), the text is trimmed, and `sentAt` is the current Unix-epoch
millisecond time. If there is no client (not connected) or the text is blank, it silently does
nothing; a publish failure sets `Error("Could not send the message.")`
(`R.string.live_error_publish`).

### 2.4 disconnect / disconnectNow — teardown

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:126-140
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
```

`disconnectInternal()` asks Paho to disconnect, closes the client, drops the reference and sets the
state to `Disconnected`. `disconnectNow()` exists for the non-suspend `ViewModel.onCleared` path
(`LiveRoomViewModel.onCleared`, `LiveRoomViewModel.kt:64-68`).

### 2.5 topic() and the constants

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:142-149
    private fun topic(): String = "ronansat/live/$roomCode"

    private companion object {
        const val BROKER_URI = "tcp://broker.hivemq.com:1883"
        const val QOS = 0
        const val KEEP_ALIVE_SECONDS = 30
        const val CONNECTION_TIMEOUT_SECONDS = 15
    }
```

Everything the app needs is here: the topic for the joined room, the public broker address, the
QoS level, the keep-alive interval (seconds of broker inactivity allowed before the broker closes
the connection) and the connect timeout.

## 3. Message JSON format — LiveMessage

The message format on the wire is the `LiveMessage` data class
(`app/src/main/java/com/ronansat/mobile/mqtt/LiveMessage.kt:23-28`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/mqtt/LiveMessage.kt:23-28
data class LiveMessage(
    val type: LiveMessageType,
    val text: String,
    val sender: String,
    val sentAt: Long,
) {
```

with the three message kinds in `LiveMessageType` (lines 9-17): `ANNOUNCEMENT("announcement")`,
`COUNTDOWN("countdown")` and `CHAT("chat")` — the strings are the wire values, and `fromWire`
maps a string back to the enum.

`toJson()` serialises it with `org.json` (the Android built-in JSON library — no Moshi or Gson here):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/mqtt/LiveMessage.kt:30-35
    fun toJson(): String = JSONObject()
        .put("type", type.wire)
        .put("text", text)
        .put("sender", sender)
        .put("sentAt", sentAt)
        .toString()
```

So an announcement from the app's perspective looks like:

```json
{"type":"announcement","text":"Doors open at 9","sender":"Coach Lee","sentAt":1700000000000}
```

and parsing is the mirror image — `parse(json)` (lines 38-54) returns `null` for anything the app
should not display: malformed JSON, unknown `type` values (only the three above are accepted),
blank `text`, or a missing `sentAt` timestamp. Valid messages become `LiveMessage` objects; the
unit tests in `LiveMessageParserTest` (`app/src/test/java/com/ronansat/mobile/mqtt/LiveMessageParserTest.kt`)
assert this behaviour (e.g. `assertNull(LiveMessage.parse(""))` at line 41).

## 4. LiveRoomViewModel

The ViewModel owns one client, a UI message list and a SupervisorJob scope; it pushes client state
and messages into LiveData for the screen:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomViewModel.kt:36-50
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
```

Reading it:

- The client is created via `container.createLiveRoomClient()` (line 26, `AppContainer`,
  `app/src/main/java/com/ronansat/mobile/RonanSatApp.kt:64`), and its state/messages are collected
  on `clientScope = SupervisorJob() + Dispatchers.IO` (line 27) — a failure of one collector does
  not cancel the other.
- **Message buffer:** every received message is appended, and the oldest messages are dropped when
  the buffer exceeds `MAX_MESSAGES = 100` (lines 43, 71) — the UI keeps a recent history, not a
  log of every message ever.
- **Notifications:** when a message arrives and it is a `COUNTDOWN` and the stored preference
  `session.liveNotifications` is true (default `true`, `app/src/main/java/com/ronansat/mobile/data/local/SessionStore.kt:57`),
  `LiveRoomNotifier.post(...)` is called (lines 45-47).
- Public actions: `connect(code)`, `disconnect()` and `publish(text)` delegate to the client on the
  same scope (lines 52-62); `onCleared()` calls `client.disconnectNow()` and cancels the scope
  (lines 64-68).

## 5. Live room screen and the multi-type message list

### 5.1 The screen

`LiveRoomFragment` (`app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomFragment.kt`) shows:

- A room-code text field (`roomInput`, `app/src/main/res/layout/fragment_live_room.xml:22-33`),
  pre-filled with the default room code `demo` (`R.string.live_room_default`, `LiveRoomFragment.kt:46`,
  `app/src/main/res/values/strings.xml:250`).
- Connect and Disconnect buttons (layout lines 35-57; handlers at `LiveRoomFragment.kt:54-63`). An
  empty room code shows an inline error instead of connecting (`R.string.live_room_join_error`).
- A status chip driven by the connection state (`statusChip`, layout lines 59-65; the text is
  built in `LiveRoomFragment.statusText`, lines 73-78, using `live_state_disconnected`,
  `live_state_connecting`, `live_state_connected`, `live_state_error`, `strings.xml:237-240`).
- The message list (`messageList`, layout lines 67-73) with `LiveMessageAdapter`.
- A message input with a send button (layout lines 75-103; handlers at `LiveRoomFragment.kt:64-70`).

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomFragment.kt:43-71
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        b.roomInput.setText(R.string.live_room_default)

        val adapter = LiveMessageAdapter()
        b.messageList.layoutManager = LinearLayoutManager(requireContext())
        b.messageList.adapter = adapter
        viewModel.items.observe(viewLifecycleOwner) { messages -> adapter.submitList(messages) }
        viewModel.status.observe(viewLifecycleOwner) { state -> b.statusChip.text = statusText(state) }

        b.connectButton.setOnClickListener {
            val code = b.roomInput.text?.toString()?.trim().orEmpty()
            if (code.isEmpty()) {
                b.roomInput.error = getString(R.string.live_room_join_error)
            } else {
                b.roomInput.error = null
                viewModel.connect(code)
            }
        }
        b.disconnectButton.setOnClickListener { viewModel.disconnect() }
        b.sendButton.setOnClickListener {
            val text = b.messageInput.text?.toString().orEmpty()
            if (text.isNotBlank()) {
                viewModel.publish(text)
                b.messageInput.text?.clear()
            }
        }
    }
```

### 5.2 Multi-type message list — LiveMessageAdapter

`LiveMessageAdapter` is a `ListAdapter` with **three view types** (`LiveMessageAdapter.kt:18-35`):
announcement, countdown and chat. The three layouts are `item_live_announcement.xml` (a muted
card with sender + text), `item_live_countdown.xml` (an icon + "X min remaining" + sender) and
`item_live_chat.xml` (a right-aligned bubble with sender + text).

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveMessageAdapter.kt:18-35
    override fun getItemViewType(position: Int): Int = when (getItem(position).type) {
        LiveMessageType.ANNOUNCEMENT -> 0
        LiveMessageType.COUNTDOWN -> 1
        LiveMessageType.CHAT -> 2
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val layout = when (viewType) {
            0 -> R.layout.item_live_announcement
            1 -> R.layout.item_live_countdown
            else -> R.layout.item_live_chat
        }
        return Holder(LayoutInflater.from(parent.context).inflate(layout, parent, false))
    }
```

What each type looks like when bound (`LiveMessageAdapter.kt:37-59`):

- **Announcement:** `announcementSender` shows `From <sender>` (`R.string.live_announcement_sender`)
  and `announcementText` the message text (lines 42-46).
- **Countdown:** `countdownText` parses the text as an integer minutes value and shows
  `<n> min remaining` (`R.string.live_countdown_minutes`); if it is not a number, the raw text is
  shown (lines 47-53). `countdownSender` shows who sent it.
- **Chat:** `chatSender` is the sender name, and `chatText` is the text inside the chat bubble
  (lines 54-57); blank senders are replaced by "Unknown" (`R.string.live_sender_unknown`,
  `LiveMessageAdapter.kt:40`).

Diffing uses the full message tuple (`LiveMessageAdapter.kt:61-67`): the same message is "the
same item" when `sentAt`, `text`, `sender` and `type` are equal, so live updates re-draw in place
instead of inserting duplicates.

## 6. Notifications (LiveRoomNotifier)

Countdowns are the only messages that warrant a background notification, and only when the student
is not looking at the app. `LiveRoomNotifier.post` (`app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomNotifier.kt:28-51`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomNotifier.kt:28-51
    fun post(context: Context, message: LiveMessage) {
        if (AppForegroundTracker.isForeground.value) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        createChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_IMMUTABLE else 0
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, flags)
        val notification = NotificationCompat.Builder(context, context.getString(R.string.live_notification_channel))
            .setSmallIcon(R.drawable.ic_live)
            .setContentTitle(context.getString(R.string.live_notification_title))
            .setContentText(message.text)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }
```

Guards in order: skip if the app is in the foreground (`AppForegroundTracker.isForeground`,
tracked by activity callbacks in `app/src/main/java/com/ronansat/mobile/util/AppForegroundTracker.kt`);
skip on API 33+ when `POST_NOTIFICATIONS` is not granted; skip when the system has notifications
for the app disabled. Then the notification channel is ensured, a `PendingIntent` opens
`MainActivity` (new task, clear top), and the notification is posted with id `4301`: small icon
`ic_live`, title "Live room countdown" (`R.string.live_notification_title`), content text = the
countdown text (e.g. "15"), auto-cancel true. The strings used are `live_notification_title`
and `live_notification_channel` (`app/src/main/res/values/strings.xml:246-247`).

`createChannel` (lines 53-62) creates the channel on Android 8+: id/name from
`R.string.live_notification_channel` / `live_notification_channel_name` ("Live room",
`strings.xml:247-248`) with `IMPORTANCE_DEFAULT`. The channel is user-visible in the system
settings under "Live room", where the user can disable it again.

## 7. Step-by-step demo guide: send messages with mosquitto_pub

### 7.1 Installing mosquitto (Windows)

The laptop needs an MQTT 3.1.1 client:

- With Chocolatey: `choco install mosquitto`
- Or download the Mosquitto installer/zip from `mosquitto.org` (the Eclipse Mosquitto project
  publishes Windows binaries) and run it; `mosquitto_pub.exe` ends up in the Mosquitto program
  directory, which `choco` puts on the `PATH`.

To also *observe* what the broker receives, `mosquitto_sub` is installed together with mosquitto.

### 7.2 The exact commands

All of these publish to the same topic the app listens on — `ronansat/live/<roomCode>` — using the
`mosquitto_pub` arguments (`-h` host, `-p` port 1883, `-t` topic, `-m` message) with the exact JSON
format that `LiveMessage.toJson()` produces (`LiveMessage.kt:30-35`). `sentAt` is the Unix epoch in
milliseconds (e.g. `1700000000000`); messages without a valid type or without `sentAt` are ignored
by the app (`LiveMessage.parse` returns null, `LiveMessage.kt:38-54`).

Announcement (what the app shows as an announcement card):

```
mosquitto_pub -h broker.hivemq.com -p 1883 -t ronansat/live/demo -m "{\"type\":\"announcement\",\"text\":\"Doors open at 9\",\"sender\":\"Coach Lee\",\"sentAt\":1700000000000}"
```

Countdown (what the app shows as a countdown card; note `text` must be an integer number of
minutes, e.g. `15`, because `LiveMessageAdapter` parses it with `toIntOrNull()`):

```
mosquitto_pub -h broker.hivemq.com -p 1883 -t ronansat/live/demo -m "{\"type\":\"countdown\",\"text\":\"15\",\"sender\":\"timer\",\"sentAt\":1700000000000}"
```

Chat from a laptop (e.g. a teacher typing answers that students can see):

```
mosquitto_pub -h broker.hivemq.com -p 1883 -t ronansat/live/demo -m "{\"type\":\"chat\",\"text\":\"Ready?\",\"sender\":\"Sam\",\"sentAt\":1700000000000}"
```

The app itself publishes chat the same way: `LiveRoomClient.publish(text)` builds a
`LiveMessage(type = CHAT, text = trimmed text, sender = "You", sentAt = now)` and calls
`active.publish(topic(), MqttMessage(message.toJson().toByteArray(Charsets.UTF_8)))`
(`LiveRoomClient.kt:110-124`).

### 7.3 Alternative: HiveMQ web client

To try the same topic without installing anything: open the HiveMQ Web Client (M2.0), connect to
`broker.hivemq.com`, subscribe to `ronansat/live/demo`, and use the publish tab with the same JSON
messages as above.

### 7.4 What appears in the app

- **Status chip**: "Connected" (`live_state_connected`, `strings.xml:239`).
- **Announcement card**: muted card with `From Coach Lee` above `Doors open at 9`
  (`LiveMessageAdapter.kt:42-46`, `app/src/main/res/layout/item_live_announcement.xml`).
- **Countdown card**: a timer icon, then `15 min remaining` (`R.string.live_countdown_minutes`)
  and From timer (`LiveMessageAdapter.kt:47-52`).
- **Chat bubble**: right-aligned, `Sam` above the text `Ready?` (`LiveMessageAdapter.kt:54-57`,
  `app/src/main/res/layout/item_live_chat.xml`).
- **Background notification** (app closed or another activity on top, notifications enabled, and
permission granted): notification with title "Live room countdown" and the countdown text as its body
(e.g. "15") (`LiveRoomNotifier.kt:43-50`, `strings.xml:246-249`).

### 7.5 Verifying from the broker side

`mosquitto_sub -h broker.hivemq.com -p 1883 -t ronansat/live/# -v` on a second laptop shows the raw
JSON messages as they are published — the easiest way to see the wire format while the app is
open: `{"type":"countdown","text":"15","sender":"timer","sentAt":1700000000000}` etc.

## 8. GPIO (13.1) and UART (13.2): not implemented, and why

**Not implemented in this app.** There is no GPIO or UART code anywhere in the repository —
`LiveRoomClient` only speaks MQTT, and no Android GPIO/UART APIs are used. (The syllabus lists
them as chapters; the app's manifest only requests the three permissions above, none of which are
GPIO/UART related.)

**Why they are not there:** the syllabus numbers are about concepts (13.1 GPIO, 13.2 UART), but
implementing them on a phone requires hardware that the app does not have access to:

- GPIO pins need Android Things (deprecated for new deployments) or a USB/Bluetooth serial
  adapter that exposes the pins. A standard phone cannot toggle pins.
- UART is a physical two-wire serial protocol that needs the same kind of adapter, plus kernel
  drivers for the serial devices.

`README.md:130-137` states this directly: "GPIO and UART are **not** available on standard Android
phones... an ESP32 board drives the classroom timer's GPIO pins and runs a small MQTT client over
Wi-Fi. The Android app joins the same topic, `ronansat/live/<roomCode>`."

### 8.1 How an ESP32 timer publishes to the same topic

The idea in practice: an ESP32 (or similar Wi-Fi microcontroller, e.g. ESP32-C3) programmed with a
small MQTT client — for example Arduino with the PubSubClient library, or MicroPython using the
`mqtt` module — connects to the same public broker,
`tcp://broker.hivemq.com:1883`, and publishes a countdown message to `ronansat/live/<roomCode>`:

```json
{"type":"countdown","text":"15","sender":"timer","sentAt":1700000000000}
```

Because the ESP32 publishes to the same topic the app subscribes to (section 2), the app receives
the countdown exactly like one from another phone or laptop — no app changes needed. The ESP32
code path is the producer; the Android app is the subscriber; the broker is the plumbing. A
symmetric ESP32 could also publish announcements (`{"type":"announcement",...}`) to start the
lesson — or simply use a laptop or the HiveMQ web client as the producer, as in section 7.

## 9. How to demo this (Ch13)

On a phone (or emulator):

1. Open the drawer and tap **Live room** (`R.string.menu_live_room`, `strings.xml:28`). The screen
   shows the room code field pre-filled with `demo` (`LiveRoomFragment.kt:46`).
2. Tap **Connect**: the status chip changes to "Connecting" then "Connected"
   (`LiveRoomFragment.kt:73-76`). If it fails: "Could not connect to the live room."
   (`strings.xml:253`).
3. From a laptop with MQTT tools: run the `mosquitto_pub` commands in section 7.2 against
   `ronansat/live/demo`.
4. In the app you see the announcement card, the countdown card, and chat bubbles appear in
   order, as described in section 7.4.
5. Turn the app to the background with a countdown published and notifications enabled in
   Settings: the phone shows the "Live room countdown" notification (`LiveRoomNotifier.kt:43-50`).
6. In Logcat (debug or release), watch for nothing special — Paho logs through its own Java
   callbacks; the app's own visible feedback is the status chip and the message list
   (`LiveRoomFragment.kt:51-52`).
7. Leave the app: the **Disconnect** button sets the status to "Disconnected" and closes the
   connection (`LiveRoomClient.disconnectInternal`, `LiveRoomClient.kt:131-140`).

## 10. Questions the lecturer may ask (Ch13)

1. **Q: What is the difference between the broker and a client?**
   A: The broker is the server that accepts connections and forwards messages (here:
   `tcp://broker.hivemq.com:1883`, `LiveRoomClient.kt:145`). A client connects to the broker: the
   app connects with `MqttAsyncClient` (`LiveRoomClient.kt:64`); a laptop runs `mosquitto_pub`.
2. **Q: What is a topic, and how does the app use it?**
   A: A topic is the address a message is routed to, e.g. `ronansat/live/demo`
   (`LiveRoomClient.kt:142`). The app subscribes to it after connecting and publishes its chat
   messages to it.
3. **Q: When is publish and when is subscribe?**
   A: The app *subscribes* once at connect time, after the handshake succeeds
   (`LiveRoomClient.kt:80-82` → `subscribeInternal`, lines 96-107). It *publishes* only when the
   user sends a chat message (`LiveRoomClient.publish`, lines 110-124). Announcements and
   countdowns are received, not sent, by the phone.
4. **Q: Why QoS 0?**
   A: It is fire-and-forget: the message is sent once (`LiveRoomClient.kt:146`). For a live room,
   a missing countdown line is harmless, and at QoS 0 there is no delivery handshake to slow the
   user interface down (the publishes are asynchronous on `ioDispatcher` anyway).
5. **Q: What is a clean session, and why did the app enable it?**
   A: With `isCleanSession = true` (`LiveRoomClient.kt:60`) the broker forgets all session state
   on disconnect: no redelivery of old messages, and a fresh join gives a clean stream of
   messages published after the join.
6. **Q: Where is the client id used?**
   A: The app generates one random id per connection with `MqttClient.generateClientId()`
   (`LiveRoomClient.kt:64`); the broker uses it to distinguish connections. The user-visible
   identity ("Who sent this message?") is the `sender` field of the JSON message, not the MQTT
   client id — the app sends `live_sender_you` ("You") for chat it publishes
   (`LiveRoomClient.kt:116`).
7. **Q: What does the `sentAt` field do?**
   A: It is a Unix-epoch-milliseconds timestamp of when the message was published
   (`LiveRoomClient.kt:117`). The app uses it as the DiffUtil key for the list
   (`LiveMessageAdapter.kt:61-64`) and it is required by `LiveMessage.parse`
   (`LiveMessage.kt:44`) — messages without it are dropped.
8. **Q: How does the app decide to show a notification?**
   A: `LiveRoomViewModel` posts when a message is a `COUNTDOWN` and the stored preference
   `liveNotifications` is true (`LiveRoomViewModel.kt:45-47`; default true,
   `SessionStore.kt:57`); `LiveRoomNotifier.post` then applies three guards: app foreground,
   `POST_NOTIFICATIONS` granted, system notifications enabled (`LiveRoomNotifier.kt:29-34`).
9. **Q: What happens when the Wi-Fi drops?**
   A: Paho reports `connectionLost`; the client sets `ConnectionState.Error("Connection to the
   live room was lost.")` (`LiveRoomClient.kt:66-68`); the status chip shows the error text; when
   connectivity returns, the app can call `connect(code)` again.
10. **Q: Why can't GPIO be used here?**
    A: Because standard Android phones do not expose GPIO pins — the hardware requires Android
    Things or an adapter (`README.md:130-137`). The docs say "explain clearly they are not
    implemented because they need hardware/Android Things": GPIO needs a pin-exposing device, UART
    needs a serial-adapter host.

## 11. Key takeaways

- MQTT is publish/subscribe over a broker: the app subscribes to `ronansat/live/<roomCode>` and
  publishes chat to the same topic.
- Eclipse Paho is the client library (`org.eclipse.paho.client.mqttv3:1.2.5`);
  `LiveRoomClient` wraps `MqttAsyncClient` with clean session, random client id, keep-alive 30 s,
  connection timeout 15 s, QoS 0.
- Every received payload is parsed by `LiveMessage.parse` into a `LiveMessage` (type, text, sender,
  sentAt in Unix milliseconds); invalid payloads are silently dropped.
- Connection state flows: `Disconnected → Connecting → Connected` (or `Error(...)`), surfaced as a
  status chip; messages flow through a `SharedFlow` (buffer capacity 64); the ViewModel keeps the most recent 100 messages in a list before posting them to LiveData.
- The Live room screen has a three-type list: announcements, countdowns ("N min remaining") and
  chat bubbles; only countdowns raise background notifications, and only when notifications are
  enabled and the permission is granted.
- GPIO/UART are not implemented — they need hardware/Android Things (README.md Ch13 notes); an
  ESP32-style MCU publishes countdowns/announcements to the same topic instead.
- The broker is the public HiveMQ broker; for privacy experiments use your own broker, since the
  URI is hardcoded (`LiveRoomClient.kt:145`).
