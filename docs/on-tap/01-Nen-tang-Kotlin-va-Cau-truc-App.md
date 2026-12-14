# 01 — Nền tảng Kotlin & Cấu trúc ứng dụng Android (Lesson 0–4, Lesson 8)

Tài liệu này tổng hợp các kiến thức nền tảng về ngôn ngữ **Kotlin** (`Lesson 0–3`) và **cấu trúc ứng dụng Android + Manual DI** (`Lesson 4, 8`) đang được áp dụng trực tiếp trong `ronansat-mobile` (bản Jetpack Compose).

> **Cho người mới bắt đầu**: Kotlin là ngôn ngữ chính thức để viết app Android (thay thế Java). Phần 1 giải thích từng tính năng ngôn ngữ từ con số 0; Phần 2 giải thích app Android được "đóng gói" ra sao (Manifest, quyền, DI). Mọi mục đều có ví dụ là file thật trong project.

---

## Phần 1: Nền tảng Kotlin (Ch1: Cơ bản, Ch2: Hàm, Ch3: Lớp & Đối tượng)

### 1.1. Biến (`val`/`var`), Null Safety & Control Flow (`when`)

- **Khái niệm cốt lõi** (kể cả khi bạn chưa biết Kotlin):
  - `val` là biến chỉ gán giá trị một lần (an toàn, không bị thay đổi ngoài ý muốn); `var` là biến có thể gán lại. Quy tắc vàng: **luôn dùng `val` trừ khi bắt buộc gán lại**.
  - **Null safety**: Kotlin phân biệt rõ biến có thể mang giá trị rỗng (`String?`) và không thể rỗng (`String`), bắt buộc kiểm tra bằng `?.` (gọi an toàn) hoặc `?:` (giá trị mặc định) để tránh lỗi sập app `NullPointerException` — lỗi kinh điển của Java nơi mọi object đều có thể `null`.
  - `when` giống `switch-case` nâng cao, có thể kiểm tra khoảng giá trị (`in 90..100`) hoặc kiểu dữ liệu.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt` (dòng 22–57): Hàm `describe()` minh họa trực tiếp `val`/`var`, `nickname?.let { ... } ?: 0`, `when (score) { in 90..100 -> "A" ... }`. Danh sách trả về được hiển thị thật trên màn hình Giới thiệu: `app/src/main/java/com/ronansat/mobile/ui/about/AboutScreen.kt` (dòng 132) dùng `items(KotlinBasics.describe(), ...)` trong `LazyColumn`.
  - `app/src/main/java/com/ronansat/mobile/ui/login/LoginScreen.kt` (dòng 56–60): `LoginValidator.validate(name, email)` kiểm tra hợp lệ mỗi khi người dùng gõ; `UI` chỉ hiện lỗi (`showNameError`/`showEmailError`) khi đã gõ hoặc đã bấm Submit.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *So với Java*: Java cho phép mọi biến object đều có thể `null`, dễ gây crash khi chạy thực tế. Kotlin kiểm tra null ngay lúc biên dịch (compile-time), giúp app ổn định hơn và code ngắn gọn hơn rất nhiều.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Sự khác nhau giữa `val` và `var` là gì? Tại sao nên ưu tiên `val`?*
     - **Gợi ý**: `val` là read-only (không gán lại được), `var` gán lại được. Ưu tiên `val` giúp tránh lỗi thay đổi dữ liệu ngoài ý muốn và dễ kiểm soát luồng dữ liệu.
  2. *Hỏi: Toán tử `?.` và `?:` trong Kotlin dùng để làm gì?*
     - **Gợi ý**: `?.` chỉ gọi hàm/thuộc tính nếu đối tượng khác null; `?:` (Elvis) trả về giá trị dự phòng nếu vế trái bị null.

---

### 1.2. Hàm nâng cao: Default/Named Args, Extension, Higher-Order, Lambda & `inline`

- **Khái niệm cốt lõi**:
  - **Default & Named arguments**: Hàm có sẵn giá trị mặc định cho tham số; khi gọi có thể truyền theo tên tham số cho rõ nghĩa.
  - **Extension function**: Thêm hàm mới vào một kiểu dữ liệu có sẵn (như `Long`, `String`) mà không cần sửa code gốc của kiểu đó.
  - **Higher-order function & Lambda**: Hàm có thể nhận một hàm khác (lambda) làm tham số đầu vào — nền tảng của mọi UI Compose (`onClick = { ... }`, `onValueChange = { ... }`).
  - **`inline` function**: Khi biên dịch, compiler chép thẳng thân hàm vào chỗ gọi để tránh tốn bộ nhớ tạo đối tượng lambda.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/domain/scoring/ScoreCalculator.kt` (dòng 39–87): Hàm `score(questions, answers, weightOf: (Question) -> Double = { it.difficulty.weight })` dùng cả **default argument**, **named argument** và **higher-order function**; hàm `private inline fun scaledFor(...)` dùng **`inline`** để tối ưu vòng lặp tính điểm.
  - `app/src/main/java/com/ronansat/mobile/util/Extensions.kt`: Định nghĩa các extension như `String.isValidEmail()` (được `LoginValidator` dòng 31 gọi để kiểm tra email), `Long.formatAsTimer()`, `Int.toPercentOf()`. Timer trên màn hình thi hiển thị phút:giây từ `remainingSeconds` (`app/src/main/java/com/ronansat/mobile/ui/test/TestScreen.kt` dòng 224–225).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *So với viết nhiều hàm overload hoặc Utils class tĩnh trong Java*: Default args giảm số lượng hàm trùng lặp; Higher-order function cho phép truyền công thức tính trọng số câu hỏi linh hoạt (có trọng số hoặc không trọng số) mà không cần tạo nhiều class chiến lược rườm rà. Lambda còn là "ngôn ngữ mẹ đẻ" của Compose: mọi tương tác UI (`onClick`, `onValueChange`, `onCheckedChange`) đều là lambda được **hoist** lên ViewModel.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Extension function có thực sự sửa đổi class gốc không?*
     - **Gợi ý**: Không, về bản chất khi biên dịch nó chỉ là một hàm tĩnh (static method) nhận đối tượng làm tham số đầu tiên, nhưng giúp cú pháp gọi tự nhiên hơn.
  2. *Hỏi: Từ khóa `inline` trên `scaledFor` trong `ScoreCalculator` có tác dụng gì?*
     - **Gợi ý**: Vì `scaledFor` nhận một lambda `weightOf`, `inline` giúp tránh việc cấp phát bộ nhớ cho object lambda mỗi lần gọi.

---

### 1.3. Lớp & Đối tượng: `data class`, `sealed class`/`sealed interface`, `enum`, `object`, `interface`, Generics

- **Khái niệm cốt lõi**:
  - **`data class`**: Lớp chuyên chứa dữ liệu, Kotlin tự sinh sẵn `equals()`, `hashCode()`, `toString()`, `copy()` — `copy()` là chìa khóa của cập nhật state bất biến trong Compose (`_uiState.update { it.copy(...) }`).
  - **`sealed class` / `sealed interface`**: Hệ thống các lớp con đóng (biết trước toàn bộ các trạng thái có thể có). Khi dùng `when` không cần nhánh `else`.
  - **`enum class`**: Tập hợp các hằng số cố định (có thể kèm thuộc tính).
  - **`object`**: Tạo **Singleton** (duy nhất 1 thực thể trong suốt vòng đời app).
  - **Generics (`<T>`)**: Cho phép viết class/hàm dùng chung cho nhiều kiểu dữ liệu khác nhau mà vẫn an toàn kiểu.
- **Vị trí trong code**:
  - `data class`: `app/src/main/java/com/ronansat/mobile/domain/model/Question.kt`, `ScoreReport.kt`, và toàn bộ `*UiState.kt` của từng màn hình (ví dụ `app/src/main/java/com/ronansat/mobile/ui/test/TestUiState.kt`, `app/src/main/java/com/ronansat/mobile/ui/login/LoginUiState.kt`).
  - `sealed interface` một chiều cho sự kiện một lần: `TestEvent` (`TestUiState.kt` dòng 34–36), `LoginEvent` (`LoginUiState.kt` dòng 19–22); `sealed` cho trạng thái kết nối: `ConnectionState` (`app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt` dòng 26–31); `Result<T>` dùng Generics (`app/src/main/java/com/ronansat/mobile/domain/model/Result.kt`).
  - `enum class`: `Section.kt`, `Difficulty.kt` (`domain/model/`).
  - `object` & `interface`: `ScoreCalculator.kt` dòng 14–22 (`object ScoreCalculator : Scorer`).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao dùng `sealed interface` cho Event thay vì boolean cờ hiệu?* `sealed interface` ép `when` phải xử lý đủ mọi loại sự kiện lúc biên dịch; kết hợp `Channel` + `LaunchedEffect`, mỗi sự kiện điều hướng/Snackbar chỉ chạy đúng **1 lần**, không bị lặp lại khi xoay màn hình (lỗi kinh điển của `LiveData` giữ giá trị cũ).
- **Câu hỏi dự đoán**:
  1. *Hỏi: `sealed class` khác gì với `enum class`?*
     - **Gợi ý**: Mỗi hằng số trong `enum` chỉ có 1 thể hiện cố định, còn các lớp con của `sealed` có thể chứa dữ liệu khác nhau (ví dụ `NavigateToResult(val attemptId: Long)` mang theo id bài thi vừa nộp).
  2. *Hỏi: Vì sao `ScoreCalculator` được khai báo là `object` thay vì `class`?*
     - **Gợi ý**: Vì `ScoreCalculator` không lưu trạng thái (stateless), dùng `object` tạo Singleton giúp gọi trực tiếp mà không cần khởi tạo đối tượng nhiều lần.

---

## Phần 2: Cấu trúc ứng dụng Android (Ch4)

### 2.1. `AndroidManifest.xml` & Phân loại quyền (Permissions)

- **Khái niệm cốt lõi** (cho người chưa từng làm mobile):
  - `AndroidManifest.xml` là "hồ sơ khai sinh" của app: khai báo tên package, lớp `Application`, danh sách các `Activity`, quyền truy cập (`uses-permission`) và `intent-filter` (màn hình khởi động, deep link).
  - **Normal permissions** (`INTERNET`, `ACCESS_NETWORK_STATE`): Hệ thống tự cấp khi cài app.
  - **Dangerous / Runtime permissions** (`POST_NOTIFICATIONS` từ Android 13 / API 33+): Phải hỏi ý kiến người dùng lúc app đang chạy, qua `rememberLauncherForActivityResult` trong Compose.
- **Vị trí trong code**:
  - `app/src/main/AndroidManifest.xml` (dòng 4–41): Khai báo 3 quyền (`INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`), **một Activity duy nhất** `MainActivity` (`exported="true"`, `launchMode="singleTop"`) vừa là `MAIN/LAUNCHER` vừa giữ deep link `ronansat://practice` cho route `practice_setup`.
  - `app/src/main/java/com/ronansat/mobile/ui/settings/SettingsScreen.kt` (dòng 57–61): `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` xin quyền `POST_NOTIFICATIONS` khi bật thông báo phòng live.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao chỉ còn 1 Activity (`singleTop`) thay vì 4 Activity như trước?* Theo đúng `Lesson 7` (Single-Activity + Navigation Compose): một Activity tránh tốn tài nguyên tạo/hủy, deep link tái sử dụng đúng Activity đang mở (`singleTop`), toàn bộ điều hướng nằm trong một `NavHost` duy nhất, dễ kiểm soát back stack bằng `popUpTo`.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Quyền `INTERNET` và `POST_NOTIFICATIONS` khác nhau thế nào về cách xin quyền?*
     - **Gợi ý**: `INTERNET` là normal permission nên chỉ cần khai báo trong Manifest. `POST_NOTIFICATIONS` là runtime permission (từ API 33+), ngoài Manifest còn phải gọi hộp thoại xin quyền lúc chạy (như trong `SettingsScreen`).
  2. *Hỏi: Nếu xóa dòng `android:name=".RonanSatApp"` trong thẻ `<application>` thì chuyện gì xảy ra?*
     - **Gợi ý**: Android sẽ dùng lớp `Application` mặc định, khiến app crash ngay khi ép kiểu `(application as RonanSatApp).container`.

---

### 2.2. Lớp `Application`, Manual Dependency Injection (`AppContainer`), Resources & `BuildConfig`

- **Khái niệm cốt lõi**:
  - `Application` là đối tượng sống xuyên suốt từ lúc app mở đến khi app tắt hoàn toàn, thích hợp để giữ các thành phần dùng chung (Database, Repository, Network).
  - **Manual DI (`AppContainer`)**: Thay vì để mỗi màn hình tự `new` Database hay Retrofit (gây tốn RAM và khó test), toàn bộ phụ thuộc được tạo một lần trong `AppContainer` và truyền vào các ViewModel qua `RonanSatViewModelFactory`.
  - **Resources (`res/`)**: Tách toàn bộ chữ (`strings.xml`), màu sắc, kích thước, giao diện Sáng/Tối ra khỏi code Kotlin, truy cập qua `R` (hoặc `stringResource(R.string...)` trong Compose).
  - **`BuildConfig`**: Lớp tự sinh khi build, chứa biến cấu hình như `BuildConfig.QUESTIONS_BASE_URL` hay `BuildConfig.DEBUG`.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/RonanSatApp.kt` (dòng 38–42: `container by lazy {...}`; dòng 50–89: `AppContainer` chứa `database`, `userPreferences`/`session`, `networkMonitor`, 3 repository).
  - `app/build.gradle.kts` (dòng 13–54): `QUESTIONS_BASE_URL`, `minSdk = 24`, `targetSdk = 35`, bật `compose = true` + plugin `kotlin.compose` (thay cho `dataBinding`/`kapt` cũ), KSP cho Room/Moshi.
  - `app/src/main/java/com/ronansat/mobile/ui/common/RonanSatViewModelFactory.kt`: Tạo mọi ViewModel từ `AppContainer`, riêng `TestViewModel`/`ResultViewModel` còn nhận `SavedStateHandle` qua `extras.createSavedStateHandle()` để sống sót qua xoay màn hình.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao dùng Manual DI (`AppContainer`) mà không dùng Hilt hay Koin?* Đồ án có quy mô vừa (~13 route, 1 module `:app`), `AppContainer` giúp code rõ ràng, không cần thêm thư viện sinh code phức tạp của Hilt, build nhanh hơn và dễ giải thích luồng khởi tạo phụ thuộc khi vấn đáp.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Giải thích ý nghĩa 3 thông số `minSdk = 24`, `targetSdk = 35`, `compileSdk = 35` trong `build.gradle.kts`?*
     - **Gợi ý**: `minSdk 24` là phiên bản Android tối thiểu cài được app (Android 7.0); `compileSdk 35` là phiên bản SDK dùng để biên dịch code; `targetSdk 35` là phiên bản app cam kết tương thích hành vi hệ thống mới nhất (Android 15).
  2. *Hỏi: Vì sao không viết cứng (hardcode) chữ tiếng Anh trong code Kotlin mà phải đưa vào `strings.xml`?*
     - **Gợi ý**: Để dễ bảo trì, hỗ trợ đa ngôn ngữ sau này và tuân thủ chuẩn Android (tránh cảnh báo Lint). Trong Compose, đọc bằng `stringResource(R.string...)`.
