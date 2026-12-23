
import SwiftUI

struct ContentView: View {

    @EnvironmentObject var model: CheckerViewModel
    @State private var showSettings = false

    @AppStorage("accentColor")
    private var accentColor = "purple"

    private var accent: Color {
        switch accentColor {
        case "blue": return .blue
        case "cyan": return .cyan
        case "pink": return .pink
        case "red": return .red
        case "green": return .green
        case "orange": return .orange
        default: return .purple
        }
    }

    var body: some View {
        NavigationView {
            ZStack {
                LinearGradient(
                    colors: [
                        accent.opacity(0.65),
                        Color(red: 0.10, green: 0.12, blue: 0.30),
                        Color(red: 0.05, green: 0.06, blue: 0.16)
                    ],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )
                .ignoresSafeArea()

                ScrollView {
                    VStack(spacing: 22) {
                        header
                        overallStatusCard

                        ForEach(model.services) { service in
                            serviceCard(service)
                        }

                        checkButton

                        if let date = model.lastCheckDate {
                            Text("Последняя проверка: \(date.formatted(date: .omitted, time: .shortened))")
                                .font(.footnote)
                                .foregroundColor(.white.opacity(0.65))
                        }
                    }
                    .padding()
                }
            }
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button {
                        showSettings = true
                    } label: {
                        Image(systemName: "gearshape.fill")
                            .font(.title3)
                            .foregroundColor(.white)
                    }
                }
            }
            .navigationTitle("")
            .navigationBarTitleDisplayMode(.inline)
            .sheet(isPresented: $showSettings) {
                SettingsView()
                    .environmentObject(model)
            }
        }
        .preferredColorScheme(nil)
        .tint(accent)
    }

    private var header: some View {
        VStack(spacing: 8) {
            Image(systemName: "network")
                .font(.system(size: 42))
                .foregroundColor(.white)

            Text("WhiteList Checker Alpha")
                .font(.system(size: 25, weight: .bold))
                .foregroundColor(.white)

            Text("Мониторинг доступности сервисов")
                .font(.subheadline)
                .foregroundColor(.white.opacity(0.7))
        }
        .padding(.top, 25)
    }

    private var overallStatusCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Общий статус")
                .font(.headline)
                .foregroundColor(.white.opacity(0.75))

            Text(model.overallStatus)
                .font(.title3.bold())
                .foregroundColor(.white)

            if model.isChecking {
                ProgressView()
                    .tint(.white)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(20)
        .background(.ultraThinMaterial)
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .overlay {
            RoundedRectangle(cornerRadius: 24)
                .stroke(.white.opacity(0.2), lineWidth: 1)
        }
    }

    private func serviceCard(_ service: ServiceStatus) -> some View {
        HStack(spacing: 15) {
            Image(systemName: "globe")
                .font(.system(size: 27))
                .foregroundColor(.white)

            VStack(alignment: .leading, spacing: 5) {
                Text(service.name)
                    .font(.headline)
                    .foregroundColor(.white)

                Text(statusText(service.isAvailable))
                    .font(.subheadline)
                    .foregroundColor(.white.opacity(0.7))
            }

            Spacer()

            Circle()
                .fill(statusColor(service.isAvailable))
                .frame(width: 13, height: 13)
        }
        .padding(18)
        .frame(maxWidth: .infinity)
        .background(.ultraThinMaterial)
        .clipShape(RoundedRectangle(cornerRadius: 22))
        .overlay {
            RoundedRectangle(cornerRadius: 22)
                .stroke(.white.opacity(0.15), lineWidth: 1)
        }
    }

    private var checkButton: some View {
        Button {
            Task {
                await model.checkAll()
            }
        } label: {
            HStack {
                if model.isChecking {
                    ProgressView().tint(.white)
                } else {
                    Image(systemName: "arrow.clockwise")
                }

                Text(model.isChecking ? "Проверка..." : "Проверить сейчас")
                    .fontWeight(.semibold)
            }
            .foregroundColor(.white)
            .frame(maxWidth: .infinity)
            .padding(17)
            .background(
                LinearGradient(
                    colors: [accent, .blue],
                    startPoint: .leading,
                    endPoint: .trailing
                )
            )
            .clipShape(RoundedRectangle(cornerRadius: 18))
        }
        .disabled(model.isChecking)
    }

    private func statusText(_ available: Bool?) -> String {
        switch available {
        case true: return "Доступен"
        case false: return "Недоступен"
        case nil: return "Ожидание проверки"
        }
    }

    private func statusColor(_ available: Bool?) -> Color {
        switch available {
        case true: return .green
        case false: return .red
        case nil: return .gray
        }
    }
}
