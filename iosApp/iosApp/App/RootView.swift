import ComposeApp
import SwiftUI

/// The app's navigation stack. Home is the root; everything else is pushed on top.
struct RootView: View {
    @State private var router = Router()
    @State private var app = ScreenModel(ViewModels.shared.app()) { $0.isDay }
    @State private var statusBar = ComposeStatusBar()
    @State private var appearance = ScreenAppearance()
    @State private var checkedActiveTimer = false

    var body: some View {
        NavigationStack(path: $router.path) {
            HomeHost(statusBar: statusBar)
                .navigationDestination(for: Route.self) { route in
                    destination(route)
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
            ClientDetailHost(clientId: id, startAddingJob: startAddingJob, statusBar: statusBar)
        case .history(let clientId):
            HistoryHost(clientId: clientId, statusBar: statusBar)
        }
    }

    /// The timer never loses your time: if a session was left going, reopen its Timer on launch.
    private func openActiveTimer() async {
        guard !checkedActiveTimer else { return }
        checkedActiveTimer = true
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

// MARK: - Screens still in Compose (TEMPORARY, replaced one by one)

private struct HomeHost: View {
    let statusBar: ComposeStatusBar
    @Environment(Router.self) private var router

    var body: some View {
        ComposeScreen {
            HostedScreensKt.HomeViewController(
                onOpenClient: { id, addJob in router.push(.client(id: id.int64Value, startAddingJob: addJob.boolValue)) },
                onOpenTimer: { jobId in router.push(.timer(jobId: jobId.int64Value)) },
                onOpenHistory: { router.push(.history(clientId: nil)) }
            )
        }
        .composeHosted(statusBar)
    }
}

private struct ClientDetailHost: View {
    let clientId: Int64
    let startAddingJob: Bool
    let statusBar: ComposeStatusBar
    @Environment(Router.self) private var router

    var body: some View {
        ComposeScreen {
            HostedScreensKt.ClientDetailViewController(
                clientId: clientId,
                startAddingJob: startAddingJob,
                onOpenTimer: { jobId in router.push(.timer(jobId: jobId.int64Value)) },
                onOpenHistory: { router.push(.history(clientId: clientId)) },
                onBack: { router.pop() }
            )
        }
        .composeHosted(statusBar)
    }
}

private struct HistoryHost: View {
    let clientId: Int64?
    let statusBar: ComposeStatusBar
    @Environment(Router.self) private var router

    var body: some View {
        ComposeScreen {
            HostedScreensKt.HistoryViewController(
                clientId: clientId.map { KotlinLong(value: $0) },
                onBack: { router.pop() }
            )
        }
        .composeHosted(statusBar)
    }
}
