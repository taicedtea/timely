import Shared
import SwiftUI

/// Home: recent jobs, clients, and the Resume panel at the bottom. Rows take their job's or
/// client's color; the screen itself follows the day/night palette.
struct HomeScreen: View {
    @State private var model = ScreenModel(ViewModels.shared.home()) { $0.uiState }
    @State private var showsAllRecent = false
    @Environment(Router.self) private var router
    @Environment(\.isDay) private var isDay

    var body: some View {
        let state = model.state
        let palette = AppPalette(isDay: isDay)

        content(state, palette)
            .scrollContentBackground(.hidden)
            .background(palette.background.ignoresSafeArea())
            .safeAreaInset(edge: .bottom, spacing: 0) {
                HomePanel(panel: state.panel, palette: palette) { model.viewModel.onPanelClick() }
            }
            .navigationTitle("Timely")
            .toolbar { toolbar }
            .screenAppearance(isLight: palette.isDay)
            .tint(palette.text)
            .sheet(isPresented: addClientBinding) { addClientSheet(state.addClient) }
            .deleteConfirmation(state.confirmDelete, onConfirm: model.viewModel.onConfirmDelete, onCancel: model.viewModel.onCancelDelete)
            .task { await model.run() }
            .task { await followEffects() }
    }

    @ViewBuilder
    private func content(_ state: HomeUiState, _ palette: AppPalette) -> some View {
        if !state.isLoading && !state.hasClients {
            ContentUnavailableView {
                Label("Add your first client!", systemImage: "person.crop.circle.badge.plus")
            } description: {
                Text("Clients hold your jobs. Start a timer on a job with one tap.")
            } actions: {
                Button("Add client") { model.viewModel.onAddClientClick() }
                    .buttonStyle(.borderedProminent)
                    .tint(palette.text)
                    .foregroundStyle(palette.background)
            }
            .foregroundStyle(palette.text)
        } else {
            List {
                if state.hasRecent { recentSection(state.recent, palette) }
                clientsSection(state.clients, palette)
            }
            .listStyle(.insetGrouped)
            // Separate ribbons with a gap between them, like the frames, instead of hairlines.
            .listRowSpacing(10)
            .opacity(state.isLoading ? 0 : 1)
        }
    }

    // MARK: Recent

    /// Three at a time, like the frame; "Show more" reveals up to ten.
    private func recentSection(_ recent: [RecentItem], _ palette: AppPalette) -> some View {
        let visible = showsAllRecent ? recent : Array(recent.prefix(3))
        return Section {
            ForEach(visible, id: \.jobId) { item in
                Button { model.viewModel.onRecentClick(jobId: item.jobId) } label: {
                    RibbonLabel(bold: item.clientName, light: item.jobName, textColor: Surface.screen(item.colorHex).text)
                }
                .listRowBackground(Color(hex: item.colorHex))
                // Only takes it out of Recent; the job and its history stay.
                .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                    Button { model.viewModel.onRemoveFromRecent(jobId: item.jobId) } label: {
                        Label("Hide", systemImage: "eye.slash")
                    }
                    .tint(.gray)
                }
            }
            if recent.count > 3 {
                Button(showsAllRecent ? "Show less" : "Show more") {
                    withAnimation { showsAllRecent.toggle() }
                }
                .foregroundStyle(palette.text)
                .listRowBackground(palette.panel)
            }
        } header: {
            SectionTitle("Recent", color: palette.header)
        }
    }

    // MARK: Clients

    private func clientsSection(_ clients: [ClientItem], _ palette: AppPalette) -> some View {
        Section {
            ForEach(clients, id: \.id) { client in
                Button { model.viewModel.onClientClick(clientId: client.id) } label: {
                    RibbonLabel(bold: client.name, light: nil, textColor: Surface.screen(client.colorHex).text)
                }
                .listRowBackground(Color(hex: client.colorHex))
                .swipeActions(edge: .trailing) {
                    // Not role: .destructive, which removes the row before the confirm is answered;
                    // on Cancel the list and the data disagree, and the next delete crashes.
                    Button { model.viewModel.onDeleteClientRequest(clientId: client.id) } label: {
                        Label("Delete", systemImage: "trash")
                    }
                    .tint(.red)
                }
            }
        } header: {
            SectionTitle("Clients", color: palette.header)
        }
    }

    @ToolbarContentBuilder
    private var toolbar: some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            // TODO(phase 6): becomes the Calendar.
            Button { router.push(.history(clientId: nil)) } label: {
                Label("History", systemImage: "calendar")
            }
        }
        ToolbarItem(placement: .topBarTrailing) {
            Button { model.viewModel.onAddClientClick() } label: {
                Label("Add client", systemImage: "plus")
            }
        }
    }

    // MARK: Add client

    private var addClientBinding: Binding<Bool> {
        Binding(
            get: { model.state.addClient != nil },
            set: { if !$0 { model.viewModel.onAddClientDismiss() } }
        )
    }

    @ViewBuilder
    private func addClientSheet(_ form: AddClientForm?) -> some View {
        if let form {
            NameColorSheet(
                title: "New client",
                placeholder: "Client name",
                suggestedColor: form.suggestedColor,
                tone: form.tone,
                onCancel: { model.viewModel.onAddClientDismiss() },
                onSave: { name, _, hex in model.viewModel.onCreateClient(name: name, colorHex: hex) }
            )
        }
    }

    private func followEffects() async {
        for await effect in model.viewModel.effects {
            switch onEnum(of: effect) {
            case .openClient(let open):
                router.push(.client(id: open.clientId, startAddingJob: open.startAddingJob))
            case .openTimer(let open):
                router.push(.timer(jobId: open.jobId))
            }
        }
    }
}

/// "Totim / iOS App": the bold part large, the rest lighter.
struct RibbonLabel: View {
    let bold: String
    let light: String?
    /// Ink or paper, whichever reads on the row's color.
    let textColor: Color
    var trailing: String? = nil

    var body: some View {
        HStack(alignment: .firstTextBaseline) {
            (Text(bold).font(.title3.bold()) + Text(light.map { " / \($0)" } ?? "").font(.body))
                .lineLimit(1)
            Spacer(minLength: 8)
            if let trailing {
                Text(trailing).font(.body.monospacedDigit())
            }
        }
        .foregroundStyle(textColor)
        .padding(.vertical, 8)
        .contentShape(Rectangle())
    }
}

/// "Recent", "Clients", "Jobs": big and bold like the frames, softened to the palette's header color.
struct SectionTitle: View {
    let title: String
    let color: Color

    init(_ title: String, color: Color) {
        self.title = title
        self.color = color
    }

    var body: some View {
        Text(title)
            .font(.title2.bold())
            .foregroundStyle(color)
            .textCase(nil)
            .padding(.leading, -4)
    }
}
