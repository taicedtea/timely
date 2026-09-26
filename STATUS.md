# Timely: where we are

A handoff note so the next session can pick up without re-deriving anything. Read
**PURPOSE.md** (the spec) and **CLAUDE.md** (the working rules) first, then this file.
Update it at the end of every phase or working session.

_Last updated: 2026-09-26 (commit `09fa5eb`: day/night palette, intro, History, deletion, Edit client)_

## Next up: Phase 5, Quick Timer

From PURPOSE.md: "Timer with no job attached. When it ends, the user picks an existing job or
creates a new one, then adds notes."

Already agreed with the owner:
- **Entry point**: swipe the Home bottom panel between two pages. One is "Resume <client> /
  <job>" (in that job's color); the other is **"start quick timer"**. The frame's mint was a
  test color like the green, so ask the owner what color the quick-timer page should be.
  The frame is `figma/Homescreen - new timer quick.png`. Tapping starts whichever page is
  showing. Open design question: a page indicator or peek so the swipe is discoverable.
- **Data**: a Quick Timer is a `TimeEntry` with `jobId = null`.
  `TimerRepository.start(null)` and `assignJob(entryId, jobId)` already exist and are tested.
- **After ending**: choose an existing job or create a new one (the "Add to job? / New job?"
  step in `figma/Flow.png`), then notes. There's no frame for the assign step yet:
  build a placeholder and mark it `TODO(design)`.
- Places that currently skip quick timers and need wiring (search `TODO(phase 5)`):
  `HomeViewModel.onPanelClick`, `TimelyNavHost` launch rule (reopen an active quick timer),
  and the Home panel swipe itself.
- Probably a new route, e.g. `timer/quick/{entryId}`, reusing the Timer's clock face, END,
  hold-to-end and pause. The timer screen currently keys everything off `jobId`.

Before building: take **before** screenshots of Home. The owner wants before/after
screenshots for design changes.

### After that
- **Phase 6, Calendar**: replaces the History list behind the calendar buttons. Month grid with dots on days that have entries; pick a day to see its
  entries and total; edit or delete entries. From Home it covers all clients; from a
  client screen, just that client. Frame: `figma/Job Calendar.png`. Calendar icons are
  already on Home, Client Detail and Timer (`TODO(phase 6)`).
  `TimerRepository.observeEntriesStartedBetween`, `updateTimes`, `deleteEntry` and
  `entriesByDay` already exist and are tested.
- **Phase 7, Polish**: haptics behind expect/actual (currently Compose's
  `LocalHapticFeedback` on hold-to-end), empty states, a running-timer notification,
  CSV export, an app icon.

## Done so far

| Commit | What |
|---|---|
| `15ebfac` | Phase 1: KMP scaffold, SQLDelight schema, repositories, tests |
| `5ef7e25` | Phases 2–4: Home, Client Detail, Add Client/Job, Timer with pause, resume last job |
| `29f8de0` | Home ribbons (new frames), swipe out of Recent, v2 sizing, schema v2 migration |
| (latest) | Day/night palette, launch intro, colored sheets, hold-to-end, History, deletion, Edit client |

All on branch `phase-1-scaffold` (name predates the later phases). **Not pushed.** The
PR description written for Phase 1 needs updating to cover everything.

### Changes from PURPOSE.md, all agreed with the owner
- **Jobs have a color** (`Job.colorHex`). A job's row on Client Detail and its Timer screen use it.
- **Pause/resume**: a `pause` table (`entryId, pausedAt, resumedAt`). Tap the circle to
  pause and resume. A paused session still counts as the one active timer. Durations and
  totals subtract pauses.
- **Past sessions** are listed below the timer on the Timer screen (scroll down).
- **Recent**: up to 10 jobs, 3 visible and scrolling. Swipe left to hide
  (`Job.hiddenFromRecentAt`); a hidden job returns when it's timed again.
- **Colors**: random light pastel from 6am to 6pm, dark otherwise; 13 presets, Shuffle, and a
  color wheel. Text color is computed so contrast is always ≥ 4.5:1, or ≥ 3:1 for large
  headers and units. The owner explicitly prefers this rule over the frames' white-on-pastel.
- **Font**: Geist + Geist Mono (OFL, in `composeResources/font`, license in `licenses/`).
  The frames use ABC Areal, whose license forbids app embedding. Don't bundle Areal.
- **Add Client/Job sheets** (`ui/NameAndColorSheet.kt`): the title is the editable name
  field, the whole sheet takes the chosen color (live while dragging the wheel), and the
  picker collapses while the keyboard is up.
- **Ending a session**: hold the END bar; the red rises to the top and the notes page
  appears. Nothing is saved until SUBMIT, which ends the session at the moment the hold
  finished (`TimerRepository.stop(id, at)`); back from the notes page returns to the running timer.
- **Back**: a chevron (placeholder) plus iOS edge-swipe (`enableBackGesture`, opt-in).
- **No app green anymore** (it was a test color). App screens use `AppPalette`
  (`TimelyTheme.palette`): paper by day, ink by night, switching at 6am/6pm (`AppViewModel.isDay`).
  Inside clients and jobs, everything uses their colors: the Home panel is the job's
  color, and SUBMIT/ADD use `accentColors(hex)` (a deeper shade).
- **Status bar icons** are set per screen with `StatusBarIcons(dark = …)` (expect/actual; the
  iOS side is `StatusBarBridge` plus `ContentView.swift`). Every new screen must call it.
- **Launch intro** (`intro/IntroScreen.kt`, frames `figma/Intro 1–4` played 4→1): a clock hand
  reveals the "Timely" circle, it holds 2s, then the screen fades. It follows the palette: an ink
  circle on paper by day, a paper circle on ink at night. The native launch screens are always paper.
- **History** (`history/`): the calendar buttons open a list of finished sessions grouped by
  day, for all clients (Home) or one client (Client Detail, Timer). It's a stand-in for the
  Phase 6 Calendar; `TimerRepository.observeHistory(clientId)` feeds it.
- **Deletion is real**: swipe a client (Home) or job (Client Detail) → confirm → cascade delete
  (`ClientRepository.deleteClient`, `JobRepository.deleteJob`). Swipe a session (History,
  under the Timer) to delete it. Swiping in Recent only hides.
- **Edit client**: "Edit" at the top right of Client Detail (name, color, delete).
- **Ribbons everywhere**: job rows and session rows use Home's 57pt ribbon and 24/17pt type
  (`ui/Ribbon.kt`, `ui/SessionRibbon.kt`, `SwipeToDelete`).

### Screens that match frames (in `figma/`)
Home (`Homescreen - ribbons v2.png` is the current design), Client Detail (`Timer.png`,
the flat list), and the Timer states (`Timer - On Open / On Counting / On Ending / End`).

### Placeholders marked `TODO(design)`
Back button, Add Client/Add Job sheets and their shared shell, color picker, preset
palette, color wheel, session history, and the "paused" / "Running on…" line on the Timer.

### Not yet verified by hand
The simulator tooling can't tap or swipe, so these still need the owner to test on
device: swipe to remove from Recent, swipe-to-delete clients/jobs/sessions (and the
confirmation), Edit client, keyboard dismiss by tapping outside, holding END, back from the notes page to the timer,
the notes page itself, the color wheel, and the picker collapsing while the keyboard is up.

## How to build, test and run
- There's **no system Java**. Use Android Studio's:
  `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`
- Tests: `./gradlew :shared:allTests` (JVM, iOS simulator, Android). At the time of writing,
  81 tests per target, plus a JVM-only migration test.
- Android: `./gradlew :composeApp:assembleDebug`
- iOS: open `iosApp/iosApp.xcodeproj` and Run. The signing team is the owner's own
  (`R3EHPC323Y`); **never** use Totim's team. From the CLI, build with a concrete simulator,
  e.g. `-destination 'platform=iOS Simulator,id=<udid>'`. A generic destination fails in
  Compose's resource sync.

### Visual checks against frames
Seed the simulator database with `sqlite3` (the app must launch once to create it; the file
is under the app's data container at `Library/Application Support/databases/timely.db`),
screenshot with `xcrun simctl io <sim> screenshot`, and compare side by side with the
frame at 402pt width. **Always uninstall afterwards**: the owner wants every run to feel
like a fresh install.

## Gotchas already hit
- **The schema is at version 2, and real data exists on the owner's phone.** Every schema
  change needs a new `N.sqm` migration and a test in `shared/src/jvmTest/.../MigrationTest.kt`.
- iOS needs `-lsqlite3` in Xcode's `OTHER_LDFLAGS` (it's already there), and the minimum iOS is 17.2.
- On iOS, a top-level `val` Color that depended on other top-level values rendered **black**.
  Prefer getters or objects for derived colors.
- Navigation arguments in common code: `entry.arguments!!.read { getLong("id") }`.
- `BackHandler` needs `org.jetbrains.compose.ui:ui-backhandler` (already added).
- In `detectTapGestures(onPress = { tryAwaitRelease() })`, press-and-hold is the reliable
  pattern on iOS. It's used for hold-to-end.
