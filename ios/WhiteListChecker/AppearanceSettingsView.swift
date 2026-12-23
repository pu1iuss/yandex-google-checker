
import SwiftUI

struct AppearanceSettingsView: View {

    @AppStorage("accentColor")
    private var accentColor = "purple"

    private let colors: [(name: String, id: String, color: Color)] = [
        ("Фиолетовый", "purple", .purple),
        ("Синий", "blue", .blue),
        ("Голубой", "cyan", .cyan),
        ("Розовый", "pink", .pink),
        ("Красный", "red", .red),
        ("Зелёный", "green", .green),
        ("Оранжевый", "orange", .orange)
    ]

    var body: some View {
        Form {
            Section("Акцентный цвет") {
                ForEach(colors, id: \.id) { item in
                    Button {
                        accentColor = item.id
                    } label: {
                        HStack {
                            Circle()
                                .fill(item.color)
                                .frame(width: 22, height: 22)

                            Text(item.name)
                                .foregroundColor(.primary)

                            Spacer()

                            if accentColor == item.id {
                                Image(systemName: "checkmark")
                                    .foregroundColor(item.color)
                            }
                        }
                    }
                }
            }
        }
        .navigationTitle("Цвет приложения")
    }
}
