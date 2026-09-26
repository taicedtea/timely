import SwiftUI
import WidgetKit

@main
struct TimelyWidgetsBundle: WidgetBundle {
    var body: some Widget {
        TimerWidget()
        TimerLiveActivity()
    }
}
