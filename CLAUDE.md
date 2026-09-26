# CLAUDE.md — Timely

Read **PURPOSE.md** first. It holds the product spec, data model, screens, and build phases. Design references are in `/design/*.png`.

## Stack
- Kotlin Multiplatform, targeting iOS first and Android second
- Compose Multiplatform for UI (shared `composeApp/`)
- `shared/` holds domain models, repositories, and use cases. It is UI-agnostic, so SwiftUI could replace the UI later.
- SQLDelight for local DB, kotlinx-datetime for time, kotlinx-coroutines with StateFlow
- Koin for DI
- Platform features (notifications, haptics) go behind `expect/actual` interfaces
- Offline only: no network, no accounts

## Architecture
- One ViewModel per screen, each exposing a single immutable `UiState` via StateFlow. UI sends events and never touches the DB directly.
- Repositories own all business rules, for example "only one active timer" and "resume last job."
- Theme lives in one place: colors, type scale, spacing. The client's `colorHex` drives screen tint.

## Non-negotiable rules
- **The timer is timestamp-based.** Store `startedAt` and compute elapsed time as `now - startedAt` on each 1s tick. Never persist a counter. On launch, if an entry has `endedAt == null`, open its Timer screen.
- Durations and totals are always derived from entries.
- Write unit tests for repositories and time math before building the UI on top of them.

## Designs are in progress
- The user is still designing. Match any screen in `/design` closely: layout, type scale, colors, copy.
- For screens not yet designed (Calendar, notes sheet, Add Client/Job, Quick Timer assign), build clean, minimal placeholders using the existing theme. Mark them `// TODO(design)` and list them in your summary.
- When a new design lands in `/design`, update the matching screen without changing logic.

## Working style
- Work phase by phase from PURPOSE.md. Finish, build, and test one phase before starting the next.
- At the end of each phase, summarize what was built, what's placeholder, and how to run it.
- Ask before adding dependencies not listed above, or before changing the data model.
- Keep composables small. Prefer readable code over clever code, since the owner is a designer-developer.

## Commands
Fill these in after the scaffold exists:
- Build Android: `./gradlew :composeApp:assembleDebug`
- Tests: `./gradlew :shared:allTests`
- iOS: open `iosApp/iosApp.xcodeproj` in Xcode and run
