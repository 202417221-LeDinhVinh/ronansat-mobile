# Hướng dẫn tự học — RonanSAT Mobile

Tài liệu này giúp bạn tự học toàn bộ sản phẩm RonanSAT Mobile, dành cho người mới với
Android. Giữ nguyên tên kỹ thuật tiếng Anh (Activity, ViewModel, …) và giải thích nghĩa
tiếng Việt.

## Mục lục

1. Lộ trình học theo buổi
2. Giải thích từng chương 1–13
3. Luồng chạy chính của app
4. Cách build / chạy / demo
5. Bài tập nhỏ tự làm
6. Câu hỏi thầy có thể hỏi (tiếng Việt)
7. Cách tự kiểm tra

## 1. Lộ trình học theo buổi (5 buổi)

### Buổi 1 — Tổng quan và cấu trúc (Ch1–Ch4)

- Đọc: `docs/01-overview.md`, `docs/03-architecture.md`, `docs/04-project-structure.md`
- Mở code: `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/ronansat/mobile/RonanSatApp.kt`,
  `app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt`
- Tự làm: đổi màu token primary trong `res/values/colors.xml` và chạy lại app.
- Tự kiểm tra: trả lời được "app có mấy Activity, mấy permission, minSdk là bao nhiêu".

### Buổi 2 — Giao diện và điều hướng (Ch5–Ch6)

- Đọc: `docs/05-kotlin-basics.md` (nếu có), `docs/07-ui-layouts-widgets.md`, `docs/08-navigation.md`
- Mở code: `MainActivity.kt`, `nav_graph.xml`, `fragment_practice_setup.xml`
- Tự làm: thêm một item vào menu drawer và xử lý trong `onDrawerItemSelected`.
- Tự kiểm tra: mở deep link `ronansat://practice` và xem app đi đúng màn.

### Buổi 3 — Vòng đời và kiến trúc UI (Ch7–Ch8)

- Đọc: `docs/09-lifecycle.md`, `docs/10-ui-architecture-mvvm.md`
- Mở code: `LifecycleLoggingActivity.kt`, `TestTimer.kt`, `BindingAdapters.kt`, `RonanSatViewModelFactory.kt`
- Tự làm: thêm một `@BindingAdapter` mới (ví dụ ẩn view khi null).
- Tự kiểm tra: xoay màn hình test, xem timer còn thời gian cũ.

### Buổi 4 — Dữ liệu và danh sách (Ch9–Ch10)

- Đọc: `docs/11-persistence-room-coroutines.md`, `docs/12-recyclerview.md`
- Mở code: `RonanSatDatabase.kt`, `QuestionDao.kt`, `AttemptRepository.kt`, `ResultAdapter.kt`
- Tự làm: thêm một field mới vào `Question` (Room) và cập nhật converter.
- Tự kiểm tra: chạy `QuestionDaoTest` và `AttemptDaoTest`.

### Buổi 5 — Mạng, native, IoT, kiểm thử (Ch11–Ch13)

- Đọc: `docs/13-networking.md`, `docs/14-ndk-jni.md`, `docs/15-mqtt-iot.md`, `docs/16-testing.md`
- Mở code: `NetworkMonitor.kt`, `QuestionRepository.kt`, `native-lib.c`, `LiveRoomClient.kt`
- Tự làm: thêm một câu hỏi vào `app/src/main/assets/questions_rw.json` và chạy `QuestionParserTest`.
- Tự kiểm tra: publish tin MQTT bằng `mosquitto_pub` và thấy app nhận.

## 2. Giải thích từng chương 1–13 (cho người mới)

### Ch1 — Kotlin cơ bản và Android SDK

Khái niệm (cái gì): Kotlin là ngôn ngữ chính của app; `val`/`var` (bất biến/có thể gán), null safety (`?`,
`?.`, `?:`), `when`, vòng lặp, collection. Android SDK là bộ công cụ/API để viết app Android.
Vì sao: Kotlin an toàn null và ngắn gọn; SDK cung cấp Activity, View, Intent… để app chạy trên điện thoại.
App dùng thế nào: `KotlinBasics.kt` tính toán và hiển thị kết quả trên About; `Extensions.kt` thêm hàm tiện ích.
Từng bước: mở About → đọc từng concept → so sánh với code trong `KotlinBasics.kt:22-280` → chạy thử output.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:22-280`,
`app/src/main/java/com/ronansat/mobile/util/Extensions.kt:10-53`.

### Ch2 — Hàm Kotlin

Khái niệm: default/named args (gọi hàm không cần đủ tham số), extension function (thêm hàm cho kiểu có sẵn),
higher-order function (nhận/trả hàm), lambda (hàm ẩn danh), inline (tránh cấp phát lambda), vararg (nhiều tham số).
Vì sao: giúp code ngắn, tái sử dụng, biểu đạt ý định rõ ràng.
App dùng thế nào: `greet()` (default args), `String.shout()` (extension), `applyTwice` (higher-order),
`trace` (inline), `sumAll` (vararg), `ScoreCalculator.score(..., weightOf)` (higher-order).
Từng bước: mở About → tìm concept → mở `KotlinBasics.kt:135-174` → đối chiếu `ScoreCalculator.kt:39-43`.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/util/KotlinBasics.kt:135-174`,
`app/src/main/java/com/ronansat/mobile/domain/scoring/ScoreCalculator.kt:39-43`.

### Ch3 — Lớp và đối tượng

Khái niệm: data class (tự sinh equals/hashCode/copy), sealed class/interface (hệ đóng, `when` bắt buộc đầy đủ),
enum (tập hằng số), object singleton, companion object (factory trong class), interface, generics (tham số kiểu),
lateinit/by lazy (khởi tạo muộn), scope functions (let/apply/also/run/with).
Vì sao: mô hình hoá dữ liệu SAT, trạng thái UI và kết quả một cách an toàn kiểu.
App dùng thế nào: `Question`/`AnswerChoice` (data class), `UiState` (sealed interface), `Result<T>` (sealed + generic),
`Section`/`Domain`/`Difficulty` (enum), `ScoreCalculator`/`NativeScore` (object).
Từng bước: mở `UiState.kt:7-12` và `Result.kt:7-10` → đọc sealed → mở `Section.kt`/`Difficulty.kt` → xem enum có property.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/domain/model/UiState.kt:7-12`,
`app/src/main/java/com/ronansat/mobile/domain/model/Result.kt:7-10`.

### Ch4 — Cấu trúc app

Khái niệm: AndroidManifest (khai báo permission/activity/deep link), resources (strings/colors/dimens/styles),
R (sinh ID tài nguyên), Logcat (xem log), BuildConfig (hằng số sinh lúc build).
Vì sao: manifest là "bản khai" cho hệ điều hành; resources tách dữ liệu khỏi code; Logcat giúp debug vòng đời.
App dùng thế nào: `AndroidManifest.xml` khai báo 4 activity + permission + deep link; `RonanSatApp.kt` khởi tạo
`AppContainer`; `AppLogger.kt` ghi log; `build.gradle.kts` sinh `QUESTIONS_BASE_URL`.
Từng bước: mở manifest → đọc permission/exported/deep link → mở `RonanSatApp.kt:50-89` → xem DI thủ công.
Đường dẫn: `app/src/main/AndroidManifest.xml:1-59`,
`app/src/main/java/com/ronansat/mobile/RonanSatApp.kt:50-89`.

### Ch5 — GUI cơ bản

Khái niệm: các ViewGroup (LinearLayout, RelativeLayout, ConstraintLayout, TableLayout, GridLayout, FrameLayout)
và widget (TextView, EditText, Button, ImageView, ImageButton, ToggleButton, CheckBox, RadioButton, SeekBar, Switch (Settings));
sự kiện click/long-click/text-change/checked-change.
Vì sao: XML Views làm rõ từng widget; syllabus yêu cầu thấy widget thật.
App dùng thế nào: Practice setup dùng RadioGroup/CheckBox/chips/ToggleButton (timed); Settings dùng MaterialSwitch;
result breakdown dùng TableLayout; score ring là custom view.
Từng bước: mở `fragment_practice_setup.xml` → nhận diện widget → mở `fragment_settings.xml` → thấy Switch → mở
`ScoreRingView.kt`.
Đường dẫn: `app/src/main/res/layout/fragment_practice_setup.xml`,
`app/src/main/res/layout/fragment_settings.xml`.

### Ch6 — Điều hướng

Khái niệm: nhiều Activity + Intent explicit/implicit (kèm extras, registerForActivityResult); AppBar, options/context/popup menu,
NavigationDrawer; Fragment; Navigation Component graph + Safe Args; back tùy chỉnh qua OnBackPressedDispatcher; deep link.
Vì sao: tách màn hình, điều hướng an toàn kiểu, hỗ trợ deep link từ bên ngoài.
App dùng thế nào: `MainActivity.kt` wiring drawer + bottom nav + NavHost; About dùng implicit intents;
deep link `ronansat://practice` mở practice setup.
Từng bước: chạy `adb shell am start -a android.intent.action.VIEW -d ronansat://practice` → thấy app mở đúng màn →
mở drawer/bottom nav → mở About từ overflow menu.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/ui/MainActivity.kt:44-77`,
`app/src/main/AndroidManifest.xml:45-50`.

### Ch7 — Vòng đời

Khái niệm: base class log mọi callback; `DefaultLifecycleObserver` (TestTimer pause khi stop); `savedInstanceState`/
`SavedStateHandle`; launchMode/backstack.
Vì sao: điện thoại xoay/đổi config không mất dữ liệu; timer phải pause khi background.
App dùng thế nào: `LifecycleLoggingActivity/Fragment` ghi callback; `TestTimer` pause/resume qua onStart/onStop;
`MainActivity` dùng `singleTop`.
Từng bước: mở Settings → cuộn lifecycle log → xoay màn Test → kiểm tra timer còn thời gian cũ → xem log `TestTimer`.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/ui/common/LifecycleLoggingActivity.kt:17-56`,
`app/src/main/java/com/ronansat/mobile/ui/test/TestTimer.kt:34-46`.

### Ch8 — Kiến trúc UI (MVVM)

Khái niệm: MVVM (View quan sát ViewModel, ViewModel gọi repository), LiveData (+ MediatorLiveData/map),
data binding layouts (`<layout>`, `<data>`, two-way `@={}`), `@BindingAdapter`, `ViewModelProvider.Factory`.
Vì sao: tách UI khỏi logic, tự động cập nhật khi dữ liệu đổi, tránh leak view.
App dùng thế nào: `BindingAdapters.kt` (6 adapter), `RonanSatViewModelFactory.kt` tạo ViewModel từ `AppContainer`,
các ViewModel trong `ui/`.
Từng bước: mở layout có `<layout>` → xem expression → mở `BindingAdapters.kt:18-99` → mở factory `:16-41`.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/ui/common/BindingAdapters.kt:18-99`,
`app/src/main/java/com/ronansat/mobile/ui/common/RonanSatViewModelFactory.kt:16-41`.

### Ch9 — Lưu trữ (Persistence)

Khái niệm: Room (entity/DAO/Flow/suspend/relation/TypeConverter/exportSchema), DataStore Preferences, Repository,
Coroutine (viewModelScope, Dispatchers.IO, withContext, async), Flow; DAO test với Robolectric + in-memory Room.
Vì sao: single source of truth là Room; network chỉ refresh cache; test deterministic offline.
App dùng thế nào: `RonanSatDatabase.kt`, `QuestionDao.kt`, `AttemptRepository.kt` (transaction insert attempt+answers),
`SessionStore.kt`, `QuestionRepository.kt` (sync).
Từng bước: làm bài test 3 câu → mở History/Error log → xem attempt đã lưu → mở `AttemptRepository.kt:26-62`.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/data/repository/AttemptRepository.kt:26-62`,
`app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:60-79`.

### Ch10 — RecyclerView nâng cao

Khái niệm: ListAdapter + DiffUtil, data binding trong ViewHolder, nhiều view type, GridLayoutManager + SpanSizeLookup,
ItemTouchHelper swipe, click listener qua lambda.
Vì sao: danh sách lớn cập nhật hiệu quả, không flicker, hỗ trợ grid/swipe.
App dùng thế nào: `ResultAdapter.kt` (header/question/summary), `LiveMessageAdapter.kt` (announcement/countdown/chat),
`QuestionBankFragment.kt` (grid toggle), `HistoryFragment.kt` (swipe delete).
Từng bước: mở Result → chỉ ra header/TableLayout/review → mở `ResultAdapter.kt` → mở Question bank → toggle grid.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/ui/result/ResultAdapter.kt`,
`app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveMessageAdapter.kt`.

### Ch11 — Internet

Khái niệm: permission, ConnectivityManager network check, Retrofit + Moshi + OkHttp logging, repository sync remote JSON
vào Room (offline first), Coil image loading (placeholder/error), Retrofit test với MockWebServer.
Vì sao: app vẫn dùng được offline; ảnh tải lazy; test không phụ thuộc mạng thật.
App dùng thế nào: `NetworkMonitor.kt` (Flow online/offline), `QuestionRepository.kt` (async fetch RW+Math, upsert),
`BindingAdapters.kt` (imageUrl), `QuestionApiTest.kt`.
Từng bước: tắt mạng → thấy offline banner → bật lại → pull-to-refresh Question bank → đọc Snackbar → tap diagram full-screen.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/data/remote/NetworkMonitor.kt:18-50`,
`app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt:55-79`.

### Ch12 — NDK/JNI

Khái niệm: CMake build `libronansat-native.so`, `System.loadLibrary`, `external fun` (string, scaled score, mean/stddev),
3 ABI, safe fallback khi lib thiếu.
Vì sao: minh hoạ gọi code C từ Kotlin và đo hiệu năng.
App dùng thế nào: `NativeScore.kt` (isAvailable + Kotlin reference), `native-lib.c`, `NativeLabFragment.kt`
(100k iterations, `System.nanoTime()`).
Từng bước: mở Native lab → đọc greeting → tap Run benchmark → so sánh cột C/Kotlin và thời gian.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt:13-43`,
`app/src/main/cpp/native-lib.c:29-94`.

### Ch13 — IoT

Khái niệm: MQTT pub/sub qua Eclipse Paho tới broker HiveMQ, topic `ronansat/live/<room>`, QoS 0,
3 message types (announcement/countdown/chat), JSON parse/serialize; GPIO/UART cần hardware/Android Things.
Vì sao: mô phỏng phòng thi trực tuyến; điện thoại không có GPIO nên ESP32 điều khiển phần cứng.
App dùng thế nào: `LiveRoomClient.kt` (connect/subscribe/publish), `LiveMessage.kt`, `LiveRoomFragment.kt`,
`LiveRoomNotifier.kt` (countdown notification).
Từng bước: mở Live room → connect `demo` → publish 2 lệnh `mosquitto_pub` → thấy message → background app → thấy notification.
Đường dẫn: `app/src/main/java/com/ronansat/mobile/mqtt/LiveRoomClient.kt:54-93`,
`app/src/main/java/com/ronansat/mobile/mqtt/LiveMessage.kt:23-56`.

## 3. Luồng chạy chính của app

1. `SplashActivity` hiển thị branding, đọc session trong DataStore, chuyển tới `LoginActivity` hoặc
   `MainActivity`.
2. `LoginActivity`: nhập tên + email, validate, "remember me", lưu session.
3. `MainActivity`: AppBar + NavigationDrawer + BottomNavigationView + NavHostFragment.
4. Home: lời chào, thống kê, nút bắt đầu luyện tập.
5. Practice setup: chọn section, domain, difficulty, số câu, timed.
6. Test: một câu mỗi lần, timer, navigator grid, mark for review.
7. Result: điểm, breakdown theo domain, danh sách câu hỏi.
8. History: các lần làm trước (Room), vuốt để xoá.
9. Error log: câu sai nhóm theo domain.
10. Question bank: offline-first Retrofit sync, Coil images.
11. Live room: MQTT announcements/countdowns/chat.
12. Native lab: so sánh C vs Kotlin.
13. Settings/About: theme, notification permission, lifecycle log, intents.

## 4. Cách build / chạy / demo

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
```

Hoặc dùng `powershell -File tools\build.ps1` (thêm `-Lint`).

Demo deep link:
```powershell
adb shell am start -a android.intent.action.VIEW -d ronansat://practice
```

MQTT thử nghiệm:
```bash
mosquitto_pub -h broker.hivemq.com -t ronansat/live/demo -m '{"type":"announcement","text":"Doors open at 9","sender":"Coach Lee","sentAt":1700000000000}'
```

## 5. Bài tập nhỏ tự làm

1. Đổi màu token primary trong `res/values/colors.xml` và chạy lại.
2. Thêm một câu hỏi vào `app/src/main/assets/questions_rw.json` và chạy `QuestionParserTest`.
3. Thêm một field Room (ví dụ `tags`) và cập nhật converter + entity.
4. Gửi tin MQTT bằng `mosquitto_pub` và thấy app nhận.
5. Thêm một `@BindingAdapter` mới (ví dụ ẩn view khi null).
6. Thêm một item vào menu drawer và xử lý trong `onDrawerItemSelected`.

Cách tự kiểm tra: build + test pass, app chạy, màn hình hiển thị đúng.

## 6. Câu hỏi thầy có thể hỏi (tiếng Việt)

**Câu 1. App này làm gì?**
App luyện SAT trên Android: 48 câu gốc, timed practice, chấm điểm, error log, question bank offline,
JNI lab, MQTT live room.

**Câu 2. Vì sao dùng XML Views chứ không Compose?**
Syllabus dạy layout, widget, fragment, data binding, RecyclerView; XML làm rõ từng mục. Compose nằm ngoài phạm vi.

**Câu 3. minSdk là bao nhiêu?**
24 (`app/build.gradle.kts:16`), target/compile 35.

**Câu 4. Dependency injection làm thế nào?**
Thủ công qua `AppContainer` trong `RonanSatApp.kt`, không dùng Hilt.

**Câu 5. Nguồn dữ liệu câu hỏi ở đâu?**
Room là single source of truth; network chỉ refresh cache (`QuestionRepository.kt`).

**Câu 6. Offline thì sao?**
Offline banner hiện, dữ liệu cache còn, sync trả về `Result.Failure` + Snackbar.

**Câu 7. Có backend login không?**
Không, login local, lưu DataStore.

**Câu 8. `val` và `var` khác gì?**
`val` bất biến, `var` có thể gán lại (`KotlinBasics.kt:25-27`).

**Câu 9. Null safety thể hiện ở đâu?**
Elvis `?:` và safe call `?.` (`KotlinBasics.kt:35-37`).

**Câu 10. `when` với range ở đâu?**
`KotlinBasics.kt:46-51`.

**Câu 11. Extension function là gì, ở đâu?**
Thêm hàm cho kiểu có sẵn: `String.shout()`, `Int.toPercentOf` (`Extensions.kt`).

**Câu 12. Higher-order function là gì?**
Hàm nhận/trả hàm: `applyTwice`, `ScoreCalculator.score(..., weightOf)`.

**Câu 13. Inline dùng để làm gì?**
Tránh cấp phát lambda: `scaledFor`, `trace`.

**Câu 14. Data class là gì?**
Lớp dữ liệu tự sinh equals/hashCode/copy: `Question`, `Attempt`.

**Câu 15. Sealed class/interface là gì?**
Hệ thống đóng, `when` bắt buộc đầy đủ: `UiState`, `Result`.

**Câu 16. Enum là gì?**
Tập hằng số: `Section`, `Difficulty`, `QuestionType`.

**Câu 17. Object singleton là gì?**
`ScoreCalculator`, `NativeScore`, `BindingAdapters`.

**Câu 18. Companion object là gì?**
Factory trong class: `DemoSession.create`.

**Câu 19. Generics là gì?**
Tham số kiểu: `Result<T>`, `UiState<out T>`.

**Câu 20. lateinit và by lazy?**
`DemoConfig.endpoint` (lateinit), `lazyBanner` (by lazy).

**Câu 21. Manifest khai báo gì?**
Permissions, activities, exported, deep link (`AndroidManifest.xml`).

**Câu 22. Permission thường vs nguy hiểm?**
INTERNET/ACCESS_NETWORK_STATE thường (cài đặt); POST_NOTIFICATIONS nguy hiểm (runtime).

**Câu 23. exported là gì?**
Có cho app khác gọi không; Splash/MainActivity true, còn lại false.

**Câu 24. Logcat dùng thế nào?**
`AppLogger` tag, base class log mọi callback.

**Câu 25. BuildConfig dùng để làm gì?**
`QUESTIONS_BASE_URL`, version name.

**Câu 26. Các layout nào dùng?**
LinearLayout, RelativeLayout, ConstraintLayout, TableLayout, GridLayout, FrameLayout.

**Câu 27. Các widget nào dùng?**
TextView, EditText, Button, ImageView, ImageButton, ToggleButton, CheckBox, RadioButton, SeekBar (Switch only in Settings).

**Câu 28. Navigation có những gì?**
AppBar, drawer, bottom nav, NavHost, Safe Args, deep link, custom back.

**Câu 29. Explicit vs implicit Intent?**
Explicit: chỉ định class; implicit: theo action (VIEW, SEND, SENDTO).

**Câu 30. registerForActivityResult dùng để làm gì?**
Chọn ảnh (About), xin permission (Settings).

**Câu 31. Deep link là gì?**
`ronansat://practice` mở practice setup.

**Câu 32. Lifecycle log thế nào?**
Base class `LifecycleLoggingActivity/Fragment` ghi mọi callback vào `LifecycleEventLog`.

**Câu 33. Timer pausing thế nào?**
`TestTimer` là `DefaultLifecycleObserver`: `onStop` pause, `onStart` resume.

**Câu 34. Saved state thế nào?**
`savedInstanceState` và `SavedStateHandle`.

**Câu 35. launchMode là gì?**
`singleTop` cho MainActivity.

**Câu 36. MVVM là gì?**
View quan sát ViewModel, ViewModel gọi repository, repository gọi Room/network.

**Câu 37. Data binding là gì?**
XML `<layout>` + `<data>`, binding adapter, two-way `@={}`.

**Câu 38. @BindingAdapter là gì?**
Hàm tĩnh ánh xạ thuộc tính XML sang code: `visibleIf`, `imageUrl`, …

**Câu 39. ViewModelFactory là gì?**
Tạo ViewModel với dependency từ `AppContainer`.

**Câu 40. Room entity/DAO là gì?**
Entity ánh xạ bảng; DAO truy vấn Flow/suspend.

**Câu 41. TypeConverter là gì?**
Chuyển enum/list sang cột SQLite.

**Câu 42. DataStore là gì?**
Lưu key-value cho session/settings.

**Câu 43. Coroutine là gì?**
Luồng nhẹ cho async: `viewModelScope`, `withContext`, `async`.

**Câu 44. Flow là gì?**
Stream dữ liệu bất đồng bộ; DAO trả về Flow.

**Câu 45. DiffUtil là gì?**
Tính toán thay đổi danh sách cho RecyclerView.

**Câu 46. GridLayoutManager + SpanSizeLookup là gì?**
Layout dạng lưới với item chiếm nhiều cột.

**Câu 47. ItemTouchHelper swipe là gì?**
Vuốt để xoá trong History.

**Câu 48. Retrofit/Moshi/OkHttp là gì?**
HTTP client + JSON parser + logging.

**Câu 49. NetworkMonitor là gì?**
Theo dõi online/offline qua ConnectivityManager callback.

**Câu 50. Coil là gì?**
Tải ảnh với placeholder/error.

**Câu 51. Sync offline-first là gì?**
UI đọc Room; network chỉ upsert; lỗi trả Result.Failure.

**Câu 52. JNI/NDK là gì?**
Gọi code C từ Kotlin; CMake build 3 ABI.

**Câu 53. Native fallback là gì?**
Nếu lib không load được, dùng Kotlin reference.

**Câu 54. MQTT là gì?**
Pub/sub IoT; Paho client, broker HiveMQ, topic `ronansat/live/<room>`.

**Câu 55. QoS 0 là gì?**
Gửi một lần, không đảm bảo nhận.

**Câu 56. GPIO có trên phone không?**
Không, cần Android Things/hardware; ESP32 điều khiển và publish MQTT.

**Câu 57. Test framework nào?**
JUnit4, Robolectric, coroutines-test, arch core testing, MockWebServer.

**Câu 58. Có bao nhiêu test?**
117 unit tests trên 18 test class.

**Câu 59. Multiplatform so sánh thế nào?**
Native: ART trực tiếp + JNI; Flutter: Skia; RN: bridge; KMP: chia sẻ logic, UI native.

**Câu 60. Vì sao không dùng Hilt?**
Manual DI đơn giản hơn, cho thấy ViewModelProvider.Factory.

**Câu 61. Vì sao không dùng Firebase?**
Không cần backend/auth; giữ offline và không secret.

**Câu 62. Vì sao không dùng backend thật?**
Mục tiêu là demo syllabus, dữ liệu tĩnh + Room cho test xác định.

**Câu 63. Xoay màn hình trong lúc test thì sao?**
Timer pause khi onStop, giữ remainingSeconds; state khôi phục qua SavedState.

**Câu 64. Process death thì sao?**
State đã lưu và Room còn; `TestViewModel` khôi phục `remainingSeconds` từ `SavedStateHandle`
(`KEY_REMAINING_SECONDS`) và `TestFragment` tạo `TestTimer` với `initialSeconds`, nên timer tiếp tục
thay vì reset.

**Câu 65. Permission bị từ chối thì sao?**
Settings hiện dòng giải thích và tắt preference.

**Câu 66. Timer khi app background thì sao?**
Pause qua onStop, resume qua onStart.

**Câu 67. Native lib thiếu thì sao?**
`isAvailable = false`, dùng Kotlin reference.

**Câu 68. Filter rỗng thì sao?**
Trả danh sách rỗng; question bank renders a blank list (no empty state is implemented).

## 7. Cách tự kiểm tra

- Build: `powershell -File tools\build.ps1` → BUILD SUCCESSFUL.
- Test: `testDebugUnitTest` → all tests pass.
- Lint: `powershell -File tools\build.ps1 -Lint` → no errors.
- Chạy app trên máy ảo/thiết bị, đi theo demo script.
- Mở Logcat filter `RonanSAT` và xem callback.
- Tắt mạng, kiểm tra offline banner và cache.
- Publish tin MQTT và kiểm tra app nhận.

## 8. Ghi chú học tập

- Luôn mở file code trước khi mô tả; không bịa class/function.
- Trích dẫn `file:line` để thầy kiểm tra được.
- Giải thích WHAT/HOW/WHY, không chỉ liệt kê tên.
- Mỗi chương phải có demo thực tế trên app.
- Nếu không chắc, nói "Not implemented" và giải thích.

## 9. Liên kết tài liệu

- `docs/README.md` — mục lục tài liệu.
- `docs/21-presentation-guide.md` — kế hoạch trình bày.
- `docs/22-qa-bank.md` — ngân hàng câu hỏi.
- `docs/23-glossary.md` — thuật ngữ.
- `README.md` — tổng quan dự án và syllabus mapping.

## 10. Kết luận

Bạn đã có lộ trình 5 buổi, giải thích 13 chương, luồng chạy, cách build/demo, bài tập nhỏ,
và hơn 60 câu hỏi kèm trả lời. Hãy thực hành demo ít nhất 2 lần với đồng hồ bấm giờ.
Sau mỗi buổi, tự trả lời 5 câu hỏi ngẫu nhiên trong ngân hàng để kiểm tra kiến thức.
Nếu gặp lỗi, đọc Logcat và đối chiếu file:line trong tài liệu. Chúc bạn trình bày tốt!

