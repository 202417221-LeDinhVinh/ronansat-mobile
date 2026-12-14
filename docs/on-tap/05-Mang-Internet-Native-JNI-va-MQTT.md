# 05 — Mạng Internet (Lesson 8), Native NDK/JNI & IoT MQTT

Tài liệu này tổng hợp 3 module kỹ thuật của `ronansat-mobile` (bản Compose): **Đồng bộ mạng & tải ảnh** (`Lesson 8`: Coroutines, Dispatchers, Retrofit, Moshi, Repository, `AsyncImage`), **Lập trình C/C++ qua NDK/JNI** (mở rộng), và **Giao tiếp thời gian thực qua MQTT** (mở rộng).

> **Cho người mới bắt đầu**: Điện thoại không phải lúc nào cũng có mạng. App này theo chiến lược **Offline-First**: màn hình luôn đọc dữ liệu từ **Room** (có sẵn kể cả mất mạng); mạng chỉ dùng để **làm mới** Room. Retrofit biến API web thành hàm Kotlin; Moshi biến JSON thành object; Coil/AsyncImage tải ảnh; MQTT là "đài phát thanh" tin nhắn thời gian thực.

---

## Phần 1: Kết nối Internet, Retrofit, `AsyncImage` & `NetworkMonitor` (Ch11)

### 1.1. Theo dõi mạng (`ConnectivityManager`) & Đồng bộ Offline-First (`Retrofit` + `Moshi` + `OkHttp`)

- **Khái niệm cốt lõi**:
  - **`NetworkMonitor`**: Lắng nghe trạng thái có mạng hay mất mạng theo thời gian thực thông qua `ConnectivityManager.NetworkCallback`, bọc thành `Flow<Boolean>` (`callbackFlow`) để Compose thu thập.
  - **Retrofit + Moshi + OkHttp**:
    - `OkHttp`: Thực hiện kết nối HTTP, quản lý timeout (15 giây) và ghi log request/response (`HttpLoggingInterceptor`).
    - `Moshi`: Tự động chuyển chuỗi JSON từ server thành đối tượng Kotlin (`QuestionDto`) — sinh code lúc biên dịch bằng KSP (nhanh, null-safe, không reflection như Gson).
    - `Retrofit`: Biến các API endpoint thành hàm Kotlin `suspend` dễ gọi.
  - **Offline-First**: Giao diện luôn đọc từ Room (kể cả mất mạng, vẫn có 40+ câu hỏi seed từ `assets/questions*.json`); mạng chỉ dùng để tải dữ liệu mới cập nhật vào Room. Lỗi mạng → Snackbar, **không bao giờ** trắng màn hình.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/data/remote/NetworkMonitor.kt` (dòng 18–57): Bọc `ConnectivityManager.NetworkCallback` thành `callbackFlow<Boolean>`, kiểm tra `NET_CAPABILITY_INTERNET` + `NET_CAPABILITY_VALIDATED`; `RonanSatApp` khởi tạo sẵn trong `AppContainer` để mọi ViewModel/Repository dùng chung.
  - `app/src/main/java/com/ronansat/mobile/data/remote/NetworkModule.kt` (dòng 17–38): Cấu hình `OkHttpClient` (timeout 15s, `Level.BASIC` chỉ khi `BuildConfig.DEBUG`) và `Retrofit` với `MoshiConverterFactory`; URL mặc định `BuildConfig.QUESTIONS_BASE_URL`.
  - `app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt` (dòng 60–87): `refreshFromNetwork()` dùng `async` tải song song 2 file JSON (RW và Math), `validate()` kiểm tra, `insertAll` vào Room, ánh xạ lỗi mạng/server thành `Result.Failure` thân thiện.
  - `app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankViewModel.kt` (dòng 33–75+): `uiState = combine(repository.questions, query, syncing) { ... }.stateIn(...)` — danh sách **luôn** từ Room Flow; `sync()` chỉ refresh cache rồi báo kết quả qua one-shot `QuestionBankEvent.ShowSyncMessage` (không bao giờ ghi đè list đang hiển thị bằng null).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao chọn Offline-First (Room làm nguồn dữ liệu duy nhất cho UI) thay vì gọi Retrofit trực tiếp lên màn hình?* App luyện thi cần dùng ngay cả khi mất Wi-Fi/4G. `combine(Room Flow, query, syncing)` đảm bảo màn hình không bao giờ trống vì lý do mạng; khi sync lỗi chỉ hiện `Snackbar`.
  - *Vì sao dùng `Moshi` thay cho `Gson`?* Moshi hỗ trợ Kotlin và null-safety tốt hơn, đồng thời sinh code lúc biên dịch qua KSP (`moshi-kotlin-codegen`) thay vì dùng reflection chậm chạp như Gson.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Tại sao `NetworkMonitor` lại kiểm tra thêm `NET_CAPABILITY_VALIDATED` chứ không chỉ `onAvailable`?*
     - **Gợi ý**: Có những mạng Wi-Fi kết nối được nhưng chưa có Internet thật (ví dụ Wi-Fi công cộng bắt đăng nhập). `NET_CAPABILITY_VALIDATED` đảm bảo thiết bị thực sự truy cập được Internet.
  2. *Hỏi: Trong `NetworkModule`, tại sao `HttpLoggingInterceptor` lại kiểm tra `BuildConfig.DEBUG`?*
     - **Gợi ý**: Chỉ ghi log HTTP ở bản debug để dễ sửa lỗi; khi phát hành (release) phải tắt (`Level.NONE`) để tránh lộ dữ liệu và giảm tốn tài nguyên.

---

### 1.2. Tải ảnh bằng `AsyncImage` (coil-compose) & xin quyền lúc chạy trong Compose

- **Khái niệm cốt lõi**:
  - **Coil (coil-compose)**: Thư viện tải ảnh bất đồng bộ cho Kotlin (dựa trên Coroutines), tự cache RAM/ổ đĩa, hỗ trợ ảnh chờ (`placeholder`), ảnh lỗi (`error`), crossfade. Bản Compose dùng composable **`AsyncImage`** thay cho `ImageView.load()` thời XML.
  - **Runtime Permission trong Compose**: Từ Android 13 (API 33), muốn hiện thông báo phải xin quyền lúc chạy — trong Compose dùng `rememberLauncherForActivityResult(RequestPermission())`, không còn `registerForActivityResult` trong Fragment.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankScreen.kt` (dòng 40–41): `AsyncImage(model = ImageRequest.Builder(...).data(url).placeholder(...).error(...).crossfade(true).build(), contentDescription = ...)` — cùng mẫu lặp lại ở `TestScreen` (ảnh đề thi), `ErrorLogScreen` (ảnh câu sai), `AboutScreen` (ảnh học tập do người dùng chọn, dòng 119–124).
  - `app/src/main/java/com/ronansat/mobile/ui/settings/SettingsScreen.kt` (dòng 57–61): `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> viewModel.setLiveNotifications(granted) }`.
  - `app/build.gradle.kts` (dòng 91): `io.coil-kt:coil-compose` (bản Compose, thay `coil` View-based cũ).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao dùng Coil thay Glide hay Picasso?* Coil viết thuần bằng Kotlin, dùng chung Coroutines với phần còn lại của app, API một dòng (`AsyncImage`), tự cache — và là thư viện chuẩn trong `Lesson 8`.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Chuyện gì xảy ra nếu đường dẫn ảnh câu hỏi bị lỗi hoặc mất mạng?*
     - **Gợi ý**: `AsyncImage` tự hiển thị `R.drawable.ic_image_error` đã cấu hình trong `ImageRequest`, không làm crash app; Room vẫn có prompt/explanation chữ nên bài thi không bị gián đoạn.
  2. *Hỏi: `contentDescription` trên `AsyncImage` để làm gì?*
     - **Gợi ý**: Để TalkBack đọc mô tả ảnh cho người khiếm thị (ảnh đề thi Geometry phải có mô tả nghĩa; ảnh trang trí mới đặt `null`).

---

## Phần 2: Lập trình Native với NDK / JNI (Ch12)

### 2.1. Cầu nối Kotlin ↔ C (`CMakeLists.txt`, `native-lib.c`, `NativeScore.kt`)

- **Khái niệm cốt lõi** (module mở rộng ngoài `Lesson 0–9`):
  - **NDK (Native Development Kit)**: Bộ công cụ cho phép viết một phần code bằng C/C++ và biên dịch thành thư viện `.so` cho từng kiến trúc chip (`arm64-v8a`, `armeabi-v7a`, `x86_64`).
  - **JNI (Java Native Interface)**: Cầu nối giúp hàm `external fun` trong Kotlin gọi xuống hàm C tương ứng (tên hàm C phải tuân thủ quy tắc `Java_<package>_<Class>_<method>`).
- **Vị trí trong code** (tầng này **không đổi** sau migration — chỉ màn hình bọc ngoài đổi từ Fragment sang Compose):
  - `app/build.gradle.kts` (dòng 22–32): `externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt") } }` và `abiFilters`.
  - `app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt` (dòng 13–42): Nạp thư viện bằng `System.loadLibrary("ronansat-native")` (bọc `try-catch` để đặt `isAvailable`), khai báo 3 hàm `external fun`: `helloFromC()`, `scaleSection(correct, total)`, `meanAndStdDev(values: IntArray)`. Đồng thời có các hàm `...Kotlin()` dự phòng để đối chiếu kết quả.
  - `app/src/main/cpp/native-lib.c` (dòng 12–94): Cài đặt 3 hàm JNI tương ứng, dùng `(*env)->NewStringUTF`, `GetArrayLength`, `GetIntArrayElements` / `ReleaseIntArrayElements`, `NewDoubleArray` / `SetDoubleArrayRegion` và ghi Logcat bằng `__android_log_print`.
  - `app/src/main/java/com/ronansat/mobile/ui/nativelab/NativeLabScreen.kt` (toàn file): Màn Compose thay `NativeLabFragment` — đọc điểm thật từ Room (`attemptRepository`), chạy song song bản C và bản Kotlin trên `Dispatchers.Default` (`rememberCoroutineScope` + `LaunchedEffect`), trình bày so sánh bằng `Column` của `Row` (thay `TableLayout` cũ).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao dùng NDK/JNI và vì sao `NativeScore` lại có thêm hàm Kotlin fallback?* JNI tận dụng tốc độ C/C++ cho các phép toán mảng lớn (thống kê điểm). Khi chạy Unit Test trên JVM máy tính (không có file `.so` của Android), `System.loadLibrary` ném `UnsatisfiedLinkError`; cơ chế fallback sang Kotlin giúp app và unit test vẫn chạy mượt mà.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Tại sao trong hàm `meanAndStdDev` ở `native-lib.c` phải gọi `ReleaseIntArrayElements` sau khi gọi `GetIntArrayElements`?*
     - **Gợi ý**: Vì `GetIntArrayElements` ghim hoặc sao chép vùng nhớ của mảng từ JVM sang C; nếu không gọi `ReleaseIntArrayElements` sẽ bị rò rỉ bộ nhớ. Dùng cờ `JNI_ABORT` vì chỉ đọc mảng chứ không sửa dữ liệu đầu vào.
  2. *Hỏi: Làm sao C biết được tên hàm nào tương ứng với hàm `scaleSection` trong Kotlin?*
     - **Gợi ý**: Nhờ quy tắc đặt tên của JNI: `Java_com_ronansat_mobile_nativelib_NativeScore_scaleSection` khớp chính xác với tên package, tên class và tên hàm.

---

## Phần 3: IoT & Giao thức MQTT (Ch13)

### 3.1. Mô hình Publish/Subscribe với Eclipse Paho (`LiveRoomClient.kt`)

- **Khái niệm cốt lõi** (module mở rộng ngoài `Lesson 0–9`):
  - **MQTT**: Giao thức nhắn tin siêu nhẹ theo mô hình **Publish / Subscribe** qua một máy chủ trung gian gọi là **Broker**: thiết bị **Subscribe** vào một kênh (**Topic**, ví dụ `ronansat/live/room1`); ai đó **Publish** lên Topic đó thì Broker đẩy tin tới mọi máy đang Subscribe.
- **Vị trí trong code** (tầng client **không đổi** — chỉ màn hình đổi sang Compose):
  - `app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt` (dòng 39–120): `MqttAsyncClient` (Eclipse Paho) tới public broker `tcp://broker.hivemq.com:1883`, `MemoryPersistence()`, `isCleanSession = true`. Callback Paho (`connectionLost`, `messageArrived`) được chuyển thành `StateFlow<ConnectionState>` và `SharedFlow<LiveMessage>`.
  - `app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomViewModel.kt` (dòng 28–60): Giữ `MqttAsyncClient` trong `clientScope (SupervisorJob + Dispatchers.IO)`, gộp `client.state` + `client.messages` (giữ tối đa `MAX_MESSAGES` tin gần nhất) thành **một** `LiveRoomUiState`; `onCleared()` luôn đóng kết nối.
  - `app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomScreen.kt` (toàn file 143 dòng): `OutlinedTextField` nhập mã phòng (báo lỗi `roomError` khi trống), nút Join/Publish, `LazyColumn` tin nhắn (chat / announcement / countdown), trạng thái kết nối từ `uiState.status` — thay `LiveRoomFragment` + `LiveMessageAdapter` cũ.
  - `app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomNotifier.kt`: Thông báo hệ thống khi có tin phòng live (kiểm tra `POST_NOTIFICATIONS` trên API 33+ trước khi đăng).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao dùng MQTT (`MqttAsyncClient`) thay cho HTTP polling hay WebSocket thuần?* HTTP polling phải hỏi liên tục gây tốn pin và băng thông; MQTT gói tin tiêu đề tối thiểu 2 byte, hỗ trợ sẵn QoS và Pub/Sub theo Topic — rất phù hợp phòng thi/thông báo thời gian thực trên di động (đúng trọng tâm Ch13 IoT). ViewModel `collect` trong scope riêng nên UI Compose chỉ việc `collectAsStateWithLifecycle()` và vẽ.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Trong `LiveRoomClient`, tại sao dùng `MqttAsyncClient` thay vì `MqttClient` (đồng bộ)?*
     - **Gợi ý**: `MqttAsyncClient` không chặn luồng khi kết nối/gửi/nhận tin, kết hợp `Dispatchers.IO` + `StateFlow`/`SharedFlow` giúp giao diện luôn mượt.
  2. *Hỏi: Nếu muốn giao tiếp phần cứng như GPIO/UART trong môn IoT trên Android thì làm thế nào?*
     - **Gợi ý**: GPIO/UART chỉ có trên bo mạch phần cứng chuyên dụng (như Raspberry Pi chạy Android Things). Trên điện thoại thương mại không có chân GPIO, nên đồ án áp dụng phần mềm giao thức IoT chuẩn là MQTT qua Broker công cộng.
