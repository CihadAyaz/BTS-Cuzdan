package com.bts.app.backup

import android.content.Context
import android.net.Uri
import android.widget.Toast
import com.bts.app.data.*
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

data class BackupData(
    val version: Int = 2, // Versiyon güncellendi
    val timestamp: Long,
    val incomes: List<Income>,
    val creditCards: List<CreditCard>,
    val debts: List<Debt>,
    val payments: List<Payment>,
    val currencyRates: List<CurrencyRate>,
    val goldPrices: List<GoldPrice>,
    // Yeni modeller
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val recurringTransactions: List<RecurringTransaction> = emptyList(),
    val billReminders: List<BillReminder> = emptyList()
)

class BackupManager(private val context: Context) {
    
    private val dataManager = DataManager(context)
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    
    fun createBackup(): File {
        // Collect all data
        val backupData = BackupData(
            timestamp = System.currentTimeMillis(),
            incomes = dataManager.getAllIncomes(),
            creditCards = dataManager.getAllCreditCards(),
            debts = dataManager.getAllDebts(),
            payments = dataManager.getAllPayments(),
            currencyRates = dataManager.getAllCurrencyRates(),
            goldPrices = dataManager.getAllGoldPrices(),
            categories = dataManager.getAllCategories(),
            transactions = dataManager.getAllTransactions(),
            budgets = dataManager.getAllBudgets(),
            recurringTransactions = dataManager.getAllRecurringTransactions(),
            billReminders = dataManager.getAllBillReminders()
        )
        
        // Convert to JSON
        val json = gson.toJson(backupData)
        
        // Create backup file
        val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
        val fileName = "BTS_Yedek_${dateFormat.format(Date())}.json"
        val file = File(context.getExternalFilesDir(null), fileName)
        
        FileOutputStream(file).use { output ->
            output.write(json.toByteArray())
        }
        
        return file
    }
    
    fun restoreBackup(json: String): Boolean {
        return try {
            val backupData = gson.fromJson(json, BackupData::class.java)
            
            // Validate backup (v1 ve v2 destekleniyor)
            if (backupData.version !in 1..2) {
                Toast.makeText(context, "Uyumsuz yedek versiyonu", Toast.LENGTH_LONG).show()
                return false
            }
            
            // Clear existing data
            clearAllData()
            
            // Restore data
            backupData.incomes.forEach { dataManager.saveIncome(it) }
            backupData.creditCards.forEach { dataManager.saveCreditCard(it) }
            backupData.debts.forEach { dataManager.saveDebt(it) }
            backupData.payments.forEach { dataManager.savePayment(it) }
            backupData.currencyRates.forEach { dataManager.saveCurrencyRate(it) }
            backupData.goldPrices.forEach { dataManager.saveGoldPrice(it) }
            
            // Yeni modeller (v2)
            backupData.categories.forEach { dataManager.saveCategory(it) }
            backupData.transactions.forEach { dataManager.saveTransaction(it) }
            backupData.budgets.forEach { dataManager.saveBudget(it) }
            backupData.recurringTransactions.forEach { dataManager.saveRecurringTransaction(it) }
            backupData.billReminders.forEach { dataManager.saveBillReminder(it) }
            
            // Default kategorileri yeniden oluştur (eğer yoksa)
            dataManager.initializeDefaultCategories()
            
            val totalItems = backupData.incomes.size + backupData.creditCards.size + 
                backupData.debts.size + backupData.transactions.size
            Toast.makeText(context, "✓ Yedek geri yüklendi ($totalItems kayıt)", Toast.LENGTH_LONG).show()
            true
        } catch (e: Exception) {
            android.util.Log.e("BackupManager", "Restore failed: ${e.message}")
            e.printStackTrace()
            Toast.makeText(context, "❌ Yedek geri yükleme hatası: ${e.message}", Toast.LENGTH_LONG).show()
            false
        }
    }
    
    private fun clearAllData() {
        // Clear all SharedPreferences
        val prefs = context.getSharedPreferences("bts_data", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
    
    fun getBackupInfo(json: String): String? {
        return try {
            val backupData = gson.fromJson(json, BackupData::class.java)
            val dateFormat = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("tr", "TR"))
            val date = dateFormat.format(Date(backupData.timestamp))
            
            """
            Yedek Tarihi: $date
            Versiyon: ${backupData.version}
            
            İçerik:
            • ${backupData.incomes.size} gelir kaydı
            • ${backupData.creditCards.size} kredi kartı
            • ${backupData.debts.size} borç
            • ${backupData.payments.size} ödeme
            • ${backupData.categories.size} kategori
            • ${backupData.transactions.size} işlem
            • ${backupData.budgets.size} bütçe
            • ${backupData.recurringTransactions.size} tekrarlayan işlem
            • ${backupData.billReminders.size} fatura hatırlatıcı
            """.trimIndent()
        } catch (e: Exception) {
            null
        }
    }
}

