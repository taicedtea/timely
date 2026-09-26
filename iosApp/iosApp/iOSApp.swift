import Shared
import SwiftUI

@main
struct iOSApp: App {
    init() {
        KoinKt.startTimely()
    }

    var body: some Scene {
        WindowGroup {
            RootView()
        }
    }
}
