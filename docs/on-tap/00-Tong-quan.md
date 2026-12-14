# Tổng quan kiến trúc & Lộ trình ôn tập — RonanSAT Mobile (bản Jetpack Compose)

Tài liệu này được biên soạn dành riêng cho việc ôn tập nhanh và trả lời vấn đáp đồ án **RonanSAT Mobile** (ứng dụng luyện thi SAT trên Android). Toàn bộ lý thuyết được trích xuất từ **11 file PDF trong notebook `"Mobile"`** (`Lesson 0` đến `Lesson 9`) và đối chiếu **100% với source code thực tế** của `ronansat-mobile` (bản **Jetpack Compose**, sau migration), tuyệt đối không viết lan man ngoài lề.

> **Điểm mấu chốt khi vấn đáp**: Slide bài giảng (`Lesson 4–6`) minh họa giao diện bằng **Jetpack Compose**, và `ronansat-mobile` hiện cũng dùng **đúng Jetpack Compose + Material 3** (`Column`/`Row`/`Box`, `OutlinedTextField`, `Checkbox`/`RadioButton`/`Switch`/`Slider`, `LazyColumn`/`LazyVerticalGrid`, `NavHost` Compose, `StateFlow<UiState>`, `coil-compose`), cộng thêm 2 module mở rộng là **NDK/JNI** và **MQTT**. Nếu giảng viên hỏi "sao không dùng XML?", câu trả lời chuẩn nằm ở mục **Lý do lựa chọn** của file `02`.

**Dành cho người chưa có nền mobile**: mỗi mục trong bộ tài liệu này đều giải thích khái niệm từ đầu (ví dụ `Activity` là gì, `@Composable` là gì, `StateFlow` là gì), sau đó mới chỉ vào file code cụ thể. Bạn không cần đọc trước giáo trình Android nào khác — chỉ cần đi theo đúng thứ tự bảng dưới đây.

---

## 1. Sơ đồ kiến trúc tổng thể (Overall Architecture)

Ứng dụng sử dụng kiến trúc **MVVM (Model – View – ViewModel)** kết hợp mô hình **Offline-First Repository** và **Manual Dependency Injection (`AppContainer`)**, với **Unidirectional Data Flow**: mỗi màn hình phơi đúng **một** `StateFlow<UiState>` bất biến, Compose thu thập và vẽ lại; sự kiện một lần (điều hướng, Snackbar) đi qua `Channel`/`SharedFlow`.

```mermaid
flowchart TD
    subgraph UI["Tầng Giao diện (Compose UI Layer)"]
        ACT["MainActivity duy nhất (ComponentActivity + setContent)"]
        NAV["NavHost Compose (RonanSatNav.kt: 12 routes + deep link)"]
        SCR["Screens: Splash, Login, Home, PracticeSetup, Test, Result, History, ErrorLog, QuestionBank, LiveRoom, NativeLab, Settings, About"]
    end

    subgraph VM["Tầng Trình bày (Presentation Layer)"]
        VMOD["ViewModels (mỗi màn hình một UiState)"]
        TIMER["TestTimer (DefaultLifecycleObserver, gắn qua DisposableEffect)"]
        UDF["StateFlow<UiState> + update { copy } + Channel Event"]
    end

    subgraph DOMAIN["Tầng Nghiệp vụ (Domain Layer)"]
        MODEL["Models: Question, Attempt, ScoreReport, Section, Domain, Difficulty"]
        CALC["ScoreCalculator & PracticeFilter & LoginValidator"]
    end

    subgraph DATA["Tầng Dữ liệu & Kết nối (Data & Native/IoT Layer)"]
        REPO["Repositories: QuestionRepository, AttemptRepository, StatsRepository"]
        ROOM["Room SQLite (RonanSatDatabase: QuestionDao, AttemptDao, AnswerRecordDao)"]
        DS["DataStore Preferences (UserPreferences / SessionStore)"]
        NET["Retrofit + Moshi + OkHttp + coil-compose AsyncImage + NetworkMonitor"]
        JNI["NDK / JNI (NativeScore.kt -> native-lib.c)"]
        MQTT["IoT MQTT (LiveRoomClient -> Eclipse Paho -> HiveMQ Broker)"]
    end

    ACT --> NAV --> SCR
    SCR -->|collectAsStateWithLifecycle| VMOD
    SCR -->|DisposableEffect + BackHandler| TIMER
    VMOD --> UDF
    VMOD --> CALC
    VMOD --> REPO
    VMOD --> JNI
    VMOD --> MQTT
    REPO -->|Single Source of Truth| ROOM
    REPO -->|Sync JSON| NET
    VMOD -->|Session & Settings| DS
    CALC --> MODEL
```

---

## 2. Danh sách tài liệu ôn tập theo Module / Tính năng & Lesson PDF

| STT | File tài liệu | Nội dung chính & Tính năng tương ứng | Nguồn PDF (`Mobile`) |
|---|---|---|---|
| **00** | [00-Tong-quan.md](00-Tong-quan.md) | Sơ đồ kiến trúc tổng thể, luồng chạy app (bản Compose), thứ tự học | Tổng quan |
| **01** | [01-Nen-tang-Kotlin-va-Cau-truc-App.md](01-Nen-tang-Kotlin-va-Cau-truc-App.md) | Kotlin (Null safety, Lambda, OOP, Data/Sealed/Enum/Object/Interface), Android stack, Manifest, `AppContainer` | Lesson 0, 1, 2, 3, 4, 8 |
| **02** | [02-Giao-dien-Compose-va-Dieu-huong.md](02-Giao-dien-Compose-va-Dieu-huong.md) | Compose UI (`Column`/`Row`/`Box`, `OutlinedTextField`, `Checkbox`/`RadioButton`/`Switch`/`Slider`, State Hoisting), Navigation Compose, Deep Link, `BackHandler`, Implicit Intent, `rememberLauncherForActivityResult` | Lesson 4, 5, 6, 7 |
| **03** | [03-Vong-doi-va-Kien-truc-MVVM.md](03-Vong-doi-va-Kien-truc-MVVM.md) | Vòng đời, `TestTimer` (`DefaultLifecycleObserver` + `DisposableEffect`), `SavedStateHandle`, MVVM, Unidirectional Data Flow (`StateFlow<UiState>`, `update { copy }`, `Channel` Event, `collectAsStateWithLifecycle`) | Lesson 5, 7 |
| **04** | [04-Luu-tru-Du-lieu-va-Danh-sach-Compose.md](04-Luu-tru-Du-lieu-va-Danh-sach-Compose.md) | Room (`Entity`, `DAO`, `Database`), `Flow`, DataStore Preferences, Coroutines, `LazyColumn`/`LazyVerticalGrid`, `SwipeToDismissBox`, `PullToRefreshBox`, `AnimatedVisibility`, Canvas `ScoreRing` | Lesson 6, 8, 9 |
| **05** | [05-Mang-Internet-Native-JNI-va-MQTT.md](05-Mang-Internet-Native-JNI-va-MQTT.md) | Coroutines & Dispatchers, Retrofit + Moshi + OkHttp, Repository offline-first, `AsyncImage` (coil-compose), `NetworkMonitor`, NDK/JNI, MQTT | Lesson 8 (+ NDK/IoT) |
| **06** | [06-Kiem-thu-va-Da-nen-tang.md](06-Kiem-thu-va-Da-nen-tang.md) | Local Test (`src/test/`, AAA, Robolectric, MockWebServer, `createComposeRule`) vs Instrumented Test, So sánh Native vs Đa nền tảng | Lesson 5 (+ CLO3) |

> **Lưu ý tên file**: file 02 và 04 được đổi tên cho đúng nội dung Compose (02-Giao-dien-Compose-va-Dieu-huong.md, 04-Luu-tru-Du-lieu-va-Danh-sach-Compose.md). Tên cũ có chữ XML/RecyclerView chỉ còn giá trị lịch sử (xem bảng ánh xạ ở file 02, mục 1.1).

---

## 3. Luồng chạy chính của ứng dụng (User Flow, bản Compose)

1. **Khởi động (route `splash`)**: `MainActivity` gọi `installSplashScreen()`, `setContent { RonanSatTheme { RonanSatAppRoot(...) } }`. `SplashScreen` đọc `SessionStore.displayName` (DataStore): có tên thì `navigate(HOME)` kèm `popUpTo(SPLASH, inclusive)`, chưa có thì sang route `login`.
2. **Đăng nhập (route `login`)**: `LoginScreen` + `LoginViewModel` (`LoginUiState` trong `StateFlow`, `LoginEvent.NavigateToMain` qua `Channel`). Nhập tên + email, `LoginValidator` kiểm tra; hợp lệ mới gọi `submit()` lưu DataStore rồi `popUpTo(LOGIN, inclusive)` sang `home` — nút Back không quay lại màn hình đăng nhập.
3. **Khung chính (`RonanSatAppRoot`)**: `TopAppBar` + menu chia sẻ/đăng xuất, `NavigationBar` (màn hình Compact) / `NavigationRail` (Medium) / `PermanentNavigationDrawer` (Expanded) theo `WindowSizeClass`, `SnackbarHost` dùng chung qua `LocalSnackbarHost`, và `NavHost` điều phối 12 route.
4. **Làm bài thi (`practice_setup` → `test?...` → `result/{attemptId}`)**: `PracticeSetupScreen` (state hoisting, `RadioButton`/`Checkbox`/`FilterChip`/`Slider`/`Switch`) → `TestScreen` (đồng hồ `TestTimer` tự tạm dừng khi ẩn app qua `DisposableEffect`, `BackHandler` xác nhận rời phòng, lưới navigator `LazyVerticalGrid`, ảnh `AsyncImage`) → chấm bằng `ScoreCalculator` → lưu Room (`AttemptRepository`) → `ResultScreen` (`LazyColumn` đa loại item + `ScoreRing` Canvas + `AnimatedVisibility` xổ giải thích).
5. **Các module mở rộng**:
   - **Ngân hàng câu hỏi (`question_bank`)**: `QuestionBankScreen` đọc Room (offline-first), `PullToRefreshBox` kéo để đồng bộ JSON qua Retrofit, ảnh bằng `AsyncImage` (coil-compose), chuyển danh sách/lưới bằng `LazyColumn`/`LazyVerticalGrid`.
   - **Lịch sử (`history`)**: `HistoryScreen` (`LazyColumn` + `SwipeToDismissBox` vuốt xóa + Snackbar Undo).
   - **Nhật ký lỗi (`error_log`)**: `ErrorLogScreen` (`LazyColumn` nhóm theo Domain + `AnimatedVisibility`).
   - **Phòng thi trực tuyến (`live_room`)**: `LiveRoomScreen` kết nối MQTT tới `tcp://broker.hivemq.com:1883` qua `LiveRoomClient`.
   - **Phòng thí nghiệm Native (`native_lab`)**: `NativeLabScreen` gọi hàm C qua JNI (`NativeScore`) so với kết quả Kotlin.
   - **Cài đặt (`settings`)**: `SettingsScreen` (`Switch` dark mode, `Slider` daily goal, xin quyền `POST_NOTIFICATIONS` bằng `rememberLauncherForActivityResult`).

---

## 4. Mẹo ôn tập nhanh trước giờ vấn đáp

- **Cấu trúc mỗi mục**: Mỗi phần lý thuyết đều có đủ 4 mục: *Khái niệm cốt lõi → Vị trí trong code → Lý do lựa chọn → Câu hỏi dự đoán*. Đọc khái niệm trước (kể cả khi chưa biết mobile), rồi mở đúng file code để thấy tận mắt.
- **Khi thầy hỏi "Vì sao không dùng cách khác?"**: Luôn bám vào mục **Lý do lựa chọn** (ví dụ: vì sao dùng Compose thay XML Views, vì sao dùng `StateFlow<UiState>` thay `LiveData` rời rạc, vì sao Room + DataStore thay SharedPreferences/SQLite thuần, vì sao `AppContainer` thay Hilt/Dagger).
- **Khi thầy yêu cầu mở code**: Dùng đúng đường dẫn file trong mục **Vị trí trong code** để chỉ chính xác hàm `@Composable` / `ViewModel` đang chạy. Mọi màn hình đều nằm dưới `app/src/main/java/com/ronansat/mobile/ui/<ten-man-hinh>/`.
- **Từ khóa phải thuộc lòng**: `@Composable`, State Hoisting, `StateFlow` + `update { it.copy(...) }`, `collectAsStateWithLifecycle()`, `Channel` one-shot event, `SavedStateHandle`, `DisposableEffect`, `BackHandler`, `LazyColumn`/`LazyVerticalGrid`, `SwipeToDismissBox`, `PullToRefreshBox`, `AsyncImage`, `NavHost` + `WindowSizeClass`, `RonanSatTheme` (Material 3).
