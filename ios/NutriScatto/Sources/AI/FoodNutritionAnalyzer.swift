import FirebaseAILogic
import Foundation
import UIKit

enum FoodAnalysisError: LocalizedError {
    case emptyResponse
    case invalidJson
    case timeout
    case appCheckFailed
    case missingConfiguration
    case serverError(String)

    var errorDescription: String? {
        switch self {
        case .emptyResponse:
            return "Il modello ha restituito una risposta vuota."
        case .invalidJson:
            return "Impossibile interpretare la risposta dell'analisi nutrizionale."
        case .timeout:
            return "L'analisi ha richiesto troppo tempo. Controlla la connessione e riprova."
        case .appCheckFailed:
            return "Verifica di sicurezza dell'app non riuscita (App Check). Per le app installate via sideloading, inserisci un App Check Debug Token oppure una Gemini API Key in Obiettivi → Configurazione IA (iOS)."
        case .missingConfiguration:
            return "Configurazione IA mancante. Aggiungi GoogleService-Info.plist o inserisci una Gemini API Key in Obiettivi → Configurazione IA (iOS)."
        case .serverError(let message):
            return message
        }
    }
}

final class FoodNutritionAnalyzer {
    private static let primaryModelName = "gemini-4-hydrogen"
    private static let fallbackModelName = "gemini-3.5-flash-lite"
    private static let primaryTimeoutSeconds: Double = 25
    private static let fallbackTimeoutSeconds: Double = 35

    private static let userPromptText =
        "Analizza questo alimento o bevanda, stima porzione, calorie, valori nutrizionali e indice di salubrità."

    private static let systemPromptText = """
    Sei un nutrizionista clinico esperto in analisi nutrizionale di alimenti e bevande, sia da foto sia da descrizione testuale.
    Analizza con precisione scientifica l'immagine o la descrizione fornita (cibo, piatto cucinato, pasto composto, snack, frutta, dolce o bevanda, inclusi prodotti confezionati o etichette visibili).
    Regole fondamentali:
    1. Se l'immagine o il testo NON riguarda cibo o bevande (es. oggetti, testi casuali o incomprensibili), imposta isFoodOrDrink = false e spiega brevemente in italiano in notFoodReason il motivo.
    2. Se riguarda cibo o bevande, stima realisticamente la porzione (peso in g o volume in ml) e calcola calorie (kcal) e valori nutrizionali coerenti tra loro (proteine ~4 kcal/g, carboidrati ~4 kcal/g, grassi ~9 kcal/g, alcol ~7 kcal/g se presente).
    3. Se l'utente specifica un peso in g o un volume in ml esatto, rispettalo rigorosamente in servingWeightOrVolume e servingUnit e calcola tutti i valori nutrizionali esattamente per quella quantità.
    4. Se l'utente descrive più alimenti o bevande insieme nella stessa frase (pasto completo), aggregali in un'unica voce con nome chiaro, peso/volume complessivo, somma coerente di calorie e macro, tutti gli ingredienti principali in ingredients e valutazione complessiva.
    5. Valuta la salubrità con obiettività (healthScore 0-100 e nutriGrade A-E):
       - A (80-100): alimenti freschi, minimamente processati, ricchi di fibre/micronutrienti, equilibrati.
       - B (65-79): buone scelte quotidiane con lievi eccessi o densità moderata.
       - C (45-64): consumo moderato, bilanciamento intermedio o porzione calorica.
       - D (25-44): consumo occasionale, ricchi di zuccheri, grassi saturi, sodio o ultra-processati.
       - E (0-24): poco salutare, elevato carico di zuccheri aggiunti, grassi trans/saturi, alcol o ultra-processati.
    6. Rispondi SEMPRE interamente in italiano chiaro, conciso, utile e non giudicante.
    """

    private static let transientPhrases = [
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded",
        "429",
        "503",
        "504"
    ]

    private static let nonTransientCodes = ["400", "401", "403"]

    private lazy var firebaseSchema: Schema = {
        Schema.object(
            properties: [
                "isFoodOrDrink": Schema.boolean(
                    description: "True if the photo or text description clearly refers to a food, meal, snack, ingredient, or beverage. False otherwise."
                ),
                "notFoodReason": Schema.string(
                    description: "If isFoodOrDrink is false, brief polite explanation in Italian of what was seen or described instead.",
                    nullable: true
                ),
                "foodName": Schema.string(
                    description: "Clear Italian name of the dish, food, or beverage (e.g., 'Pasta al pomodoro e basilico', 'Cappuccino', 'Insalata con salmone e avocado')."
                ),
                "category": Schema.enumeration(
                    values: ["Cibo", "Piatto unico", "Bevanda", "Snack", "Dolce", "Frutta e Verdura"],
                    description: "Category in Italian."
                ),
                "servingDescription": Schema.string(
                    description: "Estimated visible serving description in Italian (e.g., '1 piatto medio (~280 g)' or '1 bicchiere (~250 ml)')."
                ),
                "servingWeightOrVolume": Schema.integer(
                    description: "Estimated numeric weight in grams or volume in ml for the visible portion."
                ),
                "servingUnit": Schema.enumeration(
                    values: ["g", "ml"],
                    description: "Unit for servingWeightOrVolume."
                ),
                "caloriesKcal": Schema.integer(
                    description: "Estimated total calories in kcal for the visible portion."
                ),
                "proteinGrams": Schema.double(
                    description: "Estimated protein in grams."
                ),
                "carbsGrams": Schema.double(
                    description: "Estimated total carbohydrates in grams."
                ),
                "fatGrams": Schema.double(
                    description: "Estimated total fat in grams."
                ),
                "sugarsGrams": Schema.double(
                    description: "Estimated sugars in grams."
                ),
                "saturatedFatGrams": Schema.double(
                    description: "Estimated saturated fat in grams."
                ),
                "fiberGrams": Schema.double(
                    description: "Estimated dietary fiber in grams."
                ),
                "sodiumMg": Schema.integer(
                    description: "Estimated sodium in milligrams."
                ),
                "cholesterolMg": Schema.integer(
                    description: "Estimated cholesterol in milligrams."
                ),
                "healthScore": Schema.integer(
                    description: "Overall healthiness score from 0 (very unhealthy) to 100 (very healthy) based on nutrient density, processing level, added sugars, saturated fat, sodium, fiber, and balance."
                ),
                "nutriGrade": Schema.enumeration(
                    values: ["A", "B", "C", "D", "E"],
                    description: "Nutri-Score style letter grade from A (most healthy) to E (least healthy), consistent with healthScore."
                ),
                "healthVerdict": Schema.string(
                    description: "Short Italian verdict label (2-4 words, e.g., 'Scelta eccellente', 'Equilibrato e nutriente', 'Consumo moderato', 'Consumo occasionale', 'Poco salutare')."
                ),
                "healthSummary": Schema.string(
                    description: "Clear 2-sentence Italian evaluation explaining why this food or drink received its health score."
                ),
                "pros": Schema.array(
                    items: Schema.string(),
                    description: "2 to 4 concise nutritional strengths in Italian."
                ),
                "cons": Schema.array(
                    items: Schema.string(),
                    description: "1 to 4 concise nutritional cautions or drawbacks in Italian (empty if none)."
                ),
                "keyMicronutrients": Schema.array(
                    items: Schema.string(),
                    description: "3 to 5 notable vitamins or minerals present in Italian (e.g., 'Vitamina C', 'Potassio', 'Omega-3', 'Calcio')."
                ),
                "ingredients": Schema.array(
                    items: Schema.string(),
                    description: "Visible or likely primary ingredients in Italian."
                ),
                "allergens": Schema.array(
                    items: Schema.string(),
                    description: "Potential common allergens in Italian (e.g., 'Glutine', 'Lattosio', 'Pesce', 'Frutta a guscio', 'Uova', 'Soia'), or empty if none."
                ),
                "nutritionAdvice": Schema.string(
                    description: "One practical, actionable Italian nutritionist tip for enjoying or balancing this food/drink."
                ),
                "healthierAlternative": Schema.string(
                    description: "A realistic healthier swap or improvement in Italian (if already very healthy, suggest an ideal pairing)."
                ),
                "confidenceLevel": Schema.enumeration(
                    values: ["Alta", "Media", "Bassa"],
                    description: "Estimation confidence level in Italian."
                )
            ],
            optionalProperties: ["notFoodReason"]
        )
    }()

    private func createFirebaseModel(name: String, thinkingLevel: ThinkingConfig.ThinkingLevel) -> GenerativeModel {
        let ai = FirebaseAI.firebaseAI(backend: .googleAI())
        let config = GenerationConfig(
            maxOutputTokens: 4096,
            responseMIMEType: "application/json",
            responseSchema: firebaseSchema,
            thinkingConfig: ThinkingConfig(thinkingLevel: thinkingLevel)
        )
        let systemInstruction = ModelContent(role: "system", parts: Self.systemPromptText)
        return ai.generativeModel(
            modelName: name,
            generationConfig: config,
            systemInstruction: systemInstruction
        )
    }

    func analyzeFoodImage(_ image: UIImage) async throws -> FoodAnalysisOutcome {
        let preparedImage = ImageUtils.prepareForAnalysis(image)

        // If user explicitly saved a personal Gemini API key in Keychain, use it as direct REST backend.
        if let apiKey = KeychainHelper.readGeminiApiKey(), !apiKey.isEmpty {
            let rawJson = try await analyzeViaRestWithFallback(
                image: preparedImage,
                userPrompt: Self.userPromptText,
                apiKey: apiKey
            )
            return try parseResponse(jsonString: rawJson, photo: preparedImage, textInput: nil)
        }

        // Primary path: Firebase AI Logic
        guard AppCheckHelper.isFirebaseConfigured else {
            throw FoodAnalysisError.missingConfiguration
        }

        let rawJson = try await analyzeViaFirebaseWithFallback(
            image: preparedImage,
            userPrompt: Self.userPromptText
        )
        return try parseResponse(jsonString: rawJson, photo: preparedImage, textInput: nil)
    }

    func analyzeFoodText(_ input: TextMealInput) async throws -> FoodAnalysisOutcome {
        let prompt = input.buildPromptText()

        if let apiKey = KeychainHelper.readGeminiApiKey(), !apiKey.isEmpty {
            let rawJson = try await analyzeViaRestWithFallback(
                image: nil,
                userPrompt: prompt,
                apiKey: apiKey
            )
            return try parseResponse(jsonString: rawJson, photo: nil, textInput: input)
        }

        guard AppCheckHelper.isFirebaseConfigured else {
            throw FoodAnalysisError.missingConfiguration
        }

        let rawJson = try await analyzeViaFirebaseWithFallback(
            image: nil,
            userPrompt: prompt
        )
        return try parseResponse(jsonString: rawJson, photo: nil, textInput: input)
    }

    private func analyzeViaFirebaseWithFallback(image: UIImage?, userPrompt: String) async throws -> String {
        do {
            return try await withTimeout(seconds: Self.primaryTimeoutSeconds) { [self] in
                try await self.streamFirebaseModel(
                    name: Self.primaryModelName,
                    thinkingLevel: .low,
                    image: image,
                    userPrompt: userPrompt
                )
            }
        } catch is CancellationError {
            throw CancellationError()
        } catch let error as FoodAnalysisError {
            if case .timeout = error {
                return try await withTimeout(seconds: Self.fallbackTimeoutSeconds) { [self] in
                    try await self.streamFirebaseModel(
                        name: Self.fallbackModelName,
                        thinkingLevel: .minimal,
                        image: image,
                        userPrompt: userPrompt
                    )
                }
            }
            throw error
        } catch {
            if !isTransientFailure(error) {
                throw mapFirebaseError(error)
            }
            do {
                return try await withTimeout(seconds: Self.fallbackTimeoutSeconds) { [self] in
                    try await self.streamFirebaseModel(
                        name: Self.fallbackModelName,
                        thinkingLevel: .minimal,
                        image: image,
                        userPrompt: userPrompt
                    )
                }
            } catch {
                throw mapFirebaseError(error)
            }
        }
    }

    private func streamFirebaseModel(
        name: String,
        thinkingLevel: ThinkingConfig.ThinkingLevel,
        image: UIImage?,
        userPrompt: String
    ) async throws -> String {
        let model = createFirebaseModel(name: name, thinkingLevel: thinkingLevel)
        let stream: AsyncThrowingStream<GenerateContentResponse, Error>
        if let image {
            stream = try model.generateContentStream(image, userPrompt)
        } else {
            stream = try model.generateContentStream(userPrompt)
        }
        var buffer = ""
        for try await chunk in stream {
            try Task.checkCancellation()
            if let text = chunk.text, !text.isEmpty {
                buffer.append(text)
            }
        }
        guard !buffer.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            throw FoodAnalysisError.emptyResponse
        }
        return buffer
    }

    private func analyzeViaRestWithFallback(
        image: UIImage?,
        userPrompt: String,
        apiKey: String
    ) async throws -> String {
        var base64Image: String?
        if let image {
            guard let jpegData = image.jpegData(compressionQuality: 0.85) else {
                throw FoodAnalysisError.serverError("Impossibile elaborare l'immagine selezionata.")
            }
            base64Image = jpegData.base64EncodedString()
        }

        do {
            return try await callRestGenerateContent(
                modelName: Self.primaryModelName,
                thinkingLevel: "LOW",
                base64Image: base64Image,
                userPrompt: userPrompt,
                apiKey: apiKey,
                timeout: Self.primaryTimeoutSeconds
            )
        } catch is CancellationError {
            throw CancellationError()
        } catch {
            if !isTransientFailure(error) {
                throw error
            }
            return try await callRestGenerateContent(
                modelName: Self.fallbackModelName,
                thinkingLevel: "MINIMAL",
                base64Image: base64Image,
                userPrompt: userPrompt,
                apiKey: apiKey,
                timeout: Self.fallbackTimeoutSeconds
            )
        }
    }

    private func callRestGenerateContent(
        modelName: String,
        thinkingLevel: String,
        base64Image: String?,
        userPrompt: String,
        apiKey: String,
        timeout: Double
    ) async throws -> String {
        guard let encodedKey = apiKey.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
              let url = URL(string: "https://generativelanguage.googleapis.com/v1beta/models/\(modelName):generateContent?key=\(encodedKey)") else {
            throw FoodAnalysisError.serverError("URL API Gemini non valido.")
        }

        var request = URLRequest(url: url, timeoutInterval: timeout)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")

        var contentParts: [[String: Any]] = []
        if let base64Image {
            contentParts.append([
                "inline_data": [
                    "mime_type": "image/jpeg",
                    "data": base64Image
                ]
            ])
        }
        contentParts.append(["text": userPrompt])

        let payload: [String: Any] = [
            "system_instruction": [
                "parts": [["text": Self.systemPromptText]]
            ],
            "contents": [
                [
                    "parts": contentParts
                ]
            ],
            "generationConfig": [
                "responseMimeType": "application/json",
                "responseSchema": Self.restResponseSchemaDict,
                "maxOutputTokens": 4096,
                "thinkingConfig": [
                    "thinkingLevel": thinkingLevel
                ]
            ]
        ]

        request.httpBody = try JSONSerialization.data(withJSONObject: payload)
        let (data, response) = try await URLSession.shared.data(for: request)

        guard let http = response as? HTTPURLResponse else {
            throw FoodAnalysisError.serverError("Risposta di rete non valida.")
        }

        guard (200...299).contains(http.statusCode) else {
            let body = String(data: data, encoding: .utf8) ?? ""
            throw FoodAnalysisError.serverError("Errore API Gemini (HTTP \(http.statusCode)): \(body.prefix(180))")
        }

        guard let root = try JSONSerialization.jsonObject(with: data) as? [String: Any],
              let candidates = root["candidates"] as? [[String: Any]],
              let first = candidates.first,
              let content = first["content"] as? [String: Any],
              let parts = content["parts"] as? [[String: Any]] else {
            throw FoodAnalysisError.emptyResponse
        }

        let text = parts.compactMap { $0["text"] as? String }.joined()
        guard !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            throw FoodAnalysisError.emptyResponse
        }
        return text
    }

    private func isTransientFailure(_ error: Error) -> Bool {
        if let foodError = error as? FoodAnalysisError {
            if case .timeout = foodError { return true }
            let msg = foodError.localizedDescription.lowercased()
            if msg.contains("app check") { return false }
            if Self.nonTransientCodes.contains(where: { msg.contains($0) }) { return false }
            return Self.transientPhrases.contains(where: { msg.contains($0) })
        }
        let nsError = error as NSError
        if nsError.domain == NSURLErrorDomain && nsError.code == NSURLErrorTimedOut {
            return true
        }
        let message = error.localizedDescription.lowercased()
        if message.contains("app check") { return false }
        if Self.nonTransientCodes.contains(where: { message.contains($0) }) { return false }
        return Self.transientPhrases.contains(where: { message.contains($0) })
    }

    private func mapFirebaseError(_ error: Error) -> Error {
        if error is FoodAnalysisError { return error }
        let message = error.localizedDescription
        if message.localizedCaseInsensitiveContains("app check") {
            return FoodAnalysisError.appCheckFailed
        }
        return error
    }

    private func withTimeout<T>(seconds: Double, operation: @escaping () async throws -> T) async throws -> T {
        try await withThrowingTaskGroup(of: T.self) { group in
            group.addTask {
                try await operation()
            }
            group.addTask {
                let ns = UInt64(seconds * 1_000_000_000)
                try await Task.sleep(nanoseconds: ns)
                throw FoodAnalysisError.timeout
            }
            guard let result = try await group.next() else {
                throw FoodAnalysisError.timeout
            }
            group.cancelAll()
            return result
        }
    }

    private func parseResponse(
        jsonString: String,
        photo: UIImage?,
        textInput: TextMealInput?
    ) throws -> FoodAnalysisOutcome {
        let cleaned = stripMarkdownCodeFences(jsonString)
        guard let data = cleaned.data(using: .utf8),
              let json = try JSONSerialization.jsonObject(with: data) as? [String: Any] else {
            throw FoodAnalysisError.invalidJson
        }

        let isFoodOrDrink = (json["isFoodOrDrink"] as? Bool) ?? true
        if !isFoodOrDrink {
            let rawReason = (json["notFoodReason"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            let fallbackReason = textInput != nil
                ? "La descrizione inserita non sembra riferirsi a un alimento o a una bevanda. Prova a indicare un piatto, uno snack o una bevanda."
                : "L'immagine non sembra ritrarre un alimento o una bevanda. Prova a scattare una foto più chiara del piatto o del bicchiere."
            let reason = rawReason.isEmpty ? fallbackReason : rawReason
            return .notFoodOrDrink(reason)
        }

        let nutrition = NutritionValues(
            caloriesKcal: max(0, intValue(json["caloriesKcal"], default: 0)),
            proteinGrams: max(0.0, doubleValue(json["proteinGrams"], default: 0.0)),
            carbsGrams: max(0.0, doubleValue(json["carbsGrams"], default: 0.0)),
            fatGrams: max(0.0, doubleValue(json["fatGrams"], default: 0.0)),
            sugarsGrams: max(0.0, doubleValue(json["sugarsGrams"], default: 0.0)),
            saturatedFatGrams: max(0.0, doubleValue(json["saturatedFatGrams"], default: 0.0)),
            fiberGrams: max(0.0, doubleValue(json["fiberGrams"], default: 0.0)),
            sodiumMg: max(0, intValue(json["sodiumMg"], default: 0)),
            cholesterolMg: max(0, intValue(json["cholesterolMg"], default: 0))
        )

        let rawScore = intValue(json["healthScore"], default: 50)
        let result = FoodAnalysisResult(
            id: UUID().uuidString,
            timestampMs: Int64(Date().timeIntervalSince1970 * 1000),
            photo: photo,
            inputDescription: textInput?.formatSummaryLabel(),
            foodName: stringValue(json["foodName"], default: "Alimento rilevato"),
            category: stringValue(json["category"], default: "Cibo"),
            servingDescription: stringValue(json["servingDescription"], default: "1 porzione"),
            servingWeightOrVolume: max(1, intValue(json["servingWeightOrVolume"], default: 100)),
            servingUnit: stringValue(json["servingUnit"], default: "g"),
            nutrition: nutrition,
            healthScore: min(100, max(0, rawScore)),
            nutriGrade: NutriGrade.fromString(stringValue(json["nutriGrade"], default: "C")),
            healthVerdict: stringValue(json["healthVerdict"], default: "Consumo moderato"),
            healthSummary: stringValue(json["healthSummary"], default: ""),
            pros: cleanStringArray(json["pros"]),
            cons: cleanStringArray(json["cons"]),
            keyMicronutrients: cleanStringArray(json["keyMicronutrients"]),
            ingredients: cleanStringArray(json["ingredients"]),
            allergens: cleanStringArray(json["allergens"]),
            nutritionAdvice: stringValue(json["nutritionAdvice"], default: ""),
            healthierAlternative: stringValue(json["healthierAlternative"], default: ""),
            confidenceLevel: stringValue(json["confidenceLevel"], default: "Media")
        )
        return .validFood(result)
    }

    private func stripMarkdownCodeFences(_ input: String) -> String {
        var s = input.trimmingCharacters(in: .whitespacesAndNewlines)
        if s.hasPrefix("```") {
            if let firstNewline = s.firstIndex(of: "\n") {
                s = String(s[s.index(after: firstNewline)...])
            }
            if s.hasSuffix("```") {
                s = String(s.dropLast(3))
            }
        }
        return s.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private func stringValue(_ raw: Any?, default defaultValue: String) -> String {
        guard let str = raw as? String else { return defaultValue }
        let trimmed = str.trimmingCharacters(in: .whitespacesAndNewlines)
        return trimmed.isEmpty ? defaultValue : trimmed
    }

    private func intValue(_ raw: Any?, default defaultValue: Int) -> Int {
        if let v = raw as? Int { return v }
        if let v = raw as? Double { return Int(v.rounded()) }
        if let v = raw as? NSNumber { return v.intValue }
        if let v = raw as? String, let parsed = Double(v) { return Int(parsed.rounded()) }
        return defaultValue
    }

    private func doubleValue(_ raw: Any?, default defaultValue: Double) -> Double {
        if let v = raw as? Double { return v }
        if let v = raw as? Int { return Double(v) }
        if let v = raw as? NSNumber { return v.doubleValue }
        if let v = raw as? String, let parsed = Double(v.replacingOccurrences(of: ",", with: ".")) { return parsed }
        return defaultValue
    }

    private func cleanStringArray(_ raw: Any?) -> [String] {
        guard let arr = raw as? [Any] else { return [] }
        return arr.compactMap { item -> String? in
            let str = (item as? String)?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            return str.isEmpty ? nil : str
        }
    }

    private static let restResponseSchemaDict: [String: Any] = [
        "type": "OBJECT",
        "properties": [
            "isFoodOrDrink": ["type": "BOOLEAN"],
            "notFoodReason": ["type": "STRING", "nullable": true],
            "foodName": ["type": "STRING"],
            "category": ["type": "STRING", "enum": ["Cibo", "Piatto unico", "Bevanda", "Snack", "Dolce", "Frutta e Verdura"]],
            "servingDescription": ["type": "STRING"],
            "servingWeightOrVolume": ["type": "INTEGER"],
            "servingUnit": ["type": "STRING", "enum": ["g", "ml"]],
            "caloriesKcal": ["type": "INTEGER"],
            "proteinGrams": ["type": "NUMBER"],
            "carbsGrams": ["type": "NUMBER"],
            "fatGrams": ["type": "NUMBER"],
            "sugarsGrams": ["type": "NUMBER"],
            "saturatedFatGrams": ["type": "NUMBER"],
            "fiberGrams": ["type": "NUMBER"],
            "sodiumMg": ["type": "INTEGER"],
            "cholesterolMg": ["type": "INTEGER"],
            "healthScore": ["type": "INTEGER"],
            "nutriGrade": ["type": "STRING", "enum": ["A", "B", "C", "D", "E"]],
            "healthVerdict": ["type": "STRING"],
            "healthSummary": ["type": "STRING"],
            "pros": ["type": "ARRAY", "items": ["type": "STRING"]],
            "cons": ["type": "ARRAY", "items": ["type": "STRING"]],
            "keyMicronutrients": ["type": "ARRAY", "items": ["type": "STRING"]],
            "ingredients": ["type": "ARRAY", "items": ["type": "STRING"]],
            "allergens": ["type": "ARRAY", "items": ["type": "STRING"]],
            "nutritionAdvice": ["type": "STRING"],
            "healthierAlternative": ["type": "STRING"],
            "confidenceLevel": ["type": "STRING", "enum": ["Alta", "Media", "Bassa"]]
        ],
        "required": [
            "isFoodOrDrink", "foodName", "category", "servingDescription",
            "servingWeightOrVolume", "servingUnit", "caloriesKcal",
            "proteinGrams", "carbsGrams", "fatGrams", "sugarsGrams",
            "saturatedFatGrams", "fiberGrams", "sodiumMg", "cholesterolMg",
            "healthScore", "nutriGrade", "healthVerdict", "healthSummary",
            "pros", "cons", "keyMicronutrients", "ingredients", "allergens",
            "nutritionAdvice", "healthierAlternative", "confidenceLevel"
        ]
    ]
}
