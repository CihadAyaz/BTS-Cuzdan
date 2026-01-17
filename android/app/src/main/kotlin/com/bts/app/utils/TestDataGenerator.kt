package com.bts.app.utils

import com.bts.app.data.*
import java.util.*
import kotlin.random.Random

object TestDataGenerator {
    
    private val expenseCategories = listOf(
        "exp_1", "exp_2", "exp_3", "exp_4", "exp_5", 
        "exp_6", "exp_7", "exp_8", "exp_9", "exp_10"
    )
    
    private val incomeDescriptions = listOf(
        "Maaş", "Freelance", "Yan Gelir", "Bonus", "Kira Geliri"
    )
    
    private val debtNames = listOf(
        "Arkadaş Borcu", "Aile Borcu", "Ev Eşyası Taksidi", "Elektronik Taksidi"
    )
    
    private val cardNames = listOf(
        "Bonus", "Maximum", "World", "Miles&Smiles", "Axess"
    )
    
    private val banks = listOf(
        "Garanti", "İş Bankası", "Yapı Kredi", "Akbank", "Ziraat"
    )
    
    fun generateTestData(dataManager: DataManager, salaryDay: Int): TestDataResult {
        var incomesCreated = 0
        var expensesCreated = 0
        var debtsCreated = 0
        var cardsCreated = 0
        var paymentsCreated = 0
        
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        // Generate data for last 6 months
        for (monthsAgo in 5 downTo 0) {
            calendar.set(Calendar.MONTH, currentMonth - 1 - monthsAgo)
            calendar.set(Calendar.YEAR, currentYear)
            
            val month = calendar.get(Calendar.MONTH) + 1
            val year = calendar.get(Calendar.YEAR)
            
            // Set to salary day
            calendar.set(Calendar.DAY_OF_MONTH, salaryDay)
            val salaryTimestamp = calendar.timeInMillis
            
            // Generate monthly income (salary)
            val salaryAmount = Random.nextDouble(15000.0, 35000.0)
            val income = Income(
                id = "test_income_${month}_${year}_salary",
                amount = salaryAmount,
                description = "Test Maaş - ${getMonthName(month)} $year",
                type = IncomeType.SALARY,
                month = month,
                year = year,
                isReceived = true,
                createdAt = salaryTimestamp
            )
            dataManager.saveIncome(income)
            incomesCreated++
            
            // Generate side income (random)
            if (Random.nextBoolean()) {
                val sideAmount = Random.nextDouble(1000.0, 5000.0)
                val sideIncome = Income(
                    id = "test_income_${month}_${year}_side",
                    amount = sideAmount,
                    description = incomeDescriptions.random(),
                    type = IncomeType.SIDE_INCOME,
                    month = month,
                    year = year,
                    isReceived = true,
                    createdAt = salaryTimestamp + Random.nextLong(1, 10) * 86400000L
                )
                dataManager.saveIncome(sideIncome)
                incomesCreated++
            }
            
            // Generate expenses (5-15 per month)
            val expenseCount = Random.nextInt(5, 16)
            for (i in 1..expenseCount) {
                val dayOffset = Random.nextInt(1, 28)
                calendar.set(Calendar.DAY_OF_MONTH, dayOffset)
                val expenseTimestamp = calendar.timeInMillis
                
                val categoryId = expenseCategories.random()
                val transaction = Transaction(
                    id = "test_expense_${month}_${year}_$i",
                    categoryId = categoryId,
                    amount = Random.nextDouble(50.0, 1500.0),
                    description = "Test gider",
                    date = expenseTimestamp,
                    type = CategoryType.EXPENSE
                )
                dataManager.saveTransaction(transaction)
                expensesCreated++
            }
        }
        
        // Generate 2-3 credit cards (only once)
        val cardCount = Random.nextInt(2, 4)
        for (i in 1..cardCount) {
            val totalDebt = Random.nextDouble(3000.0, 15000.0)
            val installments = Random.nextInt(3, 13)
            val remainingInstallments = Random.nextInt(1, installments + 1)
            val monthlyPayment = totalDebt / installments
            
            val card = CreditCard(
                id = "test_card_$i",
                name = cardNames.random(),
                bank = banks.random(),
                monthlyPayment = monthlyPayment,
                totalDebt = totalDebt,
                installments = installments,
                remainingInstallments = remainingInstallments,
                statementDay = Random.nextInt(1, 29),
                dueDay = Random.nextInt(1, 29),
                statementMonth = currentMonth,
                statementYear = currentYear,
                isPaid = false,
                createdAt = System.currentTimeMillis() - Random.nextLong(1, 180) * 86400000L
            )
            dataManager.saveCreditCard(card)
            cardsCreated++
            
            // Generate some payments for this card
            val paymentCount = Random.nextInt(1, 4)
            for (j in 1..paymentCount) {
                val payment = Payment(
                    id = "test_payment_card_${i}_$j",
                    itemId = card.id,
                    itemType = PaymentType.CREDIT_CARD,
                    amount = monthlyPayment,
                    paidDate = System.currentTimeMillis() - Random.nextLong(1, 90) * 86400000L,
                    note = "Test ödeme"
                )
                dataManager.savePayment(payment)
                paymentsCreated++
            }
        }
        
        // Generate 1-2 debts
        val debtCount = Random.nextInt(1, 3)
        for (i in 1..debtCount) {
            val totalDebt = Random.nextDouble(2000.0, 10000.0)
            val installments = Random.nextInt(2, 7)
            val remainingInstallments = Random.nextInt(1, installments + 1)
            val monthlyPayment = totalDebt / installments
            
            val debt = Debt(
                id = "test_debt_$i",
                name = debtNames.random(),
                type = DebtType.PERSONAL,
                monthlyPayment = monthlyPayment,
                totalDebt = totalDebt,
                installments = installments,
                remainingInstallments = remainingInstallments,
                paymentDay = Random.nextInt(1, 29),
                paymentMonth = currentMonth,
                paymentYear = currentYear,
                description = "Test borç",
                isPaid = false,
                createdAt = System.currentTimeMillis() - Random.nextLong(1, 180) * 86400000L
            )
            dataManager.saveDebt(debt)
            debtsCreated++
            
            // Generate some payments for this debt
            val paymentCount = Random.nextInt(0, 3)
            for (j in 1..paymentCount) {
                val payment = Payment(
                    id = "test_payment_debt_${i}_$j",
                    itemId = debt.id,
                    itemType = PaymentType.DEBT,
                    amount = monthlyPayment,
                    paidDate = System.currentTimeMillis() - Random.nextLong(1, 90) * 86400000L,
                    note = "Test borç ödemesi"
                )
                dataManager.savePayment(payment)
                paymentsCreated++
            }
        }
        
        return TestDataResult(
            incomesCreated = incomesCreated,
            expensesCreated = expensesCreated,
            debtsCreated = debtsCreated,
            cardsCreated = cardsCreated,
            paymentsCreated = paymentsCreated
        )
    }
    
    fun clearTestData(dataManager: DataManager): TestDataResult {
        var incomesDeleted = 0
        var expensesDeleted = 0
        var debtsDeleted = 0
        var cardsDeleted = 0
        var paymentsDeleted = 0
        
        // Clear test incomes
        dataManager.getAllIncomes().filter { it.id.startsWith("test_") }.forEach {
            dataManager.deleteIncome(it.id)
            incomesDeleted++
        }
        
        // Clear test expenses (transactions)
        dataManager.getAllTransactions().filter { it.id.startsWith("test_") }.forEach {
            dataManager.deleteTransaction(it.id)
            expensesDeleted++
        }
        
        // Clear test credit cards
        dataManager.getAllCreditCards().filter { it.id.startsWith("test_") }.forEach {
            dataManager.deleteCreditCard(it.id)
            cardsDeleted++
        }
        
        // Clear test debts
        dataManager.getAllDebts().filter { it.id.startsWith("test_") }.forEach {
            dataManager.deleteDebt(it.id)
            debtsDeleted++
        }
        
        // Clear test payments
        dataManager.getAllPayments().filter { it.id.startsWith("test_") }.forEach {
            dataManager.deletePayment(it.id)
            paymentsDeleted++
        }
        
        return TestDataResult(
            incomesCreated = incomesDeleted,
            expensesCreated = expensesDeleted,
            debtsCreated = debtsDeleted,
            cardsCreated = cardsDeleted,
            paymentsCreated = paymentsDeleted
        )
    }
    
    private fun getMonthName(month: Int): String {
        return when (month) {
            1 -> "Ocak"
            2 -> "Şubat"
            3 -> "Mart"
            4 -> "Nisan"
            5 -> "Mayıs"
            6 -> "Haziran"
            7 -> "Temmuz"
            8 -> "Ağustos"
            9 -> "Eylül"
            10 -> "Ekim"
            11 -> "Kasım"
            12 -> "Aralık"
            else -> ""
        }
    }
}

data class TestDataResult(
    val incomesCreated: Int,
    val expensesCreated: Int,
    val debtsCreated: Int,
    val cardsCreated: Int,
    val paymentsCreated: Int
)

