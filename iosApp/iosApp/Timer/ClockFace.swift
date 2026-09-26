import Shared
import SwiftUI

/// The cyan circle with the time in the middle ("Timer - On Open" / "On Counting" frames).
///
/// Idle, the circle is small (150pt) and the digits hang past its edge; running, it fills the
/// width. The readout is drawn twice, masked inside and outside the circle, so each part uses the
/// color that reads on what's behind it. The time is computed from `countingFrom` on every tick,
/// never counted, so it's right the moment the app comes back from the background.
struct ClockFace: View {
    /// When the clock would have read zero; nil when it isn't moving.
    let countingFrom: Date?
    /// The time to show when it isn't moving (idle, paused).
    let worked: TimeInterval
    let isExpanded: Bool
    let fullDiameter: CGFloat
    let backgroundHex: String
    let onTap: () -> Void

    static let idleDiameter: CGFloat = 150

    var body: some View {
        let diameter = isExpanded ? fullDiameter : Self.idleDiameter
        let outside = TonesKt.clockTones(backgroundHex: backgroundHex, running: isExpanded)
        let inside = TonesKt.clockTonesInCircle(running: isExpanded)

        // The circle and masks sit outside the timeline so a change in size animates. Inside it,
        // a start or resume (which changes the timeline's schedule) would snap them to size.
        ZStack {
            Circle()
                .fill(Color.timerCyan)
                .frame(width: diameter, height: diameter)
            LiveReadout(countingFrom: countingFrom, worked: worked, tones: outside)
                .mask {
                    Rectangle()
                        .overlay { Circle().frame(width: diameter, height: diameter).blendMode(.destinationOut) }
                        .compositingGroup()
                }
            LiveReadout(countingFrom: countingFrom, worked: worked, tones: inside)
                .mask { Circle().frame(width: diameter, height: diameter) }
        }
        // A generous tap target: the whole readout, even while the circle is small.
        .frame(width: max(diameter, 260), height: max(diameter, 260))
        .contentShape(Circle())
        .onTapGesture(perform: onTap)
        .accessibilityAddTraits(.isButton)
    }
}

/// The readout, ticking once a second while the clock is moving.
private struct LiveReadout: View {
    let countingFrom: Date?
    let worked: TimeInterval
    let tones: ClockTones

    var body: some View {
        TimelineView(.periodic(from: countingFrom ?? .now, by: 1)) { context in
            let time = ClockTime(countingFrom.map { context.date.timeIntervalSince($0) } ?? worked)
            ClockReadout(time: time, tones: tones)
        }
    }
}

/// "02:23:46" split into its parts. Hours grow past two digits instead of wrapping.
struct ClockTime: Equatable {
    let hours: String
    let minutes: String
    let seconds: String

    init(_ interval: TimeInterval) {
        let total = max(0, Int(interval))
        hours = String(format: "%02d", total / 3600)
        minutes = String(format: "%02d", total % 3600 / 60)
        seconds = String(format: "%02d", total % 60)
    }

    var text: String { "\(hours):\(minutes):\(seconds)" }
}

/// The digits with "hr / m / s" tucked under each pair, as in the frames.
struct ClockReadout: View {
    let time: ClockTime
    let tones: ClockTones

    var body: some View {
        HStack(alignment: .top, spacing: 0) {
            part(time.hours, unit: "hr")
            colon
            part(time.minutes, unit: "m")
            colon
            part(time.seconds, unit: "s")
        }
        // Always one row at its natural width. While the circle is small the tap-target frame
        // is narrower than the digits, and without this the hours wrap onto a second line.
        .fixedSize()
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(time.text)
    }

    private var colon: some View {
        Text(":").font(Typography.clock).foregroundStyle(Color(tones.digits))
    }

    private func part(_ digits: String, unit: String) -> some View {
        VStack(spacing: -6) {
            Text(digits).font(Typography.clock).foregroundStyle(Color(tones.digits))
            Text(unit).font(Typography.clockUnit).foregroundStyle(Color(tones.units))
        }
    }
}
