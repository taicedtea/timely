# Timely — Purpose & Product Spec

## Why it exists
Freelancers juggle several clients and jobs and need to know exactly how many hours went to each, and what they did in that time, when it's time to invoice or report. Existing trackers are heavy. Timely is a fast, one-tap timer organized as **Client → Job → Time entries (with notes)**, with a calendar to look back at past work.

**Primary user:** a solo freelancer (designer or developer) working on 2–10 clients at once.
**Core promise:** you can start tracking in one tap, and the timer never loses your time.

## Core features (v1)
1. Add **clients**, each with a name and a color. The color tints that client's screens.
2. Add **jobs** under a client, each with a name and an optional description.
3. **Start a timer** on a job. When it ends, the time is added to that job's total.
4. **Notes** on each entry: "what did I get done?", prompted when the timer ends.
5. **Resume last job**: a one-tap start on the most recently used job, from Home.
6. **Quick Timer**: start timing right away, then assign the time to an existing or new job when it ends.
7. **Calendar**: browse past days to see entries, durations, notes, and daily totals, and edit or delete entries.
8. Multiple clients and jobs, with running totals per job and per client.

## Out of scope for v1
Accounts, cloud sync, invoicing, hourly rates, team features, and widgets/Live Activities. Keep the architecture ready for these.

## Data model
```
Client    { id, name, colorHex, createdAt, archived }
Job       { id, clientId, name, description?, createdAt, archived }
TimeEntry { id, jobId?, startedAt, endedAt?, notes?, createdAt }
```
- `jobId` is null for an unassigned Quick Timer entry.
- `endedAt == null` means the entry is the active timer. Only one active timer can exist at a time.
- Duration is always `endedAt - startedAt`. Totals are computed, never stored.

## Screens
Design references are in `/design`. The designs are still in progress; see CLAUDE.md for how to handle gaps.

1. **Home** (app green)
   - "Timely" wordmark and a calendar icon
   - **Recent**: the last 2–3 jobs used, shown as "Client / Job". Tapping one opens the Timer.
   - **Clients** list with a `+` button. Tapping a client opens Client Detail.
   - **Bottom panel**: "resume last job" with 00:00:00
   - **Empty state**: "Add your first client!" with "start last job" disabled
2. **Client Detail** (client color)
   - Client name, the current date/time, and a calendar icon
   - **Jobs** list with a `+` button. Each card shows the name, description, and total hours. Tapping a card opens the Timer.
3. **Timer** (client color)
   - Client name as the title, job name as the subtitle, and an HH:MM:SS readout labeled hr / m / s
   - **Idle**: a small circle behind the digits. Tap to start.
   - **Running**: the circle animates outward to fill the width, and a red **END** bar appears at the bottom.
   - **Ending**: tapping END slides up a red "Hold to end" sheet. A long press (about 1s, with progress and haptic) confirms, which prevents accidental stops.
   - **After ending**: a notes sheet that can be skipped
4. **Quick Timer**
   - Timer with no job attached. When it ends, the user picks an existing job or creates a new one, then adds notes.
5. **Add Client / Add Job** sheets
   - Client: name and a color from a preset palette
   - Job: name and a description
6. **Calendar**
   - Month grid with marked days. Selecting a day shows its entry list and total.
   - Opened from Home it shows all clients; opened from a client screen it's filtered to that client.

## Navigation
```
Home ─┬─ Quick Timer ─→ Timer ─→ (end) Assign job / New job ─→ Notes
      ├─ + New Client ─→ New Job ─→ Timer
      ├─ Recent Job ─→ Timer
      ├─ Client ─→ Jobs ─→ Timer
      └─ Calendar
```

## Build phases
1. Scaffold, DB schema, and repositories, with unit tests for timer and total logic
2. Home, Add Client, Client Detail, and Add Job, using real data
3. Timer: start, tick, the circle animation, the END and hold-to-end flow, and notes. It must survive app kill.
4. Recent list and resume last job
5. Quick Timer and the assign flow
6. Calendar and entry editing
7. Polish: haptics, empty states, a running-timer notification, and CSV export
