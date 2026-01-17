package com.bts.app.data

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Income(
    val id: String,
    val amount: Double, // TL karşılığı
    val description: String,
    val type: IncomeType?,
    val month: Int, // 1-12
    val year: Int,
    val currencyCode: String? = null, // For CURRENCY type (USD, EUR, etc.)
    val currencyAmount: Double? = null, // Döviz miktarı (5 USD, 10 EUR)
    val currencyRate: Double? = null, // Alım anındaki kur (34.50 TL/USD)
    val goldType: GoldType? = null, // For GOLD type
    val goldAmount: Double? = null, // Altın miktarı (5 gram, 2 çeyrek)
    val goldRate: Double? = null, // Alım anındaki fiyat (2580 TL/gram)
    val isReceived: Boolean = false, // Gelir alındı mı?
    val postponedToMonth: Int? = null, // Ertelenen ay (null = ertelenmedi)
    val postponedToYear: Int? = null, // Ertelenen yıl
    val originalMonth: Int? = null, // Orijinal ay (ertelendiyse)
    val originalYear: Int? = null, // Orijinal yıl (ertelendiyse)
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

enum class IncomeType {
    SALARY,        // Net Gelir (Maaş)
    SIDE_INCOME,   // Yan Gelir (Altın borcu, kira, vs.)
    CURRENCY,      // Döviz Geliri
    GOLD           // Altın Geliri
}

@Parcelize
data class CreditCard(
    val id: String,
    val name: String,
    val bank: String,
    val monthlyPayment: Double,
    val totalDebt: Double,
    val installments: Int, // 1 = peşin, 2+ = taksitli
    val remainingInstallments: Int,
    val statementDay: Int, // 1-31
    val dueDay: Int, // 1-31
    val statementMonth: Int, // 1-12
    val statementYear: Int,
    val color: String = "#1976D2",
    val isPaid: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class Debt(
    val id: String,
    val name: String,
    val type: DebtType,
    val monthlyPayment: Double, // TL karşılığı
    val totalDebt: Double, // TL karşılığı
    val installments: Int, // 1 = peşin, 2+ = taksitli
    val remainingInstallments: Int,
    val paymentDay: Int, // 1-31
    val paymentMonth: Int, // 1-12
    val paymentYear: Int,
    val description: String,
    val currencyCode: String? = null, // For CURRENCY_DEBT type (USD, EUR)
    val currencyAmount: Double? = null, // Toplam döviz borcu (100 USD)
    val remainingCurrencyAmount: Double? = null, // Kalan döviz (50 USD)
    val currencyRate: Double? = null, // Borç anındaki kur (34.50 TL/USD)
    val goldType: GoldType? = null, // For GOLD_DEBT type
    val goldAmount: Double? = null, // Toplam altın borcu (10 gram)
    val remainingGoldAmount: Double? = null, // Kalan altın (5 gram)
    val goldRate: Double? = null, // Borç anındaki fiyat (2580 TL/gram)
    val isPaid: Boolean = false,
    val postponedToMonth: Int? = null, // Ertelenen ay (bu taksit için)
    val postponedToYear: Int? = null, // Ertelenen yıl
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

enum class DebtType {
    PERSONAL,      // Şahıs
    CORPORATE,     // Kurum
    CURRENCY_DEBT, // Döviz Borcu (USD, EUR borcu)
    GOLD_DEBT      // Altın Borcu (Gram, Çeyrek borcu)
}

@Parcelize
data class Payment(
    val id: String,
    val itemId: String? = null, // CreditCard or Debt ID (deprecated, kullanılmıyor artık)
    val itemType: PaymentType,
    val cardId: String? = null, // Kredi kartı ID'si
    val debtId: String? = null, // Borç ID'si
    val billId: String? = null, // Fatura ID'si
    val amount: Double, // TL karşılığı (ana tutar)
    val paidDate: Long,
    val note: String = "",
    val categoryId: String? = null, // Kategori ID'si
    val description: String = "", // Açıklama

    // Döviz/Altın ödemesi için
    val currencyCode: String? = null, // USD, EUR, GBP
    val currencyAmount: Double? = null, // Ödenen döviz miktarı
    val currencyRate: Double? = null, // Ödeme anındaki kur

    val goldType: GoldType? = null, // GRAM_24, QUARTER, etc.
    val goldAmount: Double? = null, // Ödenen altın miktarı
    val goldRate: Double? = null, // Ödeme anındaki gram fiyatı

    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

enum class PaymentType {
    CREDIT_CARD,
    DEBT,
    BILL  // Fatura ödemesi
}

// Update History for tracking changes
@Parcelize
data class UpdateHistory(
    val id: String,
    val itemId: String,
    val itemType: PaymentType,
    val fieldName: String, // "amount", "date", "installments", etc.
    val oldValue: String,
    val newValue: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val note: String = ""
) : Parcelable

// Currency Exchange Rates (for future use)
@Parcelize
data class CurrencyRate(
    val id: String,
    val code: String, // USD, EUR, GBP, etc.
    val name: String, // "Amerikan Doları", "Euro", etc.
    val buyRate: Double,
    val sellRate: Double,
    val lastUpdated: Long = System.currentTimeMillis()
) : Parcelable

enum class CurrencyType {
    USD,
    EUR,
    GBP,
    TRY
}

// Gold Prices (for future use)
@Parcelize
data class GoldPrice(
    val id: String,
    val type: GoldType,
    val buyPrice: Double, // Alış fiyatı
    val sellPrice: Double, // Satış fiyatı
    val lastUpdated: Long = System.currentTimeMillis()
) : Parcelable

enum class GoldType {
    GRAM_24,    // 24 Ayar Gram Altın (Külçe)
    GRAM_22,    // 22 Ayar Gram Altın
    GRAM_14,    // 14 Ayar Gram Altın (Bilezik)
    QUARTER,    // Çeyrek Altın
    HALF,       // Yarım Altın
    FULL,       // Tam Altın
    REPUBLIC,   // Cumhuriyet Altını
    GRAM,       // Legacy - 24 ayar olarak kabul edilecek
    SILVER_GRAM // Gümüş Gram
}

// Tekrarlayan İşlemler
@Parcelize
data class RecurringTransaction(
    val id: String,
    val name: String,
    val amount: Double,
    val type: RecurringType, // INCOME veya EXPENSE
    val categoryId: String? = null, // Kategori ID (eğer kategori işlemi ise)
    val description: String = "",
    val frequency: RecurringFrequency, // DAILY, WEEKLY, MONTHLY, YEARLY
    val startDate: Long, // Başlangıç tarihi
    val endDate: Long? = null, // Bitiş tarihi (null = süresiz)
    val dayOfMonth: Int? = null, // Ayın kaçıncı günü (1-31, sadece MONTHLY için)
    val dayOfWeek: Int? = null, // Haftanın günü (1-7, sadece WEEKLY için)
    val isActive: Boolean = true,
    val lastExecuted: Long? = null, // Son çalıştırılma tarihi
    val nextExecution: Long, // Sonraki çalıştırılma tarihi
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

enum class RecurringType {
    INCOME,
    EXPENSE
}

enum class RecurringFrequency {
    DAILY,      // Günlük
    WEEKLY,     // Haftalık
    MONTHLY,    // Aylık
    YEARLY      // Yıllık
}

// Tekrarlayan işlem ödeme kaydı (hangi ay ödendi)
@Parcelize
data class RecurringPayment(
    val id: String,
    val recurringId: String, // Hangi tekrarlayan işlem
    val month: Int, // Hangi ay (1-12)
    val year: Int, // Hangi yıl
    val amount: Double, // Ödenen tutar
    val paidAt: Long = System.currentTimeMillis()
) : Parcelable

// Tekrarlayan işlem erteleme kaydı
@Parcelize
data class RecurringPostponement(
    val id: String,
    val recurringId: String, // Hangi tekrarlayan işlem
    val fromMonth: Int, // Hangi aydan ertelendi
    val fromYear: Int,
    val toMonth: Int, // Hangi aya ertelendi
    val toYear: Int,
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

// Aylık özet
data class MonthlySummary(
    val total: Double, // Toplam
    val received: Double, // Alınan/Ödenen
    val expected: Double // Beklenen
)

// Fatura Hatırlatıcıları
@Parcelize
data class BillReminder(
    val id: String,
    val name: String, // Fatura adı (Elektrik, Su, İnternet, vb.)
    val billType: BillType? = BillType.OTHER, // Fatura kategorisi (nullable for backward compatibility)
    val amount: Double,
    val dueDay: Int, // Ayın kaçıncı günü ödenecek (1-31)
    val categoryId: String? = null, // Kategori ID
    val description: String = "",
    val isRecurring: Boolean = true, // Her ay tekrarlanıyor mu?
    val isPaid: Boolean = false, // Bu ay ödendi mi?
    val lastPaidDate: Long? = null, // Son ödeme tarihi
    val nextDueDate: Long, // Sonraki vade tarihi
    val reminderDaysBefore: Int = 3, // Kaç gün önce hatırlatılacak
    val isActive: Boolean = true,
    val currentMonth: Int = 0, // Hangi aya ait (1-12)
    val currentYear: Int = 0, // Hangi yıla ait
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

enum class BillType {
    ELECTRICITY,    // Elektrik
    WATER,          // Su
    NATURAL_GAS,    // Doğalgaz
    INTERNET,       // İnternet
    PHONE,          // Telefon
    MOBILE,         // Cep Telefonu
    RENT,           // Kira
    BUILDING_FEE,   // Aidat
    INSURANCE,      // Sigorta
    SUBSCRIPTION,   // Abonelik (Netflix, Spotify, vb.)
    OTHER           // Diğer
}

// Aylık Kayıt - Her ayın gelir/giderlerini arşivler
@Parcelize
data class MonthlyRecord(
    val id: String,
    val month: Int, // 1-12
    val year: Int,
    val totalIncome: Double, // Toplam gelir
    val totalExpense: Double, // Toplam gider
    val incomeDetails: List<MonthlyRecordItem>, // Gelir detayları
    val expenseDetails: List<MonthlyRecordItem>, // Gider detayları
    val closedAt: Long = System.currentTimeMillis(), // Kapanış tarihi
    val note: String = ""
) : Parcelable

@Parcelize
data class MonthlyRecordItem(
    val id: String,
    val description: String,
    val amount: Double, // TL tutarı
    val type: String, // "INCOME", "EXPENSE", "PAYMENT"
    val category: String? = null, // Kategori adı
    val currencyCode: String? = null, // Döviz kodu
    val currencyAmount: Double? = null, // Döviz miktarı
    val goldType: String? = null, // Altın tipi
    val goldAmount: Double? = null, // Altın miktarı
    val date: Long
) : Parcelable

