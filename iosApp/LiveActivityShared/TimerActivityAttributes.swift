import ActivityKit
import Foundation

/// The Live Activity for the running timer (Lock Screen and Dynamic Island).
struct TimerActivityAttributes: ActivityAttributes, Equatable {
    /// What changes while the activity is up: pausing and resuming.
    struct ContentState: Codable, Hashable {
        /// When the clock would have read zero; nil while paused.
        var countingFrom: Date?
        /// Time worked so far; shown while paused.
        var worked: TimeInterval
        var isPaused: Bool
    }

    var entryId: Int64
    var jobId: Int64?
    var clientName: String
    var jobName: String?
    var colors: TimerSnapshot.Palette
}

extension TimerSnapshot.Session {
    var activityAttributes: TimerActivityAttributes {
        TimerActivityAttributes(entryId: entryId, jobId: jobId, clientName: clientName, jobName: jobName, colors: colors)
    }

    var activityState: TimerActivityAttributes.ContentState {
        .init(countingFrom: countingFrom, worked: worked, isPaused: isPaused)
    }
}

/// "2:23:48" for a stopped clock (the running one uses the system's self-updating timer text).
func formatWorked(_ interval: TimeInterval) -> String {
    let total = max(0, Int(interval))
    return String(format: "%d:%02d:%02d", total / 3600, total % 3600 / 60, total % 60)
}
