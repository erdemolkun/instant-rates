import Rates
import SwiftUI

/// The app itself is in Kotlin, in the ui module: this only starts it and puts its screens in a window.
@main
struct InstantRatesApp: App {

    init() {
        IosApp.shared.start()
    }

    var body: some Scene {
        WindowGroup {
            RatesScreens()
                // Compose keeps its own distance from the notch, the edges and the keyboard.
                .ignoresSafeArea()
        }
    }
}

private struct RatesScreens: UIViewControllerRepresentable {

    func makeUIViewController(context: Context) -> UIViewController {
        IosApp.shared.viewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
