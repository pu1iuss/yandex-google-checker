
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

                    NavigationLink {
                        AppearanceSettingsView()
                    } label: {
                        Label("Цвет приложения", systemImage: "paintpalette")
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
                }

                Section("Уведомления") {
                    Toggle(
                        "Уведомлять об изменениях",
                        isOn: Binding(
                            get: { model.notificationsEnabled },
                            set: { enabled in
                                Task {
                                    await model.setNotificationsEnabled(enabled)
                                }
                            }
                        )
                    )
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
