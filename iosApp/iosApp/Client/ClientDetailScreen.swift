import Shared
import SwiftUI

/// One client: its jobs with their totals, in the client's color. Tap a job to open its Timer.
struct ClientDetailScreen: View {
    let clientId: Int64
    @State private var model: ScreenModel<ClientDetailViewModel, ClientDetailUiState>
    @Environment(Router.self) private var router

    init(clientId: Int64, startAddingJob: Bool) {
        self.clientId = clientId
        _model = State(initialValue: ScreenModel(ViewModels.shared.clientDetail(clientId: clientId, startAddingJob: startAddingJob)) { $0.uiState })
    }

    var body: some View {
        let state = model.state
        let surface = Surface.screen(state.colorHex)

        styled(content(state, surface), state, surface)
            .sheet(isPresented: addJobBinding) { addJobSheet(state.addJob) }
            .sheet(isPresented: editBinding) { editSheet(state) }
            // While the Edit sheet is up, the confirmation shows over it instead.
            .deleteConfirmation(state.edit == nil ? state.confirmDelete : nil, onConfirm: model.viewModel.onConfirmDelete, onCancel: model.viewModel.onCancelDelete)
            .task { await model.run() }
            .task { await followEffects() }
    }

    private func styled(_ content: some View, _ state: ClientDetailUiState, _ surface: Surface) -> some View {
        content
            .scrollContentBackground(.hidden)
            .background(surface.background.ignoresSafeArea())
            .opacity(state.isLoading ? 0 : 1)
            .navigationTitle(state.clientName)
            .navigationBarTitleDisplayMode(.large)
            .toolbar { toolbar }
            .toolbarBackground(.hidden, for: .navigationBar)
            .toolbarColorScheme(surface.colorScheme, for: .navigationBar)
            .screenAppearance(isLight: surface.isLight)
            .tint(surface.text)
    }

    @ViewBuilder
    private func content(_ state: ClientDetailUiState, _ surface: Surface) -> some View {
        List {
            Section {
                Label(state.dateTime, systemImage: "clock")
                    .font(.headline)
                    .foregroundStyle(surface.title)
                    .plainRow()
            }
            Section {
                if !state.isLoading && state.jobs.isEmpty {
                    ContentUnavailableView {
                        Label("Add your first job!", systemImage: "briefcase")
                    } actions: {
                        Button("Add job") { model.viewModel.onAddJobClick() }
                            .buttonStyle(.bordered)
                    }
                    .foregroundStyle(surface.text)
                    .plainRow()
                }
                ForEach(state.jobs, id: \.id) { job in
                    jobRow(job, screenHex: state.colorHex)
                }
            } header: {
                SectionTitle("Jobs", color: surface.muted)
            }
        }
        .listStyle(.insetGrouped)
        .listRowSpacing(10)
    }

    /// "Mobile App / iOS and Android" with the total on the right. Swipe to delete (after a confirmation).
    private func jobRow(_ job: JobRow, screenHex: String) -> some View {
        let ribbon = Surface.ribbon(job.colorHex, on: screenHex)
        return Button { model.viewModel.onJobClick(jobId: job.id) } label: {
            RibbonLabel(bold: job.name, light: job.description_, textColor: ribbon.text, trailing: job.total)
        }
        .listRowBackground(ribbon.background)
        .swipeActions(edge: .trailing) {
            // Not role: .destructive: it asks first (see HomeScreen's client rows).
            Button { model.viewModel.onDeleteJobRequest(jobId: job.id) } label: {
                Label("Delete", systemImage: "trash")
            }
            .tint(.red)
        }
    }

    @ToolbarContentBuilder
    private var toolbar: some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            // TODO(phase 6): becomes the Calendar.
            Button { router.push(.history(clientId: clientId)) } label: {
                Label("History", systemImage: "calendar")
            }
        }
        ToolbarItem(placement: .topBarTrailing) {
            Button { model.viewModel.onAddJobClick() } label: {
                Label("Add job", systemImage: "plus")
            }
        }
        ToolbarItem(placement: .topBarTrailing) {
            Button("Edit") { model.viewModel.onEditClick() }
        }
    }

    // MARK: Sheets

    private var addJobBinding: Binding<Bool> {
        Binding(get: { model.state.addJob != nil }, set: { if !$0 { model.viewModel.onAddJobDismiss() } })
    }

    private var editBinding: Binding<Bool> {
        Binding(get: { model.state.edit != nil }, set: { if !$0 { model.viewModel.onEditDismiss() } })
    }

    @ViewBuilder
    private func addJobSheet(_ form: AddJobForm?) -> some View {
        if let form {
            NameColorSheet(
                title: "New job",
                placeholder: "Job name",
                suggestedColor: form.suggestedColor,
                tone: form.tone,
                showsDescription: true,
                onCancel: { model.viewModel.onAddJobDismiss() },
                onSave: { name, description, hex in
                    model.viewModel.onCreateJob(name: name, description: description, colorHex: hex)
                }
            )
        }
    }

    @ViewBuilder
    private func editSheet(_ state: ClientDetailUiState) -> some View {
        if let form = state.edit {
            NameColorSheet(
                title: "Edit client",
                placeholder: "Client name",
                actionLabel: "Save",
                suggestedColor: form.suggestedColor,
                tone: form.tone,
                initialName: form.name,
                initialColor: form.colorHex,
                deleteLabel: "Delete client",
                onDelete: { model.viewModel.onDeleteClientRequest() },
                onCancel: { model.viewModel.onEditDismiss() },
                onSave: { name, _, hex in model.viewModel.onSaveClient(name: name, colorHex: hex) }
            )
            .deleteConfirmation(state.confirmDelete, onConfirm: model.viewModel.onConfirmDelete, onCancel: model.viewModel.onCancelDelete)
        }
    }

    private func followEffects() async {
        for await effect in model.viewModel.effects {
            switch onEnum(of: effect) {
            case .openTimer(let open):
                router.push(.timer(jobId: open.jobId))
            case .close:
                router.pop()
            }
        }
    }
}
