package com.bts.app.data

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Category(
    val id: String,
    val name: String,
    val icon: String, // Emoji veya icon id
    val color: String, // Hex color
    val type: CategoryType, // EXPENSE veya INCOME
    val monthlyBudget: Double = 0.0, // Aylık bütçe limiti (sadece EXPENSE için)
    val order: Int = 0
) : Parcelable

enum class CategoryType {
    EXPENSE, // Gider kategorileri
    INCOME   // Gelir kategorileri
}

// Default kategoriler
object DefaultCategories {
    
    fun getExpenseCategories(): List<Category> {
        return listOf(
            Category("exp_1", "🍔 Yemek İçecek", "🍔", "#FF6B6B", CategoryType.EXPENSE, 3000.0, 1),
            Category("exp_2", "🚗 Ulaşım", "🚗", "#4ECDC4", CategoryType.EXPENSE, 1500.0, 2),
            Category("exp_3", "🏠 Faturalar", "🏠", "#45B7D1", CategoryType.EXPENSE, 2000.0, 3),
            Category("exp_4", "🛒 Market", "🛒", "#96CEB4", CategoryType.EXPENSE, 4000.0, 4),
            Category("exp_5", "👕 Giyim", "👕", "#FFEAA7", CategoryType.EXPENSE, 1000.0, 5),
            Category("exp_6", "💊 Sağlık", "💊", "#DFE6E9", CategoryType.EXPENSE, 500.0, 6),
            Category("exp_7", "🎓 Eğitim", "🎓", "#74B9FF", CategoryType.EXPENSE, 800.0, 7),
            Category("exp_8", "🎬 Eğlence", "🎬", "#A29BFE", CategoryType.EXPENSE, 1000.0, 8),
            Category("exp_9", "📱 İletişim", "📱", "#636E72", CategoryType.EXPENSE, 400.0, 9),
            Category("exp_10", "🎁 Hediye", "🎁", "#E17055", CategoryType.EXPENSE, 500.0, 10),
            Category("exp_11", "🔧 Diğer", "🔧", "#B2BEC3", CategoryType.EXPENSE, 0.0, 11)
        )
    }
    
    fun getIncomeCategories(): List<Category> {
        return listOf(
            Category("inc_1", "💼 Maaş", "💼", "#00B894", CategoryType.INCOME, 0.0, 1),
            Category("inc_2", "💰 Ek Gelir", "💰", "#00CEC9", CategoryType.INCOME, 0.0, 2),
            Category("inc_3", "🏦 Yatırım", "🏦", "#0984E3", CategoryType.INCOME, 0.0, 3),
            Category("inc_4", "🎁 Hediye", "🎁", "#6C5CE7", CategoryType.INCOME, 0.0, 4),
            Category("inc_5", "💵 Döviz", "💵", "#FDCB6E", CategoryType.INCOME, 0.0, 5),
            Category("inc_6", "🪙 Altın", "🪙", "#E17055", CategoryType.INCOME, 0.0, 6),
            Category("inc_7", "🔧 Diğer", "🔧", "#B2BEC3", CategoryType.INCOME, 0.0, 7)
        )
    }
}

@Parcelize
data class Transaction(
    val id: String,
    val categoryId: String,
    val amount: Double,
    val description: String,
    val date: Long = System.currentTimeMillis(),
    val type: CategoryType,
    val accountId: String? = null, // Hangi hesaptan (nakit, banka, vs.)
    val tags: List<String> = emptyList(),
    val imageUri: String? = null // Fatura fotoğrafı için
) : Parcelable

@Parcelize
data class Account(
    val id: String,
    val name: String,
    val type: AccountType,
    val balance: Double,
    val icon: String,
    val color: String,
    val isDefault: Boolean = false
) : Parcelable

enum class AccountType {
    CASH,        // Nakit
    BANK,        // Banka Hesabı
    CREDIT_CARD, // Kredi Kartı
    SAVINGS,     // Tasarruf
    INVESTMENT   // Yatırım
}

@Parcelize
data class Budget(
    val id: String,
    val categoryId: String,
    val amount: Double, // Aylık limit
    val month: Int,
    val year: Int,
    val spent: Double = 0.0,
    val alertThreshold: Double = 0.8 // %80'e ulaşınca uyar
) : Parcelable

