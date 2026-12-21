import Foundation
import Security

enum KeychainHelper {
    private static let service = "com.aistudio.nutriscatto.k7m4px"
    private static let geminiApiKeyAccount = "gemini_api_key"

    static func saveGeminiApiKey(_ value: String) {
        let trimmed = value.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty {
            deleteGeminiApiKey()
            return
        }
        guard let data = trimmed.data(using: .utf8) else { return }

        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: geminiApiKeyAccount
        ]
        SecItemDelete(query as CFDictionary)

        var addQuery = query
        addQuery[kSecValueData as String] = data
        addQuery[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        SecItemAdd(addQuery as CFDictionary, nil)
    }

    static func readGeminiApiKey() -> String? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: geminiApiKeyAccount,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var result: AnyObject?
        let status = SecItemCopyMatching(query as CFDictionary, &result)
        guard status == errSecSuccess,
              let data = result as? Data,
              let value = String(data: data, encoding: .utf8),
              !value.isEmpty else {
            return nil
        }
        return value
    }

    static func deleteGeminiApiKey() {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: geminiApiKeyAccount
        ]
        SecItemDelete(query as CFDictionary)
    }
}

enum AppPreferences {
    private static let onboardingShownKey = "nutriscatto.notifications.onboarding_shown"
    private static let morningReminderEnabledKey = "nutriscatto.notifications.morning_enabled"
    private static let appCheckDebugTokenKey = "nutriscatto.appcheck.debug_token"

    static var hasShownNotificationOnboarding: Bool {
        get { UserDefaults.standard.bool(forKey: onboardingShownKey) }
        set { UserDefaults.standard.set(newValue, forKey: onboardingShownKey) }
    }

    static var isMorningReminderEnabled: Bool {
        get { UserDefaults.standard.bool(forKey: morningReminderEnabledKey) }
        set { UserDefaults.standard.set(newValue, forKey: morningReminderEnabledKey) }
    }

    static var appCheckDebugToken: String {
        get { UserDefaults.standard.string(forKey: appCheckDebugTokenKey) ?? "" }
        set {
            let trimmed = newValue.trimmingCharacters(in: .whitespacesAndNewlines)
            if trimmed.isEmpty {
                UserDefaults.standard.removeObject(forKey: appCheckDebugTokenKey)
            } else {
                UserDefaults.standard.set(trimmed, forKey: appCheckDebugTokenKey)
            }
        }
    }
}
