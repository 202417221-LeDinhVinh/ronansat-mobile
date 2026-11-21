# Docs task F: presentation, Q&A, glossary, Vietnamese study guide

Read `prompts/docs-rules.md` first and follow it exactly (except the Vietnamese file is in
Vietnamese). Read `PLAN.md`, `README.md` and skim the whole `app/src/main` code first, because these
files summarise everything. Other agents are writing docs/01-20 in parallel; link to them by file
name (`03-architecture.md`, `05-kotlin-basics.md` … `20-multiplatform.md`) but do not depend on
their content.

## `docs/21-presentation-guide.md`
A complete plan for presenting to the lecturer: a 15-minute and a 30-minute version. Slide-by-slide
outline (title, what to say in 2-4 bullets, what to show: screenshot, code file:line, or live demo).
A live demo script ordered by syllabus chapter 1→13 with exact taps, expected result, and the code
file to open next to it. Preparation checklist (install APK, charge phone, offline fallback, test
MQTT beforehand, Logcat filter ready, backup screenshots in `docs/images`). A per-team-member split
suggestion (CLO4 teamwork). What to do if something fails live.

## `docs/22-qa-bank.md`
At least **80** likely lecturer questions with concise, correct answers grounded in this code,
grouped by: general/design decisions, Kotlin, app structure, UI, navigation, lifecycle, MVVM/data
binding, Room/coroutines, RecyclerView, networking, NDK, MQTT/IoT, testing, multiplatform, "why
not X" (Compose, Hilt, Firebase, a real backend), and tricky edge cases (rotation during a test,
process death, offline, permission denied, timer when app backgrounded). Cite file:line where useful.

## `docs/23-glossary.md`
At least 100 terms used in this app and course (Activity, Fragment, Intent, ViewModel, LiveData,
Flow, Room, DAO, Coroutine, Dispatcher, JNI, ABI, MQTT, QoS, DiffUtil, Safe Args, …), each with a
1-3 sentence definition and where it appears in this app.

## `docs/vi/HUONG-DAN-HOC.md` (tiếng Việt)
Hướng dẫn tự học toàn bộ sản phẩm bằng tiếng Việt, cho người mới với Android: lộ trình học theo
ngày (ví dụ 5 buổi), mỗi buổi đọc file docs nào, mở file code nào, tự làm bài tập nhỏ gì (ví dụ:
đổi màu token, thêm một câu hỏi vào JSON, thêm một field Room, gửi tin MQTT) và cách tự kiểm tra.
Giải thích bằng tiếng Việt từng chương 1-13 (khái niệm + app dùng ở đâu, kèm đường dẫn file),
luồng chạy chính của app từ lúc mở đến lúc xem kết quả, cách build/chạy/demo, và **ít nhất 40 câu
hỏi thầy có thể hỏi kèm trả lời bằng tiếng Việt**. Giữ nguyên tên kỹ thuật tiếng Anh (Activity,
ViewModel…) và giải thích nghĩa. Tối thiểu 400 dòng.

## `docs/README.md`
The documentation index: one-paragraph intro, a recommended reading order for learning, a table of
every document 01-23 plus `vi/HUONG-DAN-HOC.md` with a one-line description (link each as
`[01-overview.md](01-overview.md)` etc.), and a "syllabus chapter → document" table.
