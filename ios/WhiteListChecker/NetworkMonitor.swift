
import Foundation
import Combine
import Network

@MainActor
final class NetworkMonitor: ObservableObject {

    static let shared = NetworkMonitor()

    @Published var connectionType = "Определение подключения..."
    @Published var isCellular = false
    @Published var isConnected = false

    private let monitor = NWPathMonitor()
    private let queue = DispatchQueue(label: "WhiteListChecker.NetworkMonitor")
    private var isStarted = false

    private init() {}

    func startMonitoring() {
        guard !isStarted else { return }
        isStarted = true

        monitor.pathUpdateHandler = { [weak self] path in
            let connected = path.status == .satisfied
            let cellular = connected && path.usesInterfaceType(.cellular)
            let wifi = connected && path.usesInterfaceType(.wifi)

            Task { @MainActor in
                self?.isConnected = connected
                self?.isCellular = cellular

                if !connected {
                    self?.connectionType = "Нет подключения"
                } else if cellular {
                    self?.connectionType = "Мобильная сеть"
                } else if wifi {
                    self?.connectionType = "Wi-Fi"
                } else {
                    self?.connectionType = "Другая сеть"
                }
            }
        }

        monitor.start(queue: queue)
    }
}
