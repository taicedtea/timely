import ComposeApp
import SwiftUI

/// The app's navigation stack. Home is the root; everything else is pushed on top.
struct RootView: View {
    @State private var router = Router()
    @State private var app = ScreenModel(ViewModels.shared.app()) { $0.isDay }
    @State private var appearance = ScreenAppearance()
    @State private var checkedActiveTimer = false
    /// The intro plays once per launch, over the app, which loads underneath it.
    @State private var showsIntro = true

    var body: some View {
        ZStack {
            NavigationStack(path: $router.path) {
                HomeScreen()
                    .navigationDestination(for: Route.self) { route in
                        destination(route)
                    }
            }
            if showsIntro {
                IntroView { withAnimation(.easeOut(duration: 0.5)) { showsIntro = false } }
                    .transition(.opacity)
                    .zIndex(1)
            }
        }
        .environment(router)
        .environment(appearance)
        .preferredColorScheme(appearance.colorScheme)
        .environment(\.isDay, app.state.boolValue)
        .task { await app.run() }
        .task { await openActiveTimer() }
        .task { await LiveTimerSync.run() }
        .onOpenURL { url in handle(url) }
    }

    /// Links from the Live Activity and widgets: timely://timer/<jobId>, timely://resume, timely://home.
    private func handle(_ url: URL) {
        guard url.scheme == "timely" else { return }
        switch url.host() {
        case "timer":
            if let jobId = Int64(url.lastPathComponent) { showTimer(jobId) }
        case "resume":
            Task {
                if let jobId = try? await Services.shared.liveSessions.resumeLastJob() {
                    showTimer(jobId.int64Value)
                }
            }
        default:
            router.path = []
        }
    }

    #if DEBUG
    /// For screenshots and testing from the command line, e.g. `-route client:1` or `-route history:all`.
    private func openDebugRoute() {
        let args = ProcessInfo.processInfo.arguments
        guard let index = args.firstIndex(of: "-route"), index + 1 < args.count else { return }
        let parts = args[index + 1].split(separator: ":").map(String.init)
        let id = parts.count > 1 ? Int64(parts[1]) : nil
        switch parts.first {
        case "client": if let id { router.push(.client(id: id, startAddingJob: false)) }
        case "timer": if let id { router.push(.timer(jobId: id)) }
        case "history": router.push(.history(clientId: id))
        default: break
        }
    }
    #endif

    /// Opens a job's Timer, unless it's already the screen on top.
    private func showTimer(_ jobId: Int64) {
        if router.path.last != .timer(jobId: jobId) { router.push(.timer(jobId: jobId)) }
    }

    @ViewBuilder
    private func destination(_ route: Route) -> some View {
        switch route {
        case .timer(let jobId):
            TimerScreen(jobId: jobId)
        case .client(let id, let startAddingJob):
            ClientDetailScreen(clientId: id, startAddingJob: startAddingJob)
        case .history(let clientId):
            HistoryScreen(clientId: clientId)
        }
    }

    /// The timer never loses your time: if a session was left going, reopen its Timer on launch.
    private func openActiveTimer() async {
        guard !checkedActiveTimer else { return }
        checkedActiveTimer = true
        #if DEBUG
        openDebugRoute()
        #endif
        // TODO(phase 5): an active Quick Timer (no job) opens the Quick Timer screen.
        if let jobId = try? await app.viewModel.activeJobIdAtLaunch() {
            showTimer(jobId.int64Value)
        }
    }
}

extension EnvironmentValues {
    /// Day (6am–6pm) uses the paper palette, night the ink one.
    @Entry var isDay: Bool = true
}
