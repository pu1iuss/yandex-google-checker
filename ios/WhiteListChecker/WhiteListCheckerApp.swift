
import SwiftUI

@main
struct WhiteListCheckerApp: App {

    @StateObject private var model = CheckerViewModel()
    @StateObject private var networkMonitor = NetworkMonitor.shared

    @AppStorage("appearance")
    private var appearance = "system"

    private var preferredScheme: ColorScheme? {
        switch appearance {
        case "light": return .light
        case "dark": return .dark
        default: return nil
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(model)
                .environmentObject(networkMonitor)
                .preferredColorScheme(preferredScheme)
                .task {
                    networkMonitor.startMonitoring()

                    try? await Task.sleep(
                        nanoseconds: 1_000_000_000
                    )

                    await model.checkAll()
                    model.startMonitoring()
                }
        }
    }
}
