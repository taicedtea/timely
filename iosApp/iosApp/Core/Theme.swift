import ComposeApp
import SwiftUI

// The color rules live in the shared module (color/Tones.kt), so iOS and Android paint the
// same readable colors. This file only turns them into SwiftUI colors and fonts.

extension Color {
    init(_ rgb: Rgb, opacity: Float = 1) {
        self.init(
            .sRGB,
            red: Double(rgb.r) / 255,
            green: Double(rgb.g) / 255,
            blue: Double(rgb.b) / 255,
            opacity: Double(opacity)
        )
    }

    init(_ tone: Tone) {
        self.init(tone.rgb, opacity: tone.alpha)
    }

    /// A stored "#RRGGBB" color (paper if it isn't one).
    init(hex: String) {
        self.init(TonesKt.toRgbOrPaper(hex))
    }

    static let endRed = Color(FixedColors.shared.EndRed)
    static let timerCyan = Color(FixedColors.shared.TimerCyan)
    static let deleteText = Color(FixedColors.shared.DeleteText)
    static let paper = Color(ColorMathKt.Paper)
    static let ink = Color(ColorMathKt.Ink)
}

/// One surface tinted by a client or job, with text that always reads on it.
struct Surface: Equatable {
    let background: Color
    let text: Color
    let title: Color
    let muted: Color
    /// Dark text on a light color. Drives the color scheme (status bar, nav bar, controls).
    let isLight: Bool

    init(_ tones: SurfaceTones) {
        background = Color(tones.background)
        text = Color(tones.text)
        title = Color(tones.text, opacity: tones.titleAlpha)
        muted = Color(tones.text, opacity: tones.mutedAlpha)
        isLight = tones.isLight
    }

    /// A screen filled with this color (e.g. a client's screen).
    static func screen(_ hex: String) -> Surface { Surface(TonesKt.surfaceTones(hex: hex)) }

    /// The lighter band of a color (rows, text boxes).
    static func band(_ hex: String) -> Surface { Surface(TonesKt.bandTones(hex: hex)) }

    /// A deeper shade for a primary action on this color (Save, Add).
    static func accent(_ hex: String) -> Surface { Surface(TonesKt.accentTones(hex: hex)) }

    /// A row in `hex` on a screen in `screenHex`; falls back to the band when they'd blend in.
    static func ribbon(_ hex: String, on screenHex: String) -> Surface {
        Surface(TonesKt.ribbonTonesOn(hex: hex, screenHex: screenHex))
    }

    var colorScheme: ColorScheme { isLight ? .light : .dark }
}

/// The type scale. System fonts (SF Pro) on iOS; sizes follow the Figma frames where a frame exists.
enum Typography {
    /// "02:23:46" on the Timer. Monospaced digits so the readout doesn't shift as it ticks.
    static let clock = Font.system(size: 60, weight: .bold).monospacedDigit()
    /// "hr  m  s" under the clock.
    static let clockUnit = Font.system(size: 20, weight: .bold)
    /// The END bar label.
    static let endBar = Font.system(size: 26, weight: .bold)
}
