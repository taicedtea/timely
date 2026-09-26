import ComposeApp
import SwiftUI

/// The app's own colors outside any client or job (Home, the all-clients History): paper with
/// ink by day (6am–6pm), ink with paper at night.
struct AppPalette {
    let isDay: Bool
    let background: Color
    let text: Color
    let header: Color
    let faint: Color
    /// The bottom panel when there's no job to show yet.
    let panel: Color
    let panelText: Color

    init(isDay: Bool) {
        let tones = TonesKt.appTones(isDay: isDay)
        self.isDay = isDay
        background = Color(tones.background)
        text = Color(tones.text)
        header = Color(tones.header)
        faint = Color(tones.faint)
        panel = Color(tones.panel)
        panelText = Color(tones.panelText)
    }
}
