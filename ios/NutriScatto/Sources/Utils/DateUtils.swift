import Foundation

enum DateUtils {
    private static let keyFormatter: DateFormatter = {
        let df = DateFormatter()
        df.locale = Locale(identifier: "en_US_POSIX")
        df.calendar = Calendar(identifier: .gregorian)
        df.dateFormat = "yyyy-MM-dd"
        return df
    }()

    private static let shortItalianFormatter: DateFormatter = {
        let df = DateFormatter()
        df.locale = Locale(identifier: "it_IT")
        df.calendar = Calendar(identifier: .gregorian)
        df.dateFormat = "d MMM"
        return df
    }()

    private static let monthItalianFormatter: DateFormatter = {
        let df = DateFormatter()
        df.locale = Locale(identifier: "it_IT")
        df.calendar = Calendar(identifier: .gregorian)
        df.dateFormat = "MMM"
        return df
    }()

    private static var gregorian: Calendar {
        var cal = Calendar(identifier: .gregorian)
        cal.firstWeekday = 2 // Monday
        return cal
    }

    static func todayDateKey() -> String {
        keyFormatter.string(from: Date())
    }

    static func parseDate(_ dateKey: String) -> Date? {
        keyFormatter.date(from: dateKey)
    }

    static func shiftDateKey(_ dateKey: String, deltaDays: Int) -> String {
        guard let parsed = parseDate(dateKey),
              let shifted = gregorian.date(byAdding: .day, value: deltaDays, to: parsed) else {
            return todayDateKey()
        }
        return keyFormatter.string(from: shifted)
    }

    static func isToday(_ dateKey: String) -> Bool {
        dateKey == todayDateKey()
    }

    static func isYesterday(_ dateKey: String) -> Bool {
        dateKey == shiftDateKey(todayDateKey(), deltaDays: -1)
    }

    static func formatShortItalianDate(_ dateKey: String) -> String {
        guard let parsed = parseDate(dateKey) else { return dateKey }
        return shortItalianFormatter.string(from: parsed).trimmingCharacters(in: CharacterSet(charactersIn: "."))
    }

    static func weekStartDateKey(_ dateKey: String) -> String {
        guard let parsed = parseDate(dateKey) else { return todayDateKey() }
        let cal = gregorian
        let weekday = cal.component(.weekday, from: parsed) // 1 = Sun, 2 = Mon, ..., 7 = Sat
        let deltaToMonday = (weekday == 1) ? -6 : (2 - weekday)
        guard let monday = cal.date(byAdding: .day, value: deltaToMonday, to: parsed) else {
            return todayDateKey()
        }
        return keyFormatter.string(from: monday)
    }

    static func weekDateKeys(from weekStartDateKey: String) -> [String] {
        (0...6).map { offset in shiftDateKey(weekStartDateKey, deltaDays: offset) }
    }

    static func shiftWeekStartKey(_ weekStartDateKey: String, deltaWeeks: Int) -> String {
        shiftDateKey(weekStartDateKey, deltaDays: deltaWeeks * 7)
    }

    static func dayOfMonthNumber(_ dateKey: String) -> Int {
        guard let parsed = parseDate(dateKey) else { return 1 }
        return gregorian.component(.day, from: parsed)
    }

    static func shortItalianWeekdayLabel(_ dayIndexFromMonday: Int) -> String {
        switch dayIndexFromMonday {
        case 0: return "Lun"
        case 1: return "Mar"
        case 2: return "Mer"
        case 3: return "Gio"
        case 4: return "Ven"
        case 5: return "Sab"
        case 6: return "Dom"
        default: return ""
        }
    }

    static func formatWeekRangeItalian(
        _ weekStartDateKey: String,
        referenceTodayKey: String? = nil
    ) -> String {
        let refKey = referenceTodayKey ?? todayDateKey()
        guard let startDate = parseDate(weekStartDateKey),
              let endDate = parseDate(shiftDateKey(weekStartDateKey, deltaDays: 6)),
              let refDate = parseDate(refKey) else {
            return weekStartDateKey
        }

        let cal = gregorian
        let startDay = cal.component(.day, from: startDate)
        let endDay = cal.component(.day, from: endDate)
        let startMonth = monthItalianFormatter.string(from: startDate).trimmingCharacters(in: CharacterSet(charactersIn: "."))
        let endMonth = monthItalianFormatter.string(from: endDate).trimmingCharacters(in: CharacterSet(charactersIn: "."))
        let startYear = cal.component(.year, from: startDate)
        let endYear = cal.component(.year, from: endDate)
        let refYear = cal.component(.year, from: refDate)

        if startYear != endYear {
            if endYear != refYear || startYear != refYear {
                return "\(startDay) \(startMonth) \(startYear) – \(endDay) \(endMonth) \(endYear)"
            }
            return "\(startDay) \(startMonth) – \(endDay) \(endMonth)"
        } else if startMonth == endMonth {
            if endYear != refYear {
                return "\(startDay)–\(endDay) \(endMonth) \(endYear)"
            }
            return "\(startDay)–\(endDay) \(endMonth)"
        } else {
            if endYear != refYear {
                return "\(startDay) \(startMonth) – \(endDay) \(endMonth) \(endYear)"
            }
            return "\(startDay) \(startMonth) – \(endDay) \(endMonth)"
        }
    }
}

enum NutriFormat {
    static func waterLitersItalian(glasses: Int) -> String {
        let liters = Double(max(0, glasses) * NutriConstants.waterGlassMl) / 1000.0
        var formatted = String(format: "%.2f", locale: Locale(identifier: "it_IT"), liters)
        while formatted.hasSuffix("0") {
            formatted.removeLast()
        }
        if formatted.hasSuffix(",") {
            formatted.removeLast()
        }
        return formatted.contains(",") ? formatted : "\(formatted),0"
    }

    static func grams(_ value: Double) -> String {
        if value >= 10.0 {
            return "\(Int(value.rounded())) g"
        }
        let rounded = (value * 10.0).rounded() / 10.0
        if rounded.truncatingRemainder(dividingBy: 1.0) == 0.0 {
            return "\(Int(rounded)) g"
        }
        return String(format: "%.1f g", locale: Locale(identifier: "en_US_POSIX"), rounded)
    }

    static func multiplier(_ value: Double) -> String {
        if value.truncatingRemainder(dividingBy: 1.0) == 0.0 {
            return "\(Int(value))x"
        }
        return "\(value)x"
    }
}
