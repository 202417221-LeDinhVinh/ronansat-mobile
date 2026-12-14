# 06 — Kiểm thử tự động (Lesson 5) & So sánh Đa nền tảng (CLO3)

Tài liệu này giúp bạn trả lời các câu hỏi về **cách kiểm thử tự động theo cấu trúc AAA (Arrange–Act–Assert)** và **Local test vs Instrumented test** (`Lesson 5`), cũng như **lý do chọn Native Android so với đa nền tảng (CLO3)**.

> **Cho người mới bắt đầu**: Kiểm thử tự động (test) là viết code để "tự chấm" code của mình: chuẩn bị dữ liệu → chạy hàm cần test → so sánh kết quả. Chạy test trên máy tính (JVM) nhanh gấp nhiều lần so với cài app lên máy ảo/điện thoại thật.

---

## Phần 1: Kiểm thử tự động trên JVM (Local Test, AAA, Robolectric, MockWebServer, Compose Test)

- **Khái niệm cốt lõi**:
  - **Cấu trúc AAA (Arrange–Act–Assert)** (`Lesson 5`): Mỗi bài test tập trung vào 1 hành vi quan sát được, gồm 3 bước: **Arrange** (chuẩn bị dữ liệu) → **Act** (chạy hàm cần test) → **Assert** (kiểm tra kết quả).
  - **Local test (`src/test/`) vs Instrumented test (`src/androidTest/`)** (`Lesson 5`): Local test chạy trực tiếp trên JVM máy tính nên rất nhanh (phù hợp logic, `ScoreCalculator`, `ViewModel`); Instrumented test chạy trên máy thật/Emulator (chậm hơn, dùng cho UI/Navigation tích hợp sâu).
  - **Robolectric**: Giả lập môi trường Android (Context, Assets, SQLite) ngay trên JVM để chạy test cho Room Database (`inMemoryDatabaseBuilder`) **và cả Compose UI** mà không cần bật máy ảo.
  - **MockWebServer (OkHttp)**: Tạo một máy chủ HTTP giả trong bài test để trả về JSON thành công hoặc mã lỗi 500/mất mạng, kiểm tra `Retrofit` và `QuestionRepository` trong mọi tình huống.
  - **Compose UI Test (`createComposeRule`)**: Dựng thẳng composable cần test (ví dụ `LoginForm` với state giả), giả lập gõ phím/bấm nút (`performTextInput`, `performClick`), rồi assert trạng thái hiển thị (`assertIsDisplayed`, `assertIsNotEnabled`) — thay cho `ScreenshotTest` chụp màn hình Fragment thời XML (đã xóa).
- **Vị trí trong code**:
  - Các file test nằm trong `app/src/test/java/com/ronansat/mobile/` — **18 file, 98 tests, 0 failures** (kết quả build gần nhất): `ScoreCalculatorTest`, `LoginValidationTest`, `PracticeFilterTest`, `QuestionDaoTest`, `AttemptDaoTest` (in-memory Room), `QuestionRepositoryRefreshTest` (MockWebServer), `TestViewModelTest`, `TestTimerTest`, `ComposeScreensTest`, ...
  - `app/src/test/java/com/ronansat/mobile/ui/ComposeScreensTest.kt` (dòng 31–44): `@RunWith(RobolectricTestRunner::class) + @Config(sdk = [34]) + createComposeRule()`; mỗi test theo đúng AAA trên **form stateless** (`LoginForm`, `PracticeSetupForm`, `TestContent`, `ScoreRing` bọc `RonanSatTheme`) — ví dụ `loginForm_emptyFields_disablesContinue`: Arrange state trống → Act dựng form → Assert nút Continue bị disable.
  - `app/build.gradle.kts` (dòng 64–66, 110–121): `unitTests.isIncludeAndroidResources = true`; thư viện `junit`, `robolectric`, `truth`, `kotlinx-coroutines-test`, `androidx-room-testing`, `okhttp-mockwebserver`, `androidx-arch-core-testing`, `lifecycle-runtime-testing`, `compose-ui-test-junit4`.
  - `app/src/main/java/com/ronansat/mobile/RonanSatApp.kt` (dòng 25–30, 38–42): `isRobolectricEnvironment()` tự nhận biết môi trường test để dùng `Dispatchers.Unconfined` và `allowMainThreadQueries = true`.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao test form stateless thay vì test cả màn hình có ViewModel?* Đúng State Hoisting: `LoginForm` không biết ViewModel là gì nên test được độc lập, chạy nhanh, không cần database/mạng thật. ViewModel test riêng bằng `uiState.value` + `kotlinx-coroutines-test` (`TestViewModelTest`).
  - *Vì sao dùng Robolectric + In-memory Room + MockWebServer thay vì Instrumentation Test trên máy ảo?* Chạy trên JVM nhanh hơn gấp nhiều lần, ổn định, không phụ thuộc mạng thật hay phần cứng máy ảo, và kiểm soát được chính xác các kịch bản lỗi mạng (HTTP 500, JSON hỏng).
- **Câu hỏi dự đoán**:
  1. *Hỏi: Làm sao test được Retrofit (`QuestionRepository.refreshFromNetwork()`) mà không cần có Internet hay server thật?*
     - **Gợi ý**: Dùng `MockWebServer` của OkHttp để giả lập server cục bộ, truyền URL của `MockWebServer` vào `NetworkModule.questionApi(baseUrl)`, rồi nạp sẵn phản hồi JSON hoặc mã lỗi để kiểm tra.
  2. *Hỏi: Test Compose (`ComposeScreensTest`) kiểm tra được gì mà không cần mở app?*
     - **Gợi ý**: Dựng `LoginForm(state = LoginUiState(name = "", email = ""), ...)` rồi assert nút Submit disable; gõ email sai (`performTextInput`) rồi assert hiện lỗi — tất cả chạy trên JVM nhờ Robolectric, theo đúng AAA của `Lesson 5`.

---

## Phần 2: So sánh Native Android với Đa nền tảng (CLO3)

- **Khái niệm cốt lõi**:
  - **Native Android (Kotlin + Compose)**: Viết trực tiếp bằng ngôn ngữ và SDK chính thức của Google cho Android.
  - **Cross-platform (Flutter, React Native)**: Viết 1 bộ code (Dart hoặc JS/TS) để xuất ra cả Android và iOS.
  - **KMP (Kotlin Multiplatform)**: Chia sẻ phần logic/dữ liệu bằng Kotlin giữa Android & iOS, còn giao diện vẫn viết Native riêng cho từng hệ điều hành.
- **Vị trí trong code**:
  - Toàn bộ dự án `ronansat-mobile` được xây dựng 100% **Native Android** (`minSdk 24`, `targetSdk 35`, Compose + Material 3, Room, DataStore, NDK/JNI, Eclipse Paho) theo đúng yêu cầu đề cương môn học.
  - Phân tích đối chiếu được tổng hợp trong `README.md` và `docs/20-multiplatform.md`.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *So sánh nhanh ưu/nhược điểm*:
    - **Native Android + Compose (Project đang dùng)**:
      - *Ưu điểm*: Tối ưu hiệu năng, tiếp cận trực tiếp các API hệ thống (`ConnectivityManager`, `DefaultLifecycleObserver` + `DisposableEffect`, `NDK/JNI` gọi C trực tiếp, `Room`, `DataStore`) mà không cần qua cầu nối trung gian; UI khai báo bằng Kotlin nên refactor/dịch từ slide Compose sang code là 1-1; bám sát kiến thức cốt lõi của môn IT4785E.
      - *Nhược điểm*: Chỉ chạy trên Android; nếu muốn lên iOS phải viết lại (hoặc tách logic sang KMP).
    - **Flutter / React Native**:
      - *Ưu điểm*: Một codebase chạy cả Android & iOS, tiết kiệm nhân lực làm UI đa nền tảng.
      - *Nhược điểm*: Giao tiếp phần cứng/Native (như NDK/JNI, MQTT, Lifecycle sâu của Android) phải viết thêm Platform Channel / Native Module khá phức tạp; dung lượng file cài đặt lớn hơn.
    - **Kotlin Multiplatform (KMP)**:
      - *Ưu điểm*: Rất phù hợp nếu tương lai `ronansat-mobile` muốn mở rộng sang iOS, vì tầng Domain (`ScoreCalculator`, `PracticeFilter`, Models) viết bằng Kotlin thuần có thể dùng lại ngay trên iOS mà vẫn giữ được UI Native Android hiện tại.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Nếu sau này muốn phát hành app RonanSAT lên cả iOS thì hướng nào tốt nhất từ codebase hiện tại?*
     - **Gợi ý**: Dùng **Kotlin Multiplatform (KMP)** để chia sẻ tầng Domain (`ScoreCalculator`, `PracticeFilter`, Models) và Networking, còn giữ nguyên UI Native Android (Compose) và viết thêm UI SwiftUI cho iOS.
  2. *Hỏi: Với tính năng `NativeLab` (chạy hàm C qua JNI), nếu làm bằng Flutter hay React Native thì có làm được không?*
     - **Gợi ý**: Có thể nhưng phải đi vòng qua **Dart FFI / MethodChannel** (Flutter) hoặc **JSI / TurboModule** (React Native), phức tạp hơn nhiều so với gọi thẳng `external fun` qua JNI trong Native Android.
