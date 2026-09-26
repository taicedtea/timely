import SwiftUI

/// After holding END: the final time and an optional note ("Timer - End" frame), as a native sheet.
/// Save ends the session at the moment the hold finished. Swiping the sheet away (or
/// "Keep timing") undoes the end, and the timer carries on as if END was never held. The trash
/// at the bottom throws the session away after a confirm, for time that was a mistake.
struct NotesSheet: View {
    let clientName: String
    let jobName: String
    let clock: String
    let colorHex: String
    let onSave: (String) -> Void
    let onKeepTiming: () -> Void
    let onDiscard: () -> Void

    @State private var notes = ""
    @State private var isConfirmingDiscard = false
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
            .safeAreaInset(edge: .bottom) { trashButton(surface) }
            .alert("Are you sure you'd like to delete this time?", isPresented: $isConfirmingDiscard) {
                Button("Yes", role: .destructive, action: onDiscard)
                Button("No", role: .cancel) {}
            }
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

    // TODO(design): no frame has the trash button yet.
    private func trashButton(_ surface: Surface) -> some View {
        Button {
            isConfirmingDiscard = true
        } label: {
            Image(systemName: "trash")
                .font(.title2)
                .foregroundStyle(surface.muted)
                .frame(width: 56, height: 56)
                .contentShape(.rect)
        }
        .accessibilityLabel("Delete this time")
        .padding(.bottom, 8)
    }
}
