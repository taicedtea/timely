import ComposeApp
import SwiftUI
import UIKit

// TEMPORARY: hosts Compose screens that haven't been ported to SwiftUI yet. Removed once
// every screen is native.

struct ComposeScreen: UIViewControllerRepresentable {
    let make: () -> UIViewController

    func makeUIViewController(context: Context) -> UIViewController { make() }
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/// Follows a Compose screen's request for dark or light status bar icons.
@MainActor @Observable
final class ComposeStatusBar {
    var darkIcons = StatusBarBridge.shared.darkIcons

    init() {
        StatusBarBridge.shared.onChange = { [weak self] dark in
            DispatchQueue.main.async { self?.darkIcons = dark.boolValue }
        }
    }
}

extension View {
    /// A hosted Compose screen draws its own back button and fills the screen.
    func composeHosted(_ statusBar: ComposeStatusBar) -> some View {
        ignoresSafeArea()
            .toolbar(.hidden, for: .navigationBar)
            .screenAppearance(isLight: statusBar.darkIcons)
    }
}

/// Keeps the edge-swipe back gesture working on screens that hide the navigation bar.
extension UINavigationController: @retroactive UIGestureRecognizerDelegate {
    override open func viewDidLoad() {
        super.viewDidLoad()
        interactivePopGestureRecognizer?.delegate = self
    }

    public func gestureRecognizerShouldBegin(_ gestureRecognizer: UIGestureRecognizer) -> Bool {
        viewControllers.count > 1
    }
}
