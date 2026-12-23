
import Foundation
import SwiftUI
import UserNotifications

struct ServiceStatus: Identifiable {
    let id: String
    let name: String
    var isAvailable: Bool?
    var lastChecked: Date?
}

@MainActor
final class CheckerViewModel: ObservableObject {

    @Published var services: [ServiceStatus] = [
        ServiceStatus(id: "google", name: "Google", isAvailable: nil, lastChecked: nil),
        ServiceStatus(id: "yandex", name: "Яндекс", isAvailable: nil, lastChecked: nil),
        ServiceStatus(id: "max", name: "MAX", isAvailable: nil, lastChecked: nil)
    ]

    @Published var isChecking = false
    @Published var overallStatus = "Ожидание проверки"
    @Published var lastCheckDate: Date?
    @Published var networkMessage = ""

    @AppStorage("checkInterval")
    var checkInterval = 5

    @AppStorage("notificationsEnabled")
    var notificationsEnabled = false

    private var timer: Timer?
    private var previousStatus: String?

    private let urls: [String: URL] = [
        "google": URL(string: "https://www.google.com/generate_204")!,
        "yandex": URL(string: "https://ya.ru/")!,
        "max": URL(string: "https://max.ru/")!
    ]

    func setNotificationsEnabled(_ enabled: Bool) async {
        if enabled {
            do {
                let granted = try await UNUserNotificationCenter.current()
                    .requestAuthorization(options: [.alert, .sound, .badge])

                notificationsEnabled = granted
            } catch {
                notificationsEnabled = false
            }
        } else {
            notificationsEnabled = false
        }
    }

    func checkAll() async {
        guard !isChecking else { return }

        VPNMonitor.shared.refreshStatus()

        if VPNMonitor.shared.isVPNActive == true {
            networkMessage = "Проверка приостановлена: обнаружен VPN."
            return
        }

        guard NetworkMonitor.shared.isCellular else {
            networkMessage = NetworkMonitor.shared.connectionType == "Wi-Fi"
                ? "Проверка доступна только через мобильную сеть."
                : "Мобильная сеть недоступна."
            return
        }

        networkMessage = ""
        isChecking = true

        for index in services.indices {
            VPNMonitor.shared.refreshStatus()

            if VPNMonitor.shared.isVPNActive == true {
                networkMessage = "Проверка остановлена: обнаружен VPN."
                break
            }

            let id = services[index].id

            guard let url = urls[id] else { continue }

            var request = URLRequest(url: url)
            request.timeoutInterval = 10
            request.cachePolicy = .reloadIgnoringLocalCacheData
            request.setValue(
                "WhiteListChecker/1.0",
                forHTTPHeaderField: "User-Agent"
            )

            do {
                let (_, response) = try await URLSession.shared.data(for: request)

                if let httpResponse = response as? HTTPURLResponse {
                    services[index].isAvailable =
                        (200...399).contains(httpResponse.statusCode)
                } else {
                    services[index].isAvailable = false
                }
            } catch {
                services[index].isAvailable = false
            }

            services[index].lastChecked = Date()
        }

        lastCheckDate = Date()
        updateOverallStatus()
        isChecking = false
    }

    private func updateOverallStatus() {
        let google = services.first { $0.id == "google" }?.isAvailable
        let yandex = services.first { $0.id == "yandex" }?.isAvailable
        let max = services.first { $0.id == "max" }?.isAvailable

        let newStatus: String

        if google == true && yandex == true && max == true {
            newStatus = "Белые списки выключены"
        } else if google == false && yandex == true && max == true {
            newStatus = "Белые списки включены"
        } else if google == false && yandex == false && max == true {
            newStatus = "Интернет ограничен"
        } else if google == false && yandex == false && max == false {
            newStatus = "Интернет недоступен"
        } else {
            newStatus = "Не удалось определить состояние"
        }

        overallStatus = newStatus

        if let oldStatus = previousStatus, oldStatus != newStatus {
            sendNotification(newStatus)
        }

        previousStatus = newStatus
    }

    private func sendNotification(_ status: String) {
        guard notificationsEnabled else { return }

        let content = UNMutableNotificationContent()
        content.title = "WhiteList Checker Alpha"
        content.body = "Состояние сети изменилось: \(status)"
        content.sound = .default

        let request = UNNotificationRequest(
            identifier: UUID().uuidString,
            content: content,
            trigger: nil
        )

        UNUserNotificationCenter.current().add(request)
    }

    func startMonitoring() {
        stopMonitoring()

        timer = Timer.scheduledTimer(
            withTimeInterval: TimeInterval(checkInterval * 60),
            repeats: true
        ) { [weak self] _ in
            Task { @MainActor in
                await self?.checkAll()
            }
        }
    }

    func stopMonitoring() {
        timer?.invalidate()
        timer = nil
    }

    func updateInterval(_ minutes: Int) {
        checkInterval = max(1, min(1440, minutes))
        startMonitoring()
    }
}
