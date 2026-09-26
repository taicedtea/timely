import SwiftUI

/// After holding END: the final time and an optional note ("Timer - End" frame), as a native sheet.
/// Save ends the session at the moment the hold finished. Swiping the sheet away (or
/// "Keep timing") undoes the end, and the timer carries on as if END was never held.
struct NotesSheet: View {
    let clientName: String
    let jobName: String
    let clock: String
    let colorHex: String
    let onSave: (String) -> Void
    let onKeepTiming: () -> Void

    @State private var notes = ""
    @FocusState private var isEditing: Bool

    var body: some View {
        let surface = Surface.screen(colorHex)
        let band = Surface.band(colorHex)

        NavigationStack {
            ScrollView {
                VStack(spacing: 24) {
                    VStack(spacing: 4) {
                        Text(clock)
                            .font(Typography.clock)
                            .foregroundStyle(surface.text)
                        Text("\(clientName) / \(jobName)")
                            .font(.headline)
                            .foregroundStyle(surface.muted)
                    }
                    .padding(.top, 8)

                    TextField(
                        "What did you do during this time?\nWrite it down here! (if you want)",
                        text: $notes,
                        axis: .vertical
                    )
                    .lineLimit(6...14)
                    .focused($isEditing)
                    .foregroundStyle(band.text)
                    .padding(16)
                    .background(band.background, in: .rect(cornerRadius: 20))
                }
                .padding(.horizontal, 20)
            }
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle("Session done")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Keep timing", action: onKeepTiming)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { onSave(notes) }
                        .fontWeight(.semibold)
                }
            }
        }
        .tint(surface.text)
        .presentationDetents([.large])
        .presentationBackground(surface.background)
        .preferredColorScheme(surface.colorScheme)
    }
}
