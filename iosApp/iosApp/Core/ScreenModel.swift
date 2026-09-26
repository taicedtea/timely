import ComposeApp
import Observation

/// Holds one shared (Kotlin) ViewModel for a SwiftUI screen and mirrors its `uiState`.
///
/// Creating it is cheap: nothing is collected until `run()` is called from the view's `.task`,
/// which also stops collecting when the view goes away. The ViewModel itself is cleared when this
/// object is released, the same way an Android screen clears its ViewModel.
@MainActor @Observable
final class ScreenModel<VM: Lifecycle_viewmodelViewModel, State: AnyObject> {
    private(set) var state: State
    @ObservationIgnored private let owner: ViewModelOwner<VM>
    @ObservationIgnored private let stateFlow: SkieSwiftStateFlow<State>

    var viewModel: VM { owner.viewModel }

    init(_ owner: ViewModelOwner<VM>, state: (VM) -> SkieSwiftStateFlow<State>) {
        self.owner = owner
        self.stateFlow = state(owner.viewModel)
        self.state = stateFlow.value
    }

    /// Mirrors the ViewModel's state until the calling task is cancelled.
    func run() async {
        for await value in stateFlow {
            state = value
        }
    }

    deinit {
        owner.clear()
    }
}
