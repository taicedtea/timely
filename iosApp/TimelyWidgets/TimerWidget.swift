import SwiftUI
import WidgetKit

/// Home and Lock Screen widget: the running timer (ticking on its own), or a one-tap way back to
/// the last job. The app reloads it whenever a session starts, pauses, resumes or ends.
struct TimerWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "TimelyTimer", provider: SnapshotProvider()) { entry in
            TimerWidgetView(snapshot: entry.snapshot)
        }
        .configurationDisplayName("Timer")
        .description("Your running timer, or resume your last job.")
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryRectangular, .accessoryCircular, .accessoryInline])
    }
}

struct SnapshotEntry: TimelineEntry {
    let date: Date
    let snapshot: TimerSnapshot
}

struct SnapshotProvider: TimelineProvider {
    func placeholder(in context: Context) -> SnapshotEntry {
        SnapshotEntry(date: .now, snapshot: .preview)
    }

    func getSnapshot(in context: Context, completion: @escaping (SnapshotEntry) -> Void) {
        let stored = TimerSnapshotStore.load()
        completion(SnapshotEntry(date: .now, snapshot: context.isPreview && stored.active == nil ? .preview : stored))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<SnapshotEntry>) -> Void) {
        // One entry is enough: a running clock updates itself, and the app asks for a reload on every change.
        completion(Timeline(entries: [SnapshotEntry(date: .now, snapshot: TimerSnapshotStore.load())], policy: .never))
    }
}

struct TimerWidgetView: View {
    let snapshot: TimerSnapshot
    @Environment(\.widgetFamily) private var family

    var body: some View {
        content
            .containerBackground(for: .widget) { palette.background }
            .widgetURL(link)
    }

    @ViewBuilder
    private var content: some View {
        switch family {
        case .accessoryInline: inline
        case .accessoryCircular: circular
        case .accessoryRectangular: rectangular
        default: tile
        }
    }

    private var palette: TimerSnapshot.Palette {
        snapshot.active?.colors ?? snapshot.lastJob?.colors ?? .paper
    }

    private var link: URL {
        if let session = snapshot.active {
            return session.jobId.map(TimelyLink.timer(jobId:)) ?? TimelyLink.home
        }
        return snapshot.lastJob == nil ? TimelyLink.home : TimelyLink.resume
    }

    // MARK: Home Screen

    @ViewBuilder
    private var tile: some View {
        VStack(alignment: .leading, spacing: 4) {
            if let session = snapshot.active {
                Label(session.isPaused ? "Paused" : "Timing", systemImage: session.isPaused ? "pause.fill" : "timer")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(palette.muted)
                Spacer(minLength: 0)
                Text(session.clientName).font(.headline).lineLimit(1)
                if let job = session.jobName {
                    Text(job).font(.subheadline).foregroundStyle(palette.muted).lineLimit(1)
                }
                clock(session)
                    .font(.system(size: family == .systemSmall ? 28 : 34, weight: .bold).monospacedDigit())
                    .minimumScaleFactor(0.6)
                    .lineLimit(1)
            } else if let job = snapshot.lastJob {
                Label("Resume", systemImage: "play.fill")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(palette.muted)
                Spacer(minLength: 0)
                Text(job.clientName).font(.headline).lineLimit(1)
                Text(job.jobName).font(.subheadline).foregroundStyle(palette.muted).lineLimit(1)
                Text("0:00:00")
                    .font(.system(size: family == .systemSmall ? 28 : 34, weight: .bold).monospacedDigit())
                    .foregroundStyle(palette.muted)
            } else {
                Text("Timely").font(.headline)
                Spacer(minLength: 0)
                Text("Add a client in the app to start timing.")
                    .font(.subheadline)
                    .foregroundStyle(palette.muted)
            }
        }
        .foregroundStyle(palette.text)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
    }

    // MARK: Lock Screen

    @ViewBuilder
    private var rectangular: some View {
        if let session = snapshot.active {
            VStack(alignment: .leading, spacing: 0) {
                Text(session.title).font(.headline).lineLimit(1)
                clock(session).font(.title2.weight(.bold).monospacedDigit())
                if session.isPaused { Text("Paused").font(.caption) }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        } else if let job = snapshot.lastJob {
            VStack(alignment: .leading, spacing: 0) {
                Label("Resume", systemImage: "play.fill").font(.caption.weight(.semibold))
                Text("\(job.clientName) / \(job.jobName)").font(.headline).lineLimit(2)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        } else {
            Label("Timely", systemImage: "timer").font(.headline)
        }
    }

    @ViewBuilder
    private var circular: some View {
        ZStack {
            AccessoryWidgetBackground()
            if let session = snapshot.active {
                VStack(spacing: 0) {
                    Image(systemName: session.isPaused ? "pause.fill" : "timer").font(.caption)
                    clock(session)
                        .font(.system(size: 11, weight: .semibold).monospacedDigit())
                        .multilineTextAlignment(.center)
                        .minimumScaleFactor(0.5)
                }
                .padding(4)
            } else {
                Image(systemName: snapshot.lastJob == nil ? "timer" : "play.fill").font(.title3)
            }
        }
    }

    @ViewBuilder
    private var inline: some View {
        if let session = snapshot.active {
            if let countingFrom = session.countingFrom, !session.isPaused {
                Text("\(session.clientName) \(Text(countingFrom, style: .timer))")
            } else {
                Text("\(session.clientName) paused \(formatWorked(session.worked))")
            }
        } else if let job = snapshot.lastJob {
            Label("Resume \(job.clientName)", systemImage: "play.fill")
        } else {
            Label("Timely", systemImage: "timer")
        }
    }

    @ViewBuilder
    private func clock(_ session: TimerSnapshot.Session) -> some View {
        if let countingFrom = session.countingFrom, !session.isPaused {
            Text(countingFrom, style: .timer)
        } else {
            Text(formatWorked(session.worked))
        }
    }
}

extension TimerSnapshot {
    /// What the widget gallery shows.
    static let preview = TimerSnapshot(
        active: Session(
            entryId: 0,
            jobId: nil,
            clientName: "Totim",
            jobName: "iOS App",
            colors: Palette(backgroundHex: "#9CCBEB", textHex: "#1C1C1C", mutedAlpha: 0.67, isLight: true),
            startedAt: .now.addingTimeInterval(-8_626),
            countingFrom: .now.addingTimeInterval(-8_626),
            worked: 8_626,
            isPaused: false
        ),
        lastJob: nil
    )
}
