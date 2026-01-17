// BTS Wallet - iOS Models
// Auto-generated template - customize as needed

import Foundation

// MARK: - Enums

enum IncomeType: String, Codable, CaseIterable {
    case salary = "SALARY"
    case sideIncome = "SIDE_INCOME"
    case currency = "CURRENCY"
    case gold = "GOLD"
}

enum DebtType: String, Codable, CaseIterable {
    case personal = "PERSONAL"
    case corporate = "CORPORATE"
    case currencyDebt = "CURRENCY_DEBT"
    case goldDebt = "GOLD_DEBT"
}

enum TransactionType: String, Codable {
    case income = "INCOME"
    case expense = "EXPENSE"
}

enum Frequency: String, Codable, CaseIterable {
    case daily = "DAILY"
    case weekly = "WEEKLY"
    case monthly = "MONTHLY"
    case yearly = "YEARLY"
}

enum GoldType: String, Codable, CaseIterable {
    case gram24 = "GRAM_24"
    case gram22 = "GRAM_22"
    case gram14 = "GRAM_14"
    case gram = "GRAM"
    case quarter = "QUARTER"
    case half = "HALF"
    case full = "FULL"
    case republic = "REPUBLIC"
    case silverGram = "SILVER_GRAM"
    
    var displayName: String {
        switch self {
        case .gram24: return "Gram Has Altın (24 Ayar)"
        case .gram22: return "22 Ayar Bilezik"
        case .gram14: return "14 Ayar Altın"
        case .gram: return "Gram Altın"
        case .quarter: return "Çeyrek Altın"
        case .half: return "Yarım Altın"
        case .full: return "Tam Altın"
        case .republic: return "Cumhuriyet Altını"
        case .silverGram: return "Gümüş (Gram)"
        }
    }
}

enum CurrencyType: String, Codable, CaseIterable {
    case usd = "USD"
    case eur = "EUR"
    case gbp = "GBP"
}

// MARK: - Models

struct User: Codable, Identifiable {
    let id: String
    var email: String
    var name: String
    var surname: String
    var salaryDay: Int
    let createdAt: Date
    var updatedAt: Date
}

struct Income: Codable, Identifiable {
    let id: String
    var amount: Double
    var type: IncomeType
    var description: String
    var currencyType: CurrencyType?
    var currencyAmount: Double?
    var currencyRate: Double?
    var goldType: GoldType?
    var goldAmount: Double?
    var goldRate: Double?
    var date: Date
    var isReceived: Bool
    var postponedToMonth: Int?
    var postponedToYear: Int?
    let createdAt: Date
    var updatedAt: Date
}

struct Debt: Codable, Identifiable {
    let id: String
    var name: String
    var type: DebtType
    var totalAmount: Double
    var remainingAmount: Double
    var installments: Int
    var paidInstallments: Int
    var monthlyPayment: Double
    var paymentDay: Int
    var description: String?
    var currencyType: CurrencyType?
    var currencyAmount: Double?
    var remainingCurrencyAmount: Double?
    var goldType: GoldType?
    var goldAmount: Double?
    var remainingGoldAmount: Double?
    var isPaid: Bool
    let createdAt: Date
    var updatedAt: Date
}

struct CreditCard: Codable, Identifiable {
    let id: String
    var name: String
    var bank: String
    var totalDebt: Double
    var remainingDebt: Double
    var installments: Int
    var paidInstallments: Int
    var monthlyPayment: Double
    var statementDay: Int
    var dueDay: Int
    var isPaid: Bool
    let createdAt: Date
    var updatedAt: Date
}

struct Payment: Codable, Identifiable {
    let id: String
    let itemId: String
    let itemType: String
    var amount: Double
    var currencyAmount: Double?
    var goldAmount: Double?
    var note: String?
    let date: Date
    let createdAt: Date
}

struct Transaction: Codable, Identifiable {
    let id: String
    var type: TransactionType
    var amount: Double
    var category: String
    var description: String?
    let date: Date
    let createdAt: Date
}

struct RecurringTransaction: Codable, Identifiable {
    let id: String
    var name: String
    var type: TransactionType
    var amount: Double
    var frequency: Frequency
    var dayOfMonth: Int?
    var isActive: Bool
    var nextExecution: Date
    let createdAt: Date
    var updatedAt: Date
}

struct GoldPrice: Codable {
    let type: GoldType
    var buyPrice: Double
    var sellPrice: Double
    var lastUpdated: Date
}

struct CurrencyRate: Codable {
    let code: String
    let name: String
    var buyRate: Double
    var sellRate: Double
    var lastUpdated: Date
}

// MARK: - API Response Models

struct AuthResponse: Codable {
    let token: String
    let refreshToken: String?
    let user: User
}

struct SyncResponse: Codable {
    let incomes: [Income]
    let debts: [Debt]
    let creditCards: [CreditCard]
    let payments: [Payment]
    let transactions: [Transaction]
    let recurring: [RecurringTransaction]
    let lastSync: Date
}

struct RatesResponse: Codable {
    let prices: [GoldPrice]?
    let rates: [CurrencyRate]?
    let source: String
    let updatedAt: Date
}


