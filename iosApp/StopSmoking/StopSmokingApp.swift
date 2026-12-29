import Shared
import SwiftUI

/// Only a frame: the interface and everything behind it are in the shared Kotlin module.
@main
struct StopSmokingApp: App {
    var body: some Scene {
        WindowGroup {
            SharedApp().ignoresSafeArea()
        }
    }
}

private struct SharedApp: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.mainViewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
