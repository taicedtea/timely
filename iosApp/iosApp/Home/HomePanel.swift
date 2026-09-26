import ComposeApp
import SwiftUI

/// The bottom panel: "Resume Totim / iOS App" with a faint 00:00:00, or the session that's going,
/// live. In the job's color; a quiet shade of the palette when nothing has been timed yet.
/// TODO(phase 5): swipe to switch to "start quick timer".
struct HomePanel: View {
    let panel: PanelState
    let palette: AppPalette
    let onTap: () -> Void

    var body: some View {
        let surface = panel.colorHex.map(Surface.screen)
        let background = surface?.background ?? palette.panel
        let text = surface?.text ?? palette.panelText

        Button(action: onTap) {
            VStack(spacing: 4) {
                label
                    .font(.title3)
                    .lineLimit(1)
                Text(panel.time)
                    .font(.system(size: 48, weight: .bold).monospacedDigit())
                    .opacity(panel.isLive ? 1 : 0.33)
                    .contentTransition(.numericText())
            }
            .foregroundStyle(text)
            .frame(maxWidth: .infinity)
            .padding(.horizontal, 24)
            .padding(.vertical, 20)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!panel.isEnabled)
        .background(background.ignoresSafeArea(edges: .bottom))
        .animation(.easeInOut(duration: 0.25), value: panel.colorHex)
        .sensoryFeedback(.impact(weight: .medium), trigger: panel.isLive) { _, live in live }
    }

    /// Action and client bold, job regular.
    private var label: Text {
        let lead = [panel.action.isEmpty ? nil : panel.action, panel.clientName].compactMap { $0 }.joined(separator: " ")
        return Text(lead).bold() + Text(panel.jobName.map { " / \($0)" } ?? "")
    }
}
