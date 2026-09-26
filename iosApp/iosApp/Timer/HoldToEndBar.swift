import SwiftUI

/// The red END bar ("On Counting" frame). Press and hold: the label becomes "Hold to End" and the
/// red rises to the top of the screen. Let go early and it drains back. When it reaches the top
/// there's a success haptic and `onComplete` runs. Holding (instead of tapping) means a stray
/// touch can never end a session.
struct HoldToEndBar: View {
    let onComplete: () -> Void

    static let barHeight: CGFloat = 97
    private static let holdSeconds = 0.9

    @State private var fill: CGFloat = 0
    @State private var isHolding = false
    @State private var didComplete = false

    var body: some View {
        GeometryReader { geometry in
            let bottomInset = geometry.safeAreaInsets.bottom
            let fullHeight = geometry.size.height + geometry.safeAreaInsets.top + bottomInset
            let restingHeight = Self.barHeight + bottomInset

            ZStack(alignment: .bottom) {
                Color.endRed
                    .frame(height: restingHeight + (fullHeight - restingHeight) * fill)
                    .allowsHitTesting(false)
                Text(isHolding ? "Hold to End" : "END")
                    .font(Typography.endBar)
                    .foregroundStyle(Color.paper)
                    .contentTransition(.opacity)
                    .frame(maxWidth: .infinity)
                    .frame(height: Self.barHeight)
                    .contentShape(Rectangle())
                    .padding(.bottom, bottomInset)
                    .onLongPressGesture(minimumDuration: Self.holdSeconds, maximumDistance: 60) {
                        didComplete = true
                        onComplete()
                    } onPressingChanged: { pressing in
                        pressingChanged(pressing)
                    }
                    .accessibilityLabel("End session")
                    .accessibilityHint("Touch and hold to end")
                    .accessibilityAction { didComplete = true; onComplete() }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
            .ignoresSafeArea()
        }
        .sensoryFeedback(.impact(weight: .light), trigger: isHolding) { _, holding in holding }
        .sensoryFeedback(.success, trigger: didComplete) { _, done in done }
    }

    private func pressingChanged(_ pressing: Bool) {
        withAnimation(.easeOut(duration: 0.15)) { isHolding = pressing }
        if pressing {
            withAnimation(.linear(duration: Self.holdSeconds * Double(1 - fill))) { fill = 1 }
        } else if !didComplete {
            withAnimation(.easeOut(duration: 0.25)) { fill = 0 }
        }
    }
}
