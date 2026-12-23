
import Foundation
import Combine
import NetworkExtension

@MainActor
final class VPNMonitor: ObservableObject {

    static let shared = VPNMonitor()

    @Published var isVPNActive: Bool? = nil
    @Published var statusText = "Проверка VPN..."

    private var observer: NSObjectProtocol?

    private init() {}

    func startMonitoring() {
        if observer == nil {
            observer = NotificationCenter.default.addObserver(
                forName: .NEVPNStatusDidChange,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                Task { @MainActor in
                    self?.refreshStatus()
                }
            }
        }

        refreshStatus()
    }

    func refreshStatus() {
        let status = NEVPNManager.shared().connection.status

        switch status {
        case .connected:
            isVPNActive = true
            statusText = "VPN подключён"

        case .connecting, .reasserting:
            isVPNActive = true
            statusText = "VPN подключается"

        case .disconnected, .invalid:
            isVPNActive = false
            statusText = "VPN не обнаружен"

        case .disconnecting:
            isVPNActive = nil
            statusText = "Отключение VPN..."

        @unknown default:
            isVPNActive = nil
            statusText = "Статус VPN неизвестен"
        }
    }

    func stopMonitoring() {
        if let observer {
            NotificationCenter.default.removeObserver(observer)
            self.observer = nil
        }
    }
}
