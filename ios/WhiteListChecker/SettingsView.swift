
import SwiftUI

struct SettingsView: View {

    @EnvironmentObject var model: CheckerViewModel

    @AppStorage("appearance")
    private var appearance = "system"

    var body: some View {
        NavigationView {
            Form {
                Section("Оформление") {
                    Picker("Тема", selection: $appearance) {
                        Text("Системная").tag("system")
                        Text("Светлая").tag("light")
                        Text("Тёмная").tag("dark")
                    }
                }

                Section("Проверки") {
                    Stepper(
                        "Интервал: \(model.checkInterval) мин.",
                        value: Binding(
                            get: { model.checkInterval },
                            set: { model.updateInterval($0) }
                        ),
                        in: 1...1440
                    )

                    Text("От 1 минуты до 24 часов")
                        .font(.caption)
                        .foregroundColor(.secondary)
                }

                Section("О приложении") {
                    LabeledContent("Название", value: "WhiteList Checker Alpha")
                    LabeledContent("Версия", value: "1.0")
                }
            }
            .navigationTitle("Настройки")
        }
    }
}
