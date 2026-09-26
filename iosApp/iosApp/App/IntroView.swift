import SwiftUI

/// The launch intro ("Intro 1–4" frames, played from 4 back to 1): a clock hand sweeps around
/// from 3 o'clock and reveals the "Timely" circle, the logo holds for two seconds, then the
/// whole thing fades away to the app, which has been loading underneath. It follows the
/// day/night palette, so it fades straight into the matching Home.
struct IntroView: View {
    let onFinished: () -> Void

    @Environment(\.isDay) private var isDay
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    /// 1 = nothing shown yet, 0 = the full circle.
    @State private var wiped: Double = 1

    var body: some View {
        let palette = AppPalette(isDay: isDay)
        ZStack {
            palette.background.ignoresSafeArea()
            Circle()
                .fill(palette.text)
                .overlay {
                    Text("Timely")
                        .font(.system(size: 38, weight: .bold))
                        .foregroundStyle(palette.background)
                }
                .frame(width: 300, height: 300)
                .clipShape(RemainingSector(wiped: wiped))
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Timely")
        .task {
            if reduceMotion {
                wiped = 0
            } else {
                withAnimation(.easeInOut(duration: 1)) { wiped = 0 }
                try? await Task.sleep(for: .seconds(1))
            }
            try? await Task.sleep(for: .seconds(2))
            onFinished()
        }
    }
}

/// The part of a circle that the clock hand hasn't swept away yet. Angles start at 3 o'clock
/// and run clockwise, so at `wiped` = 0.25 the quarter from 3 to 6 o'clock is hidden.
private struct RemainingSector: Shape {
    var wiped: Double

    var animatableData: Double {
        get { wiped }
        set { wiped = newValue }
    }

    func path(in rect: CGRect) -> Path {
        guard wiped > 0 else { return Path(rect) }
        guard wiped < 1 else { return Path() }
        let center = CGPoint(x: rect.midX, y: rect.midY)
        var path = Path()
        path.move(to: center)
        path.addArc(center: center, radius: max(rect.width, rect.height), startAngle: .degrees(360 * wiped), endAngle: .degrees(360), clockwise: false)
        path.closeSubpath()
        return path
    }
}
