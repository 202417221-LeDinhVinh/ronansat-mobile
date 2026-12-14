# 02 — Giao diện Compose & Điều hướng (Lesson 4–7)

Tài liệu này tóm tắt cách `ronansat-mobile` xây dựng giao diện bằng **Jetpack Compose + Material 3** (`Lesson 4–6`) và điều hướng giữa các màn hình bằng **Navigation Compose** (`Lesson 7`).

> **Cho người mới bắt đầu**: Compose là cách viết UI mới của Android — thay vì vẽ giao diện bằng file XML rồi viết code Java/Kotlin "lái" từng View, bạn viết **hàm Kotlin** mô tả giao diện (`@Composable`). Khi dữ liệu (state) thay đổi, Compose tự vẽ lại phần cần thiết (gọi là **recomposition**). Không còn `findViewById`, không còn `Fragment`, không còn file `res/layout/*.xml`.

**Bảng ánh xạ XML cũ → Compose mới** (dùng khi giảng viên hỏi đối chiếu):

| XML / View Models cũ (đã xóa) | Compose hiện tại |
|---|---|
| `LinearLayout` (vertical/horizontal) | `Column` / `Row` |
| `FrameLayout` / `ScrollView` | `Box` / `Column` + `Modifier.verticalScroll(rememberScrollState())` |
| `TableLayout` + `TableRow` | `Column` của `Row` có cột `weight` (màn Native Lab) |
| `EditText` + `TextWatcher` | `OutlinedTextField(value, onValueChange)` + `KeyboardOptions`/`KeyboardActions` |
| `CheckBox` / `RadioButton` / `Switch` / `SeekBar` | `Checkbox` / `RadioButton` / `Switch` / `Slider` (+ `FilterChip`) |
| `RecyclerView` + Adapter | `LazyColumn` / `LazyVerticalGrid` (xem file `04`) |
| nav_graph.xml + Safe Args + Fragments (đã xóa) | `NavHost` + object `RonanSatRoutes` + `navArgument` |
| `ScoreRingView` (custom View) | `ScoreRing` (`Canvas` + `drawArc`) |
| `SwipeRefreshLayout` / `ItemTouchHelper` | `PullToRefreshBox` / `SwipeToDismissBox` |

---

## Phần 1: Hệ thống giao diện Compose & Widgets (Ch5)

### 1.1. Layout cơ bản: `Column`, `Row`, `Box`, `Modifier`

- **Khái niệm cốt lõi**:
  - **`@Composable`**: Hàm Kotlin được đánh dấu để "vẽ" UI. Hàm này **không trả về View**, mà mô tả giao diện cần vẽ ứng với dữ liệu hiện tại; Compose tự gọi lại (recompose) khi dữ liệu đổi.
  - **`Column`**: Xếp con theo chiều dọc (thay `LinearLayout` vertical). **`Row`**: Xếp con theo chiều ngang. **`Box`**: Chồng con lên nhau (thay `FrameLayout`).
  - **`Modifier`**: Chuỗi trang trí gắn vào mỗi composable (`Modifier.fillMaxWidth().padding(16.dp).clickable { ... }`) — thay cho hàng loạt thuộc tính `android:layout_*` trong XML.
  - **Cuộn trang**: `Modifier.verticalScroll(rememberScrollState())` cho trang ngắn; `LazyColumn` cho danh sách dài (xem file `04`).
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/ui/login/LoginScreen.kt` (dòng 93–96): `LoginForm` là `Column` với `verticalArrangement = Arrangement.spacedBy(12.dp)`.
  - `app/src/main/java/com/ronansat/mobile/ui/nativelab/NativeLabScreen.kt`: So sánh JNI vs Kotlin bằng `Column` của `Row` (thay `TableLayout` cũ).
  - `app/src/main/java/com/ronansat/mobile/ui/practice/PracticeSetupScreen.kt` (dòng 80–83): Form cuộn bằng `Column(...).verticalScroll(rememberScrollState())`.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao dùng Compose thay XML Views?* Theo đúng `Lesson 4–6` (Compose là chuẩn dạy hiện tại): UI là **hàm thuần của state** nên ít lỗi đồng bộ giao diện, không còn `findViewById`/`binding.lifecycleOwner`, mọi widget và theme đều là code Kotlin type-safe, dễ test bằng `createComposeRule`.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Recomposition là gì? Khi nào nó xảy ra?*
     - **Gợi ý**: Là việc Compose gọi lại các hàm `@Composable` khi state mà chúng đọc đã thay đổi, và chỉ vẽ lại phần bị ảnh hưởng. Ví dụ gõ 1 ký tự vào `OutlinedTextField` → `onValueChange` cập nhật `StateFlow` → màn hình recompose với chữ mới.
  2. *Hỏi: `Modifier` trong Compose tương đương với gì trong XML?*
     - **Gợi ý**: Tương đương toàn bộ thuộc tính `android:layout_width/height/margin/padding/background/clickable...`, nhưng viết dạng chuỗi nối (chain) ngay trong code Kotlin, có kiểm tra kiểu lúc biên dịch.

---

### 1.2. Widgets tương tác & State Hoisting (nâng state lên khỏi UI)

- **Khái niệm cốt lõi**:
  - **State Hoisting** (nguyên tắc bắt buộc của `Lesson 5`): composable hiển thị phải **stateless** — nó chỉ nhận `value` + callback `onValueChange`, còn state thật nằm ở ViewModel (hoặc composable cha). Nhờ đó cùng một form dùng được cho màn hình thật, preview và test.
  - **`OutlinedTextField`**: Ô nhập liệu Material 3, nhận `KeyboardOptions(keyboardType, capitalization, imeAction)` và `KeyboardActions(onDone)` — thay `EditText` + `TextWatcher` + `OnEditorActionListener`.
  - Các control chọn: `Checkbox` (chọn nhiều), `RadioButton` (chọn 1), `FilterChip` (lọc), `Switch` (bật/tắt), `Slider` (kéo chọn số) — thay `CheckBox`/`RadioGroup`/`ToggleButton`/`SeekBar`.
  - **`remember` vs `rememberSaveable`**: `remember` giữ giá trị qua các lần recompose; `rememberSaveable` còn sống sót qua **xoay màn hình** (ví dụ `showLeaveDialog`, `roomCode`, `gridMode`).
- **Vị trí trong code**:
  - `LoginScreen.kt` (dòng 40–75 + 81–92): `LoginScreen` (stateful, giữ `submitAttempted`) gọi `LoginForm` (stateless: `state`, `onNameChanged`, `onEmailChanged`, `onRememberMeChanged`, `onSubmit`). `OutlinedTextField` dùng `KeyboardOptions(capitalization = Words)` cho tên và `KeyboardType.Email + imeAction = Done` cho email (dòng 103–129); `Checkbox` "ghi nhớ tôi" (dòng 130–142).
  - `PracticeSetupScreen.kt` (dòng 40–68): `PracticeSetupScreen` thu `uiState` rồi gọi `PracticeSetupForm` stateless; form dùng `RadioButton` (chọn Section), `Checkbox` (chọn Domain), `FilterChip` (chọn độ khó), `Slider` (số câu), `Switch` (bấm giờ).
  - `app/src/main/java/com/ronansat/mobile/ui/settings/SettingsScreen.kt`: `Switch` (dark mode, hiện timer, thông báo live) và `Slider` (mục tiêu phút/ngày).
  - `TestScreen.kt` (dòng 76, 174–193): `TestScreen` thu `uiState` rồi gọi `TestContent` stateless (`state`, `onSelectChoice`, `onStudentResponseChanged`, `onToggleFlag`, `onPrevious`, `onNext`, `onSubmit`); dòng 111: `BackHandler` hiện dialog xác nhận rời phòng (thay `OnBackPressedDispatcher` cũ).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao tách `LoginForm`/`PracticeSetupForm` stateless thay vì viết tất cả trong một hàm?* Đúng State Hoisting (`Lesson 5`): form không biết ViewModel là gì nên test được độc lập — `app/src/test/java/com/ronansat/mobile/ui/ComposeScreensTest.kt` dựng thẳng `LoginForm`/`PracticeSetupForm` với state giả và kiểm tra bật/tắt nút, không cần khởi động cả app.
- **Câu hỏi dự đoán**:
  1. *Hỏi: State hoisting là gì? Cho ví dụ trong project?*
     - **Gợi ý**: Là việc đưa state ra khỏi composable con lên cha/ViewModel. Ví dụ `LoginForm` không tự giữ `name`/`email`, mà nhận `state: LoginUiState` và gọi ngược `onNameChanged` — chính `LoginViewModel` mới là nơi giữ và cập nhật state.
  2. *Hỏi: `remember` và `rememberSaveable` khác nhau thế nào?*
     - **Gợi ý**: `remember` mất giá trị khi Activity bị hủy-tạo lại (xoay màn hình); `rememberSaveable` tự lưu vào `savedInstanceState` nên sống sót (dùng cho `showLeaveDialog`, `roomCode`, `gridMode`).

---

### 1.3. Material 3 Theming & Accessibility (`RonanSatTheme`)

- **Khái niệm cốt lõi** (`Lesson 6 Part 2`):
  - **Material 3** (`MaterialTheme`): Hệ theme chuẩn của Compose gồm `colorScheme` (vai trò màu: `primary`/`onPrimary`, `surface`/`onSurface`, `error`...), `typography` và `shapes`. Mọi composable đọc màu/chữ từ `MaterialTheme` thay vì hardcode hex.
  - **Dark mode thật**: Hai bảng màu Light/Dark đầy đủ, chuyển đổi phản ứng theo `Flow` cài đặt (không cần `AppCompatDelegate`).
  - **Accessibility**: Ảnh trang trí đặt `contentDescription = null`; ảnh có thông tin phải có mô tả nghĩa; vùng chạm tối thiểu 48dp.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/ui/theme/Theme.kt` (dòng 20–151): `LightColorScheme`/`DarkColorScheme` ánh xạ đúng token Warm Studio (`primary = Brand`, `onPrimary = OnBrand` — **không chữ trắng trên nền vàng**), cộng `RonanSatExtraColors` (`success`, `info`, pastel...) qua `CompositionLocal`.
  - `app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt` (dòng 33–39): Đọc `darkMode` từ DataStore bằng `collectAsStateWithLifecycle` rồi gọi `RonanSatTheme(darkTheme = ...)` bọc toàn app.
  - `app/src/main/java/com/ronansat/mobile/ui/components/ScoreRing.kt` (dòng 41–47): `semantics { contentDescription = ... }` để trình đọc màn hình đọc được điểm số.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao theme là code Kotlin thay vì `themes.xml`/`styles.xml`?* Compose theme là type-safe (sai tên màu báo lỗi lúc biên dịch), đổi dark mode chỉ là recompose với bảng màu khác, và mọi màn hình (kể cả dialog, bottom sheet) tự nhất quán vì cùng đọc `MaterialTheme`.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Khi gạt Switch dark mode, chuyện gì xảy ra dưới góc nhìn Compose?*
     - **Gợi ý**: `SettingsViewModel` lưu vào DataStore → `MainActivity` đang `collectAsStateWithLifecycle(darkMode)` nhận giá trị mới → recompose `RonanSatTheme(darkTheme = true)` với `DarkColorScheme` → toàn app vẽ lại nền/chữ tối.
  2. *Hỏi: `contentDescription = null` trên Icon nghĩa là gì?*
     - **Gợi ý**: Báo cho dịch vụ accessibility (TalkBack) bỏ qua icon trang trí; chỉ icon/nội dung mang thông tin mới cần mô tả thật.

---

## Phần 2: Điều hướng Single-Activity với Navigation Compose (Ch6)

### 2.1. Routes, `NavHost`, Back stack & Deep Link

- **Khái niệm cốt lõi** (`Lesson 7` — Single-Activity architecture):
  - App chỉ có **1 `Activity`** (`MainActivity : ComponentActivity`), toàn bộ màn hình là các **route** (chuỗi định danh) trong **một `NavHost` duy nhất**.
  - **`NavController`**: Điều phối chuyển màn hình (`navigate(...)`, `popBackStack()`). **`popUpTo(route, inclusive)`**: Xóa các màn hình trung gian khỏi back stack khi chuyển tiếp (ví dụ nộp bài xong không cho Back về lại bài thi).
  - **Deep Link**: URI đặc biệt (`ronansat://practice`) mở thẳng một route từ bên ngoài app; khai báo trong Manifest **và** trên route (`navDeepLink { uriPattern }`).
  - **Tham số route**: Truyền qua query parameter (`test?sectionName=...&timed=...`) + `navArgument`, ViewModel đọc lại qua `SavedStateHandle` nên **sống sót qua xoay màn hình và process death**.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/ui/navigation/RonanSatNav.kt`: object `RonanSatRoutes` (dòng 93–132: 13 route + hàm dựng `result(id)`/`test(...)`); `RonanSatNavHost` (dòng 423–545) với `startDestination = SPLASH`; deep link `ronansat://practice` trên route `practice_setup` (dòng 463–466); `popUpTo(SPLASH, inclusive = true)` khi qua gate (dòng 430–438), `popUpTo(LOGIN, inclusive = true)` sau đăng nhập (dòng 445–448), `popUpTo(PRACTICE_SETUP)` khi nộp bài (dòng 497–500).
  - `TestScreen.kt` dòng 85–90: Thu `events` (Channel) trong `LaunchedEffect` để điều hướng **đúng 1 lần** tới `result/{attemptId}`; dòng 111: `BackHandler` hiện dialog xác nhận rời phòng (thay `OnBackPressedDispatcher` cũ).
  - `app/src/main/java/com/ronansat/mobile/ui/splash/SplashScreen.kt` (dòng 27–35): Route gate đọc `displayName` từ DataStore trong `LaunchedEffect` rồi gọi đúng một trong hai callback `onSignedIn`/`onSignedOut`.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao 1 `MainActivity` + 13 route thay vì nhiều Activity?* Chuyển màn hình mượt, chia sẻ chung `TopAppBar`/nav thích ứng/`SnackbarHost`, ít tốn tài nguyên hơn khởi tạo nhiều Activity, và back stack nằm gọn trong một `NavController` duy nhất — đúng kiến trúc Single-Activity của `Lesson 7`.
- **Câu hỏi dự đoán**:
  1. *Hỏi: `popUpTo(LOGIN) { inclusive = true }` sau khi đăng nhập dùng để làm gì?*
     - **Gợi ý**: Xóa route `login` khỏi back stack để người dùng bấm Back ở Home sẽ thoát app chứ không quay ngược lại màn hình đăng nhập (tương đương cờ `FLAG_ACTIVITY_CLEAR_TASK` thời nhiều-Activity).
  2. *Hỏi: Vì sao tham số bài thi đi qua `SavedStateHandle` thay vì biến nhớ trong ViewModel?*
     - **Gợi ý**: Biến thường mất khi process death (hệ thống kill app nền); `SavedStateHandle` được Navigation Compose bơm từ arguments của route nên `TestViewModel` dựng lại vẫn đọc được `sectionName`/`timed`/`questionIds` như cũ.

---

### 2.2. Adaptive Navigation, Intent & `rememberLauncherForActivityResult`

- **Khái niệm cốt lõi**:
  - **Adaptive UI** (`Lesson 7`): Cùng một `NavHost`, khung điều hướng thay đổi theo `WindowSizeClass` — điện thoại dọc dùng `NavigationBar` (dưới), tablet dùng `NavigationRail` (cạnh), màn hình lớn dùng `PermanentNavigationDrawer`.
  - **Explicit/Implicit Intent trong Compose**: Compose không có `startActivityForResult`; thay vào đó gọi `context.startActivity(...)` trực tiếp (chia sẻ, mở web, gửi email) và dùng `rememberLauncherForActivityResult` để mở hộp thoại hệ thống (chọn ảnh, xin quyền) + nhận kết quả type-safe.
- **Vị trí trong code**:
  - `RonanSatNav.kt` (dòng 171–299): `RonanSatAppRoot(widthSizeClass)` — `NavigationBar` khi `Compact` (dòng 226–238), `NavigationRail` khi `Medium` (dòng 244–256), `PermanentNavigationDrawer` khi `Expanded` (dòng 266–276); ẩn toàn bộ khung auth trên route `splash`/`login` (dòng 176); overflow menu (`DropdownMenu`) chia sẻ tiến độ bằng `ACTION_SEND` (dòng 180–201).
  - `app/src/main/java/com/ronansat/mobile/ui/about/AboutScreen.kt`: `ACTION_VIEW` mở website + `ACTION_SENDTO` gửi email, bọc trong `try-catch (ActivityNotFoundException)` qua `launchGuarded` (dòng 58–65, gọi ở 92–110); `PickVisualMedia` chọn ảnh học tập (dòng 53–55, 111–115).
  - `SettingsScreen.kt` (dòng 57–61): `RequestPermission()` xin `POST_NOTIFICATIONS`.
  - `AndroidManifest.xml` (dòng 22–40): `MainActivity` duy nhất + `<data android:scheme="ronansat" android:host="practice" />`.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao luôn bọc Implicit Intent trong `try-catch (ActivityNotFoundException)`?* Trên thiết bị/máy ảo không cài Gmail/trình duyệt, gọi `startActivity` với Implicit Intent sẽ crash app nếu không bắt ngoại lệ này — `AboutScreen.launchGuarded` hiện Snackbar thân thiện thay vì sập app.
- **Câu hỏi dự đoán**:
  1. *Hỏi: `rememberLauncherForActivityResult` hơn gì so với `startActivityForResult` cũ?*
     - **Gợi ý**: An toàn kiểu (mỗi launcher một contract riêng như `PickVisualMedia`/`RequestPermission`), callback tách biệt từng hành động thay vì dồn hết vào một `onActivityResult` khổng lồ với `requestCode`.
  2. *Hỏi: Adaptive navigation trong app gồm những dạng nào và đổi theo cái gì?*
     - **Gợi ý**: `NavigationBar` (Compact/phone) → `NavigationRail` (Medium/tablet) → `PermanentNavigationDrawer` (Expanded), đổi theo `calculateWindowSizeClass().widthSizeClass` đọc trong `MainActivity`.
