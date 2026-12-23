
import SwiftUI

@main
struct WhiteListCheckerApp: App {

    @StateObject private var model = CheckerViewModel()

    @AppStorage("appearance")
    private var appearance = "system"

    private var preferredScheme: ColorScheme? {
        switch appearance {
        case "light":
            return .light
        case "dark":
            return .dark
        default:
            return nil
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(model)
                .preferredColorScheme(preferredScheme)
                .task {
                    await model.checkAll()
                    model.startMonitoring()
                }
        }
    }
}
