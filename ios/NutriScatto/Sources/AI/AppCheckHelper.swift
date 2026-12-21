import FirebaseAppCheck
import FirebaseCore
import Foundation

enum AppCheckHelper {
    private static var configured = false

    static var isFirebaseConfigured: Bool {
        FirebaseApp.app() != nil
    }

    static var hasGoogleServicePlist: Bool {
        Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil
    }

    static func configureIfPossible() {
        guard !configured else { return }
        configured = true

        guard hasGoogleServicePlist else {
            return
        }

        let debugToken = AppPreferences.appCheckDebugToken
        if !debugToken.isEmpty {
            setenv("FIRAAppCheckDebugToken", debugToken, 1)
            AppCheck.setAppCheckProviderFactory(AppCheckDebugProviderFactory())
        } else {
            AppCheck.setAppCheckProviderFactory(DeviceCheckProviderFactory())
        }

        if FirebaseApp.app() == nil {
            FirebaseApp.configure()
        }
    }
}
