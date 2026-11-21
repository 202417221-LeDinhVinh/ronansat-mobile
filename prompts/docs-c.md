# Docs task C: syllabus chapters 8-10

Read `prompts/docs-rules.md` first and follow it exactly. For every topic: concept → where in this
app (file:line) → verbatim excerpt → line-by-line explanation.

## `docs/10-ui-architecture-mvvm.md` (syllabus Ch8)
App architecture guidelines and how this app follows them. Every ViewModel in `ui/**` (list all,
with its inputs, exposed LiveData, and user actions), the ViewModel factory and `SavedStateHandle`,
`LiveData` vs `MutableLiveData`, `asLiveData()` from Flow, `map`/`switchMap`/`MediatorLiveData`
usages, the one-off `Event` wrapper and why it exists, **data binding**: which layouts use `<layout>`,
the `<data>` variables, binding expressions, two-way binding `@={}` (where and how it updates the
ViewModel), every `@BindingAdapter` in `ui/common`, `lifecycleOwner` on bindings, ViewBinding vs
DataBinding and where each is used. Walk through one complete screen (Test) from XML to ViewModel.

## `docs/11-persistence-room-coroutines.md` (syllabus Ch9)
Storage options on Android and which this app uses. Room: every entity (columns, keys, indices,
foreign keys with cascade), converters, DAOs (every query explained, suspend vs Flow), the
database class and schema export (`app/schemas`), relations (`AttemptWithAnswers`), transactions.
DataStore Preferences: keys, flows, setters, why it replaced SharedPreferences. Repositories.
Asynchronous programming: threads vs coroutines, `suspend`, `Dispatchers.Main/IO`, `withContext`,
`viewModelScope`, `lifecycleScope`, `async/await` (StatsRepository), Flow operators (`map`,
`combine`, `first`, `debounce`/`delay` search). Seeding on first launch. Database testing with
in-memory Room (summarize the DAO tests and link to `16-testing.md`).

## `docs/12-recyclerview.md` (syllabus Ch10)
RecyclerView recap (Adapter, ViewHolder, LayoutManager, recycling diagram). Every adapter in the app
(table: file, item type(s), layout, layout manager). `ListAdapter` + `DiffUtil.ItemCallback`
explained with excerpt. Data-bound ViewHolders. **Multiple view types**: the Result list sealed
items and `getItemViewType` (and Error log / Live room / Question bank multi-type lists). Grid:
`GridLayoutManager` for the test navigator and question bank, `SpanSizeLookup` for full-width headers.
`ItemTouchHelper` swipe to delete with undo, `SwipeRefreshLayout`, `ItemDecoration`, click handling
with lambdas, `SearchView` filtering.
