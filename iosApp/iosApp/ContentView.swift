import SwiftUI
import UIKit
import ComposeApp

/// Hosts the shared Compose UI inside SwiftUI.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/// Follows the shared UI's request for dark or light status bar icons (time, battery).
final class StatusBarModel: ObservableObject {
    @Published var darkIcons = true

    init() {
        StatusBarBridge.shared.onChange = { [weak self] dark in
            DispatchQueue.main.async { self?.darkIcons = dark.boolValue }
        }
    }
}

struct ContentView: View {
    @StateObject private var statusBar = StatusBarModel()

    var body: some View {
        ComposeView()
            .ignoresSafeArea(.all)
            // A light color scheme gives dark status bar icons, and vice versa.
            .preferredColorScheme(statusBar.darkIcons ? .light : .dark)
    }
}
