// BTS Wallet - iOS API Service
// Template for iOS implementation

import Foundation

// MARK: - API Configuration

struct APIConfig {
    static let baseURL = "https://api.bts-wallet.com/v1"
    static let timeout: TimeInterval = 30
}

// MARK: - API Errors

enum APIError: Error {
    case invalidURL
    case noData
    case decodingError
    case unauthorized
    case serverError(Int)
    case networkError(Error)
    
    var localizedDescription: String {
        switch self {
        case .invalidURL: return "Geçersiz URL"
        case .noData: return "Veri alınamadı"
        case .decodingError: return "Veri işlenemedi"
        case .unauthorized: return "Oturum süresi doldu"
        case .serverError(let code): return "Sunucu hatası: \(code)"
        case .networkError(let error): return error.localizedDescription
        }
    }
}

// MARK: - API Service Protocol

protocol APIServiceProtocol {
    func login(email: String, password: String) async throws -> AuthResponse
    func register(email: String, password: String, name: String, surname: String) async throws -> AuthResponse
    func refreshToken(_ refreshToken: String) async throws -> String
    func syncPull(lastSync: Date?) async throws -> SyncResponse
    func syncPush(data: SyncResponse) async throws -> Bool
    func getGoldPrices() async throws -> [GoldPrice]
    func getCurrencyRates() async throws -> [CurrencyRate]
}

// MARK: - API Service Implementation

class APIService: APIServiceProtocol {
    
    private let session: URLSession
    private var authToken: String?
    
    init() {
        let config = URLSessionConfiguration.default
        config.timeoutIntervalForRequest = APIConfig.timeout
        config.timeoutIntervalForResource = APIConfig.timeout * 2
        self.session = URLSession(configuration: config)
    }
    
    // MARK: - Auth
    
    func login(email: String, password: String) async throws -> AuthResponse {
        let body = ["email": email, "password": password]
        return try await post("/auth/login", body: body)
    }
    
    func register(email: String, password: String, name: String, surname: String) async throws -> AuthResponse {
        let body = ["email": email, "password": password, "name": name, "surname": surname]
        return try await post("/auth/register", body: body)
    }
    
    func refreshToken(_ refreshToken: String) async throws -> String {
        let body = ["refreshToken": refreshToken]
        let response: [String: String] = try await post("/auth/refresh", body: body)
        guard let token = response["token"] else { throw APIError.decodingError }
        return token
    }
    
    // MARK: - Sync
    
    func syncPull(lastSync: Date?) async throws -> SyncResponse {
        var query: [String: String] = [:]
        if let lastSync = lastSync {
            query["lastSync"] = ISO8601DateFormatter().string(from: lastSync)
        }
        return try await get("/sync/pull", query: query, requiresAuth: true)
    }
    
    func syncPush(data: SyncResponse) async throws -> Bool {
        let _: [String: Bool] = try await post("/sync/push", body: data, requiresAuth: true)
        return true
    }
    
    // MARK: - Rates
    
    func getGoldPrices() async throws -> [GoldPrice] {
        let response: RatesResponse = try await get("/rates/gold")
        return response.prices ?? []
    }
    
    func getCurrencyRates() async throws -> [CurrencyRate] {
        let response: RatesResponse = try await get("/rates/currency")
        return response.rates ?? []
    }
    
    // MARK: - Private Helpers
    
    private func get<T: Decodable>(_ path: String, query: [String: String] = [:], requiresAuth: Bool = false) async throws -> T {
        var urlComponents = URLComponents(string: APIConfig.baseURL + path)!
        if !query.isEmpty {
            urlComponents.queryItems = query.map { URLQueryItem(name: $0.key, value: $0.value) }
        }
        
        guard let url = urlComponents.url else { throw APIError.invalidURL }
        
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        
        if requiresAuth, let token = authToken {
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        
        return try await execute(request)
    }
    
    private func post<T: Decodable, B: Encodable>(_ path: String, body: B, requiresAuth: Bool = false) async throws -> T {
        guard let url = URL(string: APIConfig.baseURL + path) else { throw APIError.invalidURL }
        
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try JSONEncoder().encode(body)
        
        if requiresAuth, let token = authToken {
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        
        return try await execute(request)
    }
    
    private func execute<T: Decodable>(_ request: URLRequest) async throws -> T {
        do {
            let (data, response) = try await session.data(for: request)
            
            guard let httpResponse = response as? HTTPURLResponse else {
                throw APIError.noData
            }
            
            switch httpResponse.statusCode {
            case 200...299:
                let decoder = JSONDecoder()
                decoder.dateDecodingStrategy = .iso8601
                return try decoder.decode(T.self, from: data)
            case 401:
                throw APIError.unauthorized
            default:
                throw APIError.serverError(httpResponse.statusCode)
            }
        } catch let error as APIError {
            throw error
        } catch {
            throw APIError.networkError(error)
        }
    }
    
    // MARK: - Token Management
    
    func setAuthToken(_ token: String) {
        self.authToken = token
    }
    
    func clearAuthToken() {
        self.authToken = nil
    }
}


