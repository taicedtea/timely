import ComposeApp
import SwiftUI

// TODO(design): History. No frame yet; a stand-in until the Phase 6 Calendar.

/// Every finished session (or one client's), grouped by day with each day's total. Swipe to delete.
/// One client: that client's color. Everyone: the day/night palette.
struct HistoryScreen: View {
    @State private var model: ScreenModel<HistoryViewModel, HistoryUiState>
    @Environment(\.isDay) private var isDay

    init(clientId: Int64?) {
        _model = State(initialValue: ScreenModel(ViewModels.shared.history(clientId: clientId.map { KotlinLong(value: $0) })) { $0.uiState })
    }

    var body: some View {
        let state = model.state
        let palette = AppPalette(isDay: isDay)
        let client = state.colorHex.map(Surface.screen)
        let background = client?.background ?? palette.background
        let text = client?.text ?? palette.text
        let muted = client?.muted ?? palette.header
        let isLight = client?.isLight ?? palette.isDay

        list(state, text: text, muted: muted, onClientColor: client != nil)
            .scrollContentBackground(.hidden)
            .background(background.ignoresSafeArea())
            .overlay { if !state.isLoading && state.days.isEmpty { empty(text) } }
            .navigationTitle("History")
            .navigationBarTitleDisplayMode(.large)
            .toolbarBackground(.hidden, for: .navigationBar)
            .toolbarColorScheme(isLight ? .light : .dark, for: .navigationBar)
            .screenAppearance(isLight: isLight)
            .tint(text)
            .task { await model.run() }
    }

    private func list(_ state: HistoryUiState, text: Color, muted: Color, onClientColor: Bool) -> some View {
        List {
            Text(state.subtitle)
                .font(.headline)
                .foregroundStyle(muted)
                .plainRow()
            ForEach(state.days, id: \.label) { day in
                Section {
                    ForEach(day.sessions, id: \.id) { session in
                        // On a client's own color, rows use the lighter band so a job in the
                        // client's color doesn't disappear into the background.
                        let hex = session.colorHex ?? state.colorHex ?? PaperHex
                        let row = onClientColor || session.colorHex == nil ? Surface.band(hex) : Surface.screen(hex)
                        HistoryRow(session: session, surface: row)
                            .listRowBackground(row.background)
                            .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                                Button(role: .destructive) { model.viewModel.onDeleteSession(entryId: session.id) } label: {
                                    Label("Delete", systemImage: "trash")
                                }
                            }
                    }
                } header: {
                    HStack(alignment: .firstTextBaseline) {
                        Text(day.label).font(.title3.bold())
                        Spacer()
                        Text(day.total).font(.body.monospacedDigit())
                    }
                    .foregroundStyle(text)
                    .textCase(nil)
                }
            }
        }
        .listStyle(.insetGrouped)
        .listRowSpacing(10)
    }

    private func empty(_ text: Color) -> some View {
        ContentUnavailableView("No finished sessions yet", systemImage: "clock", description: Text("Sessions show up here once you end them."))
            .foregroundStyle(text)
    }
}

private struct HistoryRow: View {
    let session: HistorySession
    let surface: Surface

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack(alignment: .firstTextBaseline) {
                (Text(session.clientName).bold() + Text(" / \(session.jobName)"))
                    .font(.headline)
                    .lineLimit(1)
                Spacer(minLength: 8)
                Text(session.worked).font(.headline.monospacedDigit())
            }
            Text(session.range).font(.subheadline).foregroundStyle(surface.muted)
            ForEach(session.pauses, id: \.self) { pause in
                Label(pause, systemImage: "pause.circle").font(.footnote).foregroundStyle(surface.muted)
            }
            if let notes = session.notes {
                Text(notes).font(.body).padding(.top, 2)
            }
        }
        .foregroundStyle(surface.text)
        .padding(.vertical, 6)
    }
}
