import ComposeApp
import SwiftUI

extension View {
    /// "Delete Totim?" with what goes with it. Deleting clients and jobs can't be undone.
    func deleteConfirmation(_ confirm: ConfirmDelete?, onConfirm: @escaping () -> Void, onCancel: @escaping () -> Void) -> some View {
        alert(
            confirm?.title ?? "",
            isPresented: Binding(get: { confirm != nil }, set: { if !$0 { onCancel() } }),
            presenting: confirm
        ) { _ in
            Button("Delete", role: .destructive, action: onConfirm)
            Button("Cancel", role: .cancel, action: onCancel)
        } message: { confirm in
            Text(confirm.message)
        }
    }
}
