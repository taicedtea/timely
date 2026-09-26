import ComposeApp
import SwiftUI
import UIKit

// TODO(design): the Add Client / Add Job / Edit sheet. No frame yet.

/// A native sheet for naming something and picking its color. The whole sheet takes on the
/// chosen color as you pick it, and its text switches between ink and paper to stay readable.
/// Used for New client, New job (with a description) and Edit client (with Delete).
struct NameColorSheet: View {
    let title: String
    let placeholder: String
    let actionLabel: String
    let tone: PastelTone
    let showsDescription: Bool
    let deleteLabel: String?
    let onDelete: () -> Void
    let onCancel: () -> Void
    let onSave: (_ name: String, _ description: String, _ colorHex: String) -> Void

    @State private var name: String
    @State private var description = ""
    @State private var colorHex: String
    /// The random color behind Shuffle. Picked already, so skipping the choice still gives a color.
    @State private var suggested: String
    @FocusState private var nameFocused: Bool

    init(
        title: String,
        placeholder: String,
        actionLabel: String = "Add",
        suggestedColor: String,
        tone: PastelTone,
        initialName: String = "",
        initialColor: String? = nil,
        showsDescription: Bool = false,
        deleteLabel: String? = nil,
        onDelete: @escaping () -> Void = {},
        onCancel: @escaping () -> Void,
        onSave: @escaping (_ name: String, _ description: String, _ colorHex: String) -> Void
    ) {
        self.title = title
        self.placeholder = placeholder
        self.actionLabel = actionLabel
        self.tone = tone
        self.showsDescription = showsDescription
        self.deleteLabel = deleteLabel
        self.onDelete = onDelete
        self.onCancel = onCancel
        self.onSave = onSave
        _name = State(initialValue: initialName)
        _colorHex = State(initialValue: initialColor ?? suggestedColor)
        _suggested = State(initialValue: suggestedColor)
    }

    private var canSave: Bool { !name.trimmingCharacters(in: .whitespaces).isEmpty }

    var body: some View {
        let surface = Surface.screen(colorHex)
        let band = Surface.band(colorHex)

        NavigationStack {
            Form {
                Section {
                    TextField(placeholder, text: $name)
                        .font(.title2.bold())
                        .focused($nameFocused)
                        .submitLabel(.done)
                    if showsDescription {
                        TextField("Description (optional)", text: $description, axis: .vertical)
                            .lineLimit(1...4)
                    }
                }
                .listRowBackground(band.background)

                Section("Color") {
                    ColorSwatches(selected: $colorHex, suggested: suggested, ring: surface.text, onShuffle: shuffle)
                }
                .listRowBackground(band.background)

                if let deleteLabel {
                    Section {
                        Button(deleteLabel, role: .destructive, action: onDelete)
                    }
                    .listRowBackground(band.background)
                }
            }
            .foregroundStyle(band.text)
            .scrollContentBackground(.hidden)
            .background(surface.background)
            .animation(.easeInOut(duration: 0.2), value: colorHex)
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel", action: onCancel)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(actionLabel) { onSave(name, description, colorHex) }
                        .fontWeight(.semibold)
                        .disabled(!canSave)
                }
            }
            .toolbarColorScheme(surface.colorScheme, for: .navigationBar)
        }
        .tint(surface.text)
        .preferredColorScheme(surface.colorScheme)
        .presentationDetents([.medium, .large])
        .presentationBackground(surface.background)
        .onAppear { if name.isEmpty { nameFocused = true } }
    }

    /// First tap picks the random color; after that each tap rolls a new one.
    private func shuffle() {
        if colorHex == suggested { suggested = PastelsKt.shufflePastel(tone: tone) }
        colorHex = suggested
    }
}

/// Shuffle, the light and dark presets, and the system color picker for anything else.
struct ColorSwatches: View {
    @Binding var selected: String
    let suggested: String
    let ring: Color
    let onShuffle: () -> Void

    private let columns = Array(repeating: GridItem(.flexible(), spacing: 8), count: 7)

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                Button(action: onShuffle) {
                    Label("Shuffle", systemImage: "shuffle")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(Surface.screen(suggested).text)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 8)
                        .background(Color(hex: suggested), in: .capsule)
                        .padding(3)
                        .overlay { if selected == suggested { Capsule().stroke(ring, lineWidth: 2) } }
                }
                .buttonStyle(.plain)
                Spacer()
                ColorPicker("Custom color", selection: customColor, supportsOpacity: false)
                    .labelsHidden()
            }
            LazyVGrid(columns: columns, spacing: 10) {
                ForEach(PastelsKt.LightPastels.prefix(7) + PastelsKt.DarkPastels.prefix(7), id: \.self) { hex in
                    swatch(hex)
                }
            }
        }
        .padding(.vertical, 6)
    }

    private func swatch(_ hex: String) -> some View {
        Button {
            selected = hex
        } label: {
            Circle()
                .fill(Color(hex: hex))
                .frame(width: 34, height: 34)
                .padding(3)
                .overlay { if selected == hex { Circle().stroke(ring, lineWidth: 2) } }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(hex)
        .accessibilityAddTraits(selected == hex ? .isSelected : [])
    }

    /// Any color from the system picker, nudged just enough that text on it stays readable.
    private var customColor: Binding<Color> {
        Binding(
            get: { Color(hex: selected) },
            set: { color in
                var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
                UIColor(color).getRed(&r, green: &g, blue: &b, alpha: &a)
                func byte(_ v: CGFloat) -> Int32 { Int32((min(max(v, 0), 1) * 255).rounded()) }
                selected = PastelsKt.readableHex(r: byte(r), g: byte(g), b: byte(b))
            }
        )
    }
}
