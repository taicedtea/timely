import SwiftUI

/// Which color scheme (and so status bar, nav bar and control colors) the visible screen wants.
/// Each screen declares one with `.screenAppearance(isLight:)`; the most recently shown screen
/// wins, and when it goes away the one underneath takes over again. The root applies it once, so
/// screens left in the navigation stack can't fight over it.
@MainActor @Observable
final class ScreenAppearance {
    private var entries: [(id: UUID, isLight: Bool)] = []

    var colorScheme: ColorScheme? {
        entries.last.map { $0.isLight ? .light : .dark }
    }

    func show(_ id: UUID, isLight: Bool) {
        if let index = entries.firstIndex(where: { $0.id == id }) {
            entries[index].isLight = isLight
        } else {
            entries.append((id, isLight))
        }
    }

    func hide(_ id: UUID) {
        entries.removeAll { $0.id == id }
    }
}

private struct ScreenAppearanceModifier: ViewModifier {
    let isLight: Bool
    @Environment(ScreenAppearance.self) private var appearance
    @State private var id = UUID()

    func body(content: Content) -> some View {
        content
            .onAppear { appearance.show(id, isLight: isLight) }
            .onChange(of: isLight) { _, light in appearance.show(id, isLight: light) }
            .onDisappear { appearance.hide(id) }
    }
}

extension View {
    /// Declares that this screen is light (dark text, dark status bar icons) or dark.
    func screenAppearance(isLight: Bool) -> some View {
        modifier(ScreenAppearanceModifier(isLight: isLight))
    }
}
