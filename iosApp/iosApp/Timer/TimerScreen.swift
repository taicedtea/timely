import Shared
import SwiftUI

/// One job's timer: tap the circle to start, pause and resume; hold END to finish and add notes.
/// Past sessions are below the fold. The screen takes the job's color.
struct TimerScreen: View {
    @State private var model: ScreenModel<TimerViewModel, TimerUiState>
    @Environment(Router.self) private var router

    /// The circle is at full size. Animated from the stage, except when opening a session
    /// that's already been running a while (then it's simply full).
    @State private var isExpanded = false
    @State private var hasLoaded = false
    @State private var didSubmit = false

    init(jobId: Int64) {
        _model = State(initialValue: ScreenModel(ViewModels.shared.timer(jobId: jobId)) { $0.uiState })
    }

    var body: some View {
        let state = model.state
        let surface = Surface.screen(state.colorHex)
        return styled(page(state, surface), state, surface)
            .sheet(isPresented: notesBinding) { notesSheet(state) }
            .sensoryFeedback(.impact(weight: .medium), trigger: state.stage, condition: Self.isStartOrPause)
            .onChange(of: state.stage, initial: true) { _, stage in
                updateCircle(stage: stage, isFreshStart: model.state.isFreshStart)
            }
            .task { await model.run() }
            .task { await followEffects() }
    }

    /// Navigation bar and colors: the whole screen, bar included, takes the job's color.
    private func styled(_ content: some View, _ state: TimerUiState, _ surface: Surface) -> some View {
        content
            .navigationTitle(state.clientName)
            .navigationBarTitleDisplayMode(.large)
            .toolbar { historyButton(state) }
            .toolbarBackground(.hidden, for: .navigationBar)
            .toolbarColorScheme(surface.colorScheme, for: .navigationBar)
            .screenAppearance(isLight: surface.isLight)
            .tint(surface.text)
    }

    /// A tap on the circle that started, paused or resumed the clock.
    private static func isStartOrPause(_ old: TimerStage, _ new: TimerStage) -> Bool {
        old != .loading && (new == .running || new == .paused)
    }

    private func page(_ state: TimerUiState, _ surface: Surface) -> some View {
        GeometryReader { geometry in
            list(state, surface, size: geometry.size)
        }
        .background(surface.background.ignoresSafeArea())
        .overlay { endBar(isActive: state.isActive) }
        .animation(.smooth(duration: 0.35), value: state.isActive)
        .opacity(state.stage == .loading ? 0 : 1)
    }

    private func list(_ state: TimerUiState, _ surface: Surface, size: CGSize) -> some View {
        List {
            TimerPage(
                state: state,
                surface: surface,
                isExpanded: isExpanded,
                fullDiameter: size.width - 62,
                onCircleTap: { model.viewModel.onCircleTap() },
                onBlockedTap: { model.viewModel.onBlockedClick() }
            )
            .frame(height: size.height)
            .plainRow()

            if !state.history.isEmpty {
                SessionsSection(
                    sessions: state.history,
                    colorHex: state.colorHex,
                    surface: surface,
                    onDelete: { model.viewModel.onDeleteSession(entryId: $0) }
                )
            }
        }
        .listStyle(.plain)
        .scrollContentBackground(.hidden)
        .contentMargins(.bottom, state.isActive ? HoldToEndBar.barHeight + 24 : 24, for: .scrollContent)
    }

    @ViewBuilder
    private func endBar(isActive: Bool) -> some View {
        if isActive {
            HoldToEndBar { model.viewModel.onHoldComplete() }
                .transition(.move(edge: .bottom))
        }
    }

    private func historyButton(_ state: TimerUiState) -> some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            Button {
                if let clientId = state.clientId { router.push(.history(clientId: clientId.int64Value)) }
            } label: {
                Label("History", systemImage: "calendar")
            }
        }
    }

    private func notesSheet(_ state: TimerUiState) -> some View {
        NotesSheet(
            clientName: state.clientName,
            jobName: state.jobName,
            clock: state.clock,
            colorHex: state.colorHex,
            onSave: save,
            onKeepTiming: { model.viewModel.onBack() },
            onDiscard: discard
        )
    }

    /// The notes sheet is up while the session is waiting on Save.
    private var notesBinding: Binding<Bool> {
        Binding(
            get: { model.state.stage == .finished && !didSubmit },
            set: { isPresented in
                // Swiped away without saving: back to the running timer.
                if !isPresented && !didSubmit { model.viewModel.onBack() }
            }
        )
    }

    private func discard() {
        didSubmit = true
        model.viewModel.onDiscard()
    }

    private func save(_ notes: String) {
        didSubmit = true
        model.viewModel.onNotesChange(text: notes)
        model.viewModel.onSubmit()
    }

    private func updateCircle(stage: TimerStage, isFreshStart: Bool) {
        guard stage != .loading else { return }
        let running = stage == .running
        if !hasLoaded {
            hasLoaded = true
            // Opening a session that's been going a while shows it full; a fresh one grows in.
            if !isFreshStart {
                isExpanded = running
                return
            }
        }
        withAnimation(.smooth(duration: 0.7)) { isExpanded = running }
    }

    private func followEffects() async {
        for await effect in model.viewModel.effects {
            switch onEnum(of: effect) {
            case .close:
                router.pop()
            case .openTimer(let open):
                router.replaceTop(with: .timer(jobId: open.jobId))
            }
        }
    }
}

/// The first screenful: the job name, the clock face, and a status line under it.
private struct TimerPage: View {
    let state: TimerUiState
    let surface: Surface
    let isExpanded: Bool
    let fullDiameter: CGFloat
    let onCircleTap: () -> Void
    let onBlockedTap: () -> Void

    /// The circle is centered in the space between the job name and the END bar. That space is
    /// the same whether or not the bar is showing, so the circle doesn't jump when it appears.
    var body: some View {
        VStack(spacing: 0) {
            jobName
            clock
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            Color.clear
                .frame(height: HoldToEndBar.barHeight)
        }
    }

    private var jobName: some View {
        Text(state.jobName)
            .font(.title3.weight(.medium))
            .foregroundStyle(surface.title)
            .padding(.horizontal, 20)
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var clock: some View {
        ZStack {
            ClockFace(
                countingFrom: state.countingFromEpochMillis.map { Date(epochMillis: $0.int64Value) },
                worked: TimeInterval(state.workedMillis) / 1000,
                isExpanded: isExpanded,
                fullDiameter: fullDiameter,
                backgroundHex: state.colorHex,
                onTap: onCircleTap
            )
            .accessibilityLabel(circleLabel)

            statusLine
                .offset(y: fullDiameter / 2 + 40)
        }
    }

    private var circleLabel: String {
        switch state.stage {
        case .running: "Pause timer"
        case .paused: "Resume timer"
        default: "Start timer"
        }
    }

    // TODO(design): neither the paused nor the "running on another job" line has a frame yet.
    @ViewBuilder
    private var statusLine: some View {
        if state.stage == .paused {
            Label("Paused · tap to resume", systemImage: "pause.fill")
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(surface.muted)
        } else if let blocked = state.blockedBy {
            Button(action: onBlockedTap) {
                Label((blocked.isPaused ? "Paused on " : "Running on ") + blocked.label, systemImage: "timer")
                    .font(.subheadline.weight(.semibold))
            }
            .buttonStyle(.bordered)
            .tint(surface.text)
            .padding(.horizontal, 32)
        }
    }
}

/// Past sessions for this job, newest first. Swipe to delete.
private struct SessionsSection: View {
    let sessions: [SessionItem]
    let colorHex: String
    let surface: Surface
    let onDelete: (Int64) -> Void

    var body: some View {
        let band = Surface.band(colorHex)
        Section {
            ForEach(sessions, id: \.id) { session in
                SessionRow(session: session, band: band)
                    .plainRow()
                    .padding(.horizontal, 16)
                    .padding(.vertical, 5)
                    .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                        Button(role: .destructive) { onDelete(session.id) } label: {
                            Label("Delete", systemImage: "trash")
                        }
                    }
            }
        } header: {
            Text("Sessions")
                .font(.title2.bold())
                .foregroundStyle(surface.muted)
                .textCase(nil)
        }
    }
}

private struct SessionRow: View {
    let session: SessionItem
    let band: Surface

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(alignment: .firstTextBaseline) {
                Text(session.date).font(.headline)
                Spacer()
                Text(session.worked).font(.headline.monospacedDigit())
            }
            Text(session.range)
                .font(.subheadline)
                .foregroundStyle(band.muted)
            ForEach(session.pauses, id: \.self) { pause in
                Label(pause, systemImage: "pause.circle")
                    .font(.footnote)
                    .foregroundStyle(band.muted)
            }
            if let notes = session.notes {
                Text(notes).font(.body).padding(.top, 2)
            }
        }
        .foregroundStyle(band.text)
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(band.background, in: .rect(cornerRadius: 18))
    }
}

extension View {
    /// A list row with no insets, separator or background, for custom content.
    func plainRow() -> some View {
        listRowInsets(EdgeInsets())
            .listRowSeparator(.hidden)
            .listRowBackground(Color.clear)
    }
}

extension Date {
    init(epochMillis: Int64) {
        self.init(timeIntervalSince1970: TimeInterval(epochMillis) / 1000)
    }
}
