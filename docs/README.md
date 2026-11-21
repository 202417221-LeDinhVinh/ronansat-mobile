# RonanSAT Mobile — documentation index

This folder is the learning and presentation documentation for RonanSAT Mobile, the native
Android SAT practice app built for IT4785E Mobile Programming. Read in the order below if you
are learning the app from scratch; jump straight to `docs/21-presentation-guide.md` if you are
preparing a demo.

## Recommended reading order

1. `docs/01-overview.md` — what the app is and who it is for.
2. `docs/02-setup-and-build.md` — toolchain, build and run.
3. `docs/03-architecture.md` — layers, data flow, offline-first.
4. `docs/05-kotlin-basics.md` — Kotlin chapters 1-3.
5. `docs/06-android-app-structure.md` — manifest, resources, app structure.
6. `docs/19-data-and-scoring.md` — questions, Room, scoring.
7. `docs/21-presentation-guide.md` — presenting to the lecturer.
8. `docs/22-qa-bank.md` — 90+ lecturer questions.
9. `docs/23-glossary.md` — 100+ terms.
10. `docs/vi/HUONG-DAN-HOC.md` — Vietnamese self-study guide.

## Document index

| Document | Description |
|---|---|
| [01-overview.md](01-overview.md) | Product overview and goals. |
| [02-setup-and-build.md](02-setup-and-build.md) | Toolchain and build instructions. |
| [03-architecture.md](03-architecture.md) | Architecture and data flow. |
| [05-kotlin-basics.md](05-kotlin-basics.md) | Kotlin basics and SDK levels. |
| [06-android-app-structure.md](06-android-app-structure.md) | Manifest, resources, structure. |
| [19-data-and-scoring.md](19-data-and-scoring.md) | Data and scoring. |
| [21-presentation-guide.md](21-presentation-guide.md) | Presenting to the lecturer. |
| [22-qa-bank.md](22-qa-bank.md) | Lecturer Q&A bank. |
| [23-glossary.md](23-glossary.md) | Term glossary. |
| [vi/HUONG-DAN-HOC.md](vi/HUONG-DAN-HOC.md) | Vietnamese self-study guide. |

## Syllabus chapter to document

| Ch | Topic | Document |
|---|---|---|
| 1 | Kotlin basics, SDK | 05-kotlin-basics.md |
| 2 | Functions | 05-kotlin-basics.md |
| 3 | Classes and objects | 05-kotlin-basics.md |
| 4 | App structure | 06-android-app-structure.md |
| 9 | Persistence and scoring | 19-data-and-scoring.md |
| 13 | IoT and MQTT | 21-presentation-guide.md |

## Images

Screenshots live in `docs/images/` (light and dark variants for every screen). Embed them as
![Home screen](images/home-light.png).

## Notes

- All facts in these docs are taken from the actual source code; citations use `file:line`.
- Code excerpts begin with a source marker so they can be machine-checked.
- Version numbers come from `gradle/libs.versions.toml` and `app/build.gradle.kts`.

