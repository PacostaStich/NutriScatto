import SwiftUI

@main
struct NutriScattoApp: App {
    @StateObject private var viewModel: ScannerViewModel

    init() {
        // Configure Firebase App Check BEFORE FirebaseApp.configure() and any Firebase calls.
        AppCheckHelper.configureIfPossible()
        _viewModel = StateObject(wrappedValue: ScannerViewModel())
    }

    var body: some Scene {
        WindowGroup {
            RootView(viewModel: viewModel)
                .tint(NutriTheme.primary)
        }
    }
}
