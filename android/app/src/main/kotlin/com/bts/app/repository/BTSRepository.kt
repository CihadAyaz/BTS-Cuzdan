package com.bts.app.repository

import com.bts.app.data.*

interface BTSRepository {
    suspend fun getIncomes(): Result<List<Income>>
    suspend fun saveIncome(income: Income): Result<Income>
    suspend fun deleteIncome(id: String): Result<Unit>
    
    suspend fun getDebts(): Result<List<Debt>>
    suspend fun saveDebt(debt: Debt): Result<Debt>
    suspend fun deleteDebt(id: String): Result<Unit>
    
    suspend fun getCreditCards(): Result<List<CreditCard>>
    suspend fun saveCreditCard(card: CreditCard): Result<CreditCard>
    suspend fun deleteCreditCard(id: String): Result<Unit>
    
    suspend fun getTransactions(month: Int, year: Int): Result<List<Transaction>>
    suspend fun saveTransaction(transaction: Transaction): Result<Transaction>
    
    suspend fun getCategories(): Result<List<Category>>
    suspend fun saveCategory(category: Category): Result<Category>
    suspend fun deleteCategory(id: String): Result<Unit>
    
    suspend fun syncData(): Result<SyncResult>
    suspend fun exportToCSV(month: Int, year: Int): Result<String>
}

data class SyncResult(
    val syncedItems: Int,
    val conflicts: Int,
    val timestamp: Long
)

