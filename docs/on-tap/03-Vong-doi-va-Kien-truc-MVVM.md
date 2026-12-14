# 03 — Vòng đời (Lifecycle), Unidirectional Data Flow & MVVM (Lesson 5, Lesson 7)

Tài liệu này giải thích cách `ronansat-mobile` (bản Compose) quản lý vòng đời màn hình (`Lesson 7`: lifecycle, xoay màn hình, process death), luồng dữ liệu một chiều **Unidirectional Data Flow** (`Lesson 5 & 7`) và mô hình **MVVM với `StateFlow<UiState>`**.

> **Cho người mới bắt đầu**: Vòng đời (lifecycle) là các giai đoạn app/màn hình trải qua (mở → hiện → ẩn → hủy). Xoay màn hình sẽ **hủy và tạo lại** Activity — nếu không lưu state đúng cách, bài thi đang làm sẽ mất trắng. MVVM là cách chia code: **View** (hàm Compose, chỉ vẽ) – **ViewModel** (giữ state, sống sót qua xoay màn hình) – **Model** (dữ liệu).

---

## Phần 1: Vòng đời trong thế giới Single-Activity Compose (Ch7)

### 1.1. Từ nhiều Activity/Fragment sang một `MainActivity` + lifecycle-aware Timer

- **Khái niệm cốt lõi**:
  - Vòng đời vẫn là `onCreate → onStart → onResume → onPause → onStop → onDestroy`, nhưng giờ chỉ còn **1 Activity**. Từng màn hình Compose "lắng nghe" vòng đời qua các **effect**: `LaunchedEffect` (chạy suspend khi key đổi/màn hình vào), `DisposableEffect` (đăng ký và **bắt buộc hủy** khi rời — dùng để gỡ observer, tránh rò rỉ).
  - **`DefaultLifecycleObserver`**: Cho một lớp độc lập (đồng hồ đếm ngược) tự chạy khi host `onStart` và tự dừng khi `onStop`, không cần viết code trong từng màn hình.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt` (dòng 27–40): `installSplashScreen()`, `enableEdgeToEdge()`, `setContent { RonanSatTheme { RonanSatAppRoot(...) } }` — toàn bộ vòng đời app hội tụ tại đây.
  - `app/src/main/java/com/ronansat/mobile/ui/test/TestTimer.kt` (dòng 14–46): `TestTimer : DefaultLifecycleObserver`, `onStart` → `resume()`, `onStop` → `pause()`; đếm bằng `Handler.postDelayed(1000ms)`, mỗi tick gọi `onTick(remainingSeconds)`, hết giờ gọi `onFinish()`.
  - `app/src/main/java/com/ronansat/mobile/ui/test/TestScreen.kt` (dòng 92–109): `remember(uiState.questions) { TestTimer(...) }` + `DisposableEffect(lifecycleOwner, timer) { addObserver(timer); onDispose { removeObserver(timer) } }` — vào màn hình thì gắn, rời màn hình thì gỡ sạch.
  - Mọi lần ghi log vòng đời/timer đều qua `AppLogger` (Logcat) — thay cho các lớp `LifecycleLoggingActivity/Fragment` thời XML (đã xóa).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao tách `TestTimer` thành `DefaultLifecycleObserver` thay vì `Handler` viết trực tiếp trong `TestScreen`?* Code sạch (một lớp một nhiệm vụ), không quên hủy callback khi màn hình dừng, không đếm giờ ngầm khi thí sinh đã thoát app; `DisposableEffect.onDispose` đảm bảo gỡ observer ngay cả khi Compose bỏ composition đột ngột.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Khi người dùng bấm nút Home để ẩn app xuống nền, những hàm vòng đời nào được gọi và timer ra sao?*
     - **Gợi ý**: Activity `onPause()` → `onStop()` → `TestTimer.onStop()` gọi `pause()` (gỡ callback `Handler`); quay lại app thì `onStart()` → `resume()`, đồng hồ chạy tiếp từ số giây còn lại.
  2. *Hỏi: `DisposableEffect` khác gì `LaunchedEffect`?*
     - **Gợi ý**: `LaunchedEffect` chạy một coroutine (dùng để `collect` Flow sự kiện một lần); `DisposableEffect` dùng cho tài nguyên cần **dọn dẹp** qua khối `onDispose` (gỡ `LifecycleObserver`, hủy listener).

---

### 1.2. Bảo toàn trạng thái: `rememberSaveable` + `SavedStateHandle`

- **Khái niệm cốt lõi**:
  - **Xoay màn hình / process death**: Hệ thống hủy Activity và dựng lại. State giữ bằng `remember` thường sẽ mất; muốn sống sót phải lưu vào `savedInstanceState` hoặc `SavedStateHandle` (túi lưu trữ gắn với `ViewModel`, hệ thống tự giữ giúp).
  - **`rememberSaveable`**: Phiên bản "nhớ dai" của `remember` cho state thuần UI (dialog mở hay không, Coderoom đã nhập, chế độ lưới/danh sách).
  - **`SavedStateHandle`**: Nơi ViewModel cất state nghiệp vụ (vị trí câu hỏi, đáp án đã chọn, cờ đánh dấu, giây còn lại) + nhận **arguments của route** từ Navigation Compose.
- **Vị trí trong code**:
  - `TestScreen.kt` (dòng 79–82): `showLeaveDialog`, `showSubmitDialog`, `showNavigator`, `timerFinished` dùng `rememberSaveable` — xoay màn hình không mất dialog đang mở.
  - `app/src/main/java/com/ronansat/mobile/ui/test/TestViewModel.kt` (dòng 36–80, 191–208): Đọc `sectionName`/`domainNames`/`timed`/`questionIds` từ `SavedStateHandle` (chính là `navArgument` của route `test?...`); `saveState()` ghi `currentIndex`, đáp án, cờ, `remainingSeconds` vào handle mỗi lần đổi; `onTimerTick` (dòng 150–154) vừa cập nhật `_uiState` vừa ghi `KEY_REMAINING_SECONDS`.
  - `app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveRoomScreen.kt` (dòng 41–43), `QuestionBankScreen.kt` (dòng 61): `roomCode`/`message`/`gridMode` bằng `rememberSaveable`.
  - `AndroidManifest.xml` giữ `launchMode="singleTop"` cho `MainActivity`: nhận deep link `ronansat://practice` thì tái sử dụng Activity sẵn có thay vì chồng thêm bản sao.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao đáp án + đồng hồ nằm trong `SavedStateHandle` chứ không phải `rememberSaveable` trong composable?* Đáp án là **state nghiệp vụ** thuộc về ViewModel (còn dùng để chấm điểm, lưu Room); `SavedStateHandle` sống cùng ViewModel qua xoay màn hình **và** process death, trong khi `rememberSaveable` chỉ phù hợp state thuần hiển thị.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Đang làm bài thi mà xoay ngang màn hình thì chuyện gì xảy ra?*
     - **Gợi ý**: Activity cũ hủy (`onStop` tạm dừng timer) và tạo lại; `TestViewModel` mới đọc lại `SavedStateHandle` (vị trí câu, đáp án, cờ, giây còn lại) nên thi tiếp đúng chỗ cũ, không đếm lại từ đầu.
  2. *Hỏi: `launchMode="singleTop"` trên `MainActivity` có tác dụng gì?*
     - **Gợi ý**: Nếu `MainActivity` đã ở đỉnh stack (ví dụ nhận deep link `ronansat://practice`), hệ thống tái sử dụng chính Activity đó thay vì tạo thêm bản sao mới chồng lên.

---

## Phần 2: MVVM + Unidirectional Data Flow với `StateFlow<UiState>` (Ch8)

### 2.1. MVVM, `ViewModel`, `StateFlow`, `Channel` Event & `ViewModelProvider.Factory`

- **Khái niệm cốt lõi** (đọc kỹ nếu chưa từng làm mobile):
  - **MVVM**: Chia code làm 3 phần — **View** (hàm `@Composable`: chỉ vẽ theo state + chuyển thao tác người dùng thành gọi hàm), **ViewModel** (giữ state, gọi Repository, **sống sót qua xoay màn hình**), **Model** (Repository, Room, `ScoreCalculator`).
  - **Unidirectional Data Flow (UDF)**: Dữ liệu chảy **một chiều**: `ViewModel` phơi **một** `StateFlow<UiState>` bất biến → View `collect` và vẽ; người dùng thao tác → View gọi hàm ViewModel (`onNameChanged`, `selectChoice`, `finish`) → ViewModel `_uiState.update { it.copy(...) }` → state mới chảy xuống. Không có đường "vẽ ngược" từ View lên state.
  - **`StateFlow`**: Hộp chứa state có khả năng "nhận biết vòng đời" — chỉ cập nhật UI khi màn hình đang hoạt động; luôn giữ **giá trị mới nhất** nên màn hình mới mở đọc được ngay.
  - **`Channel`/`SharedFlow` một lần**: Vì `StateFlow` giữ giá trị cũ (màn hình mới sẽ đọc lại), các sự kiện **chỉ được chạy 1 lần** (điều hướng, Snackbar) phải đi qua `Channel` + thu trong `LaunchedEffect` — thay cho wrapper `Event<T>` thời `LiveData` (đã xóa).
  - **`RonanSatViewModelFactory`**: Bộ tạo ViewModel tùy chỉnh để truyền `AppContainer` (+ `SavedStateHandle` qua `createSavedStateHandle()`) vào constructor.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/ui/common/RonanSatViewModelFactory.kt`: Tạo mọi ViewModel từ `AppContainer`; riêng `TestViewModel`/`ResultViewModel` nhận thêm `extras.createSavedStateHandle()`.
  - `TestViewModel.kt` (dòng 72–88): `_uiState: MutableStateFlow` (nội bộ) + `uiState: StateFlow` (chỉ đọc); `_events: Channel<TestEvent>` + `events: Flow` (dòng 85–88); mọi thay đổi qua `_uiState.update { ...copy(...) }` (dòng 93–163); `finish()` (dòng 165–180) lưu Room rồi `trySend(NavigateToResult(id))`.
  - `TestScreen.kt` (dòng 76, 84–90): `val uiState by viewModel.uiState.collectAsStateWithLifecycle()` + `LaunchedEffect(viewModel) { viewModel.events.collect { ... onFinished(event.attemptId) } }` — mẫu chuẩn lặp lại ở `LoginScreen` (dòng 45–54), `HistoryScreen` (dòng 51–64), `QuestionBankScreen` (dòng 63–69), `ResultScreen` (dòng 61–67).
  - `app/src/main/java/com/ronansat/mobile/ui/home/HomeViewModel.kt` (dòng 33–48): Biến thể nâng cao — `combine(statsRepository.stats, session.displayName) { ... }.stateIn(viewModelScope, WhileSubscribed(5_000), HomeUiState())`, gộp 2 Flow (Room + DataStore) thành một `UiState`.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao một `StateFlow<UiState>` thay vì nhiều `LiveData` rời rạc?* Một nguồn sự thật duy nhất: màn hình không bao giờ rơi vào trạng thái "nửa nạc nửa mỡ" (ví dụ `currentIndex` mới nhưng `answers` cũ); cập nhật nguyên tử bằng `copy()`; `when` trên `UiState`/`Event` bắt xử lý đủ nhánh lúc biên dịch.
  - *Vì sao sự kiện một lần phải qua `Channel` chứ không nhét vào `UiState`?* `StateFlow` phát lại giá trị cuối cho collector mới — nếu cờ `navigateToResult` nằm trong state, xoay màn hình sẽ điều hướng lần nữa. `Channel` tiêu thụ xong là hết.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Tại sao `ViewModel` không được giữ tham chiếu trực tiếp đến `Context` của `Activity` hay View?*
     - **Gợi ý**: Vì `ViewModel` sống lâu hơn `Activity` khi xoay màn hình; giữ `Activity` cũ gây rò rỉ bộ nhớ. Chỉ dùng `Application` context (như `HomeViewModel` nhận `AppContainer`).
  2. *Hỏi: `collectAsStateWithLifecycle()` khác gì `collectAsState()` thường?*
     - **Gợi ý**: Bản `WithLifecycle` chỉ collect khi lifecycle đạt trạng thái hiển thị (STARTED), tự dừng khi màn hình nền — tiết kiệm tài nguyên và đúng chuẩn `Lesson 7`; toàn bộ 12 màn hình trong project đều dùng bản này.

---

### 2.2. State Hoisting + `UiState` bất biến (thay Data Binding hai chiều)

- **Khái niệm cốt lõi**:
  - Thời XML dùng **Data Binding hai chiều** (`@={}` + `@BindingAdapter`): XML tự đọc/ghi `MutableLiveData`. Thời Compose dùng **UDF + State Hoisting**: composable con hoàn toàn bị động (nhận `value` + `onValueChange`), ViewModel là nơi duy nhất được phép đổi state.
  - Mỗi màn hình có đúng một `data class <Tên>MànHình>UiState` bất biến chứa **mọi thứ màn hình cần vẽ** (danh sách, vị trí, cờ loading, lỗi) + một `sealed interface <Tên>Event` cho hiệu ứng một lần.
- **Vị trí trong code**:
  - `TestUiState.kt` (toàn file 36 dòng): `data class TestUiState(questions, currentIndex, answers, flags, remainingSeconds, studentResponse, isSubmitting)` + `currentQuestion`/`isLastQuestion` dẫn xuất + `sealed interface TestEvent { NavigateToResult(attemptId) }`.
  - `LoginUiState.kt` (22 dòng): `LoginUiState(name, email, rememberMe, isSubmitting)` + `LoginEvent.NavigateToMain`.
  - Các `*UiState.kt` còn lại (`Home`, `PracticeSetup`, `Result`, `History`, `ErrorLog`, `QuestionBank`, `LiveRoom`, `Settings`) tuân cùng một mẫu.
  - `app/build.gradle.kts` (dòng 51–54): `buildFeatures { buildConfig = true; compose = true }` — không còn `dataBinding`/`viewBinding`/`kapt`; Room + Moshi dùng **KSP** (dòng 81, 88).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *So sánh Data Binding hai chiều và UDF một chiều:* Two-way binding tiện nhưng luồng dữ liệu khó truy vết (XML cũng đổi được state, dễ vòng lặp cập nhật); UDF ép mọi thay đổi đi qua đúng một cửa là hàm ViewModel nên dễ debug, dễ test (gọi hàm → assert `uiState.value`), và là kiến trúc chuẩn `Lesson 7` (`TodoUiState`).
- **Câu hỏi dự đoán**:
  1. *Hỏi: Khi người dùng bấm chọn đáp án A, luồng dữ liệu chạy qua những đâu?*
     - **Gợi ý**: `RadioButton onClick` → `viewModel.selectChoice("A")` → `_uiState.update { it.copy(answers = ...) }` (+ `saveState()` vào `SavedStateHandle`) → `StateFlow` phát giá trị mới → `collectAsStateWithLifecycle()` recompose, đáp án A hiện trạng thái đã chọn.
  2. *Hỏi: Vì sao `UiState` phải là `data class` bất biến mà không dùng `var` rời rạc?*
     - **Gợi ý**: Bất biến + `copy()` cho cập nhật nguyên tử (không bao giờ đọc phải state đang dở), `equals()` tự sinh giúp Compose/`StateFlow` so sánh và bỏ qua recompose thừa.
