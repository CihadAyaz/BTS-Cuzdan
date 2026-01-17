package com.bts.app.data

import android.content.Context
import android.content.SharedPreferences
import com.bts.app.security.EncryptionManager
import com.bts.app.utils.ErrorHandler
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Calendar
import java.util.Date
import java.util.UUID

class DataManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences
    private val gson = Gson()

    init {
        // Migration gerekli mi kontrol et
        if (EncryptionManager.isMigrationNeeded(appContext)) {
            ErrorHandler.logInfo("DataManager", "Migration başlatılıyor...")
            EncryptionManager.migrateToEncrypted(appContext)
        }

        // Şifrelenmiş SharedPreferences kullan
        prefs = EncryptionManager.getSecurePreferences(appContext)
        ErrorHandler.logInfo("DataManager", "DataManager şifrelenmiş mod ile başlatıldı")
    }
    
    // Income Operations
    fun saveIncome(income: Income) {
        ErrorHandler.safelyStorage(appContext, "saveIncome") {
            val incomes = getAllIncomes().toMutableList()
            incomes.removeIf { it.id == income.id }
            incomes.add(income)

            val json = gson.toJson(incomes)
            prefs.edit().putString("incomes", json).apply()
        }
    }

    fun getAllIncomes(): List<Income> {
        return ErrorHandler.safelyStorage(appContext, "getAllIncomes") {
            val json = prefs.getString("incomes", null) ?: return@safelyStorage emptyList()
            val type = object : TypeToken<List<Income>>() {}.type
            gson.fromJson<List<Income>>(json, type) ?: emptyList()
        } ?: emptyList()
    }

    fun deleteIncome(id: String) {
        ErrorHandler.safelyStorage(appContext, "deleteIncome") {
            val incomes = getAllIncomes().toMutableList()
            incomes.removeIf { it.id == id }

            val json = gson.toJson(incomes)
            prefs.edit().putString("incomes", json).apply()
        }
    }
    
    // Credit Card Operations
    fun saveCreditCard(card: CreditCard) {
        ErrorHandler.safelyStorage(appContext, "saveCreditCard") {
            val cards = getAllCreditCards().toMutableList()
            cards.removeIf { it.id == card.id }
            cards.add(card)

            val json = gson.toJson(cards)
            prefs.edit().putString("credit_cards", json).apply()
        }
    }

    fun updateCreditCard(card: CreditCard) {
        saveCreditCard(card) // saveCreditCard already handles updates
    }

    fun getAllCreditCards(): List<CreditCard> {
        return ErrorHandler.safelyStorage(appContext, "getAllCreditCards") {
            val json = prefs.getString("credit_cards", null) ?: return@safelyStorage emptyList()
            val type = object : TypeToken<List<CreditCard>>() {}.type
            gson.fromJson<List<CreditCard>>(json, type) ?: emptyList()
        } ?: emptyList()
    }

    fun deleteCreditCard(id: String) {
        ErrorHandler.safelyStorage(appContext, "deleteCreditCard") {
            val cards = getAllCreditCards().toMutableList()
            cards.removeIf { it.id == id }

            val json = gson.toJson(cards)
            prefs.edit().putString("credit_cards", json).apply()
        }
    }

    // Debt Operations
    fun saveDebt(debt: Debt) {
        ErrorHandler.safelyStorage(appContext, "saveDebt") {
            val debts = getAllDebts().toMutableList()
            debts.removeIf { it.id == debt.id }
            debts.add(debt)

            val json = gson.toJson(debts)
            prefs.edit().putString("debts", json).apply()
        }
    }

    fun getAllDebts(): List<Debt> {
        return ErrorHandler.safelyStorage(appContext, "getAllDebts") {
            val json = prefs.getString("debts", null) ?: return@safelyStorage emptyList()
            val type = object : TypeToken<List<Debt>>() {}.type
            gson.fromJson<List<Debt>>(json, type) ?: emptyList()
        } ?: emptyList()
    }

    fun deleteDebt(id: String) {
        ErrorHandler.safelyStorage(appContext, "deleteDebt") {
            val debts = getAllDebts().toMutableList()
            debts.removeIf { it.id == id }

            val json = gson.toJson(debts)
            prefs.edit().putString("debts", json).apply()
        }
    }
    
    // Calculations
    fun getTotalIncome(month: Int, year: Int): Double {
        val oldIncomes = getAllIncomes()
            .filter { 
                it.month == month && it.year == year && it.isReceived &&
                (it.postponedToMonth == null || (it.postponedToMonth == month && it.postponedToYear == year))
            }
            .sumOf { it.amount }
        
        val categoryIncomes = getTransactionsByMonth(month, year)
            .filter { it.type == CategoryType.INCOME }
            .sumOf { it.amount }
        
        return oldIncomes + categoryIncomes
    }
    
    fun getNetIncome(month: Int, year: Int): Double {
        return getAllIncomes()
            .filter { it.month == month && it.year == year && it.type == IncomeType.SALARY && it.isReceived }
            .sumOf { it.amount }
    }
    
    fun getSideIncome(month: Int, year: Int): Double {
        return getAllIncomes()
            .filter { 
                it.month == month && it.year == year && it.isReceived &&
                (it.type == IncomeType.SIDE_INCOME || it.type == IncomeType.CURRENCY || it.type == IncomeType.GOLD)
            }
            .sumOf { it.amount }
    }
    
    // Mark income as received
    fun markIncomeReceived(id: String) {
        val incomes = getAllIncomes().toMutableList()
        val index = incomes.indexOfFirst { it.id == id }
        if (index != -1) {
            incomes[index] = incomes[index].copy(isReceived = true)
            val json = gson.toJson(incomes)
            prefs.edit().putString("incomes", json).apply()
        }
    }
    
    // =============================================
    // ERTELEME FONKSİYONLARI
    // =============================================
    
    // Geliri ertele
    fun postponeIncome(id: String, toMonth: Int, toYear: Int) {
        val incomes = getAllIncomes().toMutableList()
        val index = incomes.indexOfFirst { it.id == id }
        if (index != -1) {
            val income = incomes[index]
            incomes[index] = income.copy(
                originalMonth = income.originalMonth ?: income.month,
                originalYear = income.originalYear ?: income.year,
                month = toMonth,
                year = toYear,
                postponedToMonth = toMonth,
                postponedToYear = toYear
            )
            val json = gson.toJson(incomes)
            prefs.edit().putString("incomes", json).apply()
        }
    }
    
    // Borcu ertele (bu ayki taksiti)
    fun postponeDebt(id: String, toMonth: Int, toYear: Int) {
        val debts = getAllDebts().toMutableList()
        val index = debts.indexOfFirst { it.id == id }
        if (index != -1) {
            val debt = debts[index]
            debts[index] = debt.copy(
                paymentMonth = toMonth,
                paymentYear = toYear,
                postponedToMonth = toMonth,
                postponedToYear = toYear
            )
            val json = gson.toJson(debts)
            prefs.edit().putString("debts", json).apply()
        }
    }
    
    // Tekrarlayan işlemi ertele
    fun postponeRecurring(id: String, toMonth: Int, toYear: Int) {
        // Erteleme kaydı oluştur (bu ay için "ertelendi" olarak işaretle)
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        // Mevcut ay için erteleme kaydı
        val postponement = RecurringPostponement(
            id = UUID.randomUUID().toString(),
            recurringId = id,
            fromMonth = currentMonth,
            fromYear = currentYear,
            toMonth = toMonth,
            toYear = toYear,
            createdAt = System.currentTimeMillis()
        )
        
        val postponements = getRecurringPostponements().toMutableList()
        postponements.add(postponement)
        prefs.edit().putString("recurring_postponements", gson.toJson(postponements)).apply()
    }
    
    // Tekrarlayan işlem erteleme kayıtları
    fun getRecurringPostponements(): List<RecurringPostponement> {
        val json = prefs.getString("recurring_postponements", null) ?: return emptyList()
        val type = object : TypeToken<List<RecurringPostponement>>() {}.type
        return gson.fromJson(json, type)
    }
    
    // Bu ay ertelenmiş mi kontrol et
    fun isRecurringPostponedFromMonth(recurringId: String, month: Int, year: Int): Boolean {
        return getRecurringPostponements().any {
            it.recurringId == recurringId && it.fromMonth == month && it.fromYear == year
        }
    }
    
    // Bu aya ertelenmiş tekrarlayan işlemleri getir
    fun getPostponedRecurringToMonth(month: Int, year: Int): List<Pair<RecurringTransaction, RecurringPostponement>> {
        val postponements = getRecurringPostponements().filter {
            it.toMonth == month && it.toYear == year
        }
        
        return postponements.mapNotNull { postponement ->
            val recurring = getAllRecurringTransactions().find { it.id == postponement.recurringId }
            recurring?.let { Pair(it, postponement) }
        }
    }
    
    // =============================================
    // TOPLAM HESAPLAMALARI
    // =============================================
    
    // Toplam borç (tüm ödenmemiş borçların toplamı)
    fun getTotalDebtAmount(): Double {
        val cardDebt = getAllCreditCards().filter { !it.isPaid }.sumOf { card ->
            val paid = getTotalPaidAmount(card.id)
            (card.totalDebt - paid).coerceAtLeast(0.0)
        }
        
        val debtAmount = getAllDebts().filter { !it.isPaid }.sumOf { debt ->
            val paid = getTotalPaidAmount(debt.id)
            (debt.totalDebt - paid).coerceAtLeast(0.0)
        }
        
        return cardDebt + debtAmount
    }
    
    // Toplam beklenen gelir (alınmamış gelirler)
    fun getTotalExpectedIncome(): Double {
        return getAllIncomes().filter { !it.isReceived }.sumOf { it.amount }
    }
    
    // Aylık gelir özeti (belirli ay için)
    fun getMonthlyIncomeSummary(month: Int, year: Int): MonthlySummary {
        val received = getAllIncomes()
            .filter { it.month == month && it.year == year && it.isReceived }
            .sumOf { it.amount }
        
        val expected = getAllIncomes()
            .filter { it.month == month && it.year == year && !it.isReceived }
            .sumOf { it.amount }
        
        val categoryIncome = getTransactionsByMonth(month, year)
            .filter { it.type == CategoryType.INCOME }
            .sumOf { it.amount }
        
        return MonthlySummary(
            total = received + expected + categoryIncome,
            received = received + categoryIncome,
            expected = expected
        )
    }
    
    // Aylık gider özeti (belirli ay için)
    fun getMonthlyExpenseSummary(month: Int, year: Int): MonthlySummary {
        val paid = getTotalExpense(month, year)
        
        // Bekleyen ödemeler
        var expected = 0.0
        
        // Kredi kartı bekleyen
        getAllCreditCards().filter { !it.isPaid }.forEach { card ->
            val thisMonthPaid = getPaymentsForItemThisMonth(card.id, month, year)
            val totalPaid = getTotalPaidAmount(card.id)
            val remaining = card.totalDebt - totalPaid
            val monthlyDue = minOf(remaining, card.monthlyPayment)
            expected += (monthlyDue - thisMonthPaid).coerceAtLeast(0.0)
        }
        
        // Borç bekleyen
        getAllDebts().filter { !it.isPaid }.forEach { debt ->
            // Ertelenmişse bu ay beklemeye ekleme
            if (debt.postponedToMonth != null && (debt.postponedToMonth != month || debt.postponedToYear != year)) {
                return@forEach
            }
            
            val thisMonthPaid = getPaymentsForItemThisMonth(debt.id, month, year)
            val totalPaid = getTotalPaidAmount(debt.id)
            val remaining = debt.totalDebt - totalPaid
            val monthlyDue = minOf(remaining, debt.monthlyPayment)
            expected += (monthlyDue - thisMonthPaid).coerceAtLeast(0.0)
        }
        
        // Tekrarlayan giderler
        expected += getPendingRecurringExpenseTotal(month, year)
        
        return MonthlySummary(
            total = paid + expected,
            received = paid,
            expected = expected
        )
    }
    
    // Bu ay KALAN ödenmesi gereken tutar (bu ay yapılan ödemeler düşülmüş)
    fun getRemainingMonthlyPayments(): Double {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        var total = 0.0
        
        // Krediler için
        getAllCreditCards().filter { !it.isPaid }.forEach { card ->
            val totalPaid = getTotalPaidAmount(card.id)
            val remaining = card.totalDebt - totalPaid
            
            // Kalan borç aylık ödemeden azsa, sadece kalan tutarı ekle
            val monthlyDue = minOf(remaining, card.monthlyPayment)
            
            // Bu ay bu kart için yapılan ödemeleri çıkar
            val thisMonthPaid = getPaymentsForItemThisMonth(card.id, currentMonth, currentYear)
            val stillDue = (monthlyDue - thisMonthPaid).coerceAtLeast(0.0)
            
            total += stillDue
        }
        
        // Borçlar için
        getAllDebts().filter { !it.isPaid }.forEach { debt ->
            val totalPaid = getTotalPaidAmount(debt.id)
            val remaining = debt.totalDebt - totalPaid
            
            // Kalan borç aylık ödemeden azsa, sadece kalan tutarı ekle
            val monthlyDue = minOf(remaining, debt.monthlyPayment)
            
            // Bu ay bu borç için yapılan ödemeleri çıkar
            val thisMonthPaid = getPaymentsForItemThisMonth(debt.id, currentMonth, currentYear)
            val stillDue = (monthlyDue - thisMonthPaid).coerceAtLeast(0.0)
            
            total += stillDue
        }
        
        return total
    }
    
    // Belirli bir item için bu ay yapılan ödemelerin toplamı
    fun getPaymentsForItemThisMonth(itemId: String, month: Int, year: Int): Double {
        val calendar = Calendar.getInstance()
        return getAllPayments()
            .filter { payment ->
                if (payment.itemId != itemId) return@filter false
                calendar.time = Date(payment.paidDate)
                calendar.get(Calendar.MONTH) + 1 == month && calendar.get(Calendar.YEAR) == year
            }
            .sumOf { it.amount }
    }
    
    // Planlanan aylık ödeme (sadece görünüm için - eski hesap)
    fun getPlannedMonthlyPayment(): Double {
        val cardExpense = getAllCreditCards().filter { !it.isPaid }.sumOf { it.monthlyPayment }
        val debtExpense = getAllDebts().filter { !it.isPaid }.sumOf { it.monthlyPayment }
        return cardExpense + debtExpense
    }
    
    // Gerçek gider: Bu ay yapılan tüm ödemeler
    fun getTotalExpense(month: Int, year: Int): Double {
        val calendar = Calendar.getInstance()
        
        // Eski ödeme sistemi (Payment model - borç/kredi kartı ödemeleri)
        val oldPayments = getAllPayments().filter { payment ->
            calendar.time = Date(payment.paidDate)
            calendar.get(Calendar.MONTH) + 1 == month && calendar.get(Calendar.YEAR) == year
        }.sumOf { it.amount }
        
        // Yeni kategori sistemi (Transaction model - EXPENSE type)
        val categoryExpenses = getTransactionsByMonth(month, year)
            .filter { it.type == CategoryType.EXPENSE }
            .sumOf { it.amount }
        
        return oldPayments + categoryExpenses
    }
    
    // Bakiye: Gelir - Gider (gerçek para)
    fun getTotalBalance(month: Int, year: Int): Double {
        val income = getTotalIncome(month, year) // Alınan gelirler
        val expense = getTotalExpense(month, year) // Yapılan ödemeler
        return income - expense
    }
    
    // Payment Operations
    fun savePayment(payment: Payment) {
        val payments = getAllPayments().toMutableList()
        payments.add(payment)
        
        val json = gson.toJson(payments)
        prefs.edit().putString("payments", json).apply()
    }
    
    fun getAllPayments(): List<Payment> {
        val json = prefs.getString("payments", null) ?: return emptyList()
        val type = object : TypeToken<List<Payment>>() {}.type
        return gson.fromJson(json, type)
    }
    
    fun getPaymentsForItem(itemId: String): List<Payment> {
        return getAllPayments().filter { it.itemId == itemId }
    }
    
    fun getTotalPaidAmount(itemId: String): Double {
        return getPaymentsForItem(itemId).sumOf { it.amount }
    }
    
    fun deletePayment(paymentId: String) {
        val payments = getAllPayments().toMutableList()
        payments.removeIf { it.id == paymentId }
        
        val json = gson.toJson(payments)
        prefs.edit().putString("payments", json).apply()
    }
    
    // Mark as paid
    fun markCreditCardPaid(id: String) {
        val cards = getAllCreditCards().toMutableList()
        val index = cards.indexOfFirst { it.id == id }
        if (index != -1) {
            cards[index] = cards[index].copy(isPaid = true, remainingInstallments = 0)
            val json = gson.toJson(cards)
            prefs.edit().putString("credit_cards", json).apply()
        }
    }
    
    fun markDebtPaid(id: String) {
        val debts = getAllDebts().toMutableList()
        val index = debts.indexOfFirst { it.id == id }
        if (index != -1) {
            debts[index] = debts[index].copy(isPaid = true, remainingInstallments = 0)
            val json = gson.toJson(debts)
            prefs.edit().putString("debts", json).apply()
        }
    }
    
    fun updateCreditCardInstallments(id: String, remaining: Int) {
        val cards = getAllCreditCards().toMutableList()
        val index = cards.indexOfFirst { it.id == id }
        if (index != -1) {
            val isPaid = remaining <= 0
            cards[index] = cards[index].copy(
                remainingInstallments = remaining,
                isPaid = isPaid
            )
            val json = gson.toJson(cards)
            prefs.edit().putString("credit_cards", json).apply()
        }
    }
    
    fun updateDebtInstallments(id: String, remaining: Int) {
        val debts = getAllDebts().toMutableList()
        val index = debts.indexOfFirst { it.id == id }
        if (index != -1) {
            val isPaid = remaining <= 0
            debts[index] = debts[index].copy(
                remainingInstallments = remaining,
                isPaid = isPaid
            )
            val json = gson.toJson(debts)
            prefs.edit().putString("debts", json).apply()
        }
    }
    
    // Altın borcunda kendi cinsinden ödeme yapıldığında kalan miktarı güncelle
    fun updateDebtRemainingGold(id: String, paidGoldAmount: Double) {
        val debts = getAllDebts().toMutableList()
        val index = debts.indexOfFirst { it.id == id }
        if (index != -1) {
            val debt = debts[index]
            val currentRemaining = debt.remainingGoldAmount ?: debt.goldAmount ?: 0.0
            val newRemaining = (currentRemaining - paidGoldAmount).coerceAtLeast(0.0)
            val isPaid = newRemaining <= 0.001 // Küçük hassasiyet farkları için
            
            debts[index] = debt.copy(
                remainingGoldAmount = newRemaining,
                isPaid = isPaid
            )
            val json = gson.toJson(debts)
            prefs.edit().putString("debts", json).apply()
        }
    }
    
    // Döviz borcunda kendi cinsinden ödeme yapıldığında kalan miktarı güncelle
    fun updateDebtRemainingCurrency(id: String, paidCurrencyAmount: Double) {
        val debts = getAllDebts().toMutableList()
        val index = debts.indexOfFirst { it.id == id }
        if (index != -1) {
            val debt = debts[index]
            val currentRemaining = debt.remainingCurrencyAmount ?: debt.currencyAmount ?: 0.0
            val newRemaining = (currentRemaining - paidCurrencyAmount).coerceAtLeast(0.0)
            val isPaid = newRemaining <= 0.001 // Küçük hassasiyet farkları için
            
            debts[index] = debt.copy(
                remainingCurrencyAmount = newRemaining,
                isPaid = isPaid
            )
            val json = gson.toJson(debts)
            prefs.edit().putString("debts", json).apply()
        }
    }
    
    // Altın/döviz borcunun kalan miktarını getir
    fun getRemainingGoldAmount(debtId: String): Double {
        val debt = getAllDebts().find { it.id == debtId } ?: return 0.0
        return debt.remainingGoldAmount ?: debt.goldAmount ?: 0.0
    }
    
    fun getRemainingCurrencyAmount(debtId: String): Double {
        val debt = getAllDebts().find { it.id == debtId } ?: return 0.0
        return debt.remainingCurrencyAmount ?: debt.currencyAmount ?: 0.0
    }
    
    // TL bazında kalan borç kontrolü - 0 veya altındaysa isPaid yap
    fun checkAndMarkDebtPaidIfComplete(debtId: String) {
        val debt = getAllDebts().find { it.id == debtId } ?: return
        
        val shouldBePaid = when (debt.type) {
            DebtType.GOLD_DEBT -> {
                val remaining = debt.remainingGoldAmount ?: debt.goldAmount ?: 0.0
                remaining <= 0.001
            }
            DebtType.CURRENCY_DEBT -> {
                val remaining = debt.remainingCurrencyAmount ?: debt.currencyAmount ?: 0.0
                remaining <= 0.001
            }
            else -> {
                val totalPaid = getTotalPaidAmount(debtId)
                totalPaid >= debt.totalDebt
            }
        }
        
        if (shouldBePaid && !debt.isPaid) {
            markDebtPaid(debtId)
        }
    }
    
    // Kredi kartı için de aynı kontrol
    fun checkAndMarkCardPaidIfComplete(cardId: String) {
        val card = getAllCreditCards().find { it.id == cardId } ?: return
        val totalPaid = getTotalPaidAmount(cardId)
        
        if (totalPaid >= card.totalDebt && !card.isPaid) {
            markCreditCardPaid(cardId)
        }
    }
    
    // Reactivate Operations
    fun reactivateCreditCard(id: String) {
        val cards = getAllCreditCards().toMutableList()
        val index = cards.indexOfFirst { it.id == id }
        if (index != -1) {
            cards[index] = cards[index].copy(isPaid = false)
            val json = gson.toJson(cards)
            prefs.edit().putString("credit_cards", json).apply()
        }
    }
    
    fun reactivateDebt(id: String) {
        val debts = getAllDebts().toMutableList()
        val index = debts.indexOfFirst { it.id == id }
        if (index != -1) {
            debts[index] = debts[index].copy(isPaid = false)
            val json = gson.toJson(debts)
            prefs.edit().putString("debts", json).apply()
        }
    }
    
    // Update History Operations
    fun saveUpdateHistory(history: UpdateHistory) {
        val histories = getAllUpdateHistories().toMutableList()
        histories.add(history)
        
        val json = gson.toJson(histories)
        prefs.edit().putString("update_histories", json).apply()
    }
    
    fun getAllUpdateHistories(): List<UpdateHistory> {
        val json = prefs.getString("update_histories", null) ?: return emptyList()
        val type = object : TypeToken<List<UpdateHistory>>() {}.type
        return gson.fromJson(json, type)
    }
    
    fun getHistoriesForItem(itemId: String): List<UpdateHistory> {
        return getAllUpdateHistories().filter { it.itemId == itemId }
    }
    
    // Currency Operations (for future use)
    fun saveCurrencyRate(rate: CurrencyRate) {
        val rates = getAllCurrencyRates().toMutableList()
        rates.removeIf { it.code == rate.code }
        rates.add(rate)
        
        val json = gson.toJson(rates)
        prefs.edit().putString("currency_rates", json).apply()
    }
    
    fun getAllCurrencyRates(): List<CurrencyRate> {
        val json = prefs.getString("currency_rates", null) ?: return emptyList()
        val type = object : TypeToken<List<CurrencyRate>>() {}.type
        return gson.fromJson(json, type)
    }
    
    // Gold Operations (for future use)
    fun saveGoldPrice(gold: GoldPrice) {
        val golds = getAllGoldPrices().toMutableList()
        golds.removeIf { it.type == gold.type }
        golds.add(gold)
        
        val json = gson.toJson(golds)
        prefs.edit().putString("gold_prices", json).apply()
    }
    
    fun getAllGoldPrices(): List<GoldPrice> {
        val json = prefs.getString("gold_prices", null) ?: return emptyList()
        val type = object : TypeToken<List<GoldPrice>>() {}.type
        return gson.fromJson(json, type)
    }
    
    // Calculate remaining debt amount
    fun getRemainingDebtAmount(totalDebt: Double, paidAmount: Double): Double {
        return (totalDebt - paidAmount).coerceAtLeast(0.0)
    }
    
    // ========== CATEGORY OPERATIONS ==========
    
    fun initializeDefaultCategories() {
        if (getAllCategories().isEmpty()) {
            val allCategories = DefaultCategories.getExpenseCategories() + DefaultCategories.getIncomeCategories()
            allCategories.forEach { saveCategory(it) }
        }
    }
    
    fun saveCategory(category: Category) {
        val categories = getAllCategories().toMutableList()
        categories.removeIf { it.id == category.id }
        categories.add(category)
        
        val json = gson.toJson(categories)
        prefs.edit().putString("categories", json).apply()
    }
    
    fun getAllCategories(): List<Category> {
        val json = prefs.getString("categories", null) ?: return emptyList()
        val type = object : TypeToken<List<Category>>() {}.type
        return gson.fromJson(json, type)
    }
    
    fun getCategoriesByType(type: CategoryType): List<Category> {
        return getAllCategories().filter { it.type == type }.sortedBy { it.order }
    }
    
    fun deleteCategory(id: String) {
        val categories = getAllCategories().toMutableList()
        categories.removeIf { it.id == id }
        
        val json = gson.toJson(categories)
        prefs.edit().putString("categories", json).apply()
    }
    
    // ========== TRANSACTION OPERATIONS ==========
    
    fun saveTransaction(transaction: Transaction) {
        ErrorHandler.safelyStorage(appContext, "saveTransaction") {
            val transactions = getAllTransactions().toMutableList()
            transactions.removeIf { it.id == transaction.id }
            transactions.add(transaction)

            val json = gson.toJson(transactions)
            prefs.edit().putString("transactions", json).apply()
        }
    }

    fun getAllTransactions(): List<Transaction> {
        return ErrorHandler.safelyStorage(appContext, "getAllTransactions") {
            val json = prefs.getString("transactions", null) ?: return@safelyStorage emptyList()
            val type = object : TypeToken<List<Transaction>>() {}.type
            gson.fromJson<List<Transaction>>(json, type) ?: emptyList()
        } ?: emptyList()
    }
    
    fun getTransactionsByCategory(categoryId: String): List<Transaction> {
        return getAllTransactions().filter { it.categoryId == categoryId }
    }
    
    fun getTransactionsByMonth(month: Int, year: Int): List<Transaction> {
        val calendar = Calendar.getInstance()
        return getAllTransactions().filter { transaction ->
            calendar.timeInMillis = transaction.date
            calendar.get(Calendar.MONTH) + 1 == month && calendar.get(Calendar.YEAR) == year
        }
    }
    
    fun deleteTransaction(id: String) {
        val transactions = getAllTransactions().toMutableList()
        transactions.removeIf { it.id == id }
        
        val json = gson.toJson(transactions)
        prefs.edit().putString("transactions", json).apply()
    }
    
    // ========== BUDGET OPERATIONS ==========
    
    fun saveBudget(budget: Budget) {
        val budgets = getAllBudgets().toMutableList()
        budgets.removeIf { it.id == budget.id }
        budgets.add(budget)
        
        val json = gson.toJson(budgets)
        prefs.edit().putString("budgets", json).apply()
    }
    
    fun getAllBudgets(): List<Budget> {
        val json = prefs.getString("budgets", null) ?: return emptyList()
        val type = object : TypeToken<List<Budget>>() {}.type
        return gson.fromJson(json, type)
    }
    
    fun getBudgetForCategory(categoryId: String, month: Int, year: Int): Budget? {
        return getAllBudgets().find { 
            it.categoryId == categoryId && it.month == month && it.year == year 
        }
    }
    
    fun updateBudgetSpent(categoryId: String, month: Int, year: Int) {
        val budget = getBudgetForCategory(categoryId, month, year) ?: return
        
        val transactions = getTransactionsByMonth(month, year)
        val spent = transactions.filter { it.categoryId == categoryId && it.type == CategoryType.EXPENSE }
            .sumOf { it.amount }
        
        val updatedBudget = budget.copy(spent = spent)
        saveBudget(updatedBudget)
    }
    
    fun deleteBudget(id: String) {
        val budgets = getAllBudgets().toMutableList()
        budgets.removeIf { it.id == id }
        
        val json = gson.toJson(budgets)
        prefs.edit().putString("budgets", json).apply()
    }
    
    // ========== ACCOUNT OPERATIONS ==========
    
    fun saveAccount(account: Account) {
        val accounts = getAllAccounts().toMutableList()
        accounts.removeIf { it.id == account.id }
        accounts.add(account)
        
        val json = gson.toJson(accounts)
        prefs.edit().putString("accounts", json).apply()
    }
    
    fun getAllAccounts(): List<Account> {
        val json = prefs.getString("accounts", null) ?: return emptyList()
        val type = object : TypeToken<List<Account>>() {}.type
        return gson.fromJson(json, type)
    }
    
    fun getDefaultAccount(): Account? {
        return getAllAccounts().find { it.isDefault }
    }
    
    fun updateAccountBalance(accountId: String, newBalance: Double) {
        val accounts = getAllAccounts().toMutableList()
        val index = accounts.indexOfFirst { it.id == accountId }
        if (index != -1) {
            accounts[index] = accounts[index].copy(balance = newBalance)
            val json = gson.toJson(accounts)
            prefs.edit().putString("accounts", json).apply()
        }
    }
    
    fun deleteAccount(id: String) {
        val accounts = getAllAccounts().toMutableList()
        accounts.removeIf { it.id == id }
        
        val json = gson.toJson(accounts)
        prefs.edit().putString("accounts", json).apply()
    }
    
    // Recurring Transaction Operations
    fun saveRecurringTransaction(recurring: RecurringTransaction) {
        val recurrings = getAllRecurringTransactions().toMutableList()
        recurrings.removeIf { it.id == recurring.id }
        recurrings.add(recurring)
        
        val json = gson.toJson(recurrings)
        prefs.edit().putString("recurring_transactions", json).apply()
    }
    
    fun getAllRecurringTransactions(): List<RecurringTransaction> {
        val json = prefs.getString("recurring_transactions", null) ?: return emptyList()
        val type = object : TypeToken<List<RecurringTransaction>>() {}.type
        return gson.fromJson(json, type)
    }
    
    fun getActiveRecurringTransactions(): List<RecurringTransaction> {
        return getAllRecurringTransactions().filter { it.isActive }
    }
    
    fun deleteRecurringTransaction(id: String) {
        val recurrings = getAllRecurringTransactions().toMutableList()
        recurrings.removeIf { it.id == id }
        
        val json = gson.toJson(recurrings)
        prefs.edit().putString("recurring_transactions", json).apply()
    }
    
    // Bu ayki bekleyen tekrarlayan işlemleri getir (ödenmemiş olanlar)
    fun getPendingRecurringForMonth(month: Int, year: Int): List<RecurringTransaction> {
        val calendar = Calendar.getInstance()
        
        return getActiveRecurringTransactions().filter { recurring ->
            if (isRecurringPostponedFromMonth(recurring.id, month, year)) {
                return@filter false
            }
            
            if (recurring.frequency == RecurringFrequency.MONTHLY) {
                !isRecurringPaidForMonth(recurring.id, month, year)
            } else {
                calendar.time = Date(recurring.nextExecution)
                val execMonth = calendar.get(Calendar.MONTH) + 1
                val execYear = calendar.get(Calendar.YEAR)
                execMonth == month && execYear == year && !isRecurringPaidForMonth(recurring.id, month, year)
            }
        }.plus(getPostponedRecurringToMonth(month, year).map { it.first })
    }
    
    // Bu ayki TÜM tekrarlayan işlemleri getir (ödenen + ödenmeyen)
    fun getAllRecurringForMonth(month: Int, year: Int): List<Pair<RecurringTransaction, Boolean>> {
        return getActiveRecurringTransactions().mapNotNull { recurring ->
            if (recurring.frequency == RecurringFrequency.MONTHLY) {
                Pair(recurring, isRecurringPaidForMonth(recurring.id, month, year))
            } else {
                val calendar = Calendar.getInstance()
                calendar.time = Date(recurring.nextExecution)
                val execMonth = calendar.get(Calendar.MONTH) + 1
                val execYear = calendar.get(Calendar.YEAR)
                if (execMonth == month && execYear == year) {
                    Pair(recurring, isRecurringPaidForMonth(recurring.id, month, year))
                } else null
            }
        }
    }
    
    // Bu ay ödendi mi kontrol et
    fun isRecurringPaidForMonth(recurringId: String, month: Int, year: Int): Boolean {
        val payments = getRecurringPayments()
        return payments.any { 
            it.recurringId == recurringId && it.month == month && it.year == year 
        }
    }
    
    // Tekrarlayan ödeme kayıtları
    private fun getRecurringPayments(): List<RecurringPayment> {
        val json = prefs.getString("recurring_payments", null) ?: return emptyList()
        val type = object : TypeToken<List<RecurringPayment>>() {}.type
        return gson.fromJson(json, type)
    }
    
    private fun saveRecurringPayments(payments: List<RecurringPayment>) {
        val json = gson.toJson(payments)
        prefs.edit().putString("recurring_payments", json).apply()
    }
    
    // Tekrarlayan işlemi ödendi olarak işaretle
    fun markRecurringPaidForMonth(recurringId: String, month: Int, year: Int): Boolean {
        val recurring = getAllRecurringTransactions().find { it.id == recurringId } ?: return false
        
        // Zaten ödendiyse çık
        if (isRecurringPaidForMonth(recurringId, month, year)) return false
        
        // Ödeme kaydı oluştur
        val payment = RecurringPayment(
            id = UUID.randomUUID().toString(),
            recurringId = recurringId,
            month = month,
            year = year,
            amount = recurring.amount,
            paidAt = System.currentTimeMillis()
        )
        
        val payments = getRecurringPayments().toMutableList()
        payments.add(payment)
        saveRecurringPayments(payments)
        
        // Transaction olarak da kaydet (gider/gelir istatistiklerine yansısın)
        val transaction = Transaction(
            id = UUID.randomUUID().toString(),
            categoryId = recurring.categoryId ?: "",
            amount = recurring.amount,
            type = if (recurring.type == RecurringType.EXPENSE) CategoryType.EXPENSE else CategoryType.INCOME,
            description = "${recurring.name} (Tekrarlayan)",
            date = System.currentTimeMillis(),
            accountId = null
        )
        saveTransaction(transaction)
        
        return true
    }
    
    // Tekrarlayan işlem ödemesini geri al
    fun unmarkRecurringPaidForMonth(recurringId: String, month: Int, year: Int): Boolean {
        val payments = getRecurringPayments().toMutableList()
        val removed = payments.removeIf { 
            it.recurringId == recurringId && it.month == month && it.year == year 
        }
        if (removed) {
            saveRecurringPayments(payments)
        }
        return removed
    }
    
    // Bu ayki tekrarlayan giderlerin toplamı (ödenmemiş)
    fun getPendingRecurringExpenseTotal(month: Int, year: Int): Double {
        return getPendingRecurringForMonth(month, year)
            .filter { it.type == RecurringType.EXPENSE }
            .sumOf { it.amount }
    }
    
    // Bu ayki tekrarlayan gelirlerin toplamı (ödenmemiş)
    fun getPendingRecurringIncomeTotal(month: Int, year: Int): Double {
        return getPendingRecurringForMonth(month, year)
            .filter { it.type == RecurringType.INCOME }
            .sumOf { it.amount }
    }
    
    // Bill Reminder Operations
    fun saveBillReminder(bill: BillReminder) {
        val bills = getAllBillReminders().toMutableList()
        bills.removeIf { it.id == bill.id }
        bills.add(bill)
        
        val json = gson.toJson(bills)
        prefs.edit().putString("bill_reminders", json).apply()
    }
    
    fun getAllBillReminders(): List<BillReminder> {
        val json = prefs.getString("bill_reminders", null) ?: return emptyList()
        val type = object : TypeToken<List<BillReminder>>() {}.type
        return gson.fromJson(json, type)
    }
    
    fun getActiveBillReminders(): List<BillReminder> {
        return getAllBillReminders().filter { it.isActive }
    }
    
    fun getUpcomingBills(days: Int = 7): List<BillReminder> {
        val now = System.currentTimeMillis()
        val future = now + (days * 24 * 60 * 60 * 1000L)
        return getActiveBillReminders().filter { 
            !it.isPaid && it.nextDueDate >= now && it.nextDueDate <= future 
        }
    }
    
    fun markBillPaid(id: String) {
        val bills = getAllBillReminders().toMutableList()
        val index = bills.indexOfFirst { it.id == id }
        if (index != -1) {
            val bill = bills[index]
            val calendar = Calendar.getInstance()
            calendar.time = Date(bill.nextDueDate)
            calendar.add(Calendar.MONTH, 1)
            
            bills[index] = bill.copy(
                isPaid = true,
                lastPaidDate = System.currentTimeMillis(),
                nextDueDate = calendar.timeInMillis
            )
            
            val json = gson.toJson(bills)
            prefs.edit().putString("bill_reminders", json).apply()
        }
    }
    
    fun deleteBillReminder(id: String) {
        val bills = getAllBillReminders().toMutableList()
        bills.removeIf { it.id == id }
        
        val json = gson.toJson(bills)
        prefs.edit().putString("bill_reminders", json).apply()
    }
    
    // Search & Filter Operations
    fun searchTransactions(query: String, type: CategoryType? = null): List<Transaction> {
        val allTransactions = getAllTransactions()
        val lowerQuery = query.lowercase()
        
        return allTransactions.filter { transaction ->
            val matchesQuery = transaction.description.lowercase().contains(lowerQuery) ||
                    String.format("%,.0f", transaction.amount).contains(query)
            
            val matchesType = type == null || transaction.type == type
            
            matchesQuery && matchesType
        }
    }
    
    fun filterTransactionsByDateRange(startDate: Long, endDate: Long, type: CategoryType? = null): List<Transaction> {
        val allTransactions = getAllTransactions()
        
        return allTransactions.filter { transaction ->
            val inRange = transaction.date >= startDate && transaction.date <= endDate
            val matchesType = type == null || transaction.type == type
            inRange && matchesType
        }
    }
    
    fun filterTransactionsByAmountRange(minAmount: Double, maxAmount: Double, type: CategoryType? = null): List<Transaction> {
        val allTransactions = getAllTransactions()
        
        return allTransactions.filter { transaction ->
            val inRange = transaction.amount >= minAmount && transaction.amount <= maxAmount
            val matchesType = type == null || transaction.type == type
            inRange && matchesType
        }
    }
    
    fun filterTransactionsByCategory(categoryId: String, type: CategoryType? = null): List<Transaction> {
        val allTransactions = getAllTransactions()
        
        return allTransactions.filter { transaction ->
            val matchesCategory = transaction.categoryId == categoryId
            val matchesType = type == null || transaction.type == type
            matchesCategory && matchesType
        }
    }
    
    // Statistics & Insights
    fun getAverageMonthlyExpense(months: Int = 6): Double {
        val calendar = Calendar.getInstance()
        val now = System.currentTimeMillis()
        var total = 0.0
        var count = 0
        
        for (i in 0 until months) {
            calendar.timeInMillis = now
            calendar.add(Calendar.MONTH, -i)
            val month = calendar.get(Calendar.MONTH) + 1
            val year = calendar.get(Calendar.YEAR)
            
            val expense = getTotalExpense(month, year)
            total += expense
            count++
        }
        
        return if (count > 0) total / count else 0.0
    }
    
    fun getAverageMonthlyIncome(months: Int = 6): Double {
        val calendar = Calendar.getInstance()
        val now = System.currentTimeMillis()
        var total = 0.0
        var count = 0
        
        for (i in 0 until months) {
            calendar.timeInMillis = now
            calendar.add(Calendar.MONTH, -i)
            val month = calendar.get(Calendar.MONTH) + 1
            val year = calendar.get(Calendar.YEAR)
            
            val income = getTotalIncome(month, year)
            total += income
            count++
        }
        
        return if (count > 0) total / count else 0.0
    }
    
    fun getTopSpendingCategories(month: Int, year: Int, limit: Int = 5): List<Pair<Category, Double>> {
        val transactions = getTransactionsByMonth(month, year)
            .filter { it.type == CategoryType.EXPENSE }
        
        val categorySpending = transactions.groupBy { it.categoryId }
            .mapValues { (_, trans) -> trans.sumOf { it.amount } }
        
        return categorySpending.mapNotNull { (categoryId, amount) ->
            val category = getAllCategories().find { it.id == categoryId }
            category?.let { Pair(it, amount) }
        }.sortedByDescending { it.second }.take(limit)
    }
    
    fun getProjectedMonthEndBalance(): Double {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        val currentBalance = getTotalBalance(currentMonth, currentYear)
        val averageExpense = getAverageMonthlyExpense(6)
        val remainingDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH) - calendar.get(Calendar.DAY_OF_MONTH)
        val totalDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        
        // Günlük ortalama harcama
        val dailyAverage = averageExpense / totalDays
        val projectedRemainingExpense = dailyAverage * remainingDays
        
        return currentBalance - projectedRemainingExpense
    }
    
    // =============================================
    // Monthly Record Operations (Aylık Kayıt)
    // =============================================
    
    // Aylık kaydı kaydet
    fun saveMonthlyRecord(record: MonthlyRecord) {
        val records = getAllMonthlyRecords().toMutableList()
        // Aynı ay/yıl varsa güncelle
        records.removeIf { it.month == record.month && it.year == record.year }
        records.add(record)
        
        val json = gson.toJson(records)
        prefs.edit().putString("monthly_records", json).apply()
    }
    
    // Tüm aylık kayıtları getir
    fun getAllMonthlyRecords(): List<MonthlyRecord> {
        val json = prefs.getString("monthly_records", null) ?: return emptyList()
        val type = object : TypeToken<List<MonthlyRecord>>() {}.type
        return gson.fromJson(json, type)
    }
    
    // Belirli ay/yıl için kayıt getir
    fun getMonthlyRecord(month: Int, year: Int): MonthlyRecord? {
        return getAllMonthlyRecords().find { it.month == month && it.year == year }
    }
    
    // Aylık kaydı sil
    fun deleteMonthlyRecord(month: Int, year: Int) {
        val records = getAllMonthlyRecords().toMutableList()
        records.removeIf { it.month == month && it.year == year }
        
        val json = gson.toJson(records)
        prefs.edit().putString("monthly_records", json).apply()
    }
    
    // Mevcut ayın tüm giderlerini detaylı getir (Payment + Transaction)
    fun getCurrentMonthExpenseDetails(): List<MonthlyRecordItem> {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        return getMonthExpenseDetails(currentMonth, currentYear)
    }
    
    // Belirli ayın tüm giderlerini detaylı getir
    fun getMonthExpenseDetails(month: Int, year: Int): List<MonthlyRecordItem> {
        val calendar = Calendar.getInstance()
        val items = mutableListOf<MonthlyRecordItem>()
        
        // 1. Borç/Kredi kartı ödemeleri (Payment model)
        getAllPayments().forEach { payment ->
            calendar.time = Date(payment.paidDate)
            val paymentMonth = calendar.get(Calendar.MONTH) + 1
            val paymentYear = calendar.get(Calendar.YEAR)
            
            if (paymentMonth == month && paymentYear == year) {
                // İlgili borç veya kartı bul
                val itemName = when (payment.itemType) {
                    PaymentType.CREDIT_CARD -> {
                        getAllCreditCards().find { it.id == payment.itemId }?.name ?: "Kredi Kartı"
                    }
                    PaymentType.DEBT -> {
                        val debt = getAllDebts().find { it.id == payment.itemId }
                        debt?.name ?: "Borç"
                    }
                    PaymentType.BILL -> {
                        val bill = getAllBillReminders().find { it.id == payment.billId }
                        bill?.name ?: "Fatura"
                    }
                }
                
                items.add(MonthlyRecordItem(
                    id = payment.id,
                    description = itemName + if (payment.note.isNotBlank()) " - ${payment.note}" else "",
                    amount = payment.amount,
                    type = "PAYMENT",
                    category = when (payment.itemType) {
                        PaymentType.CREDIT_CARD -> "💳 Kredi Kartı"
                        PaymentType.DEBT -> "📋 Borç Ödemesi"
                        PaymentType.BILL -> "🧾 Fatura Ödemesi"
                    },
                    currencyCode = payment.currencyCode,
                    currencyAmount = payment.currencyAmount,
                    goldType = payment.goldType?.name,
                    goldAmount = payment.goldAmount,
                    date = payment.paidDate
                ))
            }
        }
        
        // 2. Kategori giderleri (Transaction model - EXPENSE type)
        getTransactionsByMonth(month, year)
            .filter { it.type == CategoryType.EXPENSE }
            .forEach { transaction ->
                val category = getAllCategories().find { it.id == transaction.categoryId }
                items.add(MonthlyRecordItem(
                    id = transaction.id,
                    description = transaction.description,
                    amount = transaction.amount,
                    type = "EXPENSE",
                    category = category?.name ?: "Gider",
                    currencyCode = null,
                    currencyAmount = null,
                    goldType = null,
                    goldAmount = null,
                    date = transaction.date
                ))
            }
        
        return items.sortedByDescending { it.date }
    }
    
    // Mevcut ayın tüm gelirlerini detaylı getir
    fun getCurrentMonthIncomeDetails(): List<MonthlyRecordItem> {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        return getMonthIncomeDetails(currentMonth, currentYear)
    }
    
    // Belirli ayın tüm gelirlerini detaylı getir
    fun getMonthIncomeDetails(month: Int, year: Int): List<MonthlyRecordItem> {
        val items = mutableListOf<MonthlyRecordItem>()
        
        // 1. Eski gelir sistemi (Income model)
        getAllIncomes()
            .filter { it.month == month && it.year == year }
            .forEach { income ->
                items.add(MonthlyRecordItem(
                    id = income.id,
                    description = income.description,
                    amount = income.amount,
                    type = "INCOME",
                    category = when (income.type) {
                        IncomeType.SALARY -> "💰 Maaş"
                        IncomeType.SIDE_INCOME -> "💵 Yan Gelir"
                        IncomeType.CURRENCY -> "💱 Döviz Geliri"
                        IncomeType.GOLD -> "🥇 Altın Geliri"
                        else -> "Gelir"
                    },
                    currencyCode = income.currencyCode,
                    currencyAmount = income.currencyAmount,
                    goldType = income.goldType?.name,
                    goldAmount = income.goldAmount,
                    date = income.createdAt
                ))
            }
        
        // 2. Kategori gelirleri (Transaction model - INCOME type)
        getTransactionsByMonth(month, year)
            .filter { it.type == CategoryType.INCOME }
            .forEach { transaction ->
                val category = getAllCategories().find { it.id == transaction.categoryId }
                items.add(MonthlyRecordItem(
                    id = transaction.id,
                    description = transaction.description,
                    amount = transaction.amount,
                    type = "INCOME",
                    category = category?.name ?: "Gelir",
                    currencyCode = null,
                    currencyAmount = null,
                    goldType = null,
                    goldAmount = null,
                    date = transaction.date
                ))
            }
        
        return items.sortedByDescending { it.date }
    }
    
    // Ayı kapat ve arşivle
    fun closeMonth(month: Int, year: Int, note: String = ""): MonthlyRecord {
        val incomeDetails = getMonthIncomeDetails(month, year)
        val expenseDetails = getMonthExpenseDetails(month, year)
        
        val record = MonthlyRecord(
            id = "${month}_${year}_${System.currentTimeMillis()}",
            month = month,
            year = year,
            totalIncome = incomeDetails.sumOf { it.amount },
            totalExpense = expenseDetails.sumOf { it.amount },
            incomeDetails = incomeDetails,
            expenseDetails = expenseDetails,
            closedAt = System.currentTimeMillis(),
            note = note
        )
        
        saveMonthlyRecord(record)
        return record
    }
    
    // Mevcut ayı sıfırla (verileri temizle ama arşive al)
    fun resetCurrentMonth(archiveFirst: Boolean = true): Boolean {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        // Önce arşivle
        if (archiveFirst) {
            closeMonth(currentMonth, currentYear, "Ay sonu sıfırlaması")
        }
        
        // Bu ayki verileri temizle
        // 1. Bu ayki ödemeleri temizle
        val payments = getAllPayments().toMutableList()
        payments.removeIf { payment ->
            calendar.time = Date(payment.paidDate)
            calendar.get(Calendar.MONTH) + 1 == currentMonth && calendar.get(Calendar.YEAR) == currentYear
        }
        prefs.edit().putString("payments", gson.toJson(payments)).apply()
        
        // 2. Bu ayki kategori işlemlerini temizle
        val transactions = getAllTransactions().toMutableList()
        transactions.removeIf { transaction ->
            calendar.time = Date(transaction.date)
            calendar.get(Calendar.MONTH) + 1 == currentMonth && calendar.get(Calendar.YEAR) == currentYear
        }
        prefs.edit().putString("transactions", gson.toJson(transactions)).apply()
        
        // 3. Bu ayki gelirleri temizle
        val incomes = getAllIncomes().toMutableList()
        incomes.removeIf { it.month == currentMonth && it.year == currentYear }
        prefs.edit().putString("incomes", gson.toJson(incomes)).apply()
        
        return true
    }
    
    // Geçmiş ayları listele (arşivlenmiş)
    fun getArchivedMonths(): List<Pair<Int, Int>> {
        return getAllMonthlyRecords()
            .map { Pair(it.month, it.year) }
            .sortedByDescending { it.second * 12 + it.first }
    }
    
    // Maaş günü işlemleri
    fun getSalaryDay(): Int {
        return prefs.getInt("salary_day", 1)
    }
    
    fun setSalaryDay(day: Int) {
        prefs.edit().putInt("salary_day", day).apply()
    }
    
    // Onboarding durumu
    fun isOnboardingCompleted(): Boolean {
        return prefs.getBoolean("onboarding_completed", false)
    }
    
    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean("onboarding_completed", completed).apply()
    }
}

