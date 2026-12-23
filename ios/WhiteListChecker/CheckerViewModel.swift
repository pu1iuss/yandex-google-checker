import Foundation
import SwiftUI
import Network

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

    @AppStorage("checkInterval")
    var checkInterval = 5

    private var timer: Timer?

    private let urls: [String: URL] = [
        "google": URL(string: "https://www.google.com/generate_204")!,
        "yandex": URL(string: "https://ya.ru/")!,
        "max": URL(string: "https://max.ru/")!
    ]

    func checkAll() async {
        guard !isChecking else { return }

        isChecking = true

        for index in services.indices {
            let id = services[index].id

            guard let url = urls[id] else { continue }

            var request = URLRequest(url: url)
            request.timeoutInterval = 10
            request.cachePolicy = .reloadIgnoringLocalCacheData
            request.setValue("WhiteListChecker/1.0", forHTTPHeaderField: "User-Agent")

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

        if google == true && yandex == true && max == true {
            overallStatus = "Белые списки выключены"
        } else if google == false && yandex == true && max == true {
            overallStatus = "Белые списки включены"
        } else if google == false && yandex == false && max == true {
            overallStatus = "Интернет ограничен"
        } else if google == false && yandex == false && max == false {
            overallStatus = "Интернет недоступен"
        } else {
            overallStatus = "Не удалось определить состояние"
        }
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
