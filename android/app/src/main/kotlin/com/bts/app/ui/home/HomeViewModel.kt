package com.bts.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.bts.app.data.CreditCard
import com.bts.app.data.DataManager
import com.bts.app.data.Debt
import java.util.*

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val dataManager = DataManager(application)

    private val _totalBalance = MutableLiveData<Double>(0.0)
    val totalBalance: LiveData<Double> = _totalBalance

    private val _totalIncome = MutableLiveData<Double>(0.0)
    val totalIncome: LiveData<Double> = _totalIncome

    private val _totalExpense = MutableLiveData<Double>(0.0)
    val totalExpense: LiveData<Double> = _totalExpense

    private val _creditCards = MutableLiveData<List<CreditCard>>(emptyList())
    val creditCards: LiveData<List<CreditCard>> = _creditCards

    private val _debts = MutableLiveData<List<Debt>>(emptyList())
    val debts: LiveData<List<Debt>> = _debts

    private val _isLoading = MutableLiveData<Boolean>(false)
    val isLoading: LiveData<Boolean> = _isLoading

    init {
        loadData()
    }

    fun loadData() {
        _isLoading.value = true

        try {
            val calendar = Calendar.getInstance()
            val currentMonth = calendar.get(Calendar.MONTH) + 1
            val currentYear = calendar.get(Calendar.YEAR)

            // Gelir: Sadece alınan gelirler
            _totalIncome.value = dataManager.getTotalIncome(currentMonth, currentYear)

            // Gider: Bu ay yapılan tüm ödemeler
            _totalExpense.value = dataManager.getTotalExpense(currentMonth, currentYear)

            // Bakiye: Gelir - Gider (gerçek para)
            _totalBalance.value = dataManager.getTotalBalance(currentMonth, currentYear)

            _creditCards.value = dataManager.getAllCreditCards()
            _debts.value = dataManager.getAllDebts()
        } finally {
            _isLoading.value = false
        }
    }
}

