import ActivityKit
import ComposeApp
import WidgetKit

/// Keeps everything outside the app in step with the running timer: the App Group snapshot the
/// widgets read, the widget timelines, and the Live Activity (Lock Screen + Dynamic Island).
/// Driven by the shared `LiveSessions` stream, so it follows every start, pause, resume and end,
/// from whichever screen they happen on.
@MainActor
enum LiveTimerSync {
    static func run() async {
        for await live in Services.shared.liveSessions.observe() {
            let snapshot = TimerSnapshot(live)
            if snapshot != TimerSnapshotStore.load() {
                TimerSnapshotStore.save(snapshot)
                WidgetCenter.shared.reloadAllTimelines()
            }
            await syncActivity(with: snapshot.active)
        }
    }

    private static func syncActivity(with session: TimerSnapshot.Session?) async {
        let activities = Activity<TimerActivityAttributes>.activities
        guard let session else {
            for activity in activities { await activity.end(nil, dismissalPolicy: .immediate) }
            return
        }

        let content = ActivityContent(state: session.activityState, staleDate: nil)
        var isShowing = false
        for activity in activities {
            // Same session with the same names and colors: just update it. Anything else ends.
            if activity.attributes == session.activityAttributes {
                if activity.content.state != session.activityState { await activity.update(content) }
                isShowing = true
            } else {
                await activity.end(nil, dismissalPolicy: .immediate)
            }
        }
        guard !isShowing, ActivityAuthorizationInfo().areActivitiesEnabled else { return }
        // Only possible while the app is in the foreground, which is where timers are started.
        _ = try? Activity.request(attributes: session.activityAttributes, content: content)
    }
}


private extension TimerSnapshot {
    init(_ live: LiveSnapshot) {
        self.init(
            active: live.active.map { session in
                Session(
                    entryId: session.entryId,
                    jobId: session.jobId?.int64Value,
                    clientName: session.clientName,
                    jobName: session.jobName,
                    colors: Palette(session.colors),
                    startedAt: Date(epochMillis: session.startedAtEpochMillis),
                    countingFrom: session.countingFromEpochMillis.map { Date(epochMillis: $0.int64Value) },
                    worked: TimeInterval(session.workedMillis) / 1000,
                    isPaused: session.isPaused
                )
            },
            lastJob: live.lastJob.map { job in
                Job(jobId: job.jobId, clientName: job.clientName, jobName: job.jobName, colors: Palette(job.colors))
            }
        )
    }
}

private extension TimerSnapshot.Palette {
    init(_ colors: LiveColors) {
        self.init(
            backgroundHex: colors.backgroundHex,
            textHex: colors.textHex,
            mutedAlpha: Double(colors.mutedAlpha),
            isLight: colors.isLight
        )
    }
}
