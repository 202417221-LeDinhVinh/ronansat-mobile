# Advanced RecyclerView

This chapter covers every list in RonanSAT Mobile. The app uses `RecyclerView` with `ListAdapter`
and `DiffUtil` everywhere, data-bound ViewHolders where the layout has a `<data>` variable, multiple
view types for the result, error-log, question-bank and live-room lists, `GridLayoutManager` with a
`SpanSizeLookup` for the question bank, swipe-to-delete with undo, `SwipeRefreshLayout`, a custom
`ItemDecoration`, lambda click handlers and a `SearchView` filter. The syllabus chapter 10 asks for
all of these; each one is in the running app.

## Recap: the four parts

```mermaid
graph LR
    A["ListAdapter holds the list and DiffUtil compares"] --> B["ViewHolder binds one row"]
    B --> C["LayoutManager Linear or Grid places rows"]
    C --> D["RecyclerView recycles off-screen views"]
    D -->|reuses| B
```

- **Adapter**: owns the data and creates/binds ViewHolders. `ListAdapter` is an `Adapter` that
  accepts a `DiffUtil.ItemCallback` and computes list differences on a background thread.
- **ViewHolder**: a thin object holding the views of one row. It must not do logic;
  `onBindViewHolder` should only copy data into the views.
- **LayoutManager**: decides where each item goes. `LinearLayoutManager` stacks vertically (or
  horizontally); `GridLayoutManager` places items in a fixed number of columns.
- **RecyclerView**: the view. It reuses (recycles) ViewHolders that scroll off screen instead of
  inflating new ones, which is why long lists stay smooth.

`DiffUtil.ItemCallback` has two methods: `areItemsTheSame` (is this the same logical row?) and
`areContentsTheSame` (did anything visible change?). When both are true, `ListAdapter` skips
re-binding that row.

## Every adapter in the app

| Adapter | File | Item type(s) | Row layout(s) | LayoutManager |
|---|---|---|---|---|
| `HistoryAdapter` | `ui/history/HistoryFragment.kt:96` | `AttemptEntity` | `item_history_row.xml` | `LinearLayoutManager` |
| `ErrorAdapter` | `ui/errorlog/ErrorLogFragment.kt:147` | `ErrorListItem.Header`, `ErrorListItem.Row` | `item_section_header.xml`, `item_error_row.xml` | `LinearLayoutManager` + `BorderItemDecoration` |
| `QuestionBankAdapter` | `ui/questionbank/QuestionBankFragment.kt:168` | `QbItem.Header`, `QbItem.Card` | `item_section_header.xml`, `item_question_bank.xml` | `LinearLayoutManager` or `GridLayoutManager(2)` with `SpanSizeLookup` |
| `ResultAdapter` | `ui/result/ResultAdapter.kt:25` | `ScoreHeader`, `DomainTable`, `SectionHeader`, `QuestionReview`, `Footer` | five result/review layouts | `LinearLayoutManager` |
| `LiveMessageAdapter` | `ui/liveroom/LiveMessageAdapter.kt:18` | `LiveMessage` (announcement / countdown / chat) | `item_live_announcement.xml`, `item_live_countdown.xml`, `item_live_chat.xml` | `LinearLayoutManager` |
| `ConceptAdapter` | `ui/about/ConceptAdapter.kt:13` | `KotlinBasics.Concept` | `item_concept.xml` | none declared in code or XML |
| `NavigatorAdapter` | `ui/test/TestFragment.kt:263` | `Int` (question position) | `item_navigator_cell.xml` | `GridLayoutManager(5)` in a bottom sheet |

`ConceptAdapter` is the odd one out: `AboutActivity.kt:53` sets only the adapter
(`binding.conceptList.adapter = ConceptAdapter(KotlinBasics.describe())`), and neither the Activity
nor `activity_about.xml:51-56` declares a `LayoutManager`. Every other list sets its
`LayoutManager` in code. Be accurate about that if asked.

## ListAdapter + DiffUtil

`HistoryAdapter` is the simplest complete example. `ui/history/HistoryFragment.kt:96-117`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/history/HistoryFragment.kt:96-117
class HistoryAdapter(
    private val onClick: (AttemptEntity) -> Unit,
) : androidx.recyclerview.widget.ListAdapter<AttemptEntity, HistoryAdapter.Holder>(Diff()) {
    class Holder(val binding: com.ronansat.mobile.databinding.ItemHistoryRowBinding) : RecyclerView.ViewHolder(binding.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = com.ronansat.mobile.databinding.ItemHistoryRowBinding.inflate(inflater, parent, false)
        return Holder(binding)
    }
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val attempt = getItem(position)
        holder.binding.item = attempt
        holder.binding.historyCount.text =
            holder.binding.root.context.getString(R.string.history_item_questions, attempt.totalCount)
        holder.binding.root.setOnClickListener { onClick(attempt) }
        holder.binding.executePendingBindings()
    }
    class Diff : androidx.recyclerview.widget.DiffUtil.ItemCallback<AttemptEntity>() {
        override fun areItemsTheSame(old: AttemptEntity, new: AttemptEntity): Boolean = old.id == new.id
        override fun areContentsTheSame(old: AttemptEntity, new: AttemptEntity): Boolean = old == new
    }
}
```

Line by line:

- `ListAdapter<AttemptEntity, Holder>(Diff())` passes the callback to the superclass. From then on
  the fragment calls `adapter.submitList(list)` and never calls `notifyDataSetChanged()`.
- `Holder` keeps the generated `ItemHistoryRowBinding`, not individual views.
- `onCreateViewHolder` inflates the binding with `parent` as the layout root and `attachToRoot =
  false` (the two-argument `inflate` overload).
- `onBindViewHolder` sets `binding.item` (`HistoryFragment.kt:107`) so the layout's `@{}`
  expressions evaluate, sets the question count with `R.string.history_item_questions`
  (`HistoryFragment.kt:108-109`), attaches a lambda click listener (`HistoryFragment.kt:110`) and
  calls `executePendingBindings()` (`HistoryFragment.kt:111`) to force the data-bound values to
  apply immediately instead of on the next frame.
- `Diff.areItemsTheSame` compares the stable `id`; `areContentsTheSame` uses the generated
  `equals` of the data class.

The observer in `HistoryFragment.kt:57-60` calls `adapter.submitList(list)` and toggles the empty
state. `ListAdapter` keeps the current list internally, so the swipe handler can read
`adapter.currentList` at `HistoryFragment.kt:66`.

## Data-bound ViewHolders

Two row layouts use `@{}` expressions through the binding.

`item_history_row.xml:17-23` binds the score through the `scoreText` adapter:

```xml
<!-- Source: app/src/main/res/layout/item_history_row.xml:17-23 -->
        <TextView
            android:id="@+id/historyScore"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            app:scoreText="@{item.total}"
            android:textAppearance="@style/TextAppearance.RonanSat.Title" />
```

`item_question_bank.xml:60-68` binds the image URL through the `imageUrl` adapter:

```xml
<!-- Source: app/src/main/res/layout/item_question_bank.xml:60-68 -->
            <ImageView
                android:id="@+id/qbImage"
                android:layout_width="match_parent"
                android:layout_height="@dimen/about_photo_height"
                android:layout_marginTop="@dimen/space_2"
                android:contentDescription="@string/test_image_description"
                android:scaleType="centerCrop"
                android:visibility="gone"
                app:imageUrl="@{item.imageUrl}" />
```

`QuestionBankAdapter` binds the card with `ItemQuestionBankBinding.bind(holder.view)` and then sets
`binding.item = q` (`QuestionBankFragment.kt:186-195`). The ViewHolder itself stores only the
`View`; the binding is created per bind call. `HistoryAdapter` instead stores the binding in the
ViewHolder. Both are valid; storing the binding avoids re-binding on every frame.

## Multiple view types

A single `RecyclerView` can show different row layouts. The adapter overrides `getItemViewType`,
inflates the matching layout in `onCreateViewHolder` and branches in `onBindViewHolder`. The item
list is usually a sealed hierarchy so `when` is exhaustive.

### Result list

`ResultListItem` (`ui/result/ResultListItem.kt:11-41`) is a sealed interface with five
implementations: `ScoreHeader`, `DomainTable`, `SectionHeader`, `QuestionReview` and the
`data object Footer`. Each exposes a stable `id` used by `DiffUtil`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/result/ResultListItem.kt:11-41
sealed interface ResultListItem {
    val id: String

    /** Ring plus the two section stat tiles. */
    data class ScoreHeader(val total: Int, val rwScaled: Int, val mathScaled: Int, val accuracy: Int) : ResultListItem {
        override val id: String = "score_header"
    }

    /** The per-domain TableLayout breakdown. */
    data class DomainTable(val domainScores: List<DomainScore>, val accuracy: Int) : ResultListItem {
        override val id: String = "domain_table"
    }

    data class SectionHeader(val title: String) : ResultListItem {
        override val id: String = "section_$title"
    }

    data class QuestionReview(
        val question: Question,
        val userAnswer: String?,
        val correct: Boolean,
        val expanded: Boolean = false,
    ) : ResultListItem {
        override val id: String = "question_${question.id}"
    }

    /** The action buttons, hosted in the list instead of a duplicated static block. */
    data object Footer : ResultListItem {
        override val id: String = "footer"
    }
}
```

`ResultAdapter.getItemViewType` maps each type to an int (`ResultAdapter.kt:31-37`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/result/ResultAdapter.kt:31-37
    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is ResultListItem.ScoreHeader -> 0
        is ResultListItem.DomainTable -> 1
        is ResultListItem.SectionHeader -> 2
        is ResultListItem.QuestionReview -> 3
        ResultListItem.Footer -> 4
    }
```

`onCreateViewHolder` (lines 39-48) inflates the matching binding; `onBindViewHolder` (lines 50-98)
uses a sealed `Holder` superclass with one subclass per type, so each branch can touch its own
binding fields. The `DomainTable` holder builds a `TableLayout` in code (`buildTable`, lines
100-137), which is why the syllabus's `TableLayout` widget also appears inside a RecyclerView row.
`Diff.areItemsTheSame` compares `oldItem.id == newItem.id` and `areContentsTheSame` uses `equals`
(lines 161-167). Tapping a review row calls `toggle(position)` (lines 144-151), which copies the
list, flips `expanded` and submits the new list, so the explanation visibility animates through
DiffUtil.

### Error log

`ErrorListItem` (`ErrorLogFragment.kt:142-145`) has two types: `Header` and `Row`. The fragment
groups wrong answers by domain and emits a header per domain (`ErrorLogFragment.kt:72-85`).
`getItemViewType` returns 0 for `Header`, 1 otherwise (`ErrorLogFragment.kt:151`), and
`onCreateViewHolder` inflates `item_section_header.xml` or `item_error_row.xml` (lines 152-155).
`Diff` compares header titles and row question ids (lines 167-175). The adapter uses a plain
`Holder(view)` and `findViewById` because these two layouts are simple; the question-bank adapter
uses the same style for its header.

### Live room

`LiveMessageAdapter` has three types based on `LiveMessageType` (`LiveMessageAdapter.kt:22-35`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/liveroom/LiveMessageAdapter.kt:22-35
    override fun getItemViewType(position: Int): Int = when (getItem(position).type) {
        LiveMessageType.ANNOUNCEMENT -> 0
        LiveMessageType.COUNTDOWN -> 1
        LiveMessageType.CHAT -> 2
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val layout = when (viewType) {
            0 -> R.layout.item_live_announcement
            1 -> R.layout.item_live_countdown
            else -> R.layout.item_live_chat
        }
        return Holder(LayoutInflater.from(parent.context).inflate(layout, parent, false))
    }
```

`Diff.areItemsTheSame` for messages compares `sentAt`, `text`, `sender` and `type` (lines 61-66)
because MQTT messages have no stable id.

### Question bank

`QbItem` (`QuestionBankFragment.kt:163-166`) has `Header(section)` and `Card(question)`. The
adapter's `getItemViewType` (lines 173-176) and `onCreateViewHolder` (lines 177-180) pick
`item_section_header.xml` or `item_question_bank.xml`. `Diff` compares the section for headers and
the question id for cards (lines 199-207).

## Grid: GridLayoutManager and SpanSizeLookup

### Test navigator

The test screen's question navigator is a bottom sheet with a 5-column grid
(`TestFragment.kt:217-221`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/test/TestFragment.kt:217-221
        val recycler = androidx.recyclerview.widget.RecyclerView(requireContext())
        recycler.layoutManager = androidx.recyclerview.widget.GridLayoutManager(requireContext(), 5)
        recycler.adapter = NavigatorAdapter(questions, viewModel.currentIndex.value ?: 0, viewModel.answers.value ?: emptyMap(), viewModel.flags.value ?: emptySet()) { index ->
            viewModel.setCurrentIndex(index); render(); sheet.dismiss()
        }
```

`NavigatorAdapter` is a small `RecyclerView.Adapter` (not a `ListAdapter`); the grid is rebuilt
each time the sheet opens (`TestFragment.kt:204-225`; the `RecyclerView` and the adapter are
created at `TestFragment.kt:217-221`).

`onBindViewHolder` (`TestFragment.kt:276-294`) colours the cell: `brand` (gold) for the current
question, `brand_tint` for answered, `surface` for unanswered, and shows the flag dot when the
question id is in `flags` (`TestFragment.kt:292`). The cell layout `item_navigator_cell.xml:11-40`
is a `FrameLayout` containing a `MaterialCardView` and a small flag `View`
(`item_navigator_cell.xml:32-39`).

### Question bank grid

The question bank toggles between a linear list and a 2-column grid. The layout manager is chosen
in `applyLayoutManager` (`QuestionBankFragment.kt:114-127`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankFragment.kt:114-127
    private fun applyLayoutManager(recycler: RecyclerView) {
        if (gridMode) {
            val glm = GridLayoutManager(requireContext(), 2)
            glm.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    val item = (recycler.adapter as? QuestionBankAdapter)?.currentList?.getOrNull(position)
                    return if (item is QbItem.Header) 2 else 1
                }
            }
            recycler.layoutManager = glm
        } else {
            recycler.layoutManager = LinearLayoutManager(requireContext())
        }
    }
```

`SpanSizeLookup.getSpanSize` returns 2 for a section header so the header spans the full width and
the cards sit two per row. It reads the item from the adapter's `currentList`, so the span size is
always in sync with the data. The menu action toggles `gridMode` and calls `applyLayoutManager`
again (`QuestionBankFragment.kt:97-103`).

## ItemTouchHelper: swipe to delete with undo

History deletes an attempt with a left or right swipe. `HistoryFragment.kt:62-82`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/history/HistoryFragment.kt:62-82
        val touchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean = false
            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {
                val position = vh.bindingAdapterPosition
                val item = adapter.currentList.getOrNull(position) ?: return
                val repo = (requireActivity().application as RonanSatApp).container.attemptRepository
                lifecycleScope.launch {
                    val backup = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        repo.getWithAnswers(item.id)
                    }
                    repo.delete(item.id)
                    Snackbar.make(b.root, R.string.settings_history_cleared, Snackbar.LENGTH_LONG)
                        .setAction(R.string.common_cancel) {
                            lifecycleScope.launch {
                                if (backup != null) repo.restore(backup.attempt, backup.answers)
                            }
                        }.show()
                }
            }
        })
        touchHelper.attachToRecyclerView(b.historyList)
```

The first argument `0` means "no drag directions"; the second enables `LEFT` and `RIGHT` swipe.
`onMove` returns `false` (no reorder). `onSwiped` reads the item from `adapter.currentList`, makes
a backup with `getWithAnswers` on `Dispatchers.IO`, deletes the attempt, then shows a Snackbar
whose action calls `restore`. Because `restore` re-inserts the attempt and its records in a Room
transaction (`AttemptRepository.kt:82-87`), undo is exact. The delete itself cascades to the answer
records through the foreign key.

## SwipeRefreshLayout

Two screens wrap their list in `androidx.swiperefreshlayout.widget.SwipeRefreshLayout`:
`fragment_history.xml:7-17` and `fragment_question_bank.xml:8-19`. History simply re-submits the
current list and stops the spinner (`HistoryFragment.kt:84-87`). Question bank wires the refresh to
the network sync and binds the spinner to `viewModel.syncing` (`QuestionBankFragment.kt:72-76`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankFragment.kt:72-76
        b.swipeRefresh.setOnRefreshListener { viewModel.sync() }
        viewModel.syncing.observe(viewLifecycleOwner) { syncing ->
            b.syncProgress.visibility = if (syncing) View.VISIBLE else View.GONE
            b.swipeRefresh.isRefreshing = syncing
        }
```

A thin `LinearProgressIndicator` at the top of the question-bank layout
(`fragment_question_bank.xml:21-29`) shows progress even when the swipe gesture is not used.

## ItemDecoration

`BorderItemDecoration` (`ui/common/BorderItemDecoration.kt:12-27`) draws a 1dp hairline between
rows:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/common/BorderItemDecoration.kt:12-28
class BorderItemDecoration : RecyclerView.ItemDecoration() {
    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val paint = android.graphics.Paint().apply {
            color = parent.context.getColor(com.ronansat.mobile.R.color.border)
            strokeWidth = parent.context.resources.getDimensionPixelSize(com.ronansat.mobile.R.dimen.hairline).toFloat()
        }
        for (i in 0 until parent.childCount - 1) {
            val child = parent.getChildAt(i)
            val y = child.bottom.toFloat()
            canvas.drawLine(child.left.toFloat(), y, child.right.toFloat(), y, paint)
        }
    }

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        outRect.bottom = parent.context.resources.getDimensionPixelSize(com.ronansat.mobile.R.dimen.hairline)
    }
}
```

`onDraw` draws the line at the bottom of every child except the last; `getItemOffsets` reserves
1dp of space so the line is visible. The error log attaches it at `ErrorLogFragment.kt:56`.

## Click handling with lambdas

Adapters expose clicks through constructor lambdas instead of an interface:

- `HistoryAdapter { attempt -> ... }` opens the result screen (`HistoryFragment.kt:49-54`).
- `ErrorAdapter { row -> showDetail(row) }` opens a bottom sheet (`ErrorLogFragment.kt:57`).
- `QuestionBankAdapter(onOverflow = ..., onImage = ...)` opens a popup menu or the full-screen
  image (`QuestionBankFragment.kt:61-64`).
- `ResultAdapter(onPracticeAgain, onReviewMistakes, onShareScore)` wires the footer buttons
  (`ResultFragment.kt:62-66`).
- The grid adapter jumps to the chosen question: `NavigatorAdapter`'s `onSelect` lambda calls
  `viewModel.setCurrentIndex(index)` (`TestFragment.kt:219-221`, lambda declared at
  `TestFragment.kt:268`).

The lambda captures the Fragment/Activity, so the adapter stays reusable and the navigation call
lives in the screen. `setOnClickListener` is attached in `onBindViewHolder`, which is safe because
a recycled ViewHolder gets a fresh listener each bind.

## SearchView filtering

The question bank toolbar hosts a `SearchView` through a `MenuProvider`
(`QuestionBankFragment.kt:83-95`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/questionbank/QuestionBankFragment.kt:87-94
                val searchView = searchItem.actionView as? SearchView
                searchView?.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                    override fun onQueryTextSubmit(query: String?): Boolean = false
                    override fun onQueryTextChange(newText: String?): Boolean {
                        viewModel.search(newText.orEmpty())
                        return true
                    }
                })
```

`onQueryTextChange` fires on every keystroke and forwards the text to `viewModel.search`, which
filters the cached list (see Ch11). The menu is added with `viewLifecycleOwner` and
`Lifecycle.State.RESUMED` so it is removed when the screen stops. The same menu has the grid
toggle and sync actions (`QuestionBankFragment.kt:97-110`).

## How to demo this

- Open History, take a test first if the list is empty. Point at `HistoryFragment.kt:96-117` and
  show `ListAdapter`/`DiffUtil`; then swipe a row and tap "Undo" and show
  `HistoryFragment.kt:62-82` and `AttemptRepository.kt:82-87`.
- Open the Error log after a wrong answer. Show the section headers and the hairline decoration;
  open `ErrorLogFragment.kt:142-176`.
- Open the Question bank. Pull to refresh and show the spinner bound to `syncing`; tap the grid
  icon and show `applyLayoutManager` (`QuestionBankFragment.kt:114-127`); type in the SearchView
  and show `viewModel.search`.
- Start a test and tap the grid icon. Show the 5-column navigator
  (`TestFragment.kt:217-221`) and the cell states in `NavigatorAdapter.onBindViewHolder`
  (`TestFragment.kt:276-294`).
- Finish a test and scroll the result list. Show the five view types mapped by
  `getItemViewType` (`ResultAdapter.kt:31-37`), the `TableLayout` built by `buildTable`
  (`ResultAdapter.kt:100-137`), and the expansion toggle (`ResultAdapter.kt:89` calls
  `toggle(pos)`; the toggle function is at `ResultAdapter.kt:144-151`). Tap a review row to
  expand the explanation (`ResultAdapter.kt:87-90`).
- Open the Live room and show the three message layouts in `LiveMessageAdapter.kt:22-35`.
- Open About and point at `ConceptAdapter` (`ConceptAdapter.kt:13-32`); note that no `LayoutManager`
  is set for `conceptList`.

## Questions the lecturer may ask

1. **Why `ListAdapter` instead of a plain `Adapter`?**
   `ListAdapter` takes a `DiffUtil.ItemCallback` and computes the difference between the old and new
   list on a background thread. The fragment only calls `submitList`, and unchanged rows are not
   re-bound, which keeps scrolling smooth.

2. **What do `areItemsTheSame` and `areContentsTheSame` mean?**
   `areItemsTheSame` answers "is this the same row?" (stable id), `areContentsTheSame` answers "did
   any visible field change?". History uses `id` for the first and `equals` for the second
   (`HistoryFragment.kt:113-116`).

3. **How does a multi-view-type list work?**
   The adapter overrides `getItemViewType`, inflates the matching layout in `onCreateViewHolder`
   and branches in `onBindViewHolder`. The result list has five types
   (`ResultAdapter.kt:31-48`), the error log and question bank have two, the live room has three.

4. **How does the question bank make headers span the full grid width?**
   A `GridLayoutManager.SpanSizeLookup` returns `2` for `QbItem.Header` and `1` for
   `QbItem.Card` (`QuestionBankFragment.kt:117-122`), so a header occupies both columns.

5. **How does swipe-to-delete undo work?**
   `onSwiped` copies the attempt and its answers with `getWithAnswers`, deletes it, then the
   Snackbar action calls `restore`, which re-inserts both in one Room transaction.

6. **What is the recycling mechanism?**
   When a row scrolls off screen, RecyclerView keeps its ViewHolder in a pool and hands it to
   `onBindViewHolder` for a new position instead of inflating a new view. That is why
   `onBindViewHolder` must always set every field, not only changed ones.

7. **Why call `executePendingBindings()`?**
   Data binding normally applies values on the next frame. In a scrolling list that can show a
   stale value for one frame, so `HistoryAdapter` calls it to force immediate binding
   (`HistoryFragment.kt:111`).

8. **How does the SearchView talk to the list?**
   The `MenuProvider` listens to query changes and calls `viewModel.search`, which updates a
   `MutableLiveData` list that the fragment observes and submits to the adapter. The filter is
   local and immediate.

9. **Where is `GridLayoutManager` used?**
   The test navigator uses 5 columns (`TestFragment.kt:218`) and the question bank uses 2 columns
   (`QuestionBankFragment.kt:116`). Everything else is linear.

10. **What is `ItemDecoration` for?**
    It draws the 1dp divider between error-log rows (`BorderItemDecoration.kt:12-27`) and reserves
    the space with `getItemOffsets`, so the design's hairline rule holds inside lists.

## Key takeaways

- Every list uses `RecyclerView` with `ListAdapter` + `DiffUtil`, except the small navigator grid
  and the About screen's `ConceptAdapter`.
- Data-bound row layouts (`item_history_row.xml`, `item_question_bank.xml`) use `@{}` and
  `executePendingBindings()`.
- Sealed item hierarchies give exhaustive multi-view-type adapters for result, error log,
  question bank and live room.
- `GridLayoutManager` powers the test navigator (5 columns) and the question bank (2 columns);
  `SpanSizeLookup` gives headers full width.
- `ItemTouchHelper` swipe-to-delete plus a Snackbar undo backed by a Room transaction.
- `SwipeRefreshLayout`, a custom `ItemDecoration`, lambda click handlers and a `SearchView`
  complete the chapter 10 checklist.

