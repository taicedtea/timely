import ActivityKit
import SwiftUI
import WidgetKit

/// The running timer on the Lock Screen and in the Dynamic Island, in the job's color.
/// The clock is the system's own timer text counting from the stored start, so it keeps
/// ticking with the app closed.
struct TimerLiveActivity: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: TimerActivityAttributes.self) { context in
            LockScreenTimer(attributes: context.attributes, state: context.state)
                .activityBackgroundTint(context.attributes.colors.background)
                .activitySystemActionForegroundColor(context.attributes.colors.text)
                .widgetURL(link(context.attributes))
        } dynamicIsland: { context in
            let colors = context.attributes.colors
            return DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    Label {
                        Text(context.attributes.clientName).font(.headline).lineLimit(1)
                    } icon: {
                        Circle().fill(colors.background).frame(width: 14, height: 14)
                    }
                    .padding(.leading, 4)
                }
                DynamicIslandExpandedRegion(.trailing) {
                    ActivityClock(state: context.state)
                        .font(.title2.weight(.bold).monospacedDigit())
                        .foregroundStyle(colors.background)
                        .padding(.trailing, 4)
                }
                DynamicIslandExpandedRegion(.bottom) {
                    HStack {
                        if let job = context.attributes.jobName {
                            Text(job).font(.subheadline).foregroundStyle(.secondary).lineLimit(1)
                        }
                        Spacer()
                        if context.state.isPaused {
                            Label("Paused", systemImage: "pause.fill")
                                .font(.subheadline.weight(.semibold))
                                .foregroundStyle(.secondary)
                        }
                    }
                    .padding(.horizontal, 4)
                }
            } compactLeading: {
                Image(systemName: context.state.isPaused ? "pause.circle.fill" : "timer")
                    .foregroundStyle(colors.background)
            } compactTrailing: {
                ActivityClock(state: context.state)
                    .font(.caption.weight(.semibold).monospacedDigit())
                    .foregroundStyle(colors.background)
                    .frame(maxWidth: 58)
            } minimal: {
                Image(systemName: context.state.isPaused ? "pause.circle.fill" : "timer")
                    .foregroundStyle(colors.background)
            }
            .widgetURL(link(context.attributes))
            .keylineTint(colors.background)
        }
    }

    private func link(_ attributes: TimerActivityAttributes) -> URL {
        attributes.jobId.map(TimelyLink.timer(jobId:)) ?? TimelyLink.home
    }
}

/// Ticks on its own while running; shows the frozen time while paused.
struct ActivityClock: View {
    let state: TimerActivityAttributes.ContentState

    var body: some View {
        if let countingFrom = state.countingFrom, !state.isPaused {
            Text(countingFrom, style: .timer).multilineTextAlignment(.trailing)
        } else {
            Text(formatWorked(state.worked))
        }
    }
}

private struct LockScreenTimer: View {
    let attributes: TimerActivityAttributes
    let state: TimerActivityAttributes.ContentState

    var body: some View {
        let colors = attributes.colors
        HStack(alignment: .center, spacing: 12) {
            VStack(alignment: .leading, spacing: 2) {
                Text(attributes.clientName)
                    .font(.title3.weight(.bold))
                    .lineLimit(1)
                if let job = attributes.jobName {
                    Text(job).font(.subheadline).foregroundStyle(colors.muted).lineLimit(1)
                }
                if state.isPaused {
                    Label("Paused", systemImage: "pause.fill")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(colors.muted)
                        .padding(.top, 2)
                }
            }
            Spacer(minLength: 8)
            ActivityClock(state: state)
                .font(.system(size: 36, weight: .bold).monospacedDigit())
                .frame(maxWidth: 170, alignment: .trailing)
        }
        .foregroundStyle(colors.text)
        .padding(.horizontal, 20)
        .padding(.vertical, 16)
    }
}
