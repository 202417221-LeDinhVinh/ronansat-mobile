# Chapter 11: Networking

This chapter explains how this app talks to the network: the Android permission model (normal and
runtime), the connectivity monitor and the offline banner, the Retrofit/Moshi/OkHttp stack, the
offline-first question sync, Coil image loading and the full-screen image dialog. Everything below
is grounded in the code of this repository; the versions used are Retrofit 2.11.0, Moshi 1.15.1,
OkHttp 4.12.0 and Coil 2.7.0 (`gradle/libs.versions.toml:18-21`).

## 1. Permissions model

### 1.1 Normal permissions: INTERNET and ACCESS_NETWORK_STATE

The manifest declares `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE`
as normal permissions, so the system grants them when the app is installed and there is no runtime
request flow for them.

```xml
<!-- Source: app/src/main/AndroidManifest.xml:4-11 -->
    <!-- Syllabus Ch4: INTERNET and ACCESS_NETWORK_STATE are normal permissions. The system grants
         them when the app is installed, so no runtime request is needed. -->
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <!-- Syllabus Ch11: POST_NOTIFICATIONS is a dangerous (runtime) permission on API 33+.
         SettingsFragment requests it with registerForActivityResult(RequestPermission()). -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

`INTERNET` is what makes the Retrofit calls, the Coil image loading and the MQTT connection
possible. `ACCESS_NETWORK_STATE` lets the app read the current connectivity state through
`ConnectivityManager` (see section 2).

### 1.2 Runtime permission: POST_NOTIFICATIONS and the request flow in Settings

`POST_NOTIFICATIONS` is a dangerous permission: on Android 13+ the user can still deny it, and the
system then never delivers background notifications for the app. The app therefore requests it at
runtime, from the Settings screen. The toggle that triggers the request is the "Live room
notifications" switch (label `Live room notifications`, `app/src/main/res/values/strings.xml:209`).

The request callback lives in `SettingsFragment`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/settings/SettingsFragment.kt:36-44
    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val b = binding ?: return@registerForActivityResult
        val session = (requireActivity().application as RonanSatApp).container.session
        suppressNotificationToggle = true
        b.notificationsSwitch.isChecked = granted
        suppressNotificationToggle = false
        b.notificationHint.visibility = if (granted) View.GONE else View.VISIBLE
        lifecycleScope.launch { session.setLiveNotifications(granted) }
    }
```

The request flow itself is in `setupNotificationSwitch`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/settings/SettingsFragment.kt:125-143
    private fun setupNotificationSwitch(b: FragmentSettingsBinding, session: com.ronansat.mobile.data.local.SessionStore) {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        lifecycleScope.launch {
            b.notificationsSwitch.isChecked = session.liveNotifications.first() && granted
            b.notificationHint.visibility = if (granted) View.GONE else View.VISIBLE
            b.notificationsSwitch.setOnCheckedChangeListener { _, isChecked ->
                if (suppressNotificationToggle) return@setOnCheckedChangeListener
                if (isChecked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    b.notificationHint.visibility = View.GONE
                    lifecycleScope.launch { session.setLiveNotifications(isChecked) }
                }
            }
        }
    }
```

Reading the flow:

1. `granted` is true on Android 12 and below (no runtime permission exists there) or when the
   permission has already been granted.
2. The switch shows `session.liveNotifications.first() && granted`. The stored preference defaults
   to `true` (`app/src/main/java/com/ronansat/mobile/data/local/SessionStore.kt:57`), but if
   notifications are denied the switch still displays off.
3. When the user toggles the switch on and the permission is missing,
   `requestNotifications.launch(...)` opens the system dialog.
4. If the user denies the request (or the permission was already denied), the switch is forced off
   and the hint line appears: `Notifications are blocked. Allow them in system settings to receive
   live countdowns.` (`app/src/main/res/values/strings.xml:210`). In this denied state the app
   remembers nothing as "on": `LiveRoomViewModel` only posts a live-room notification when
   `session.liveNotifications.first()` is true (`app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomViewModel.kt:45`),
   and `LiveRoomNotifier` also checks the permission itself
   (`app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomNotifier.kt:30-32`).
5. The `suppressNotificationToggle` flag prevents the programmatic `isChecked` write in the
   callback from re-entering the listener and re-triggering a permission request.

## 2. NetworkMonitor and the offline banner

`NetworkMonitor` is a thin bridge from `ConnectivityManager` callbacks to a cold `Flow<Boolean>`:
`isOnline` emits `true` when a network becomes available, `false` when it is lost, and the current
state on collection. The callback is registered only while the flow is collected and unregistered
in `awaitClose`. A "usable" network needs both `NET_CAPABILITY_INTERNET` and
`NET_CAPABILITY_VALIDATED`, which is the real check for "can I reach the internet right now".

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/remote/NetworkMonitor.kt:31-49
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(false)
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                val usable = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                trySend(usable)
            }
        }

        trySend(isCurrentlyOnline(manager))
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
```

`isCurrentlyOnline` (`app/src/main/java/com/ronansat/mobile/data/remote/NetworkMonitor.kt:52-57`)
does the same two checks synchronously for the initial value, returning `false` if there is no
active network or the capabilities are not readable yet. `distinctUntilChanged()` (line 50) keeps
the flow quiet while the state does not change.

The flow is consumed by `MainActivity`, which hides the slim banner under the toolbar when online
and shows it when offline:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:79-89
    /** Shows the slim muted bar under the toolbar whenever the device has no usable network. */
    private fun observeConnectivity() {
        val monitor = (application as RonanSatApp).container.networkMonitor
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                monitor.isOnline.collect { online ->
                    binding.offlineBanner.visibility = if (online) View.GONE else View.VISIBLE
                }
            }
        }
    }
```

The banner itself is a `TextView` styled with `Widget.RonanSat.OfflineBanner`
(`app/src/main/res/values/styles.xml:148-156`) and showing the text `You are offline. Showing saved
data.` (`app/src/main/res/values/strings.xml:202`):

```xml
<!-- Source: app/src/main/res/layout/activity_main.xml:31-37 -->
            <TextView
                android:id="@+id/offlineBanner"
                style="@style/Widget.RonanSat.OfflineBanner"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:text="@string/offline_banner"
                android:visibility="gone" />
```

Note what the banner is *not*: it is not a lock. The Question bank always reads Room, so while
offline the student still has the full cached bank. The banner is purely informational ("you are
offline; you are seeing saved data").

## 3. The Retrofit stack: QuestionApi, NetworkModule, DTOs

### 3.1 QuestionApi

The Retrofit interface declares two endpoints, one per feed, both `suspend` and generic over the
DTO type:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/remote/QuestionApi.kt:10-17
interface QuestionApi {

    @GET("questions_rw.json")
    suspend fun questionsRw(): List<QuestionDto>

    @GET("questions_math.json")
    suspend fun questionsMath(): List<QuestionDto>
}
```

### 3.2 NetworkModule: OkHttp client, timeouts, logging interceptor, Moshi

`NetworkModule` builds the client once and hands Retrofit to it. Debug builds log every request
through `HttpLoggingInterceptor`; all four OkHttp timeouts are 15 seconds:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/remote/NetworkModule.kt:21-38
fun questionApi(baseUrl: String = BuildConfig.QUESTIONS_BASE_URL): QuestionApi {
    val logging = HttpLoggingInterceptor { message -> AppLogger.d(message) }.apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }
    val client = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(Moshi.Builder().build()))
        .build()
        .create(QuestionApi::class.java)
}
```

`TIMEOUT_SECONDS` is 15 (`app/src/main/java/com/ronansat/mobile/data/remote/NetworkModule.kt:19`).
The converter is Moshi's Retrofit converter (`MoshiConverterFactory.create(Moshi.Builder().build())`)
— there is no Gson in this app; Moshi is the serialization library. The Retrofit instance is
created in `AppContainer` (`app/src/main/java/com/ronansat/mobile/RonanSatApp.kt:50-68`) with
`NetworkModule.questionApi()` and the default base URL.

### 3.3 DTOs and codegen, plus mapping DTO to entity

`QuestionDto` is the wire representation of a remote question. It is annotated with
`@JsonClass(generateAdapter = true)`, so Moshi generates its adapter at compile time through KSP
(`ksp { moshi-kotlin-codegen }`, `app/build.gradle.kts:95`); no hand-written parser is needed for
the question feeds:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/remote/QuestionDto.kt:15-29
@JsonClass(generateAdapter = true)
data class QuestionDto(
    val id: String,
    val section: String,
    val domain: String,
    val skill: String,
    val difficulty: String,
    val type: String,
    val prompt: String,
    val correctAnswer: String,
    val explanation: String,
    val passage: String? = null,
    val choices: List<ChoiceDto>? = null,
    val imageUrl: String? = null,
)
```

`ChoiceDto` mirrors the answer options (`label`, `text`).

Two extension functions turn a DTO into the Room world: `validate()` rejects malformed rows before
they can replace good cached data (id and prompt must be non-blank, and `Section`, `Domain`,
`Difficulty`, `QuestionType` must parse as enum names), and `toEntity()` maps the DTO to the Room
entity:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/remote/QuestionDto.kt:43-56
fun QuestionDto.toEntity(): QuestionEntity = QuestionEntity(
    id = id,
    section = Section.valueOf(section),
    domain = Domain.valueOf(domain),
    skill = skill,
    difficulty = Difficulty.valueOf(difficulty),
    type = QuestionType.valueOf(type),
    prompt = prompt,
    correctAnswer = correctAnswer,
    explanation = explanation,
    passage = passage,
    choices = choices?.map { AnswerChoice(it.label, it.text) },
    imageUrl = imageUrl,
)
```

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/remote/QuestionDto.kt:59-66
fun QuestionDto.validate() {
    require(id.isNotBlank()) { "Question id is blank" }
    require(prompt.isNotBlank()) { "Question $id has no prompt" }
    Section.valueOf(section)
    Domain.valueOf(domain)
    Difficulty.valueOf(difficulty)
    QuestionType.valueOf(type)
}
```

The enum conversions are the reason the remote JSON uses the exact same spelling as the domain
enums: `READING_WRITING`, `INFORMATION_AND_IDEAS`, `EASY`, `MULTIPLE_CHOICE`, and so on (see
`app/src/main/java/com/ronansat/mobile/domain/model/Section.kt:10-13`, `Domain.kt:14-21`,
`Difficulty.kt:8-10`, `QuestionType.kt:8-9`).

### 3.4 Where the base URL comes from, and what happens if the GitHub URL does not exist

The base URL is the `BuildConfig.QUESTIONS_BASE_URL` field, injected at build time:

```toml
# Source: app/build.gradle.kts:21
    buildConfigField("String", "QUESTIONS_BASE_URL", "\"https://raw.githubusercontent.com/RONAN-SAT/ronansat-mobile/main/app/src/main/assets/\"")
```

So the two feed URLs are `https://raw.githubusercontent.com/RONAN-SAT/ronansat-mobile/main/app/src/main/assets/questions_rw.json`
and `.../questions_math.json`. The files the feeds serve are exactly the bundled assets in this
repository: `app/src/main/assets/questions_rw.json` and `app/src/main/assets/questions_math.json`.

If that GitHub URL does not exist (the repo was renamed, the branch changed, the file was deleted,
or the user is offline), each fetch fails. OkHttp throws an `IOException` when the network is
unreachable; Retrofit throws an `HttpException` for HTTP errors such as a 404. Both are turned into
a friendly `Result.Failure` by `failureFor` in the repository, and nothing breaks: the question bank
keeps reading Room, and if Room happens to be empty the app seeds it from the bundled assets
(`QuestionRepository.ensureSeeded`, `app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:48-53`).
See section 4 for the failure messages.

## 4. Offline-first refresh in QuestionRepository

Room is the single source of truth: `QuestionRepository.questions` is a `Flow` observed straight
from the DAO (`app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:38-40`).
The network is only ever used to refresh the cached rows. `refreshFromNetwork()` runs on
`Dispatchers.IO`, fetches both feeds in parallel with `async`, validates them, maps them to
entities and upserts them into Room:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:60-79
suspend fun refreshFromNetwork(): Result<Int> = withContext(ioDispatcher) {
    try {
        val rw = async { resultOf { api.questionsRw() } }
        val math = async { resultOf { api.questionsMath() } }
        val rwResult = rw.await()
        val mathResult = math.await()
        val apiFailure = listOf(rwResult, mathResult).firstOrNull { it is Result.Failure } as? Result.Failure
        if (apiFailure != null) return@withContext failureFor(apiFailure.error)

        val remote = (rwResult as Result.Success<List<com.ronansat.mobile.data.remote.QuestionDto>>).value +
            (mathResult as Result.Success<List<com.ronansat.mobile.data.remote.QuestionDto>>).value
        if (remote.isEmpty()) return@withContext failureFor(IllegalArgumentException("Empty payload"))
        remote.forEach { it.validate() }
        val entities = remote.map { it.toEntity() }
        questionDao.insertAll(entities)
        Result.Success(entities.size)
    } catch (error: Exception) {
        failureFor(error)
    }
}
```

Details worth noticing:

- **Parallel fetch.** `val rw = async { resultOf { api.questionsRw() } }` and the math fetch start
  immediately and run concurrently; `rw.await()`/`math.await()` then join them.
- **No partial writes.** If either fetch fails (or the combined payload is empty), the function
  returns early and `insertAll` is never called, so good cached rows are never replaced by
  half-fresh data.
- **Validation before upsert.** `remote.forEach { it.validate() }` runs before mapping; a malformed
  row throws, which the outer `catch` turns into a failure.
- **Upsert.** `questionDao.insertAll(entities)` writes the fresh rows into the `questions` table
  (`app/src/main/java/com/ronansat/mobile/data/local/db/QuestionEntity.kt:17-31`).

Errors are mapped to a stable, localised `Result.Failure` by `failureFor`
(`app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:82-87`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:82-87
    private fun failureFor(error: Throwable): Result<Int> = when (error) {
        is HttpException -> Result.Failure(SyncException(appContext.getString(R.string.sync_error_server), error))
        is IOException -> Result.Failure(SyncException(appContext.getString(R.string.sync_error_network), error))
        is IllegalArgumentException -> Result.Failure(SyncException(appContext.getString(R.string.sync_error_data), error))
        else -> Result.Failure(SyncException(appContext.getString(R.string.sync_error_network), error))
    }
```

The user-facing messages come from `strings.xml:205-208`: a 404 or 5xx becomes "The question
server is unavailable. Try again later." (`sync_error_server`); a network failure becomes "Could
not reach the question server. Showing saved questions." (`sync_error_network`); invalid data
becomes "The question download was invalid. Showing saved questions." (`sync_error_data`); anything
else falls back to the network message, `sync_error_network` ("Could not reach the question server. Showing saved questions."); `sync_error_generic` exists only as a last-resort fallback if an error has no message. `SyncException`
(`app/src/main/java/com/ronansat/mobile/data/remote/SyncException.kt:9`) is a thin `IOException`
that carries the friendly message to the UI.

The sync has one entry point: `QuestionBankViewModel.sync()`
(`app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankViewModel.kt:53-63`) is called
both by pull-to-refresh (`app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankFragment.kt:72`)
and by the Sync toolbar action. On success the snackbar shows `Updated %1$d questions`
(`R.string.sync_updated`, `app/src/main/res/values/strings.xml:204`); on failure it shows
`outcome.error.message ?: genericErrorMessage()` (lines 59-60). While syncing, a
`LinearProgressIndicator` is shown and `SwipeRefreshLayout.isRefreshing` is set
(`QuestionBankFragment.kt:73-76`).

## 5. Question bank UI: Coil image loading via the binding adapter

The Question bank renders the Room list; images are remote URLs carried on questions (see
`imageUrl` on the DTOs above). The binding attribute `imageUrl` is implemented by
`BindingAdapters.setImageUrl` — the shared image-loading adapter:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/BindingAdapters.kt:71-92
    /**
     * Loads remote question images with Coil: crossfade, placeholder, error drawable and the
     * shared small-corner radius.
     * Syllabus: Ch11 Internet
     */
    @JvmStatic
    @BindingAdapter("imageUrl")
    fun setImageUrl(view: ImageView, url: String?) {
        if (url.isNullOrBlank()) {
            view.setImageResource(R.drawable.ic_image_placeholder)
            view.visibility = View.GONE
            return
        }
        view.visibility = View.VISIBLE
        val radius = view.context.resources.getDimension(R.dimen.radius_sm)
        view.load(url) {
            crossfade(true)
            placeholder(R.drawable.ic_image_placeholder)
            error(R.drawable.ic_image_error)
            transformations(RoundedCornersTransformation(radius))
        }
    }
```

Behavior:

- **No URL (most questions)**: the placeholder drawable is shown, and the `ImageView` is hidden
  entirely (`ic_image_placeholder`, lines 80-82).
- **With a URL**: the view becomes visible (line 84) and Coil loads the image with a
  `crossfade(true)` transition, `placeholder(R.drawable.ic_image_placeholder)` while loading,
  `error(R.drawable.ic_image_error)` if the load fails, and a `RoundedCornersTransformation` using
  the shared `radius_sm` dimension, which is 7dp (`app/src/main/res/values/dimens.xml:4`).

The wiring is in the Question bank item layout: `app:imageUrl="@{item.imageUrl}"` on the
`qbImage` ImageView (`app/src/main/res/layout/item_question_bank.xml:60-68`). The full-screen
dialog calls this same binding adapter from code when opening an image (section 5.2); the
question-bank adapter only sets the tap listener.

Where do the URLs come from? Geometry and data questions in the question banks carry `placehold.co`
URLs such as `https://placehold.co/600x300/png?text=Bar+chart+of+books+read+3+5+4+7+5+6+5`
(`app/src/main/assets/questions_math.json:255`).

### 5.2 Full-screen image dialog

Tapping the card image opens `FullscreenImageDialog`, a `DialogFragment` that shows the same URL
through the same binding adapter:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/FullscreenImageDialog.kt:26-36
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = DialogFullscreenImageBinding.inflate(inflater, container, false)
        binding = b
        BindingAdapters.setImageUrl(b.fullscreenImage, requireArguments().getString(ARG_URL))
        b.closeImageButton.setOnClickListener { dismiss() }
        return b.root
    }
```

The layout gives the dialog full screen (`android:layout_width/height="match_parent"` via
`onStart`, `app/src/main/java/com/ronansat/mobile/ui/common/FullscreenImageDialog.kt:38-41`) with a
close button in the top-right corner, on a paper background:

```xml
<!-- Source: app/src/main/res/layout/dialog_fullscreen_image.xml:7-13 -->
    <ImageView
        android:id="@+id/fullscreenImage"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:adjustViewBounds="true"
        android:contentDescription="@string/image_fullscreen"
        android:scaleType="fitCenter" />
```

`FullscreenImageDialog.show(manager, url)` is a no-op when the URL is null or blank
(`app/src/main/java/com/ronansat/mobile/ui/common/FullscreenImageDialog.kt:52-57`); the tap handler
is `QuestionBankAdapter` (`app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankFragment.kt:63`,
bound at line 195 of the adapter: `binding.qbImage.setOnClickListener { onImage(q) }`).

## 6. MockWebServer tests

Two test classes exercise the real Retrofit/Moshi/OkHttp stack against a local MockWebServer:

- `QuestionApiTest` (`app/src/test/java/com/ronansat/mobile/data/remote/QuestionApiTest.kt:24-102`).
  The API is built with `NetworkModule.questionApi(server.url("/").toString())` (line 33), so the
  Retrofit base URL points at the mock server. It asserts that `questionsRw()` parses the sample
  payload and issues `GET /questions_rw.json` with the expected fields (id `RW-001`, section
  `READING_WRITING`, domain `INFORMATION_AND_IDEAS`, prompt "What is the main idea?", etc.,
  lines 40-60); that `questionsMath()` requests `/questions_math.json` (lines 62-67); and that an
  HTTP 500 surfaces as a `Result.Failure` wrapping an `HttpException` with code 500 (lines 69-79).
- `QuestionRepositoryRefreshTest`
  (`app/src/test/java/com/ronansat/mobile/data/repository/QuestionRepositoryRefreshTest.kt:30-122`).
  It builds the repository over an in-memory Room database and asserts the offline-first behaviour
  end to end: `refreshFetchesBothFeedsInParallelAndInsertsRows` (lines 54-68) checks that two
  requests hit `/questions_rw.json` and `/questions_math.json` and that both rows appear in Room;
  `refreshMapsServerErrorToFriendlyFailure` (lines 71-83) checks a 500 produces `sync_error_server`
  with no rows written; `refreshRejectsMalformedPayloadWithoutReplacingCachedRows` (lines 86-101)
  checks that a payload with an invalid section name (`NOT_A_SECTION`) produces `sync_error_data`
  and leaves the previously cached rows intact.

## 7. A sync, step by step (Mermaid)

```mermaid
sequenceDiagram
    participant S as Student
    participant VM as QuestionBankViewModel
    participant REPO as QuestionRepository
    participant API as QuestionApi (Retrofit + OkHttp + Moshi)
    participant ROOM as Room (questions table)

    S->>VM: pull-to-refresh / Sync action → sync()
    VM->>REPO: refreshFromNetwork()
    REPO->>API: async { questionsRw() }
    REPO->>API: async { questionsMath() }
    API-->>REPO: List<QuestionDto> rw
    API-->>REPO: List<QuestionDto> math
    REPO->>REPO: validate() each DTO
    REPO->>REPO: toEntity() — map DTO → QuestionEntity
    REPO->>ROOM: dao.insertAll(entities)
    REPO-->>VM: Result.Success(count)
    VM-->>S: Snackbar "Updated N questions"
    S-)REPO: any failure → Result.Failure
    VM-->>S: Snackbar with sync_error_server / sync_error_network / sync_error_data
```

## 8. How to demo this (Ch11)

Exact taps in the running app, and what the lecturer sees:

1. **Offline banner.** Enable airplane mode (or disable data on the device). Open any screen: a
   slim bar under the toolbar reads "You are offline. Showing saved data." — `offlineBanner` in
   `app/src/main/res/layout/activity_main.xml:31-37`. In Logcat, watch for the absence of
   `HttpLoggingInterceptor` messages while the banner is up.
2. **Offline-first sync.** Open **Question bank** (bottom navigation). The list shows cached Room
   rows immediately. Pull down: `SwipeRefreshLayout` shows the indeterminate progress indicator
   (`app/src/main/res/layout/fragment_question_bank.xml:8-29`). When the sync finishes, a Snackbar
   reads `Updated 48 questions` (`app/src/main/res/values/strings.xml:204`).
   - To force the failure path, turn the network off and pull to refresh again: the Snackbar reads
     "Could not reach the question server. Showing saved questions." or the server-unavailable
     message, and the list still shows the cached data.
3. **Full-screen image.** On a question card with a diagram (e.g. the "Bar chart of books read 3
   5 4 7 5 6 5" card), tap the image area: the full-screen dialog opens on the diagram. Tap the X
   in the top-right corner to close it.
4. **Runtime permission flow.** Open **Settings** → the "Live room notifications" switch (labelled
   `Live room notifications`). On Android 13+ the first tap with the permission missing opens the
   system permission dialog; after denying, the switch snaps back off and the hint "Notifications
   are blocked. Allow them in system settings to receive live countdowns." appears
   (`app/src/main/res/layout/fragment_settings.xml:82-89`).
5. **Logcat to show.** In debug builds the Retrofit request log lines come from
   `HttpLoggingInterceptor` → `AppLogger.d` (`NetworkModule.kt:22-24`). The DAO writes for the sync
   are plain Room inserts; the offline banner state is driven by
   `ConnectivityManager` callbacks (`NetworkMonitor.kt:31-49`).

## 9. Questions the lecturer may ask (Ch11)

1. **Q: Why is INTERNET granted at install time but POST_NOTIFICATIONS only at runtime?**
   A: `INTERNET` is classified as a normal permission, so Android assigns it at install and the app
   cannot be denied (the manifest comment says exactly this, `AndroidManifest.xml:4-5`).
   `POST_NOTIFICATIONS` is dangerous since Android 13, so the user can deny it after install;
   Android therefore requires the runtime request flow in Settings, implemented with
   `registerForActivityResult(RequestPermission())` (`SettingsFragment.kt:36-44, 125-143`).
2. **Q: What does the offline banner actually mean, and does the app stop working when offline?**
   A: The banner shows whenever `NetworkMonitor.isOnline` emits `false`
   (`MainActivity.kt:80-89`). It is informational only: the Question bank reads Room, so the student
   still sees the cached bank; nothing in the app is blocked by connectivity.
3. **Q: Why is a "usable" network defined by both INTERNET and VALIDATED?**
   A: `NET_CAPABILITY_INTERNET` says the network routes traffic, but `NET_CAPABILITY_VALIDATED`
   means the OS has actually confirmed reachability (for example by checking connectivity). Relying
   on the first alone would show a banner while requests would still fail.
4. **Q: What happens on a sync when one feed succeeds and the other fails?**
   A: Both fetches run in parallel, but `refreshFromNetwork` returns early on the first failure
   without calling `dao.insertAll` (`QuestionRepository.kt:64-74`), so the successful feed is not
   partially written and good cached rows are never replaced by a partial new set.
5. **Q: How do you know the GitHub URL is the right one?**
   A: The base URL is `BuildConfig.QUESTIONS_BASE_URL`, set in `app/build.gradle.kts:21` as
   `https://raw.githubusercontent.com/RONAN-SAT/ronansat-mobile/main/app/src/main/assets/`, and the
   two endpoints append `questions_rw.json` and `questions_math.json` (`QuestionApi.kt:12-16`) —
   the same files the app bundles as assets.
6. **Q: What error does the student see when the remote feed is broken?**
   A: A friendly Snackbar from `strings.xml:205-208` ("Could not reach the question server...",
   "The question server is unavailable...", "The question download was invalid..."), chosen by the
   error type in `failureFor` (`QuestionRepository.kt:82-87`); the data stays in Room.
7. **Q: Why does the app need OkHttp logging only in debug?**
   A: Request logging is developer tooling; `NetworkModule.kt:22-24` sets level `BASIC` when
   `BuildConfig.DEBUG` and `NONE` otherwise, keeping release logs clean.
8. **Q: What is the 15-second timeout for?**
   A: Every phase of a call — connect, read, write and total call — is capped at 15 seconds
   (`NetworkModule.kt:19, 27-30`), so a stalled connection on a flaky network cannot hang the
   UI thread of the caller and produces an `IOException` that becomes a sync failure message.
9. **Q: Why is the image loading "crossfade" and why are the corners rounded?**
   A: Crossfade makes loading images feel smooth rather than popping in
   (`BindingAdapters.kt:87`), and `RoundedCornersTransformation` with the shared `radius_sm`
   (7dp) keeps the diagram cards visually consistent with the rest of the app (`BindingAdapters.kt:85-90`).
10. **Q: What happens if a question in the remote feed is malformed?**
    A: `QuestionDto.validate()` throws on blank id/prompt or unknown enum spellings
    (`QuestionDto.kt:59-66`); the repository maps this to `sync_error_data` and does not touch the
    cached rows (`QuestionRepositoryRefreshTest.kt:86-101`).
11. **Q: Where is the Moshi-generated code?**
    A: It is generated by the KSP processor at build time from the `@JsonClass(generateAdapter = true)`
    annotation on `QuestionDto` and `ChoiceDto` (`QuestionDto.kt:15, 32`), using
    `ksp { moshi-kotlin-codegen }` (`app/build.gradle.kts:95`); no hand-written parser exists.

## 10. Key takeaways

- `INTERNET`/`ACCESS_NETWORK_STATE` are normal permissions; `POST_NOTIFICATIONS` is runtime (Ch11 topic).
- `NetworkMonitor` is a `callbackFlow` over `ConnectivityManager` callbacks, driven by
  INTERNET + VALIDATED; `MainActivity` shows the offline banner from it.
- Retrofit talks to two GitHub-raw JSON feeds; Moshi deserialises `QuestionDto`, `toEntity()` maps to
  Room, `validate()` rejects malformed rows before any write.
- Room is the single source of truth: the network only refreshes the cache; failures produce
  friendly Snackbar messages and never remove or corrupt cached data.
- The base URL lives in `BuildConfig.QUESTIONS_BASE_URL`; a missing GitHub URL means a failed sync
  message, and the app keeps working from Room (seeded from assets if empty).
- Coil loads images through the shared `app:imageUrl` binding adapter (crossfade, placeholder,
  error, rounded corners); the full-screen image dialog reuses the same adapter.
- MockWebServer tests cover the Retrofit stack and the repository-level parallel sync, error and
  validation behaviour.
