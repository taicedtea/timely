import Observation

/// Every screen you can push onto the stack. See the navigation map in PURPOSE.md.
enum Route: Hashable {
    case client(id: Int64, startAddingJob: Bool)
    case timer(jobId: Int64)
    /// `clientId` nil means every client.
    case history(clientId: Int64?)
}

@MainActor @Observable
final class Router {
    var path: [Route] = []

    func push(_ route: Route) {
        path.append(route)
    }

    func pop() {
        if !path.isEmpty { path.removeLast() }
    }

    /// Swaps the top screen (e.g. one Timer for another) so Back still goes to where you came from.
    func replaceTop(with route: Route) {
        if !path.isEmpty { path.removeLast() }
        path.append(route)
    }
}
