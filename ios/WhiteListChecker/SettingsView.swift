import SwiftUI

struct SettingsView: View {

    @AppStorage("appearance")
    private var appearance = "system"

    @AppStorage("checkInterval")
    private var checkInterval = 5

    var body: some View {
        NavigationView {
            Form {
                Section("Оформление") {
                    Picker("Тема", selection: $appearance) {
                        Text("Системная").tag("system")
                        Text("Светлая").tag("light")
                        Text("Тёмная").tag("dark")
                    }
                    .pickerStyle(.menu)
                }

                Section("Проверки") {
                    Stepper(
                        "Интервал: \(checkInterval) мин.",
                        value: $checkInterval,
                        in: 1...1440
                    )
                }

                Section {
                    HStack {
                        Text("WhiteList Checker Alpha")
                        Spacer()
                        Text("1.0")
                            .foregroundColor(.secondary)
                    }
                }
            }
            .navigationTitle("Настройки")
        }
    }
}
