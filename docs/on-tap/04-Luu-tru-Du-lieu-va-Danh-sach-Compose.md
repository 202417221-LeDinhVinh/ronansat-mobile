# 04 — Lưu trữ dữ liệu (Room, DataStore, Flow) & Danh sách Compose (Lesson 6, 8, 9)

Tài liệu này trình bày tầng lưu trữ **Offline-First** (`Lesson 8 & 9`: Room, Entity, DAO, Database, Flow, DataStore Preferences, Coroutines) và cách hiển thị danh sách hiệu năng cao bằng **`LazyColumn`/`LazyVerticalGrid`** (đúng chuẩn `LazyColumn`/`LazyVerticalGrid` trong `Lesson 6` — không còn `RecyclerView`).

> **Cho người mới bắt đầu**: Điện thoại cần 2 loại "két": **Room** (két lớn có nhiều ngăn — bảng câu hỏi, lịch sử bài làm, đáp án — truy vấn được bằng SQL) và **DataStore** (két nhỏ đựng vài mẩu giấy nhớ — tên người dùng, dark mode, mục tiêu học). Cả hai đều đọc/ghi **bất đồng bộ** (không chặn màn hình) nhờ **Coroutines + Flow**.

---

## Phần 1: Lưu trữ dữ liệu & Bất đồng bộ (Ch9) — giữ nguyên sau migration

### 1.1. Room Database (`@Database`, `@Entity`, `@Dao`, `@TypeConverter`)

- **Khái niệm cốt lõi**:
  - **Room** là thư viện chuẩn của Android bọc trên SQLite, cho phép thao tác cơ sở dữ liệu bằng đối tượng Kotlin thay vì viết chuỗi SQL thô dễ sai cú pháp:
    - `@Entity`: Đại diện cho 1 bảng trong database (`QuestionEntity`, `AttemptEntity`, `AnswerRecordEntity`).
    - `@Dao`: Interface định nghĩa các truy vấn (`@Query`, `@Insert`, `@Delete`), trả về `Flow` (tự phát dữ liệu mới khi bảng thay đổi) hoặc hàm `suspend`.
    - `@TypeConverter`: Chuyển đổi kiểu dữ liệu phức tạp (như `List<String>` cho các lựa chọn A-D) sang chuỗi JSON để lưu vào cột SQLite và ngược lại.
    - `exportSchema = true`: Xuất file cấu trúc DB (`app/schemas/`) để sẵn sàng nâng cấp phiên bản (migration).
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/data/local/db/RonanSatDatabase.kt` (dòng 14–50): Khai báo 3 Entity, `version = 1`, `exportSchema = true`, `@TypeConverters(Converters::class)`, dùng mẫu Singleton thread-safe (`@Volatile` + `synchronized`).
  - `app/src/main/java/com/ronansat/mobile/data/local/db/QuestionDao.kt`, `AttemptDao.kt`, `AnswerRecordDao.kt`.
  - `app/build.gradle.kts` (dòng 81, 88): Dùng **KSP** (`ksp(libs.androidx.room.compiler)`) để sinh code Room nhanh hơn KAPT.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao dùng Room thay vì `SQLiteOpenHelper` thuần?* SQLite thuần phải tự viết `ContentValues`, tự đọc `Cursor` từng cột và không kiểm tra lỗi câu lệnh SQL lúc biên dịch. Room kiểm tra SQL ngay khi compile và tích hợp sẵn `Flow`/`suspend` của Coroutines — tầng data này **không đổi** khi migrate UI vì Repository/DAO không biết UI là XML hay Compose.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Tại sao không được chạy truy vấn Room trên Main Thread (luồng giao diện)?*
     - **Gợi ý**: Đọc/ghi ổ đĩa tốn thời gian, nếu chạy trên Main Thread sẽ làm đơ màn hình (ANR). Room mặc định cấm chạy trên Main Thread (trừ khi bật `allowMainThreadQueries` khi chạy test).
  2. *Hỏi: `TypeConverter` trong `RonanSatDatabase` dùng để làm gì?*
     - **Gợi ý**: SQLite chỉ lưu được kiểu nguyên thủy (Int, String, Long...), nên cần `Converters` để chuyển danh sách đáp án `List<String>` thành JSON string khi lưu và chuyển ngược lại khi đọc.

---

### 1.2. DataStore Preferences & Coroutines / Flow

- **Khái niệm cốt lõi**:
  - **DataStore Preferences**: Nơi lưu trữ các cặp key-value nhỏ gọn (tên người dùng, email, chế độ Dark Mode, bật/tắt đồng hồ, mục tiêu phút học) một cách **bất đồng bộ** và an toàn luồng — thay thế `SharedPreferences` cũ.
  - **Coroutines (`viewModelScope`, `Dispatchers.IO`, `withContext`, `async`)**: Cơ chế chạy tác vụ nền nhẹ nhàng mà không làm treo giao diện người dùng (UI Thread).
  - **Flow**: Dòng dữ liệu bất đồng bộ phát ra giá trị liên tục mỗi khi dữ liệu thay đổi. `StateFlow` (giữ giá trị mới nhất, cho UI) và `callbackFlow` (bọc callback hệ thống thành Flow) là hai dạng gặp nhiều nhất trong project.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/data/local/prefs/UserPreferences.kt` (dòng 12–15) và `app/src/main/java/com/ronansat/mobile/data/local/SessionStore.kt`: `DataStoreSessionStore` dùng `ioDispatcher`; `MainActivity` (dòng 34) `collectAsStateWithLifecycle(session.darkMode)` để đổi theme; `SplashScreen` (dòng 31–35) đọc `displayName.first()` để chọn route.
  - `app/src/main/java/com/ronansat/mobile/data/repository/QuestionRepository.kt` (dòng 38–78): `withContext(ioDispatcher)` cho thao tác DB/mạng, `async { ... }` gọi song song 2 API câu hỏi Reading-Writing và Math, `questionDao.observeAll().map { ... }` trả về `Flow<List<Question>>`.
  - `HistoryViewModel.kt` (dòng 29–37) và `HomeViewModel.kt` (dòng 33–48): `repository.observeAll().map { ... }.stateIn(viewModelScope, WhileSubscribed(5_000), ...)` — mẫu chuẩn biến Room `Flow` thành `StateFlow<UiState>` cho Compose.
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao dùng DataStore Preferences thay cho `SharedPreferences` cũ?* `SharedPreferences` đọc/ghi đồng bộ có thể gây giật UI và không hỗ trợ `Flow` chuẩn mực. DataStore chạy hoàn toàn trên Coroutines `Dispatchers.IO` và cung cấp `Flow` để UI tự động cập nhật (dark mode đổi là recompose ngay).
- **Câu hỏi dự đoán**:
  1. *Hỏi: Khi nào dùng Room, khi nào dùng DataStore?*
     - **Gợi ý**: Room dùng cho dữ liệu có cấu trúc, quan hệ nhiều bảng và cần tìm kiếm/lọc (câu hỏi SAT, lịch sử bài làm, lỗi sai). DataStore dùng cho cài đặt đơn giản hoặc phiên đăng nhập (Dark mode, tên user, daily goal).
  2. *Hỏi: `viewModelScope` có ưu điểm gì khi chạy Coroutine?*
     - **Gợi ý**: Nó tự động hủy toàn bộ coroutine đang chạy khi `ViewModel` bị dọn dẹp (`onCleared()`), tránh rò rỉ tài nguyên.

---

## Phần 2: Danh sách Compose — `LazyColumn`, `LazyVerticalGrid`, vuốt xóa, kéo refresh (Ch10 → Lesson 6)

### 2.1. `LazyColumn` + `key` & danh sách đa loại item (thay `ListAdapter` + `DiffUtil` + multi-view-type)

- **Khái niệm cốt lõi** (so với `RecyclerView` cũ để dễ hình dung):
  - **`LazyColumn`**: Danh sách cuộn dọc chỉ **compose những item đang hiển thị** trên màn hình (lazy = lười biếng, giống ý tưởng tái dùng ViewHolder của RecyclerView nhưng tự động, không cần viết Adapter).
  - **`items(list, key = { it.id })`**: Vẽ từng phần tử; `key` ổn định giúp Compose nhận ra đúng item khi thêm/xóa/sửa — thay cho cặp `areItemsTheSame`/`areContentsTheSame` của `DiffUtil`.
  - **Đa loại item**: Thay vì `getItemViewType` + 5 ViewHolder, trong `LazyColumn` chỉ cần `forEach` + `when` trên một `sealed interface`, mỗi loại một khối `item { ... }` riêng.
  - **`AnimatedVisibility`**: Hiện/ẩn phần giải thích có animation mờ-dãn (thay việc gắn `OnClickListener` xổ/collapse trong ViewHolder).
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/ui/result/ResultListItem.kt` (toàn file): `sealed interface ResultListItem` giữ nguyên 5 loại (`ScoreHeader`, `DomainTable`, `SectionHeader`, `QuestionReview`, `Footer`) — nhưng giờ là **model cho `LazyColumn`**, không còn là view-type của Adapter.
  - `app/src/main/java/com/ronansat/mobile/ui/result/ResultScreen.kt` (dòng 74–82): `LazyColumn { uiState.items.forEach { item -> when (item) { is ScoreHeader -> item(key) { ... } ... } } }`; `ResultViewModel.buildItems()` (dòng 57+) dựng danh sách từ `ScoreReport`; giải thích xổ ra bằng `AnimatedVisibility` (dòng 4).
  - `app/src/main/java/com/ronansat/mobile/ui/errorlog/ErrorLogScreen.kt` (dòng 42–47, 131–144): `remember(rows) { rows.groupBy { Domain.valueOf(it.domain) } }` rồi `LazyColumn { grouped.forEach { ... item(key = "header_...") { ... } ... } }` — header nhóm + row bấm vào hiện `AlertDialog`.
  - `app/src/main/java/com/ronansat/mobile/ui/home/HomeScreen.kt` (dòng 4–10): Dashboard Home cũng là `LazyColumn` (stat tiles + domain rows).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao `LazyColumn` thay `RecyclerView` + `ListAdapter` + `DiffUtil`?* Không còn Adapter/ViewHolder/`notifyDataSetChanged`, không còn `BorderItemDecoration`; `key` trong `items()` cho hiệu năng tương đương `DiffUtil`; khối `when` trong cùng một `LazyColumn` đọc trực quan hơn 5 ViewHolder rời rạc — và là chuẩn `Lesson 6 Part 1`.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Trong `ResultScreen`, làm sao một `LazyColumn` hiển thị được 5 loại giao diện khác nhau?*
     - **Gợi ý**: `ResultViewModel.buildItems()` dựng sẵn `List<ResultListItem>`; trong `LazyColumn` duyệt `forEach` + `when (item)` — mỗi nhánh `is ScoreHeader/DomainTable/...` gọi một khối `item(key = ...) { ... }` riêng, không cần `getItemViewType`.
  2. *Hỏi: `key = { it.id }` trong `items()` có tác dụng gì?*
     - **Gợi ý**: Giúp Compose định danh ổn định từng dòng (như `areItemsTheSame` của `DiffUtil` cũ): khi danh sách đổi, chỉ đúng dòng thay đổi mới recompose, animation và trạng thái xổ/collapse không bị nhảy nhầm sang dòng khác.

---

### 2.2. Lưới `LazyVerticalGrid`, `SwipeToDismissBox` (Undo) & `PullToRefreshBox`, Canvas `ScoreRing`

- **Khái niệm cốt lõi**:
  - **`LazyVerticalGrid(columns = GridCells...)`**: Lưới lười biếng — `GridCells.Fixed(n)` / `Adaptive(minSize)` chia cột tự động; header chiếm hết ngang bằng `item(span = { GridItemSpan(maxLineSpan) })` — thay `GridLayoutManager` + `SpanSizeLookup`.
  - **`SwipeToDismissBox`**: Vuốt một dòng sang trái/phải để xóa (Material 3 thay `ItemTouchHelper`); kết hợp `SnackbarHostState` hiện nút **Undo** khôi phục.
  - **`PullToRefreshBox`**: Kéo từ đỉnh danh sách để refresh (thay `SwipeRefreshLayout`), trạng thái loading buộc vào `uiState.syncing`.
  - **Compose `Canvas`**: Vẽ tự do bằng `drawArc`/`drawCircle` — thay custom View `ScoreRingView`; tiến độ quét chạy animation bằng `animateFloatAsState`.
- **Vị trí trong code**:
  - `app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankScreen.kt` (dòng 10–23, 99–106): Toggle `gridMode` (`rememberSaveable`) đổi giữa `LazyColumn` và `LazyVerticalGrid`; `PullToRefreshBox(isRefreshing = uiState.syncing, onRefresh = viewModel::sync)` (dòng 102–106); ảnh câu hỏi bằng `AsyncImage` (coil-compose, dòng 40–41).
  - `app/src/main/java/com/ronansat/mobile/ui/history/HistoryScreen.kt` (dòng 80–94): `LazyColumn` + `items(attempts, key = { it.id })`; mỗi dòng bọc `SwipeToDismissBox` (`rememberSwipeToDismissBoxState`), vuốt → `viewModel.deleteWithUndo(id)`; `LaunchedEffect` (dòng 51–64) hiện Snackbar Undo → `viewModel.restore(backup)` (Room `restore` trong `HistoryViewModel.kt` dòng 47–55).
  - `app/src/main/java/com/ronansat/mobile/ui/components/ScoreRing.kt` (toàn file 76 dòng): `Canvas` vẽ vòng 270° (`track` + `progress`), `animateFloatAsState` cho góc quét, `semantics { contentDescription }` cho accessibility.
  - `app/src/main/java/com/ronansat/mobile/ui/test/TestScreen.kt` (dòng 14–16): Lưới navigator chọn câu hỏi bằng `LazyVerticalGrid` + `items` (thay `GridLayoutManager` cũ).
- **Lý do lựa chọn (Trọng tâm vấn đáp)**:
  - *Vì sao vuốt xóa trong `HistoryScreen` phải sao lưu trước + Snackbar Undo?* Vuốt nhầm trên màn hình cảm ứng rất dễ xảy ra; `deleteWithUndo` giữ bản sao `getWithAnswers(id)` rồi mới `delete`, bấm Undo gọi `restore` — vừa chuẩn UX Material 3 vừa chứng minh thao tác giao dịch với Room.
- **Câu hỏi dự đoán**:
  1. *Hỏi: Trong `QuestionBankScreen`, chế độ lưới và danh sách đổi cho nhau bằng cách nào?*
     - **Gợi ý**: Biến `gridMode` (`rememberSaveable`); `true` thì dựng `LazyVerticalGrid` (cột thích ứng), `false` thì `LazyColumn` — cùng đọc một `uiState` nên tìm kiếm/sync không bị reset.
  2. *Hỏi: Kéo-để-refresh (`PullToRefreshBox`) biết khi nào dừng quay loading?*
     - **Gợi ý**: Qua `isRefreshing = uiState.syncing` — `QuestionBankViewModel.sync()` (offline-first: Retrofit → validate → insert Room) xong thì `_uiState.update { copy(syncing = false) }`, Compose recompose và ẩn vòng quay.
