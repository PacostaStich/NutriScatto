import Foundation
import UserNotifications

enum ReminderManager {
    private static let morningPrefix = "nutriscatto.morning."
    private static let hydrationPrefix = "nutriscatto.hydration."

    static func requestAuthorization() async -> Bool {
        let center = UNUserNotificationCenter.current()
        do {
            return try await center.requestAuthorization(options: [.alert, .sound, .badge])
        } catch {
            return false
        }
    }

    static func isAuthorized() async -> Bool {
        let settings = await UNUserNotificationCenter.current().notificationSettings()
        switch settings.authorizationStatus {
        case .authorized, .provisional, .ephemeral:
            return true
        default:
            return false
        }
    }

    static func syncMorningReminders(enabled: Bool) async {
        let center = UNUserNotificationCenter.current()
        let pending = await center.pendingNotificationRequests()
        let toRemove = pending.map(\.identifier).filter { $0.hasPrefix(morningPrefix) }
        center.removePendingNotificationRequests(withIdentifiers: toRemove)

        guard enabled else { return }
        guard await isAuthorized() else { return }

        // 1 = Sunday, 2 = Monday, ..., 6 = Friday, 7 = Saturday
        for weekday in 1...7 {
            let isWeekend = (weekday == 1 || weekday == 7)
            var components = DateComponents()
            components.weekday = weekday
            components.hour = isWeekend ? 9 : 7
            components.minute = 0

            let content = UNMutableNotificationContent()
            content.title = "Buongiorno! Registra i tuoi pasti"
            content.body = "Ricordati di registrare cibi e bevande di oggi su NutriScatto per tenere d'occhio i tuoi obiettivi."
            content.sound = .default

            let trigger = UNCalendarNotificationTrigger(dateMatching: components, repeats: true)
            let request = UNNotificationRequest(
                identifier: "\(morningPrefix)\(weekday)",
                content: content,
                trigger: trigger
            )
            try? await center.add(request)
        }
    }

    static func syncHydrationReminders(
        enabled: Bool,
        intervalMinutes: Int,
        todayGlasses: Int,
        targetGlasses: Int
    ) async {
        let center = UNUserNotificationCenter.current()
        let pending = await center.pendingNotificationRequests()
        let toRemove = pending.map(\.identifier).filter { $0.hasPrefix(hydrationPrefix) }
        center.removePendingNotificationRequests(withIdentifiers: toRemove)

        guard enabled else { return }
        guard await isAuthorized() else { return }

        let safeTarget = max(1, targetGlasses)
        let safeIntervalHours = max(2, HydrationReminderInterval.fromMinutes(intervalMinutes).rawValue / 60)

        // Quiet hours: 23:00 - 07:00. Schedule daytime slots from 08:00 to 22:00.
        let now = Date()
        let cal = Calendar.current
        let todayHour = cal.component(.hour, from: now)
        let skipToday = todayGlasses >= safeTarget

        var hour = 8
        var slot = 0
        while hour <= 22 {
            // Skip remaining slots for today if goal already reached
            if skipToday && hour > todayHour {
                hour += safeIntervalHours
                continue
            }

            var components = DateComponents()
            components.hour = hour
            components.minute = 0

            let content = UNMutableNotificationContent()
            content.title = "È ora di bere un bicchiere d'acqua"
            content.body = "Sei a \(todayGlasses) su \(safeTarget) bicchieri oggi. Prenditi una breve pausa per idratarti."
            content.sound = .default

            let trigger = UNCalendarNotificationTrigger(dateMatching: components, repeats: true)
            let request = UNNotificationRequest(
                identifier: "\(hydrationPrefix)\(slot)",
                content: content,
                trigger: trigger
            )
            try? await center.add(request)

            hour += safeIntervalHours
            slot += 1
        }
    }
}
