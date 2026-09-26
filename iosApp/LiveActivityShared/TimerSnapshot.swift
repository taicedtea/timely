import Foundation
import SwiftUI

/// The running timer, as the app last saw it, stored in the App Group so the widget extension
/// can read it. It holds timestamps, never a counter: widgets and the Live Activity compute the
/// time themselves and stay right while the app is asleep.
struct TimerSnapshot: Codable, Equatable {
    var active: Session?
    var lastJob: Job?

    struct Session: Codable, Equatable {
        var entryId: Int64
        var jobId: Int64?
        var clientName: String
        var jobName: String?
        var colors: Palette
        var startedAt: Date
        /// When the clock would have read zero; nil while paused.
        var countingFrom: Date?
        /// Time worked when the snapshot was taken; what to show while paused.
        var worked: TimeInterval
        var isPaused: Bool

        /// "Totim / iOS App", or just the client for a Quick Timer.
        var title: String { [clientName, jobName].compactMap { $0 }.joined(separator: " / ") }
    }

    struct Job: Codable, Equatable {
        var jobId: Int64
        var clientName: String
        var jobName: String
        var colors: Palette
    }

    /// Colors worked out by the shared color rules in the app (the extension can't run them).
    struct Palette: Codable, Equatable, Hashable {
        var backgroundHex: String
        var textHex: String
        var mutedAlpha: Double
        var isLight: Bool

        var background: Color { Color(hexString: backgroundHex) }
        var text: Color { Color(hexString: textHex) }
        var muted: Color { text.opacity(mutedAlpha) }

        static let paper = Palette(backgroundHex: "#FAF9F6", textHex: "#1C1C1C", mutedAlpha: 0.67, isLight: true)
    }
}

/// Reads and writes the snapshot in the App Group shared by the app and its widgets.
enum TimerSnapshotStore {
    static let appGroup = "group.com.taicedtea.timely"
    private static let key = "timerSnapshot"

    private static var defaults: UserDefaults? { UserDefaults(suiteName: appGroup) }

    static func load() -> TimerSnapshot {
        guard let data = defaults?.data(forKey: key),
              let snapshot = try? JSONDecoder().decode(TimerSnapshot.self, from: data)
        else { return TimerSnapshot() }
        return snapshot
    }

    static func save(_ snapshot: TimerSnapshot) {
        guard let data = try? JSONEncoder().encode(snapshot) else { return }
        defaults?.set(data, forKey: key)
    }
}

/// Links back into the app from the Live Activity and widgets.
enum TimelyLink {
    static func timer(jobId: Int64) -> URL { URL(string: "timely://timer/\(jobId)")! }
    static let resume = URL(string: "timely://resume")!
    static let home = URL(string: "timely://home")!
}

extension Color {
    /// "#RRGGBB" → Color. Anything else is paper.
    init(hexString: String) {
        let value = UInt32(hexString.trimmingCharacters(in: .whitespaces).dropFirst(), radix: 16) ?? 0xFAF9F6
        self.init(
            .sRGB,
            red: Double((value >> 16) & 0xFF) / 255,
            green: Double((value >> 8) & 0xFF) / 255,
            blue: Double(value & 0xFF) / 255
        )
    }
}
