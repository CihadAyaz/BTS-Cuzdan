package com.bts.app.utils

import android.content.Context
import com.bts.app.data.Category
import com.bts.app.data.CategoryType
import com.bts.app.data.DataManager
import java.util.Calendar

/**
 * Kategori bütçe limiti yöneticisi
 * Kategoriler için aylık harcama limitlerini kontrol eder ve uyarı verir
 */
class BudgetLimitManager(private val context: Context) {

    private val dataManager = DataManager(context)

    /**
     * Kategori için bu ayki toplam harcamayı hesaplar
     */
    fun getCategoryMonthlySpending(categoryId: String, month: Int, year: Int): Double {
        val transactions = dataManager.getAllTransactions()
            .filter { it.categoryId == categoryId }
            .filter { transaction ->
                val calendar = Calendar.getInstance().apply {
                    timeInMillis = transaction.date
                }
                calendar.get(Calendar.MONTH) + 1 == month &&
                calendar.get(Calendar.YEAR) == year
            }

        return transactions.sumOf { it.amount }
    }

    /**
     * Kategori için mevcut ay harcamasını hesaplar
     */
    fun getCurrentMonthSpending(categoryId: String): Double {
        val now = Calendar.getInstance()
        val currentMonth = now.get(Calendar.MONTH) + 1
        val currentYear = now.get(Calendar.YEAR)
        return getCategoryMonthlySpending(categoryId, currentMonth, currentYear)
    }

    /**
     * Kategori bütçe durumunu kontrol eder
     */
    fun checkBudgetStatus(category: Category): BudgetStatus {
        if (category.type != CategoryType.EXPENSE || category.monthlyBudget <= 0) {
            return BudgetStatus.NO_LIMIT
        }

        val currentSpending = getCurrentMonthSpending(category.id)
        val limit = category.monthlyBudget
        val percentage = (currentSpending / limit) * 100

        return when {
            currentSpending >= limit -> BudgetStatus.EXCEEDED
            percentage >= 90 -> BudgetStatus.WARNING_90
            percentage >= 75 -> BudgetStatus.WARNING_75
            percentage >= 50 -> BudgetStatus.WARNING_50
            else -> BudgetStatus.SAFE
        }
    }

    /**
     * Yeni harcama eklendiğinde bütçe kontrolü yapar
     */
    fun checkNewTransaction(category: Category, newAmount: Double): BudgetWarning? {
        if (category.type != CategoryType.EXPENSE || category.monthlyBudget <= 0) {
            return null
        }

        val currentSpending = getCurrentMonthSpending(category.id)
        val totalAfter = currentSpending + newAmount
        val limit = category.monthlyBudget
        val percentageAfter = (totalAfter / limit) * 100

        return when {
            totalAfter >= limit -> {
                BudgetWarning(
                    category = category,
                    currentSpending = currentSpending,
                    newAmount = newAmount,
                    totalAfter = totalAfter,
                    limit = limit,
                    percentageAfter = percentageAfter,
                    severity = BudgetSeverity.CRITICAL,
                    message = "⚠️ Bütçe Limiti Aşıldı!\n\n" +
                            "${category.name} kategorisinde aylık limitinizi aşıyorsunuz:\n" +
                            "Mevcut Harcama: ${currentSpending.toTurkishLira()}\n" +
                            "Yeni Harcama: ${newAmount.toTurkishLira()}\n" +
                            "Toplam: ${totalAfter.toTurkishLira()}\n" +
                            "Limit: ${limit.toTurkishLira()}\n" +
                            "Aşım: ${(totalAfter - limit).toTurkishLira()}"
                )
            }
            percentageAfter >= 90 -> {
                BudgetWarning(
                    category = category,
                    currentSpending = currentSpending,
                    newAmount = newAmount,
                    totalAfter = totalAfter,
                    limit = limit,
                    percentageAfter = percentageAfter,
                    severity = BudgetSeverity.HIGH,
                    message = "⚠️ Bütçe Limitine Yaklaşıyorsunuz!\n\n" +
                            "${category.name} kategorisinde limitin %${percentageAfter.toInt()}'sine ulaştınız:\n" +
                            "Mevcut Harcama: ${currentSpending.toTurkishLira()}\n" +
                            "Yeni Harcama: ${newAmount.toTurkishLira()}\n" +
                            "Toplam: ${totalAfter.toTurkishLira()}\n" +
                            "Limit: ${limit.toTurkishLira()}\n" +
                            "Kalan: ${(limit - totalAfter).toTurkishLira()}"
                )
            }
            percentageAfter >= 75 -> {
                BudgetWarning(
                    category = category,
                    currentSpending = currentSpending,
                    newAmount = newAmount,
                    totalAfter = totalAfter,
                    limit = limit,
                    percentageAfter = percentageAfter,
                    severity = BudgetSeverity.MEDIUM,
                    message = "📊 Bütçe Durumu\n\n" +
                            "${category.name} kategorisinde limitin %${percentageAfter.toInt()}'ini kullandınız:\n" +
                            "Toplam: ${totalAfter.toTurkishLira()}\n" +
                            "Limit: ${limit.toTurkishLira()}\n" +
                            "Kalan: ${(limit - totalAfter).toTurkishLira()}"
                )
            }
            else -> null
        }
    }

    /**
     * Tüm kategoriler için bütçe özeti oluşturur
     */
    fun getBudgetSummary(): List<CategoryBudgetInfo> {
        val categories = dataManager.getAllCategories()
            .filter { it.type == CategoryType.EXPENSE && it.monthlyBudget > 0 }

        return categories.map { category ->
            val spending = getCurrentMonthSpending(category.id)
            val status = checkBudgetStatus(category)

            CategoryBudgetInfo(
                category = category,
                spending = spending,
                limit = category.monthlyBudget,
                remaining = category.monthlyBudget - spending,
                percentage = (spending / category.monthlyBudget) * 100,
                status = status
            )
        }.sortedByDescending { it.percentage }
    }

    enum class BudgetStatus {
        NO_LIMIT,       // Limit yok
        SAFE,           // %50'nin altında
        WARNING_50,     // %50-75 arası
        WARNING_75,     // %75-90 arası
        WARNING_90,     // %90-100 arası
        EXCEEDED        // Limit aşıldı
    }

    enum class BudgetSeverity {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }

    data class BudgetWarning(
        val category: Category,
        val currentSpending: Double,
        val newAmount: Double,
        val totalAfter: Double,
        val limit: Double,
        val percentageAfter: Double,
        val severity: BudgetSeverity,
        val message: String
    )

    data class CategoryBudgetInfo(
        val category: Category,
        val spending: Double,
        val limit: Double,
        val remaining: Double,
        val percentage: Double,
        val status: BudgetStatus
    )
}
