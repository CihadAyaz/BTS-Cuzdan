package com.bts.app.repository

import com.bts.app.data.*
import com.bts.app.network.NetworkMonitor
import java.io.File
import java.util.*

class BTSRepositoryImpl(
    private val dataManager: DataManager,
    private val networkMonitor: NetworkMonitor
) : BTSRepository {
    
    override suspend fun getIncomes(): Result<List<Income>> {
        return try {
            Result.success(dataManager.getAllIncomes())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun saveIncome(income: Income): Result<Income> {
        return try {
            dataManager.saveIncome(income)
            Result.success(income)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun deleteIncome(id: String): Result<Unit> {
        return try {
            dataManager.deleteIncome(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getDebts(): Result<List<Debt>> {
        return try {
            Result.success(dataManager.getAllDebts())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun saveDebt(debt: Debt): Result<Debt> {
        return try {
            dataManager.saveDebt(debt)
            Result.success(debt)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun deleteDebt(id: String): Result<Unit> {
        return try {
            dataManager.deleteDebt(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getCreditCards(): Result<List<CreditCard>> {
        return try {
            Result.success(dataManager.getAllCreditCards())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun saveCreditCard(card: CreditCard): Result<CreditCard> {
        return try {
            dataManager.saveCreditCard(card)
            Result.success(card)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun deleteCreditCard(id: String): Result<Unit> {
        return try {
            dataManager.deleteCreditCard(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getTransactions(month: Int, year: Int): Result<List<Transaction>> {
        return try {
            Result.success(dataManager.getTransactionsByMonth(month, year))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun saveTransaction(transaction: Transaction): Result<Transaction> {
        return try {
            dataManager.saveTransaction(transaction)
            Result.success(transaction)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getCategories(): Result<List<Category>> {
        return try {
            Result.success(dataManager.getAllCategories())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun saveCategory(category: Category): Result<Category> {
        return try {
            dataManager.saveCategory(category)
            Result.success(category)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun deleteCategory(id: String): Result<Unit> {
        return try {
            dataManager.deleteCategory(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun syncData(): Result<SyncResult> {
        return try {
            if (!networkMonitor.isOnline()) {
                return Result.failure(Exception("No internet connection"))
            }
            
            Result.success(SyncResult(
                syncedItems = 0,
                conflicts = 0,
                timestamp = System.currentTimeMillis()
            ))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun exportToCSV(month: Int, year: Int): Result<String> {
        return try {
            val csv = StringBuilder()
            csv.append("Tarih,Tip,Kategori,Açıklama,Tutar\n")
            
            val incomes = dataManager.getAllIncomes().filter { it.month == month && it.year == year }
            incomes.forEach { income ->
                csv.append("${income.createdAt},Gelir,${income.type},${income.description},${income.amount}\n")
            }
            
            val transactions = dataManager.getTransactionsByMonth(month, year)
            transactions.forEach { tx ->
                val category = dataManager.getAllCategories().find { it.id == tx.categoryId }
                csv.append("${tx.date},${tx.type},${category?.name},${tx.description},${tx.amount}\n")
            }
            
            Result.success(csv.toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

