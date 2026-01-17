package com.bts.app.ui.home

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.bts.app.R
import com.bts.app.MainActivity
import com.bts.app.data.*
import com.bts.app.notification.NotificationHelper
import com.bts.app.data.BankList
import com.bts.app.utils.ValidationUtils
import com.bts.app.utils.LoadingManager
import com.bts.app.utils.ErrorHandler
import com.bts.app.utils.toTurkishLira
import com.bts.app.utils.BudgetLimitManager
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class HomeFragment : Fragment() {

    private val viewModel: HomeViewModel by viewModels()
    private lateinit var dataManager: DataManager
    private lateinit var budgetLimitManager: BudgetLimitManager

    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var tvTotalBalance: TextView
    private lateinit var tvIncome: TextView
    private lateinit var tvExpense: TextView
    private lateinit var tvPendingPayments: TextView
    private lateinit var tvEndOfMonth: TextView
    private lateinit var tvAvgMonthlyExpense: TextView
    private lateinit var tvAvgMonthlyIncome: TextView
    private lateinit var tvProjectedBalance: TextView
    private lateinit var topCategoriesContainer: LinearLayout
    private lateinit var cardsAndDebtsContainer: LinearLayout
    private lateinit var tvEmptyState: TextView
    private lateinit var fabAdd: FloatingActionButton

    // Yeni profesyonel UI elemanları
    private lateinit var tvDateInfo: TextView
    private lateinit var tvUsdRate: TextView
    private lateinit var tvEurRate: TextView
    private lateinit var tvGoldRate: TextView
    private lateinit var tvRatesUpdateTime: TextView
    private lateinit var upcomingPaymentsList: LinearLayout
    private lateinit var tvNoUpcoming: TextView
    private lateinit var tvBudgetPercentage: TextView
    private lateinit var progressBudget: android.widget.ProgressBar
    private lateinit var tvBudgetSpent: TextView
    private lateinit var tvBudgetRemaining: TextView

    // Genel Toplam ve Aylık Özet
    private lateinit var tvTotalDebtAmount: TextView
    private lateinit var tvExpectedIncomeAmount: TextView
    private lateinit var tvMonthlyIncomeReceived: TextView
    private lateinit var tvMonthlyIncomeExpected: TextView
    private lateinit var tvMonthlyExpensePaid: TextView
    private lateinit var tvMonthlyExpenseExpected: TextView
    private lateinit var tvMonthlyNet: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dataManager = DataManager(requireContext())
        budgetLimitManager = BudgetLimitManager(requireContext())

        swipeRefresh = view.findViewById(R.id.swipe_refresh)
        tvTotalBalance = view.findViewById(R.id.tv_total_balance)
        tvIncome = view.findViewById(R.id.tv_income)
        tvExpense = view.findViewById(R.id.tv_expense)
        tvPendingPayments = view.findViewById(R.id.tv_pending_payments)
        tvEndOfMonth = view.findViewById(R.id.tv_end_of_month)
        tvAvgMonthlyExpense = view.findViewById(R.id.tv_avg_monthly_expense)
        tvAvgMonthlyIncome = view.findViewById(R.id.tv_avg_monthly_income)
        tvProjectedBalance = view.findViewById(R.id.tv_projected_balance)
        topCategoriesContainer = view.findViewById(R.id.top_categories_container)
        cardsAndDebtsContainer = view.findViewById(R.id.cards_and_debts_container)
        tvEmptyState = view.findViewById(R.id.tv_empty_state)
        fabAdd = view.findViewById(R.id.fab_add)

        // Yeni profesyonel UI elemanları
        tvDateInfo = view.findViewById(R.id.tv_date_info)
        tvUsdRate = view.findViewById(R.id.tv_usd_rate)
        tvEurRate = view.findViewById(R.id.tv_eur_rate)
        tvGoldRate = view.findViewById(R.id.tv_gold_rate)
        tvRatesUpdateTime = view.findViewById(R.id.tv_rates_update_time)
        upcomingPaymentsList = view.findViewById(R.id.upcoming_payments_list)
        tvNoUpcoming = view.findViewById(R.id.tv_no_upcoming)
        tvBudgetPercentage = view.findViewById(R.id.tv_budget_percentage)
        progressBudget = view.findViewById(R.id.progress_budget)
        tvBudgetSpent = view.findViewById(R.id.tv_budget_spent)
        tvBudgetRemaining = view.findViewById(R.id.tv_budget_remaining)

        // Genel Toplam ve Aylık Özet
        tvTotalDebtAmount = view.findViewById(R.id.tv_total_debt_amount)
        tvExpectedIncomeAmount = view.findViewById(R.id.tv_expected_income_amount)
        tvMonthlyIncomeReceived = view.findViewById(R.id.tv_monthly_income_received)
        tvMonthlyIncomeExpected = view.findViewById(R.id.tv_monthly_income_expected)
        tvMonthlyExpensePaid = view.findViewById(R.id.tv_monthly_expense_paid)
        tvMonthlyExpenseExpected = view.findViewById(R.id.tv_monthly_expense_expected)
        tvMonthlyNet = view.findViewById(R.id.tv_monthly_net)
        
        // Tarih bilgisini güncelle
        updateDateInfo()
        
        // Swipe to refresh
        swipeRefresh.setOnRefreshListener {
            refreshCurrenciesAndGold()
        }
        
        // Auto-refresh on first load
        refreshCurrenciesAndGold()
        
        setupObservers()
        setupClickListeners()
        setupQuickActions(view)
        updateLiveRates()
        updateUpcomingPayments()
        updateBudgetProgress()
        updateTotalSummary()
        updateMonthlySummary()
        updateNotificationBadge()
    }

    override fun onResume() {
        super.onResume()
        
        processRecurringTransactions()
        
        val prefs = requireContext().getSharedPreferences("bts_data", android.content.Context.MODE_PRIVATE)
        val lastUpdate = prefs.getLong("last_price_update", 0)
        val now = System.currentTimeMillis()
        val tenMinutes = 10 * 60 * 1000L
        
        if (now - lastUpdate > tenMinutes) {
            // Auto-refresh prices in background
            refreshCurrenciesAndGold()
            prefs.edit().putLong("last_price_update", now).apply()
        } else {
            // Just reload data with current prices
            viewModel.loadData()
        }
    }

    private fun setupObservers() {
        // Loading state observer
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            swipeRefresh.isRefreshing = isLoading
        }

        viewModel.totalBalance.observe(viewLifecycleOwner) { balance ->
            tvTotalBalance.text = balance.toTurkishLira()
        }

        viewModel.totalIncome.observe(viewLifecycleOwner) { income ->
            tvIncome.text = income.toTurkishLira()
        }

        viewModel.totalExpense.observe(viewLifecycleOwner) { expense ->
            tvExpense.text = expense.toTurkishLira()
        }

        // Calculate pending payments and end of month balance
        viewModel.creditCards.observe(viewLifecycleOwner) { cards ->
            viewModel.debts.observe(viewLifecycleOwner) { debts ->
                displayCardsAndDebts(cards, debts)
                updatePendingPaymentsAndForecast(cards, debts)
                updateStatistics()
                updateNotificationBadge()
            }
        }
    }
    
    private fun updatePendingPaymentsAndForecast(cards: List<CreditCard>, debts: List<Debt>) {
        // Calculate REMAINING monthly payments (not already paid)
        val pendingPayments = dataManager.getRemainingMonthlyPayments()
        tvPendingPayments.text = "₺${String.format("%,.0f", pendingPayments)}"
        
        // Calculate end of month balance
        val currentBalance = viewModel.totalBalance.value ?: 0.0
        val endOfMonth = currentBalance - pendingPayments
        
        tvEndOfMonth.text = "₺${String.format("%,.0f", endOfMonth)}"
        
        // Change color based on forecast
        tvEndOfMonth.setTextColor(
            if (endOfMonth >= 0) 
                android.graphics.Color.parseColor("#80FF80") // Green
            else 
                android.graphics.Color.parseColor("#FF8080") // Red
        )
    }
    
    private fun updateStatistics() {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        // Average monthly expense
        val avgExpense = dataManager.getAverageMonthlyExpense(6)
        tvAvgMonthlyExpense.text = "₺${String.format("%,.0f", avgExpense)}"
        
        // Average monthly income
        val avgIncome = dataManager.getAverageMonthlyIncome(6)
        tvAvgMonthlyIncome.text = "₺${String.format("%,.0f", avgIncome)}"
        
        // Projected month-end balance
        val projectedBalance = dataManager.getProjectedMonthEndBalance()
        tvProjectedBalance.text = "₺${String.format("%,.0f", projectedBalance)}"
        tvProjectedBalance.setTextColor(
            if (projectedBalance >= 0)
                ContextCompat.getColor(requireContext(), R.color.success)
            else
                ContextCompat.getColor(requireContext(), R.color.error)
        )
        
        // Top spending categories
        topCategoriesContainer.removeAllViews()
        val topCategories = dataManager.getTopSpendingCategories(currentMonth, currentYear, 5)
        
        if (topCategories.isEmpty()) {
            val emptyText = TextView(requireContext()).apply {
                text = "Henüz kategori harcaması yok"
                textSize = 12f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                setPadding(0, 8, 0, 0)
            }
            topCategoriesContainer.addView(emptyText)
        } else {
            topCategories.forEachIndexed { index, (category, amount) ->
                val categoryView = layoutInflater.inflate(android.R.layout.simple_list_item_2, topCategoriesContainer, false)
                val text1 = categoryView.findViewById<TextView>(android.R.id.text1)
                val text2 = categoryView.findViewById<TextView>(android.R.id.text2)
                
                val categoryName = category.name.trim().split(" ", limit = 2).let { 
                    if (it.size > 1) it[1] else it[0] 
                }
                text1.text = "${index + 1}. $categoryName"
                text1.textSize = 14f
                text2.text = "₺${String.format("%,.0f", amount)}"
                text2.textSize = 12f
                text2.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
                
                topCategoriesContainer.addView(categoryView)
            }
        }
    }

    private fun setupClickListeners() {
        fabAdd.setOnClickListener {
            findNavController().navigate(R.id.navigation_add)
        }
        
        // Drawer menu button
        view?.findViewById<ImageView>(R.id.iv_menu)?.setOnClickListener {
            (requireActivity() as? MainActivity)?.openDrawer()
        }
        
        // Bildirim butonu
        view?.findViewById<ImageView>(R.id.iv_notifications)?.setOnClickListener {
            showNotificationsDialog()
        }
        
        // Income card click
        view?.findViewById<LinearLayout>(R.id.income_card)?.setOnClickListener {
            showIncomeDetailsDialog()
        }
        
        // Expense card click
        view?.findViewById<LinearLayout>(R.id.expense_card)?.setOnClickListener {
            showExpenseDetailsDialog()
        }
        
        // Pending payments click - Ödenecek borçları göster
        view?.findViewById<LinearLayout>(R.id.pending_payments_container)?.setOnClickListener {
            showPendingDebtsDialog()
        }
        
        // Tümünü gör
        view?.findViewById<TextView>(R.id.tv_see_all_payments)?.setOnClickListener {
            showPendingDebtsDialog()
        }
        
        // Canlı kur kartları
        view?.findViewById<LinearLayout>(R.id.rate_usd)?.setOnClickListener {
            findNavController().navigate(R.id.navigation_currency)
        }
        view?.findViewById<LinearLayout>(R.id.rate_eur)?.setOnClickListener {
            findNavController().navigate(R.id.navigation_currency)
        }
        view?.findViewById<LinearLayout>(R.id.rate_gold)?.setOnClickListener {
            findNavController().navigate(R.id.navigation_gold)
        }
    }
    
    private fun setupQuickActions(view: View) {
        // Hızlı Gelir Ekle
        view.findViewById<LinearLayout>(R.id.quick_add_income)?.setOnClickListener {
            // AddFragment'a git ve gelir sekmesini aç
            val bundle = Bundle().apply { putString("tab", "income") }
            findNavController().navigate(R.id.navigation_add, bundle)
        }
        
        // Hızlı Gider Ekle  
        view.findViewById<LinearLayout>(R.id.quick_add_expense)?.setOnClickListener {
            val bundle = Bundle().apply { putString("tab", "expense") }
            findNavController().navigate(R.id.navigation_add, bundle)
        }
        
        // Borç Ekle
        view.findViewById<LinearLayout>(R.id.quick_add_debt)?.setOnClickListener {
            val bundle = Bundle().apply { putString("tab", "debt") }
            findNavController().navigate(R.id.navigation_add, bundle)
        }
        
        // Kart Ekle
        view.findViewById<LinearLayout>(R.id.quick_add_card)?.setOnClickListener {
            val bundle = Bundle().apply { putString("tab", "card") }
            findNavController().navigate(R.id.navigation_add, bundle)
        }
        
        // Döviz
        view.findViewById<LinearLayout>(R.id.quick_currency)?.setOnClickListener {
            findNavController().navigate(R.id.navigation_currency)
        }
        
        // Altın
        view.findViewById<LinearLayout>(R.id.quick_gold)?.setOnClickListener {
            findNavController().navigate(R.id.navigation_gold)
        }
    }
    
    private fun updateDateInfo() {
        val dateFormat = SimpleDateFormat("MMMM yyyy", Locale("tr", "TR"))
        tvDateInfo.text = dateFormat.format(Date())
    }
    
    private fun updateLiveRates() {
        // Döviz kurlarını göster
        val currencyRates = dataManager.getAllCurrencyRates()
        val usdRate = currencyRates.find { it.code == "USD" }?.buyRate ?: 0.0
        val eurRate = currencyRates.find { it.code == "EUR" }?.buyRate ?: 0.0
        
        tvUsdRate.text = "₺${String.format("%.2f", usdRate)}"
        tvEurRate.text = "₺${String.format("%.2f", eurRate)}"
        
        // Altın fiyatını göster
        val goldPrices = dataManager.getAllGoldPrices()
        val gramGold = goldPrices.find { it.type == GoldType.GRAM_24 || it.type == GoldType.GRAM }?.buyPrice ?: 0.0
        
        tvGoldRate.text = "₺${String.format("%,.0f", gramGold)}"
        
        // Güncelleme zamanı
        val lastUpdate = if (currencyRates.isNotEmpty()) {
            val time = currencyRates.first().lastUpdated
            val timeFormat = SimpleDateFormat("HH:mm", Locale("tr", "TR"))
            "Son: ${timeFormat.format(Date(time))}"
        } else {
            "Güncellenmedi"
        }
        tvRatesUpdateTime.text = lastUpdate
    }
    
    private fun updateUpcomingPayments() {
        upcomingPaymentsList.removeAllViews()

        val calendar = Calendar.getInstance()
        val today = calendar.clone() as Calendar
        val sevenDaysLater = calendar.clone() as Calendar
        sevenDaysLater.add(Calendar.DAY_OF_MONTH, 7)

        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)

        data class UpcomingItem(val name: String, val amount: String, val dueDate: Calendar)
        val upcomingItems = mutableListOf<UpcomingItem>()

        // 7 gün içindeki kredi kartı ödemeleri
        dataManager.getAllCreditCards().filter { !it.isPaid }.forEach { card ->
            // Kartın hesap kesim tarihinden başla
            val statementDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, card.statementDay)
                set(Calendar.MONTH, card.statementMonth - 1)
                set(Calendar.YEAR, card.statementYear)
            }

            // Son ödeme tarihi = hesap kesim + 10 gün
            val dueDate = statementDate.clone() as Calendar
            dueDate.set(Calendar.DAY_OF_MONTH, card.dueDay)

            // Eğer dueDay statementDay'den küçükse (örn: kesim 25, vade 5) bir sonraki aya geçer
            if (card.dueDay < card.statementDay) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Eğer son ödeme tarihi geçmişte kaldıysa, bir sonraki döneme al
            while (dueDate.before(today)) {
                dueDate.add(Calendar.MONTH, 1)
            }

            if (!dueDate.before(today) && !dueDate.after(sevenDaysLater)) {
                upcomingItems.add(UpcomingItem("💳 ${card.name}", "₺${String.format("%,.0f", card.monthlyPayment)}", dueDate))
            }
        }

        // 7 gün içindeki borç ödemeleri
        dataManager.getAllDebts().filter { !it.isPaid }.forEach { debt ->
            // Borcun ödeme tarihinden başla
            val dueDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, debt.paymentDay)
                set(Calendar.MONTH, debt.paymentMonth - 1)
                set(Calendar.YEAR, debt.paymentYear)
            }

            // Eğer ödeme tarihi geçmişte kaldıysa, bir sonraki döneme al
            while (dueDate.before(today)) {
                dueDate.add(Calendar.MONTH, 1)
            }

            if (!dueDate.before(today) && !dueDate.after(sevenDaysLater)) {
                upcomingItems.add(UpcomingItem("📋 ${debt.name}", "₺${String.format("%,.0f", debt.monthlyPayment)}", dueDate))
            }
        }

        // 7 gün içindeki tekrarlayan ödemeler
        dataManager.getPendingRecurringForMonth(currentMonth, currentYear)
            .filter { it.type == RecurringType.EXPENSE }
            .forEach { recurring ->
                val dueDay = recurring.dayOfMonth ?: 1
                val dueDate = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, dueDay)
                    set(Calendar.MONTH, calendar.get(Calendar.MONTH))
                    set(Calendar.YEAR, calendar.get(Calendar.YEAR))

                    // Eğer geçmişte kaldıysa bir sonraki aya al
                    if (before(today)) {
                        add(Calendar.MONTH, 1)
                    }
                }

                if (!dueDate.before(today) && !dueDate.after(sevenDaysLater)) {
                    upcomingItems.add(UpcomingItem("🔄 ${recurring.name}", "₺${String.format("%,.0f", recurring.amount)}", dueDate))
                }
            }
        
        if (upcomingItems.isEmpty()) {
            tvNoUpcoming.visibility = View.VISIBLE
            upcomingPaymentsList.visibility = View.GONE
        } else {
            tvNoUpcoming.visibility = View.GONE
            upcomingPaymentsList.visibility = View.VISIBLE

            // Tarihe göre sırala
            upcomingItems.sortedBy { it.dueDate.timeInMillis }.take(5).forEach { item ->
                val itemView = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, 8, 0, 8)
                    gravity = android.view.Gravity.CENTER_VERTICAL
                }

                // Gün farkını hesapla
                val daysLeft = ((item.dueDate.timeInMillis - today.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
                val dayText = when {
                    daysLeft == 0 -> "Bugün"
                    daysLeft == 1 -> "Yarın"
                    else -> "$daysLeft gün"
                }
                
                val tvName = TextView(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    text = item.name
                    textSize = 13f
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                }

                val tvAmount = TextView(requireContext()).apply {
                    text = item.amount
                    textSize = 13f
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
                    setTypeface(null, android.graphics.Typeface.BOLD)
                }
                
                val tvDay = TextView(requireContext()).apply {
                    text = " • $dayText"
                    textSize = 11f
                    setTextColor(ContextCompat.getColor(requireContext(), 
                        if (daysLeft <= 1) R.color.warning else R.color.text_secondary))
                }
                
                itemView.addView(tvName)
                itemView.addView(tvAmount)
                itemView.addView(tvDay)
                
                upcomingPaymentsList.addView(itemView)
            }
        }
    }
    
    private fun updateBudgetProgress() {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        // Bu ayki gelir ve gider
        val income = dataManager.getTotalIncome(currentMonth, currentYear)
        val expense = dataManager.getTotalExpense(currentMonth, currentYear)
        
        // Tekrarlayan giderleri de ekle
        val pendingRecurring = dataManager.getPendingRecurringExpenseTotal(currentMonth, currentYear)
        val totalExpected = expense + pendingRecurring
        
        // Bütçe = Gelir olarak kabul et
        val budget = if (income > 0) income else dataManager.getAverageMonthlyIncome(6)
        
        if (budget > 0) {
            val percentage = ((totalExpected / budget) * 100).toInt().coerceIn(0, 150)
            tvBudgetPercentage.text = "%$percentage"
            progressBudget.progress = percentage.coerceAtMost(100)
            
            // Renk ayarla
            val color = when {
                percentage >= 100 -> R.color.error
                percentage >= 80 -> R.color.warning
                else -> R.color.success
            }
            tvBudgetPercentage.setTextColor(ContextCompat.getColor(requireContext(), color))
            
            tvBudgetSpent.text = "Harcanan: ₺${String.format("%,.0f", expense)}"
            tvBudgetRemaining.text = "Kalan: ₺${String.format("%,.0f", (budget - expense).coerceAtLeast(0.0))}"
            tvBudgetRemaining.setTextColor(ContextCompat.getColor(requireContext(), 
                if (budget > expense) R.color.success else R.color.error))
        } else {
            tvBudgetPercentage.text = "-"
            progressBudget.progress = 0
            tvBudgetSpent.text = "Harcanan: ₺${String.format("%,.0f", expense)}"
            tvBudgetRemaining.text = "Bütçe belirlenmedi"
        }
    }
    
    private fun updateTotalSummary() {
        // Toplam borç
        val totalDebt = dataManager.getTotalDebtAmount()
        tvTotalDebtAmount.text = "₺${String.format("%,.0f", totalDebt)}"
        
        // Toplam beklenen gelir
        val expectedIncome = dataManager.getTotalExpectedIncome()
        tvExpectedIncomeAmount.text = "₺${String.format("%,.0f", expectedIncome)}"
    }
    
    private fun updateMonthlySummary() {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        // Aylık gelir özeti
        val incomeSummary = dataManager.getMonthlyIncomeSummary(currentMonth, currentYear)
        tvMonthlyIncomeReceived.text = "₺${String.format("%,.0f", incomeSummary.received)}"
        tvMonthlyIncomeExpected.text = if (incomeSummary.expected > 0) {
            "(+₺${String.format("%,.0f", incomeSummary.expected)})"
        } else ""
        
        // Aylık gider özeti
        val expenseSummary = dataManager.getMonthlyExpenseSummary(currentMonth, currentYear)
        tvMonthlyExpensePaid.text = "₺${String.format("%,.0f", expenseSummary.received)}"
        tvMonthlyExpenseExpected.text = if (expenseSummary.expected > 0) {
            "(+₺${String.format("%,.0f", expenseSummary.expected)})"
        } else ""
        
        // Net durum
        val netAmount = incomeSummary.total - expenseSummary.total
        tvMonthlyNet.text = "₺${String.format("%,.0f", kotlin.math.abs(netAmount))}"
        if (netAmount >= 0) {
            tvMonthlyNet.text = "+₺${String.format("%,.0f", netAmount)}"
            tvMonthlyNet.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
        } else {
            tvMonthlyNet.text = "-₺${String.format("%,.0f", kotlin.math.abs(netAmount))}"
            tvMonthlyNet.setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
        }
    }
    
    private fun processRecurringTransactions() {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        dataManager.getActiveRecurringTransactions().forEach { recurring ->
            if (recurring.frequency == RecurringFrequency.MONTHLY) {
                return@forEach
            }
            
            val nextExecCalendar = Calendar.getInstance()
            nextExecCalendar.timeInMillis = recurring.nextExecution
            val nextMonth = nextExecCalendar.get(Calendar.MONTH) + 1
            val nextYear = nextExecCalendar.get(Calendar.YEAR)
            
            if (nextYear < currentYear || (nextYear == currentYear && nextMonth < currentMonth)) {
                nextExecCalendar.timeInMillis = System.currentTimeMillis()
                when (recurring.frequency) {
                    RecurringFrequency.DAILY -> nextExecCalendar.add(Calendar.DAY_OF_MONTH, 1)
                    RecurringFrequency.WEEKLY -> nextExecCalendar.add(Calendar.WEEK_OF_YEAR, 1)
                    RecurringFrequency.YEARLY -> nextExecCalendar.add(Calendar.YEAR, 1)
                    else -> {}
                }
                val updated = recurring.copy(nextExecution = nextExecCalendar.timeInMillis)
                dataManager.saveRecurringTransaction(updated)
            }
        }
    }
    
    private fun updateNotificationBadge() {
        val calendar = Calendar.getInstance()
        val today = calendar.clone() as Calendar
        today.set(Calendar.HOUR_OF_DAY, 0)
        today.set(Calendar.MINUTE, 0)
        today.set(Calendar.SECOND, 0)
        today.set(Calendar.MILLISECOND, 0)

        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)

        var notificationCount = 0

        // Kredi kartları - gecikmiş veya yaklaşan (3 gün içinde)
        dataManager.getAllCreditCards().filter { !it.isPaid }.forEach { card ->
            val statementDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, card.statementDay)
                set(Calendar.MONTH, card.statementMonth - 1)
                set(Calendar.YEAR, card.statementYear)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val dueDate = statementDate.clone() as Calendar
            dueDate.set(Calendar.DAY_OF_MONTH, card.dueDay)
            if (card.dueDay < card.statementDay) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Son ödeme tarihi geçmişse bir sonraki aya taşı
            while (dueDate.before(today)) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Gün farkını hesapla
            val diffInMillis = dueDate.timeInMillis - today.timeInMillis
            val daysUntil = (diffInMillis / (1000 * 60 * 60 * 24)).toInt()

            // Gecikmiş veya 3 gün içinde mi?
            if (daysUntil <= 3) {
                val thisMonthPaid = dataManager.getPaymentsForItemThisMonth(card.id, currentMonth, currentYear)
                if (thisMonthPaid < card.monthlyPayment) {
                    notificationCount++
                }
            }
        }

        // Borçlar - gecikmiş veya yaklaşan (3 gün içinde)
        dataManager.getAllDebts().filter { !it.isPaid }.forEach { debt ->
            val dueDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, debt.paymentDay)
                set(Calendar.MONTH, debt.paymentMonth - 1)
                set(Calendar.YEAR, debt.paymentYear)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Son ödeme tarihi geçmişse bir sonraki aya taşı
            while (dueDate.before(today)) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Gün farkını hesapla
            val diffInMillis = dueDate.timeInMillis - today.timeInMillis
            val daysUntil = (diffInMillis / (1000 * 60 * 60 * 24)).toInt()

            // Gecikmiş veya 3 gün içinde mi?
            if (daysUntil <= 3) {
                val thisMonthPaid = dataManager.getPaymentsForItemThisMonth(debt.id, currentMonth, currentYear)
                if (thisMonthPaid < debt.monthlyPayment) {
                    notificationCount++
                }
            }
        }

        // Tekrarlayan işlemler - bu ay içinde ve 3 gün içinde
        dataManager.getPendingRecurringForMonth(currentMonth, currentYear)
            .filter { it.type == RecurringType.EXPENSE }
            .forEach { recurring ->
                val recurringDay = recurring.dayOfMonth ?: 1
                val daysUntil = recurringDay - currentDay
                if (daysUntil in -30..3) {  // Gecikmiş veya yaklaşan
                    notificationCount++
                }
            }

        val ivNotifications = view?.findViewById<ImageView>(R.id.iv_notifications)
        if (notificationCount > 0) {
            ivNotifications?.setColorFilter(ContextCompat.getColor(requireContext(), R.color.error))
        } else {
            ivNotifications?.setColorFilter(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        }
    }
    
    private fun showNotificationsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_income_expense_details, null)
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvTotalAmount = dialogView.findViewById<TextView>(R.id.tv_total_amount)
        val itemsContainer = dialogView.findViewById<LinearLayout>(R.id.items_container)
        val tvEmptyState = dialogView.findViewById<TextView>(R.id.tv_empty_state)
        
        tvDialogTitle.text = "🔔 Bildirimler"
        tvTotalAmount.visibility = View.GONE
        
        val calendar = Calendar.getInstance()
        val today = calendar.clone() as Calendar
        today.set(Calendar.HOUR_OF_DAY, 0)
        today.set(Calendar.MINUTE, 0)
        today.set(Calendar.SECOND, 0)
        today.set(Calendar.MILLISECOND, 0)

        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)

        var hasNotifications = false

        // 1. GECİKMİŞ ÖDEMELER (kırmızı)
        val overdueItems = mutableListOf<NotificationItemData>()

        // Kredi kartları - gecikmiş
        dataManager.getAllCreditCards().filter { !it.isPaid }.forEach { card ->
            val statementDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, card.statementDay)
                set(Calendar.MONTH, card.statementMonth - 1)
                set(Calendar.YEAR, card.statementYear)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val dueDate = statementDate.clone() as Calendar
            dueDate.set(Calendar.DAY_OF_MONTH, card.dueDay)
            if (card.dueDay < card.statementDay) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Gecikmiş ödeme kontrolü - bugünden önceki son ödeme tarihi
            if (dueDate.before(today)) {
                val thisMonthPaid = dataManager.getPaymentsForItemThisMonth(card.id, currentMonth, currentYear)
                if (thisMonthPaid < card.monthlyPayment) {
                    val totalPaid = dataManager.getTotalPaidAmount(card.id)
                    val remaining = card.totalDebt - totalPaid
                    overdueItems.add(NotificationItemData(
                        "💳 ${card.name}",
                        card.monthlyPayment,
                        remaining,
                        "Gecikti!"
                    ))
                }
            }
        }

        // Borçlar - gecikmiş
        dataManager.getAllDebts().filter { !it.isPaid }.forEach { debt ->
            val dueDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, debt.paymentDay)
                set(Calendar.MONTH, debt.paymentMonth - 1)
                set(Calendar.YEAR, debt.paymentYear)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Gecikmiş ödeme kontrolü
            if (dueDate.before(today)) {
                val thisMonthPaid = dataManager.getPaymentsForItemThisMonth(debt.id, currentMonth, currentYear)
                if (thisMonthPaid < debt.monthlyPayment) {
                    val totalPaid = dataManager.getTotalPaidAmount(debt.id)
                    val remaining = debt.totalDebt - totalPaid
                    overdueItems.add(NotificationItemData(
                        "📋 ${debt.name}",
                        debt.monthlyPayment,
                        remaining,
                        "Gecikti!"
                    ))
                }
            }
        }

        // Tekrarlayan - gecikmiş
        dataManager.getPendingRecurringForMonth(currentMonth, currentYear)
            .filter { it.type == RecurringType.EXPENSE }
            .forEach { recurring ->
                val recurringDay = recurring.dayOfMonth ?: 1
                if (recurringDay < currentDay) {
                    overdueItems.add(NotificationItemData(
                        "🔄 ${recurring.name}",
                        recurring.amount,
                        recurring.amount,
                        "Gecikti!"
                    ))
                }
            }
        
        if (overdueItems.isNotEmpty()) {
            hasNotifications = true
            val header = TextView(requireContext()).apply {
                text = "⚠️ Gecikmiş Ödemeler"
                textSize = 16f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
                setPadding(0, 8, 0, 12)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            itemsContainer.addView(header)
            
            overdueItems.forEach { item ->
                itemsContainer.addView(createNotificationItemWithRemaining(item, R.color.error))
            }
        }
        
        // 2. BUGÜN ÖDENECEKLER (turuncu)
        val todayItems = mutableListOf<NotificationItemData>()

        // Kredi kartları - bugün
        dataManager.getAllCreditCards().filter { !it.isPaid }.forEach { card ->
            val statementDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, card.statementDay)
                set(Calendar.MONTH, card.statementMonth - 1)
                set(Calendar.YEAR, card.statementYear)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val dueDate = statementDate.clone() as Calendar
            dueDate.set(Calendar.DAY_OF_MONTH, card.dueDay)
            if (card.dueDay < card.statementDay) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Son ödeme tarihi geçmişse bir sonraki aya taşı
            while (dueDate.before(today)) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Bugün ödenecek mi kontrol et
            if (dueDate.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                dueDate.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
                dueDate.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH)) {
                val thisMonthPaid = dataManager.getPaymentsForItemThisMonth(card.id, currentMonth, currentYear)
                if (thisMonthPaid < card.monthlyPayment) {
                    val totalPaid = dataManager.getTotalPaidAmount(card.id)
                    val remaining = card.totalDebt - totalPaid
                    todayItems.add(NotificationItemData("💳 ${card.name}", card.monthlyPayment, remaining, "Bugün!"))
                }
            }
        }

        // Borçlar - bugün
        dataManager.getAllDebts().filter { !it.isPaid }.forEach { debt ->
            val dueDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, debt.paymentDay)
                set(Calendar.MONTH, debt.paymentMonth - 1)
                set(Calendar.YEAR, debt.paymentYear)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Son ödeme tarihi geçmişse bir sonraki aya taşı
            while (dueDate.before(today)) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Bugün ödenecek mi kontrol et
            if (dueDate.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                dueDate.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
                dueDate.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH)) {
                val thisMonthPaid = dataManager.getPaymentsForItemThisMonth(debt.id, currentMonth, currentYear)
                if (thisMonthPaid < debt.monthlyPayment) {
                    val totalPaid = dataManager.getTotalPaidAmount(debt.id)
                    val remaining = debt.totalDebt - totalPaid
                    todayItems.add(NotificationItemData("📋 ${debt.name}", debt.monthlyPayment, remaining, "Bugün!"))
                }
            }
        }

        // Tekrarlayan - bugün
        dataManager.getPendingRecurringForMonth(currentMonth, currentYear)
            .filter { it.type == RecurringType.EXPENSE }
            .forEach { recurring ->
                val recurringDay = recurring.dayOfMonth ?: 1
                if (recurringDay == currentDay) {
                    todayItems.add(NotificationItemData("🔄 ${recurring.name}", recurring.amount, recurring.amount, "Bugün!"))
                }
            }
        
        if (todayItems.isNotEmpty()) {
            hasNotifications = true
            val header = TextView(requireContext()).apply {
                text = "📅 Bugün Ödenecekler"
                textSize = 16f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
                setPadding(0, 16, 0, 12)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            itemsContainer.addView(header)
            
            todayItems.forEach { item ->
                itemsContainer.addView(createNotificationItemWithRemaining(item, R.color.warning))
            }
        }
        
        // 3. YAKIN ÖDEMELER (1-3 gün içinde)
        val upcomingItems = mutableListOf<NotificationItemData>()

        // Kredi kartları - yaklaşan
        dataManager.getAllCreditCards().filter { !it.isPaid }.forEach { card ->
            val statementDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, card.statementDay)
                set(Calendar.MONTH, card.statementMonth - 1)
                set(Calendar.YEAR, card.statementYear)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val dueDate = statementDate.clone() as Calendar
            dueDate.set(Calendar.DAY_OF_MONTH, card.dueDay)
            if (card.dueDay < card.statementDay) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Son ödeme tarihi geçmişse bir sonraki aya taşı
            while (dueDate.before(today)) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Gün farkını hesapla
            val diffInMillis = dueDate.timeInMillis - today.timeInMillis
            val daysUntil = (diffInMillis / (1000 * 60 * 60 * 24)).toInt()

            // 1-3 gün içinde mi kontrol et
            if (daysUntil in 1..3) {
                val totalPaid = dataManager.getTotalPaidAmount(card.id)
                val remaining = card.totalDebt - totalPaid
                upcomingItems.add(NotificationItemData("💳 ${card.name}", card.monthlyPayment, remaining, "$daysUntil gün"))
            }
        }

        // Borçlar - yaklaşan
        dataManager.getAllDebts().filter { !it.isPaid }.forEach { debt ->
            val dueDate = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, debt.paymentDay)
                set(Calendar.MONTH, debt.paymentMonth - 1)
                set(Calendar.YEAR, debt.paymentYear)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Son ödeme tarihi geçmişse bir sonraki aya taşı
            while (dueDate.before(today)) {
                dueDate.add(Calendar.MONTH, 1)
            }

            // Gün farkını hesapla
            val diffInMillis = dueDate.timeInMillis - today.timeInMillis
            val daysUntil = (diffInMillis / (1000 * 60 * 60 * 24)).toInt()

            // 1-3 gün içinde mi kontrol et
            if (daysUntil in 1..3) {
                val totalPaid = dataManager.getTotalPaidAmount(debt.id)
                val remaining = debt.totalDebt - totalPaid
                upcomingItems.add(NotificationItemData("📋 ${debt.name}", debt.monthlyPayment, remaining, "$daysUntil gün"))
            }
        }

        // Tekrarlayan - yaklaşan
        dataManager.getPendingRecurringForMonth(currentMonth, currentYear)
            .filter { it.type == RecurringType.EXPENSE }
            .forEach { recurring ->
                val recurringDay = recurring.dayOfMonth ?: 1
                val daysUntil = recurringDay - currentDay
                if (daysUntil in 1..3) {
                    upcomingItems.add(NotificationItemData("🔄 ${recurring.name}", recurring.amount, recurring.amount, "$daysUntil gün"))
                }
            }
        
        if (upcomingItems.isNotEmpty()) {
            hasNotifications = true
            val header = TextView(requireContext()).apply {
                text = "⏰ Yaklaşan Ödemeler"
                textSize = 16f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
                setPadding(0, 16, 0, 12)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            itemsContainer.addView(header)
            
            upcomingItems.forEach { item ->
                itemsContainer.addView(createNotificationItemWithRemaining(item, R.color.primary))
            }
        }
        
        // 4. BEKLENEN GELİRLER
        val expectedIncomes = dataManager.getAllIncomes()
            .filter { it.month == currentMonth && it.year == currentYear && !it.isReceived }
        
        if (expectedIncomes.isNotEmpty()) {
            hasNotifications = true
            val header = TextView(requireContext()).apply {
                text = "💰 Beklenen Gelirler"
                textSize = 16f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
                setPadding(0, 16, 0, 12)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            itemsContainer.addView(header)
            
            expectedIncomes.forEach { income ->
                itemsContainer.addView(createNotificationItem(
                    "💵 ${income.description}",
                    "₺${String.format("%,.0f", income.amount)}",
                    "Bekliyor",
                    R.color.success
                ))
            }
        }
        
        // Boş durum
        if (!hasNotifications) {
            tvEmptyState.visibility = View.VISIBLE
            tvEmptyState.text = "🎉 Şu an bildiriminiz yok!\nTüm ödemeleriniz güncel."
            itemsContainer.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            itemsContainer.visibility = View.VISIBLE
        }
        
        AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Tamam", null)
            .show()
    }
    
    // Bildirim item veri sınıfı
    private data class NotificationItemData(
        val name: String,
        val monthlyAmount: Double,
        val remainingAmount: Double,
        val status: String
    )
    
    private fun createNotificationItemWithRemaining(item: NotificationItemData, statusColor: Int): View {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 12)
        }
        
        // İlk satır: İsim ve Durum
        val row1 = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        
        val tvName = TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = item.name
            textSize = 14f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
        }
        
        val tvStatus = TextView(requireContext()).apply {
            text = item.status
            textSize = 12f
            setTextColor(ContextCompat.getColor(requireContext(), statusColor))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        row1.addView(tvName)
        row1.addView(tvStatus)
        
        // İkinci satır: Aylık ve Kalan
        val row2 = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, 4, 0, 0)
        }
        
        val tvMonthly = TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = "Aylık: ₺${String.format("%,.0f", item.monthlyAmount)}"
            textSize = 12f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        }
        
        val tvRemaining = TextView(requireContext()).apply {
            text = "Kalan: ₺${String.format("%,.0f", item.remainingAmount)}"
            textSize = 12f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        row2.addView(tvMonthly)
        row2.addView(tvRemaining)
        
        container.addView(row1)
        container.addView(row2)
        
        return container
    }
    
    private fun createNotificationItem(name: String, amount: String, status: String, statusColor: Int): View {
        val itemView = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 8, 0, 8)
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        
        val tvName = TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = name
            textSize = 14f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
        }
        
        val tvAmount = TextView(requireContext()).apply {
            text = amount
            textSize = 14f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        val tvStatus = TextView(requireContext()).apply {
            text = " • $status"
            textSize = 12f
            setTextColor(ContextCompat.getColor(requireContext(), statusColor))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        itemView.addView(tvName)
        itemView.addView(tvAmount)
        itemView.addView(tvStatus)
        
        return itemView
    }
    
    // Erteleme dialog'u göster
    private fun showPostponeDialog(itemType: String, itemId: String, itemName: String, currentMonth: Int, currentYear: Int) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_postpone, null)
        
        val spinnerMonth = dialogView.findViewById<Spinner>(R.id.spinner_postpone_month)
        val spinnerYear = dialogView.findViewById<Spinner>(R.id.spinner_postpone_year)
        
        // Ay seçenekleri
        val months = arrayOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", 
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        spinnerMonth.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, months)
        spinnerMonth.setSelection(currentMonth) // Bir sonraki ay
        
        // Yıl seçenekleri
        val years = (currentYear..currentYear + 2).map { it.toString() }.toTypedArray()
        spinnerYear.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, years)
        
        AlertDialog.Builder(requireContext())
            .setTitle("📅 $itemName Ertele")
            .setView(dialogView)
            .setPositiveButton("Ertele") { _, _ ->
                val toMonth = spinnerMonth.selectedItemPosition + 1
                val toYear = currentYear + spinnerYear.selectedItemPosition
                
                when (itemType) {
                    "income" -> dataManager.postponeIncome(itemId, toMonth, toYear)
                    "debt" -> dataManager.postponeDebt(itemId, toMonth, toYear)
                    "recurring" -> dataManager.postponeRecurring(itemId, toMonth, toYear)
                }
                
                val monthName = months[toMonth - 1]
                Toast.makeText(requireContext(), "✅ $monthName $toYear'a ertelendi", Toast.LENGTH_SHORT).show()
                viewModel.loadData()
                updateMonthlySummary()
                updateTotalSummary()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
    
    private fun showPendingDebtsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_income_expense_details, null)
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvTotalAmount = dialogView.findViewById<TextView>(R.id.tv_total_amount)
        val itemsContainer = dialogView.findViewById<LinearLayout>(R.id.items_container)

        tvDialogTitle.text = "Ödenecek Borçlar"
        
        // Ödenmemiş kartlar ve borçlar
        val unpaidCards = dataManager.getAllCreditCards().filter { !it.isPaid }
        val unpaidDebts = dataManager.getAllDebts().filter { !it.isPaid }
        
        var totalPending = 0.0
        
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        // Kredi kartlarını listele
        if (unpaidCards.isNotEmpty()) {
            val cardHeader = TextView(requireContext()).apply {
                text = "Kredi Kartları"
                textSize = 14f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                setPadding(0, 0, 0, 12)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            itemsContainer.addView(cardHeader)
            
            unpaidCards.forEach { card ->
                val totalPaid = dataManager.getTotalPaidAmount(card.id)
                val remaining = card.totalDebt - totalPaid
                val monthlyPayment = minOf(remaining, card.monthlyPayment)
                
                // Bu ay yapılan ödemeyi düş
                val thisMonthPaid = dataManager.getPaymentsForItemThisMonth(card.id, currentMonth, currentYear)
                val stillDue = (monthlyPayment - thisMonthPaid).coerceAtLeast(0.0)
                totalPending += stillDue
                
                val itemView = createPendingItemView(
                    icon = "💳",
                    name = card.name,
                    bank = card.bank,
                    monthlyPayment = monthlyPayment,
                    totalRemaining = remaining,
                    remainingInstallments = card.remainingInstallments,
                    dueDay = card.dueDay,
                    itemId = card.id,
                    isCreditCard = true
                )
                itemsContainer.addView(itemView)
            }
        }
        
        // Borçları listele
        if (unpaidDebts.isNotEmpty()) {
            val debtHeader = TextView(requireContext()).apply {
                text = "Borçlar"
                textSize = 14f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                setPadding(0, 20, 0, 12)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            itemsContainer.addView(debtHeader)
            
            unpaidDebts.forEach { debt ->
                val totalPaid = dataManager.getTotalPaidAmount(debt.id)
                val remaining = debt.totalDebt - totalPaid
                val monthlyPayment = minOf(remaining, debt.monthlyPayment)
                
                // Bu ay yapılan ödemeyi düş
                val thisMonthPaid = dataManager.getPaymentsForItemThisMonth(debt.id, currentMonth, currentYear)
                val stillDue = (monthlyPayment - thisMonthPaid).coerceAtLeast(0.0)
                totalPending += stillDue
                
                val debtIcon = when(debt.type) {
                    DebtType.PERSONAL -> "👤"
                    DebtType.CORPORATE -> "🏢"
                    DebtType.CURRENCY_DEBT -> "💵"
                    DebtType.GOLD_DEBT -> "🪙"
                }
                
                val itemView = createPendingItemView(
                    icon = debtIcon,
                    name = debt.name,
                    bank = debt.description,
                    monthlyPayment = monthlyPayment,
                    totalRemaining = remaining,
                    remainingInstallments = debt.remainingInstallments,
                    dueDay = debt.paymentDay,
                    itemId = debt.id,
                    isCreditCard = false
                )
                itemsContainer.addView(itemView)
            }
        }
        
        // Tekrarlayan giderleri listele
        val pendingRecurring = dataManager.getPendingRecurringForMonth(currentMonth, currentYear)
            .filter { it.type == RecurringType.EXPENSE }
        
        if (pendingRecurring.isNotEmpty()) {
            val recurringHeader = TextView(requireContext()).apply {
                text = "Tekrarlayan Ödemeler"
                textSize = 14f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                setPadding(0, 20, 0, 12)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            itemsContainer.addView(recurringHeader)
            
            pendingRecurring.forEach { recurring ->
                totalPending += recurring.amount
                
                val itemView = createRecurringPendingItemView(recurring, currentMonth, currentYear)
                itemsContainer.addView(itemView)
            }
        }
        
        // Boş durum
        if (unpaidCards.isEmpty() && unpaidDebts.isEmpty() && pendingRecurring.isEmpty()) {
            val emptyText = TextView(requireContext()).apply {
                text = "🎉 Tebrikler! Ödenmemiş borcunuz yok."
                textSize = 16f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
                setPadding(0, 32, 0, 32)
                gravity = android.view.Gravity.CENTER
            }
            itemsContainer.addView(emptyText)
        }
        
        tvTotalAmount.text = "Bu Ay Ödenecek: ₺${String.format("%,.0f", totalPending)}"
        tvTotalAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.error))

        // Dışa aktarma section'ını gizle
        dialogView.findViewById<LinearLayout>(R.id.export_section)?.visibility = View.GONE

        // Buton ayarları
        val btnClose = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_close)
        val btnPreviousMonths = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_previous_months)
        val btnResetMonth = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_reset_month)

        btnPreviousMonths?.text = "ÖDENENLERİ GÖR"
        btnResetMonth?.visibility = View.GONE

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        btnClose?.setOnClickListener {
            dialog.dismiss()
        }

        btnPreviousMonths?.setOnClickListener {
            dialog.dismiss()
            findNavController().navigate(R.id.navigation_paid)
        }

        dialog.show()
    }
    
    private fun createPendingItemView(
        icon: String,
        name: String,
        bank: String,
        monthlyPayment: Double,
        totalRemaining: Double,
        remainingInstallments: Int,
        dueDay: Int,
        itemId: String,
        isCreditCard: Boolean
    ): View {
        val itemView = layoutInflater.inflate(R.layout.item_pending_debt, null)

        val tvIcon = itemView.findViewById<TextView>(R.id.tv_icon)
        val tvDebtName = itemView.findViewById<TextView>(R.id.tv_debt_name)
        val tvDueDate = itemView.findViewById<TextView>(R.id.tv_due_date)
        val tvTotalRemaining = itemView.findViewById<TextView>(R.id.tv_total_remaining)
        val tvMonthlyPayment = itemView.findViewById<TextView>(R.id.tv_monthly_payment)
        val tvStatusBadge = itemView.findViewById<TextView>(R.id.tv_status_badge)

        // Bu ay için ödeme yapıldı mı kontrol et
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        val thisMonthPaid = dataManager.getPaymentsForItemThisMonth(itemId, currentMonth, currentYear)
        val stillDue = (monthlyPayment - thisMonthPaid).coerceAtLeast(0.0)
        val isPaidThisMonth = stillDue <= 0

        tvIcon.text = icon
        tvDebtName.text = "$name${if (bank.isNotEmpty()) " ($bank)" else ""}"
        tvTotalRemaining.text = "Toplam kalan: ₺${String.format("%,.0f", totalRemaining)}"

        if (isPaidThisMonth) {
            tvDueDate.text = "✅ Bu ay ödendi • $remainingInstallments taksit kaldı"
            tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
            tvMonthlyPayment.text = "₺${String.format("%,.0f", monthlyPayment)}"
            tvMonthlyPayment.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            tvStatusBadge.visibility = View.VISIBLE
            tvStatusBadge.text = "ÖDENDİ"
            tvStatusBadge.setBackgroundResource(R.drawable.rounded_success)
        } else {
            tvMonthlyPayment.text = "₺${String.format("%,.0f", stillDue)}"

            // Ödeme tarihi uyarısı
            val today = calendar.get(Calendar.DAY_OF_MONTH)
            if (dueDay < today) {
                tvDueDate.text = "⚠️ GECİKMİŞ! Ayın $dueDay'i • $remainingInstallments taksit kaldı"
                tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
                tvMonthlyPayment.setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
            } else if (dueDay <= today + 3) {
                tvDueDate.text = "Son ödeme: Ayın $dueDay'i • $remainingInstallments taksit kaldı"
                tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
                tvMonthlyPayment.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
            } else {
                tvDueDate.text = "Son ödeme: Ayın $dueDay'i • $remainingInstallments taksit kaldı"
                tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                tvMonthlyPayment.setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
            }
        }

        return itemView
    }
    
    private fun createRecurringPendingItemView(recurring: RecurringTransaction, month: Int, year: Int): View {
        val itemView = layoutInflater.inflate(R.layout.item_pending_debt, null)

        val tvIcon = itemView.findViewById<TextView>(R.id.tv_icon)
        val tvDebtName = itemView.findViewById<TextView>(R.id.tv_debt_name)
        val tvDueDate = itemView.findViewById<TextView>(R.id.tv_due_date)
        val tvTotalRemaining = itemView.findViewById<TextView>(R.id.tv_total_remaining)
        val tvMonthlyPayment = itemView.findViewById<TextView>(R.id.tv_monthly_payment)
        val tvStatusBadge = itemView.findViewById<TextView>(R.id.tv_status_badge)

        val icon = when {
            recurring.name.contains("internet", ignoreCase = true) -> "🌐"
            recurring.name.contains("elektrik", ignoreCase = true) -> "⚡"
            recurring.name.contains("su", ignoreCase = true) -> "💧"
            recurring.name.contains("doğalgaz", ignoreCase = true) || recurring.name.contains("gaz", ignoreCase = true) -> "🔥"
            recurring.name.contains("telefon", ignoreCase = true) -> "📱"
            recurring.name.contains("kira", ignoreCase = true) -> "🏠"
            recurring.name.contains("netflix", ignoreCase = true) || recurring.name.contains("spotify", ignoreCase = true) -> "📺"
            recurring.type == RecurringType.INCOME -> "💰"
            else -> "🔄"
        }

        tvIcon.text = icon
        tvDebtName.text = recurring.name

        val frequencyText = when (recurring.frequency) {
            RecurringFrequency.DAILY -> "Günlük"
            RecurringFrequency.WEEKLY -> "Haftalık"
            RecurringFrequency.MONTHLY -> "Aylık"
            RecurringFrequency.YEARLY -> "Yıllık"
        }

        val dayText = if (recurring.dayOfMonth != null) "Ayın ${recurring.dayOfMonth}'i" else ""
        tvDueDate.text = "$frequencyText${if (dayText.isNotEmpty()) " • $dayText" else ""}"

        tvMonthlyPayment.text = "₺${String.format("%,.0f", recurring.amount)}"
        tvMonthlyPayment.setTextColor(ContextCompat.getColor(requireContext(),
            if (recurring.type == RecurringType.EXPENSE) R.color.error else R.color.success))

        // Ödeme günü yaklaştı mı?
        val calendar = Calendar.getInstance()
        val today = calendar.get(Calendar.DAY_OF_MONTH)
        val dueDay = recurring.dayOfMonth ?: 1

        if (recurring.frequency == RecurringFrequency.MONTHLY) {
            if (dueDay < today) {
                tvTotalRemaining.text = "⚠️ Ödeme günü geçti!"
                tvTotalRemaining.setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
                tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
            } else if (dueDay <= today + 3) {
                tvTotalRemaining.text = "⏰ Ödeme günü yaklaşıyor"
                tvTotalRemaining.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
                tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
            } else {
                tvTotalRemaining.text = "Bekliyor"
                tvTotalRemaining.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            }
        } else {
            tvTotalRemaining.text = "Bekliyor"
            tvTotalRemaining.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        }

        // "Ödedim" badge olarak göster
        tvStatusBadge.visibility = View.VISIBLE
        tvStatusBadge.text = "ÖDEDİM"
        tvStatusBadge.setBackgroundResource(R.drawable.rounded_primary)
        tvStatusBadge.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Ödeme Onayı")
                .setMessage("${recurring.name} için ₺${String.format("%,.0f", recurring.amount)} ödeme yapıldı olarak işaretlensin mi?")
                .setPositiveButton("Evet") { _, _ ->
                    dataManager.markRecurringPaidForMonth(recurring.id, month, year)
                    Toast.makeText(requireContext(), "✅ ${recurring.name} ödendi olarak işaretlendi", Toast.LENGTH_SHORT).show()
                    viewModel.loadData()
                }
                .setNegativeButton("İptal", null)
                .show()
        }

        return itemView
    }

    private fun displayCardsAndDebts(cards: List<CreditCard>, debts: List<Debt>) {
        cardsAndDebtsContainer.removeAllViews()

        // Önce tamamlanmış borçları kontrol et ve isPaid güncelle
        cards.forEach { card ->
            dataManager.checkAndMarkCardPaidIfComplete(card.id)
        }
        debts.forEach { debt ->
            dataManager.checkAndMarkDebtPaidIfComplete(debt.id)
        }

        // Güncel listeyi tekrar al
        val updatedCards = dataManager.getAllCreditCards()
        val updatedDebts = dataManager.getAllDebts()

        val activeCards = updatedCards.filter { !it.isPaid }
        val activeDebts = updatedDebts.filter { !it.isPaid }

        // Bu ayki bekleyen tekrarlayan işlemler
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        val pendingRecurring = dataManager.getPendingRecurringForMonth(currentMonth, currentYear)

        // Aktif faturaları al (ödenmemiş)
        val activeBills = dataManager.getActiveBillReminders().filter { !it.isPaid }

        if (activeCards.isEmpty() && activeDebts.isEmpty() && pendingRecurring.isEmpty() && activeBills.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            cardsAndDebtsContainer.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            cardsAndDebtsContainer.visibility = View.VISIBLE

            // Tekrarlayan işlemleri göster
            displayRecurringItems(pendingRecurring, currentMonth, currentYear)

            // Faturaları göster
            displayBillItems(activeBills)

            // Kartlar ve borçlar
            displayActiveItems(activeCards, activeDebts)
        }
    }
    
    private fun displayRecurringItems(recurringList: List<RecurringTransaction>, month: Int, year: Int) {
        if (recurringList.isEmpty()) return
        
        // Başlık ekle
        val headerView = TextView(requireContext()).apply {
            text = "🔄 Tekrarlayan Ödemeler"
            textSize = 16f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
            setPadding(16, 24, 16, 8)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        cardsAndDebtsContainer.addView(headerView)
        
        recurringList.forEach { recurring ->
            val itemView = createRecurringCardView(recurring, month, year)
            cardsAndDebtsContainer.addView(itemView)
        }
    }
    
    private fun createRecurringCardView(recurring: RecurringTransaction, month: Int, year: Int): View {
        val itemView = layoutInflater.inflate(R.layout.item_credit_card_new, cardsAndDebtsContainer, false)
        
        val iconContainer = itemView.findViewById<LinearLayout>(R.id.icon_container)
        val ivIcon = itemView.findViewById<ImageView>(R.id.iv_icon)
        val tvBankName = itemView.findViewById<TextView>(R.id.tv_bank_name)
        val tvCardName = itemView.findViewById<TextView>(R.id.tv_card_name)
        val tvDates = itemView.findViewById<TextView>(R.id.tv_dates)
        val tvDueDate = itemView.findViewById<TextView>(R.id.tv_due_date)
        val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
        val tvInstallments = itemView.findViewById<TextView>(R.id.tv_installments)
        val tvTotalDebt = itemView.findViewById<TextView>(R.id.tv_total_debt)
        val tvRemainingDebt = itemView.findViewById<TextView>(R.id.tv_remaining_debt)
        val tvPaidAmount = itemView.findViewById<TextView>(R.id.tv_paid_amount)
        val ivEdit = itemView.findViewById<ImageView>(R.id.iv_edit)
        
        // İkon belirle
        iconContainer.setBackgroundResource(
            if (recurring.type == RecurringType.EXPENSE) R.drawable.rounded_orange else R.drawable.rounded_green
        )
        ivIcon.setImageResource(R.drawable.ic_credit_card)
        
        // Bilgileri doldur
        val frequencyText = when (recurring.frequency) {
            RecurringFrequency.DAILY -> "Günlük"
            RecurringFrequency.WEEKLY -> "Haftalık"
            RecurringFrequency.MONTHLY -> "Aylık"
            RecurringFrequency.YEARLY -> "Yıllık"
        }
        tvBankName.text = frequencyText
        tvCardName.text = recurring.name
        
        val dayText = if (recurring.dayOfMonth != null) "Her ayın ${recurring.dayOfMonth}'i" else ""
        tvDates.text = dayText
        
        // Ödeme günü durumu
        val calendar = Calendar.getInstance()
        val today = calendar.get(Calendar.DAY_OF_MONTH)
        val dueDay = recurring.dayOfMonth ?: 1
        
        if (recurring.frequency == RecurringFrequency.MONTHLY) {
            when {
                dueDay < today -> {
                    tvDueDate.text = "⚠️ GECİKMİŞ"
                    tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
                }
                dueDay <= today + 3 -> {
                    tvDueDate.text = "⏰ $dueDay gün kaldı"
                    tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
                }
                else -> {
                    tvDueDate.text = "Ayın $dueDay'i"
                    tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                }
            }
        } else {
            tvDueDate.text = ""
        }
        
        tvAmount.text = "₺${String.format("%,.0f", recurring.amount)}"
        tvInstallments.text = if (recurring.type == RecurringType.EXPENSE) "Gider" else "Gelir"
        
        tvTotalDebt.text = "₺${String.format("%,.0f", recurring.amount)}"
        tvRemainingDebt.text = "₺${String.format("%,.0f", recurring.amount)}"
        tvPaidAmount.text = "₺0"
        
        // Edit butonu gizle
        ivEdit.visibility = View.GONE
        
        // Tıklama - Ödeme dialog'u
        itemView.setOnClickListener {
            showRecurringPaymentDialog(recurring, month, year)
        }
        
        return itemView
    }
    
    private fun showRecurringPaymentDialog(recurring: RecurringTransaction, month: Int, year: Int) {
        val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", 
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        
        AlertDialog.Builder(requireContext())
            .setTitle("${recurring.name}")
            .setMessage("""
                Tutar: ₺${String.format("%,.0f", recurring.amount)}
                Dönem: ${monthNames[month]} $year
                Ödeme Günü: ${recurring.dayOfMonth ?: "-"}
                
                Bu ödemeyi yaptınız mı?
            """.trimIndent())
            .setPositiveButton("✅ Ödedim") { _, _ ->
                dataManager.markRecurringPaidForMonth(recurring.id, month, year)
                Toast.makeText(requireContext(), "✅ ${recurring.name} ödendi olarak kaydedildi", Toast.LENGTH_SHORT).show()
                viewModel.loadData()
            }
            .setNegativeButton("Henüz Değil", null)
            .setNeutralButton("Detay") { _, _ ->
                findNavController().navigate(R.id.navigation_recurring)
            }
            .show()
    }

    private fun displayBillItems(bills: List<BillReminder>) {
        if (bills.isEmpty()) return

        // Başlık ekle
        val headerView = TextView(requireContext()).apply {
            text = "🧾 Faturalar"
            textSize = 16f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
            setPadding(16, 24, 16, 8)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        cardsAndDebtsContainer.addView(headerView)

        bills.forEach { bill ->
            val itemView = createBillCardView(bill)
            cardsAndDebtsContainer.addView(itemView)
        }
    }

    private fun createBillCardView(bill: BillReminder): View {
        val itemView = layoutInflater.inflate(R.layout.item_credit_card_new, cardsAndDebtsContainer, false)

        val tvBankName = itemView.findViewById<TextView>(R.id.tv_bank_name)
        val tvCardName = itemView.findViewById<TextView>(R.id.tv_card_name)
        val tvDates = itemView.findViewById<TextView>(R.id.tv_dates)
        val tvDueDate = itemView.findViewById<TextView>(R.id.tv_due_date)
        val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
        val tvInstallments = itemView.findViewById<TextView>(R.id.tv_installments)
        val ivEdit = itemView.findViewById<ImageView>(R.id.iv_edit)
        val ivIcon = itemView.findViewById<ImageView>(R.id.iv_icon)

        // Fatura türüne göre emoji ve isim
        val billTypeEmoji = when (bill.billType ?: BillType.OTHER) {
            BillType.ELECTRICITY -> "💡"
            BillType.WATER -> "💧"
            BillType.NATURAL_GAS -> "🔥"
            BillType.INTERNET -> "🌐"
            BillType.PHONE -> "📞"
            BillType.MOBILE -> "📱"
            BillType.RENT -> "🏠"
            BillType.BUILDING_FEE -> "🏢"
            BillType.INSURANCE -> "🛡️"
            BillType.SUBSCRIPTION -> "🎬"
            BillType.OTHER -> "📝"
        }

        val billTypeName = when (bill.billType ?: BillType.OTHER) {
            BillType.ELECTRICITY -> "Elektrik"
            BillType.WATER -> "Su"
            BillType.NATURAL_GAS -> "Doğalgaz"
            BillType.INTERNET -> "İnternet"
            BillType.PHONE -> "Telefon"
            BillType.MOBILE -> "Cep Telefonu"
            BillType.RENT -> "Kira"
            BillType.BUILDING_FEE -> "Aidat"
            BillType.INSURANCE -> "Sigorta"
            BillType.SUBSCRIPTION -> "Abonelik"
            BillType.OTHER -> "Diğer"
        }

        // Icon'u fatura icon'u yap
        ivIcon.setImageResource(R.drawable.ic_nav_bills)

        tvBankName.text = billTypeName
        tvCardName.text = "$billTypeEmoji ${bill.name}"
        tvDates.text = "Her ayın ${bill.dueDay}. günü"
        tvAmount.text = "₺${String.format("%,.0f", bill.amount)}"
        tvInstallments.text = "Fatura"

        // Vade tarihi durumu
        val now = System.currentTimeMillis()
        val dueDate = bill.nextDueDate
        val daysDiff = ((dueDate - now) / (1000 * 60 * 60 * 24)).toInt()

        val dateFormat = SimpleDateFormat("dd MMM", Locale("tr", "TR"))
        val dueDateStr = dateFormat.format(Date(dueDate))

        when {
            daysDiff < 0 -> {
                tvDueDate.text = "⚠️ GECİKMİŞ ($dueDateStr)"
                tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
            }
            daysDiff <= 3 -> {
                tvDueDate.text = "⏰ $daysDiff gün kaldı ($dueDateStr)"
                tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
            }
            else -> {
                tvDueDate.text = "Vade: $dueDateStr"
                tvDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            }
        }

        // Düzenle butonu gizle
        ivEdit.visibility = View.GONE

        // Tıklama - Fatura ödeme dialog'u
        itemView.setOnClickListener {
            showBillPaymentDialog(bill)
        }

        return itemView
    }

    private fun showBillPaymentDialog(bill: BillReminder) {
        val billTypeName = when (bill.billType ?: BillType.OTHER) {
            BillType.ELECTRICITY -> "Elektrik"
            BillType.WATER -> "Su"
            BillType.NATURAL_GAS -> "Doğalgaz"
            BillType.INTERNET -> "İnternet"
            BillType.PHONE -> "Telefon"
            BillType.MOBILE -> "Cep Telefonu"
            BillType.RENT -> "Kira"
            BillType.BUILDING_FEE -> "Aidat"
            BillType.INSURANCE -> "Sigorta"
            BillType.SUBSCRIPTION -> "Abonelik"
            BillType.OTHER -> "Diğer"
        }

        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")

        AlertDialog.Builder(requireContext())
            .setTitle("${bill.name}")
            .setMessage("""
                Tür: $billTypeName
                Tutar: ₺${String.format("%,.0f", bill.amount)}
                Vade Günü: ${bill.dueDay}
                Dönem: ${monthNames[currentMonth]} $currentYear

                Bu faturayı ödedîniz mi?
            """.trimIndent())
            .setPositiveButton("✅ Ödedim") { _, _ ->
                // Fatura ödemesini kaydet
                val payment = Payment(
                    id = java.util.UUID.randomUUID().toString(),
                    itemType = PaymentType.BILL,
                    cardId = null,
                    debtId = null,
                    billId = bill.id,
                    amount = bill.amount,
                    paidDate = System.currentTimeMillis(),
                    note = "${bill.name} fatura ödemesi - $billTypeName",
                    categoryId = bill.categoryId,
                    description = "${bill.name} fatura ödemesi - $billTypeName"
                )
                dataManager.savePayment(payment)

                // Gider işlemi oluştur (fatura ödemesi gider olarak kaydedilir)
                val transaction = Transaction(
                    id = java.util.UUID.randomUUID().toString(),
                    categoryId = bill.categoryId ?: "",
                    amount = bill.amount,
                    description = "${bill.name} - $billTypeName",
                    date = System.currentTimeMillis(),
                    type = CategoryType.EXPENSE
                )

                // Bütçe kontrolü yap
                bill.categoryId?.let { categoryId ->
                    val category = dataManager.getAllCategories().find { it.id == categoryId }
                    category?.let { cat ->
                        val budgetWarning = budgetLimitManager.checkNewTransaction(cat, bill.amount)
                        if (budgetWarning != null) {
                            showBudgetWarningDialog(budgetWarning) {
                                dataManager.saveTransaction(transaction)
                            }
                            return@setPositiveButton
                        }
                    }
                }

                dataManager.saveTransaction(transaction)

                // Faturayı ödendi olarak işaretle
                dataManager.markBillPaid(bill.id)

                Toast.makeText(requireContext(), "✅ ${bill.name} faturası ödendi", Toast.LENGTH_SHORT).show()
                viewModel.loadData()
            }
            .setNegativeButton("Henüz Değil", null)
            .setNeutralButton("Detay") { _, _ ->
                findNavController().navigate(R.id.navigation_bills)
            }
            .show()
    }

    private fun displayActiveItems(cards: List<CreditCard>, debts: List<Debt>) {
        val cardColors = listOf(
            R.drawable.rounded_blue,
            R.drawable.rounded_orange,
            R.drawable.rounded_purple,
            R.drawable.rounded_green
        )
        
        cards.forEachIndexed { index, card ->
            val itemView = layoutInflater.inflate(R.layout.item_credit_card_new, cardsAndDebtsContainer, false)
            
            val iconContainer = itemView.findViewById<FrameLayout>(R.id.icon_container)
            val ivIcon = itemView.findViewById<ImageView>(R.id.iv_icon)
            val tvBankName = itemView.findViewById<TextView>(R.id.tv_bank_name)
            val tvCardName = itemView.findViewById<TextView>(R.id.tv_card_name)
            val tvDates = itemView.findViewById<TextView>(R.id.tv_dates)
            val tvDueDate = itemView.findViewById<TextView>(R.id.tv_due_date)
            val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
            val tvInstallments = itemView.findViewById<TextView>(R.id.tv_installments)
            val tvTotalDebt = itemView.findViewById<TextView>(R.id.tv_total_debt)
            val tvRemainingDebt = itemView.findViewById<TextView>(R.id.tv_remaining_debt)
            val ivEdit = itemView.findViewById<ImageView>(R.id.iv_edit)
            
            // Set icon and background
            ivIcon.setImageResource(R.drawable.ic_card)
            
            // Banka adını göster
            val bank = BankList.getBankByName(card.bank) ?: BankList.getBankByCode(card.bank)
            tvBankName.text = bank?.name ?: card.bank
            tvCardName.text = card.name
            
            // Düzenle butonu
            ivEdit.setOnClickListener {
                showEditCardDialog(card)
            }
            
            val calendar = Calendar.getInstance()
            calendar.set(card.statementYear, card.statementMonth - 1, card.statementDay)
            val monthFormat = SimpleDateFormat("MMMM", Locale("tr", "TR"))
            tvDates.text = "Kesim: ${card.statementDay} ${monthFormat.format(calendar.time)}"
            
            calendar.set(card.statementYear, card.statementMonth - 1, card.dueDay)
            if (card.dueDay < card.statementDay) {
                calendar.add(Calendar.MONTH, 1)
            }
            tvDueDate.text = "Vade: ${card.dueDay} ${monthFormat.format(calendar.time)}"
            
            tvAmount.text = "₺${String.format("%,.0f", card.monthlyPayment)}"
            tvInstallments.text = if (card.installments > 1) {
                "${card.remainingInstallments} taksit"
            } else {
                "Peşin"
            }
            
            // Calculate amounts
            val paidAmount = dataManager.getTotalPaidAmount(card.id)
            val remainingAmount = dataManager.getRemainingDebtAmount(card.totalDebt, paidAmount)
            
            tvTotalDebt.text = "Toplam: ₺${String.format("%,.0f", card.totalDebt)}"
            tvRemainingDebt.text = "Kalan: ₺${String.format("%,.0f", remainingAmount)}"
            
            // Click listeners
            itemView.setOnClickListener {
                showPaymentDialog(card)
            }
            
            itemView.setOnLongClickListener {
                showOptionsMenu(card)
                true
            }
            
            cardsAndDebtsContainer.addView(itemView)
        }
        
        val debtColors = listOf(
            R.drawable.rounded_purple,
            R.drawable.rounded_green,
            R.drawable.rounded_orange,
            R.drawable.rounded_blue
        )
        
        debts.forEachIndexed { index, debt ->
            val itemView = layoutInflater.inflate(R.layout.item_debt_new, cardsAndDebtsContainer, false)
            
            val tvDebtName = itemView.findViewById<TextView>(R.id.tv_debt_name)
            val tvPaymentInfo = itemView.findViewById<TextView>(R.id.tv_payment_info)
            val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
            val tvRemaining = itemView.findViewById<TextView>(R.id.tv_remaining)
            val tvTotalDebt = itemView.findViewById<TextView>(R.id.tv_total_debt)
            val tvRemainingDebt = itemView.findViewById<TextView>(R.id.tv_remaining_debt)
            val tvPaidAmount = itemView.findViewById<TextView>(R.id.tv_paid_amount)
            val ivIcon = itemView.findViewById<ImageView>(R.id.iv_icon)
            
            // Setup icon based on type
            when (debt.type) {
                DebtType.PERSONAL -> ivIcon.setImageResource(R.drawable.ic_nav_home)
                DebtType.CORPORATE -> ivIcon.setImageResource(R.drawable.ic_nav_bills)
                DebtType.CURRENCY_DEBT -> ivIcon.setImageResource(R.drawable.ic_nav_currency)
                DebtType.GOLD_DEBT -> ivIcon.setImageResource(R.drawable.ic_nav_gold)
            }
            
            tvDebtName.text = debt.name
            
            val calendar = Calendar.getInstance()
            calendar.set(debt.paymentYear, debt.paymentMonth - 1, debt.paymentDay)
            val monthFormat = SimpleDateFormat("MMMM", Locale("tr", "TR"))
            tvPaymentInfo.text = "Vade: ${debt.paymentDay} ${monthFormat.format(calendar.time)}"
            
            tvRemaining.text = if (debt.installments > 1) {
                "${debt.remainingInstallments} ay kalan"
            } else {
                "Peşin"
            }
            
            // Calculate amounts
            val paidAmount = dataManager.getTotalPaidAmount(debt.id)
            
            // Display with currency/gold info if applicable
            when (debt.type) {
                DebtType.CURRENCY_DEBT -> {
                    val currentRate = dataManager.getAllCurrencyRates()
                        .find { it.code == debt.currencyCode }?.buyRate ?: debt.currencyRate ?: 0.0
                    
                    val currentTotalTL = (debt.currencyAmount ?: 0.0) * currentRate
                    val remainingCurrency = dataManager.getRemainingCurrencyAmount(debt.id)
                    val remainingTL = remainingCurrency * currentRate // UPDATED: Use current rate for consistency
                    
                    tvTotalDebt.text = "Ana: ${String.format("%.2f", debt.currencyAmount ?: 0.0)} ${debt.currencyCode} (₺${String.format("%,.0f", currentTotalTL)})"
                    tvRemainingDebt.text = "Kalan: ${String.format("%.2f", remainingCurrency)} ${debt.currencyCode} (₺${String.format("%,.0f", remainingTL)})"
                    tvAmount.text = "₺${String.format("%,.0f", remainingTL)}"
                }
                DebtType.GOLD_DEBT -> {
                    val goldTypeText = when (debt.goldType) {
                        GoldType.GRAM_24, GoldType.GRAM -> "Gram"
                        GoldType.GRAM_22 -> "22 Ayar"
                        GoldType.GRAM_14 -> "14 Ayar"
                        GoldType.QUARTER -> "Çeyrek"
                        GoldType.HALF -> "Yarım"
                        GoldType.FULL -> "Tam"
                        GoldType.REPUBLIC -> "Cumhuriyet"
                        GoldType.SILVER_GRAM -> "Gümüş"
                        else -> "Birim"
                    }
                    
                    val currentPrice = dataManager.getAllGoldPrices()
                        .find { it.type == debt.goldType }?.buyPrice ?: debt.goldRate ?: 0.0
                    
                    val currentTotalTL = (debt.goldAmount ?: 0.0) * currentPrice
                    val remainingGold = dataManager.getRemainingGoldAmount(debt.id)
                    val remainingTL = remainingGold * currentPrice // UPDATED: Use current price for consistency
                    
                    tvTotalDebt.text = "Ana: ${String.format("%.2f", debt.goldAmount ?: 0.0)} $goldTypeText (₺${String.format("%,.0f", currentTotalTL)})"
                    tvRemainingDebt.text = "Kalan: ${String.format("%.2f", remainingGold)} $goldTypeText (₺${String.format("%,.0f", remainingTL)})"
                    tvAmount.text = "₺${String.format("%,.0f", remainingTL)}"
                }
                else -> {
                    val remainingAmount = dataManager.getRemainingDebtAmount(debt.totalDebt, paidAmount)
                    tvTotalDebt.text = "Ana: ₺${String.format("%,.0f", debt.totalDebt)}"
                    tvRemainingDebt.text = "Kalan: ₺${String.format("%,.0f", remainingAmount)}"
                    tvAmount.text = "₺${String.format("%,.0f", remainingAmount)}"
                }
            }
            
            tvPaidAmount.text = "Ödenen: ₺${String.format("%,.0f", paidAmount)}"
            
            // Click listeners
            itemView.setOnClickListener {
                showPaymentDialog(debt)
            }
            
            itemView.setOnLongClickListener {
                showOptionsMenu(debt)
                true
            }
            
            cardsAndDebtsContainer.addView(itemView)
        }
    }
    

    private fun showPaymentDialog(card: CreditCard) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_payment, null)

        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvItemInfo = dialogView.findViewById<TextView>(R.id.tv_item_info)
        val etPaymentAmount = dialogView.findViewById<TextInputEditText>(R.id.et_payment_amount)
        val etPaymentNote = dialogView.findViewById<TextInputEditText>(R.id.et_payment_note)
        val installmentContainer = dialogView.findViewById<LinearLayout>(R.id.installment_selector_container)
        val installmentMonthsContainer = dialogView.findViewById<LinearLayout>(R.id.installment_months_container)

        tvDialogTitle.text = "Ödeme Kaydı"
        val totalPaid = dataManager.getTotalPaidAmount(card.id)
        val remaining = card.totalDebt - totalPaid

        // Taksit bilgisi
        val paidInstallmentCount = (totalPaid / card.monthlyPayment).toInt()
        val remainingInstallments = maxOf(0, card.remainingInstallments)

        tvItemInfo.text = "Kart: ${card.name} (${card.bank})\n" +
                        "Toplam Borç: ₺${String.format("%,.0f", card.totalDebt)}\n" +
                        "Kalan Borç: ₺${String.format("%,.0f", remaining)}\n" +
                        "Aylık Taksit: ₺${String.format("%,.0f", card.monthlyPayment)}\n" +
                        "Kalan Taksit: $remainingInstallments/${card.installments}"

        // Taksitli kart ise ay seçici göster
        val selectedMonths = mutableListOf<Int>() // Track indices of selected checkboxes
        if (card.installments > 1 && remainingInstallments > 0) {
            installmentContainer.visibility = View.VISIBLE
            installmentMonthsContainer.removeAllViews()

            val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
                                    "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")

            // Calculate starting month for remaining installments
            val startMonth = Calendar.getInstance().apply {
                set(Calendar.MONTH, card.statementMonth - 1)
                set(Calendar.YEAR, card.statementYear)
                // Add paid installments to get to first unpaid month
                add(Calendar.MONTH, paidInstallmentCount)
            }

            // Generate checkboxes for each remaining installment month
            for (i in 0 until remainingInstallments) {
                val installmentMonth = (startMonth.clone() as Calendar).apply {
                    add(Calendar.MONTH, i)
                }

                val monthIndex = installmentMonth.get(Calendar.MONTH) + 1 // 1-based
                val year = installmentMonth.get(Calendar.YEAR)
                val monthName = monthNames[monthIndex]

                val checkbox = CheckBox(requireContext()).apply {
                    text = "$monthName $year - ${card.monthlyPayment.toTurkishLira()}"
                    textSize = 16f
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                    setPadding(16, 16, 16, 16)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(0, 0, 0, 8)
                    }

                    setOnCheckedChangeListener { _, isChecked ->
                        if (isChecked) {
                            selectedMonths.add(i)
                        } else {
                            selectedMonths.remove(i)
                        }

                        // Update payment amount based on selected months
                        val totalAmount = selectedMonths.size * card.monthlyPayment
                        etPaymentAmount.setText(ValidationUtils.roundToTwoDecimals(totalAmount).toString())
                    }
                }
                installmentMonthsContainer.addView(checkbox)
            }
        }

        etPaymentAmount.setText(minOf(remaining, card.monthlyPayment).toString())
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()
        
        dialogView.findViewById<ImageView>(R.id.btn_cancel_icon)?.setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_delete_item).setOnClickListener {
            dialog.dismiss()
            showDeleteConfirmDialog(card)
        }
        
        dialogView.findViewById<Button>(R.id.btn_mark_paid).setOnClickListener {
            // Calculate remaining amount
            val totalPaid = dataManager.getTotalPaidAmount(card.id)
            val remainingAmount = card.totalDebt - totalPaid
            
            if (remainingAmount > 0) {
                // Create final payment record
                val finalPayment = Payment(
                    id = UUID.randomUUID().toString(),
                    itemId = card.id,
                    itemType = PaymentType.CREDIT_CARD,
                    amount = remainingAmount,
                    paidDate = System.currentTimeMillis(),
                    note = "Kalan tutar ödendi"
                )
                dataManager.savePayment(finalPayment)
            }
            
            // Mark as paid
            dataManager.markCreditCardPaid(card.id)
            Toast.makeText(requireContext(), "Tamamen ödendi (₺${String.format("%,.0f", remainingAmount)} kaydedildi)", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            viewModel.loadData()
        }
        
        dialogView.findViewById<Button>(R.id.btn_save_payment).setOnClickListener {
            val amount = etPaymentAmount.text.toString().toDoubleOrNull()
            val note = etPaymentNote.text.toString()
            
            if (amount == null || amount <= 0) {
                Toast.makeText(requireContext(), "Geçerli bir tutar girin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // VALIDATION: Check if payment exceeds remaining debt
            val currentPaid = dataManager.getTotalPaidAmount(card.id)
            val remainingDebt = dataManager.getRemainingDebtAmount(card.totalDebt, currentPaid)
            
            if (amount > remainingDebt) {
                AlertDialog.Builder(requireContext())
                    .setTitle("Uyarı")
                    .setMessage("Girdiğiniz tutar (₺${String.format("%,.0f", amount)}) kalan borçtan (₺${String.format("%,.0f", remainingDebt)}) fazla!\n\nLütfen daha düşük bir tutar girin.")
                    .setPositiveButton("Tamam", null)
                    .show()
                return@setOnClickListener
            }
            
            val payment = Payment(
                id = UUID.randomUUID().toString(),
                itemId = card.id,
                itemType = PaymentType.CREDIT_CARD,
                amount = amount,
                paidDate = System.currentTimeMillis(),
                note = note
            )
            
            dataManager.savePayment(payment)
            
            val newTotalPaid = dataManager.getTotalPaidAmount(card.id)
            if (newTotalPaid >= card.totalDebt) {
                // Borç tamamen ödendi
                dataManager.markCreditCardPaid(card.id)
                Toast.makeText(requireContext(), "Ödeme kaydedildi ve borç tamamlandı, kart ödenenler sayfasına taşındı", Toast.LENGTH_SHORT).show()
            } else if (card.installments > 1) {
                val paidInstallments = (newTotalPaid / card.monthlyPayment).toInt()
                val remaining = maxOf(0, card.installments - paidInstallments)
                
                // Tüm taksitler ödendi mi kontrol et
                if (remaining == 0) {
                    dataManager.markCreditCardPaid(card.id)
                    Toast.makeText(requireContext(), "Tüm taksitler ödendi, kart ödenenler sayfasına taşındı", Toast.LENGTH_SHORT).show()
                } else {
                    dataManager.updateCreditCardInstallments(card.id, remaining)
                    Toast.makeText(requireContext(), "Ödeme kaydedildi ($remaining taksit kaldı)", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(requireContext(), "Ödeme kaydedildi", Toast.LENGTH_SHORT).show()
            }
            
            dialog.dismiss()
            viewModel.loadData()
        }
        
        dialog.show()
    }
    
    private fun showPaymentDialog(debt: Debt) {
        // Döviz veya Altın borcu ise özel dialog göster
        if (debt.type == DebtType.CURRENCY_DEBT || debt.type == DebtType.GOLD_DEBT) {
            showCurrencyGoldPaymentDialog(debt)
            return
        }
        
        // Normal borç için standart dialog
        val dialogView = layoutInflater.inflate(R.layout.dialog_payment, null)
        
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvItemInfo = dialogView.findViewById<TextView>(R.id.tv_item_info)
        val etPaymentAmount = dialogView.findViewById<TextInputEditText>(R.id.et_payment_amount)
        val etPaymentNote = dialogView.findViewById<TextInputEditText>(R.id.et_payment_note)
        
        val debtTypeText = when (debt.type) {
            DebtType.PERSONAL -> "Şahıs"
            DebtType.CORPORATE -> "Kurum"
            DebtType.CURRENCY_DEBT -> "Döviz Borcu"
            DebtType.GOLD_DEBT -> "Altın Borcu"
        }
        
        tvDialogTitle.text = "Ödeme Kaydı"
        val totalPaid = dataManager.getTotalPaidAmount(debt.id)
        val remaining = debt.totalDebt - totalPaid
        
        tvItemInfo.text = "Borç: ${debt.name}\n" +
                        "Toplam: ₺${String.format("%,.0f", debt.totalDebt)}\n" +
                        "Kalan: ₺${String.format("%,.0f", remaining)}\n" +
                        "Aylık: ₺${String.format("%,.0f", debt.monthlyPayment)}"
        
        etPaymentAmount.setText(minOf(remaining, debt.monthlyPayment).toString())
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()
        
        dialogView.findViewById<ImageView>(R.id.btn_cancel_icon)?.setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_delete_item).setOnClickListener {
            dialog.dismiss()
            showDeleteConfirmDialog(debt)
        }
        
        dialogView.findViewById<Button>(R.id.btn_mark_paid).setOnClickListener {
            // Calculate remaining amount
            val totalPaid = dataManager.getTotalPaidAmount(debt.id)
            val remainingAmount = debt.totalDebt - totalPaid
            
            if (remainingAmount > 0) {
                // Create final payment record
                val finalPayment = Payment(
                    id = UUID.randomUUID().toString(),
                    itemId = debt.id,
                    itemType = PaymentType.DEBT,
                    amount = remainingAmount,
                    paidDate = System.currentTimeMillis(),
                    note = "Kalan tutar ödendi"
                )
                dataManager.savePayment(finalPayment)
            }
            
            // Mark as paid
            dataManager.markDebtPaid(debt.id)
            Toast.makeText(requireContext(), "Tamamen ödendi (₺${String.format("%,.0f", remainingAmount)} kaydedildi)", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            viewModel.loadData()
        }
        
        dialogView.findViewById<Button>(R.id.btn_save_payment).setOnClickListener {
            val amount = etPaymentAmount.text.toString().toDoubleOrNull()
            val note = etPaymentNote.text.toString()
            
            if (amount == null || amount <= 0) {
                Toast.makeText(requireContext(), "Geçerli bir tutar girin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // VALIDATION: Check if payment exceeds remaining debt
            val currentPaid = dataManager.getTotalPaidAmount(debt.id)
            val remainingDebt = dataManager.getRemainingDebtAmount(debt.totalDebt, currentPaid)
            
            if (amount > remainingDebt) {
                AlertDialog.Builder(requireContext())
                    .setTitle("Uyarı")
                    .setMessage("Girdiğiniz tutar (₺${String.format("%,.0f", amount)}) kalan borçtan (₺${String.format("%,.0f", remainingDebt)}) fazla!\n\nLütfen daha düşük bir tutar girin.")
                    .setPositiveButton("Tamam", null)
                    .show()
                return@setOnClickListener
            }
            
            val payment = Payment(
                id = UUID.randomUUID().toString(),
                itemId = debt.id,
                itemType = PaymentType.DEBT,
                amount = amount,
                paidDate = System.currentTimeMillis(),
                note = note
            )
            
            dataManager.savePayment(payment)
            
            val newTotalPaid = dataManager.getTotalPaidAmount(debt.id)
            if (newTotalPaid >= debt.totalDebt) {
                dataManager.markDebtPaid(debt.id)
                Toast.makeText(requireContext(), "Ödeme kaydedildi ve borç tamamlandı", Toast.LENGTH_SHORT).show()
            } else if (debt.installments > 1) {
                val paidInstallments = (newTotalPaid / debt.monthlyPayment).toInt()
                val remaining = maxOf(0, debt.installments - paidInstallments)
                dataManager.updateDebtInstallments(debt.id, remaining)
                Toast.makeText(requireContext(), "Ödeme kaydedildi ($remaining ay kaldı)", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Ödeme kaydedildi", Toast.LENGTH_SHORT).show()
            }
            
            dialog.dismiss()
            viewModel.loadData()
        }
        
        dialog.show()
    }
    
    // Options Menu
    private fun showOptionsMenu(card: CreditCard) {
        val options = arrayOf("Düzenle", "Detayları Görüntüle", "Sil")
        
        AlertDialog.Builder(requireContext())
            .setTitle("${card.name} - ${card.bank}")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showEditCardDialog(card)
                    1 -> showDetailDialog(card)
                    2 -> showDeleteConfirmDialog(card)
                }
            }
            .show()
    }
    
    private fun showOptionsMenu(debt: Debt) {
        val options = arrayOf("Düzenle", "Detayları Görüntüle", "Sil")
        
        AlertDialog.Builder(requireContext())
            .setTitle(debt.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showEditDebtDialog(debt)
                    1 -> showDetailDialog(debt)
                    2 -> showDeleteConfirmDialog(debt)
                }
            }
            .show()
    }
    
    // Delete Confirm Dialog
    private fun showDeleteConfirmDialog(card: CreditCard) {
        AlertDialog.Builder(requireContext())
            .setTitle("Silme Onayı")
            .setMessage("${card.name} - ${card.bank} kartını silmek istediğinizden emin misiniz?\n\nTüm ödeme geçmişi de silinecektir!")
            .setPositiveButton("Sil") { _, _ ->
                // Delete all payments first
                dataManager.getPaymentsForItem(card.id).forEach { payment ->
                    dataManager.deletePayment(payment.id)
                }
                
                // Cancel notifications
                val notificationHelper = NotificationHelper(requireContext())
                notificationHelper.cancelCardNotifications(card.id)
                
                // Delete card
                dataManager.deleteCreditCard(card.id)
                Toast.makeText(requireContext(), "Kart silindi (Bildirimler iptal edildi)", Toast.LENGTH_SHORT).show()
                viewModel.loadData()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
    
    private fun showDeleteConfirmDialog(debt: Debt) {
        AlertDialog.Builder(requireContext())
            .setTitle("Silme Onayı")
            .setMessage("${debt.name} borcunu silmek istediğinizden emin misiniz?\n\nTüm ödeme geçmişi de silinecektir!")
            .setPositiveButton("Sil") { _, _ ->
                // Delete all payments first
                dataManager.getPaymentsForItem(debt.id).forEach { payment ->
                    dataManager.deletePayment(payment.id)
                }
                // Delete debt
                dataManager.deleteDebt(debt.id)
                Toast.makeText(requireContext(), "Borç silindi", Toast.LENGTH_SHORT).show()
                viewModel.loadData()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
    
    // Reactivate Dialog
    private fun showReactivateDialog(card: CreditCard) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_reactivate, null)
        
        val tvMessage = dialogView.findViewById<TextView>(R.id.tv_reactivate_message)
        tvMessage.text = "${card.name} - ${card.bank} kartını tekrar aktif etmek istediğinizden emin misiniz?"
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()
        
        dialogView.findViewById<Button>(R.id.btn_cancel_reactivate).setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_confirm_reactivate).setOnClickListener {
            dataManager.reactivateCreditCard(card.id)
            Toast.makeText(requireContext(), "Borç tekrar aktif edildi", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            viewModel.loadData()
        }
        
        dialog.show()
    }
    
    private fun showReactivateDialog(debt: Debt) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_reactivate, null)
        
        val tvMessage = dialogView.findViewById<TextView>(R.id.tv_reactivate_message)
        tvMessage.text = "${debt.name} borcunu tekrar aktif etmek istediğinizden emin misiniz?"
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()
        
        dialogView.findViewById<Button>(R.id.btn_cancel_reactivate).setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_confirm_reactivate).setOnClickListener {
            dataManager.reactivateDebt(debt.id)
            Toast.makeText(requireContext(), "Borç tekrar aktif edildi", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            viewModel.loadData()
        }
        
        dialog.show()
    }
    
    // Edit Card Dialog
    private fun showEditCardDialog(card: CreditCard) {
        var statementDay = card.statementDay
        var statementMonth = card.statementMonth
        var statementYear = card.statementYear
        var dueDay = card.dueDay
        var dueMonth = card.statementMonth // Will be recalculated
        var dueYear = card.statementYear
        
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_card, null)
        val etCardName = dialogView.findViewById<TextInputEditText>(R.id.et_card_name)
        val spinnerBank = dialogView.findViewById<Spinner>(R.id.spinner_bank)
        val etTotalDebt = dialogView.findViewById<TextInputEditText>(R.id.et_total_debt)
        val etInstallments = dialogView.findViewById<TextInputEditText>(R.id.et_installments)
        val btnSelectStatementDate = dialogView.findViewById<Button>(R.id.btn_select_statement_date)
        val btnSelectDueDate = dialogView.findViewById<Button>(R.id.btn_select_due_date)
        
        // Setup bank spinner
        val bankNames = BankList.banks.map { it.name }
        val bankAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, bankNames)
        bankAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerBank.adapter = bankAdapter
        
        // Set current values
        etCardName.setText(card.name)
        val bankIndex = bankNames.indexOfFirst { it.equals(card.bank, ignoreCase = true) }
        if (bankIndex >= 0) {
            spinnerBank.setSelection(bankIndex)
        }
        etTotalDebt.setText(card.totalDebt.toString())
        etInstallments.setText(card.installments.toString())
        
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        val calendar = Calendar.getInstance()
        calendar.set(card.statementYear, card.statementMonth - 1, card.statementDay)
        btnSelectStatementDate.text = "Kesim: ${dateFormat.format(calendar.time)}"
        
        // Calculate due date from statement date
        val dueCalendar = Calendar.getInstance()
        dueCalendar.set(card.statementYear, card.statementMonth - 1, card.dueDay)
        if (card.dueDay < card.statementDay) {
            dueCalendar.add(Calendar.MONTH, 1)
        }
        dueDay = dueCalendar.get(Calendar.DAY_OF_MONTH)
        dueMonth = dueCalendar.get(Calendar.MONTH) + 1
        dueYear = dueCalendar.get(Calendar.YEAR)
        btnSelectDueDate.text = "Son Ödeme: ${dateFormat.format(dueCalendar.time)}"
        
        btnSelectStatementDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    statementDay = day
                    statementMonth = month + 1
                    statementYear = year
                    cal.set(year, month, day)
                    btnSelectStatementDate.text = "Kesim: ${dateFormat.format(cal.time)}"
                    
                    // Otomatik olarak son ödeme tarihini 10 gün sonraya ayarla
                    val dueCal = cal.clone() as Calendar
                    dueCal.add(Calendar.DAY_OF_MONTH, 10)
                    dueDay = dueCal.get(Calendar.DAY_OF_MONTH)
                    dueMonth = dueCal.get(Calendar.MONTH) + 1
                    dueYear = dueCal.get(Calendar.YEAR)
                    btnSelectDueDate.text = "Son Ödeme: ${dateFormat.format(dueCal.time)}"
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
        
        btnSelectDueDate.setOnClickListener {
            val cal = Calendar.getInstance()
            cal.set(dueYear, dueMonth - 1, dueDay)
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    dueDay = day
                    dueMonth = month + 1
                    dueYear = year
                    cal.set(year, month, day)
                    btnSelectDueDate.text = "Son Ödeme: ${dateFormat.format(cal.time)}"
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
            .create()
        
        dialogView.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_save).setOnClickListener {
            // Validation ile tüm alanları kontrol et
            val nameValidation = ValidationUtils.validateTextField(etCardName, "Kart adı", maxLength = 50)
            val amountValidation = ValidationUtils.validateAmount(etTotalDebt, "Borç tutarı")
            val installmentsValidation = ValidationUtils.validateInstallments(etInstallments, "Taksit sayısı")

            // İlk hatayı göster ve çık
            if (!ValidationUtils.validateMultiple(requireContext(), nameValidation, amountValidation, installmentsValidation)) {
                return@setOnClickListener
            }

            // Validated değerleri al
            val cardName = nameValidation.value as String
            val bank = spinnerBank.selectedItem.toString()
            val totalDebt = amountValidation.value as Double
            val installments = installmentsValidation.value as Int
            
            // 1 = peşin, 2+ = taksitli
            val monthlyPayment = if (installments > 1) totalDebt / installments else totalDebt
            
            // Kalan taksit sayısını yeniden hesapla
            val totalPaid = dataManager.getTotalPaidAmount(card.id)
            val paidInstallments = if (monthlyPayment > 0) (totalPaid / monthlyPayment).toInt() else 0
            val newRemainingInstallments = maxOf(0, installments - paidInstallments)
            
            val updatedCard = card.copy(
                name = cardName,
                bank = bank,
                monthlyPayment = monthlyPayment,
                totalDebt = totalDebt,
                installments = installments,
                remainingInstallments = newRemainingInstallments,
                statementDay = statementDay,
                dueDay = dueDay,
                statementMonth = statementMonth,
                statementYear = statementYear
            )
            
            dataManager.updateCreditCard(updatedCard)
            
            // Notifications'ı yeniden planla
            val notificationHelper = NotificationHelper(requireContext())
            notificationHelper.cancelCardNotifications(card.id)
            notificationHelper.scheduleCardNotifications(updatedCard)
            
            Toast.makeText(requireContext(), "Kart güncellendi", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            viewModel.loadData()
        }
        
        dialog.show()
    }
    
    // Edit Debt Dialog
    private fun showEditDebtDialog(debt: Debt) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_debt, null)

        val etDebtName = dialogView.findViewById<TextInputEditText>(R.id.et_debt_name)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.et_description)
        val etTotalDebt = dialogView.findViewById<TextInputEditText>(R.id.et_total_debt)
        val etInstallments = dialogView.findViewById<TextInputEditText>(R.id.et_installments)
        val btnSelectPaymentDate = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_select_payment_date)

        // Set current values
        etDebtName.setText(debt.name)
        etDescription.setText(debt.description)

        // Borç tipine göre tutar göster
        when (debt.type) {
            DebtType.CURRENCY_DEBT -> {
                etTotalDebt.setText(debt.currencyAmount?.toString() ?: debt.totalDebt.toString())
            }
            DebtType.GOLD_DEBT -> {
                etTotalDebt.setText(debt.goldAmount?.toString() ?: debt.totalDebt.toString())
            }
            else -> {
                etTotalDebt.setText(debt.totalDebt.toString())
            }
        }

        etInstallments.setText(debt.installments.toString())

        // Payment date
        var paymentDay = debt.paymentDay
        var paymentMonth = debt.paymentMonth
        var paymentYear = debt.paymentYear

        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        val calendar = Calendar.getInstance()
        calendar.set(paymentYear, paymentMonth - 1, paymentDay)
        btnSelectPaymentDate.text = "Ödeme: ${dateFormat.format(calendar.time)}"

        btnSelectPaymentDate.setOnClickListener {
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    paymentDay = day
                    paymentMonth = month + 1
                    paymentYear = year
                    calendar.set(year, month, day)
                    btnSelectPaymentDate.text = "Ödeme: ${dateFormat.format(calendar.time)}"
                },
                paymentYear,
                paymentMonth - 1,
                paymentDay
            ).show()
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
            .create()

        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_cancel)?.setOnClickListener {
            dialog.dismiss()
        }

        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_save)?.setOnClickListener {
            // Validation
            val nameValidation = ValidationUtils.validateTextField(etDebtName, "Borç adı", maxLength = 100)
            val descValidation = ValidationUtils.validateTextField(etDescription, "Açıklama", maxLength = 500, required = false)
            val installmentsValidation = ValidationUtils.validateInstallments(etInstallments)

            // Borç tipine göre tutar validasyonu
            val amountValidation = when (debt.type) {
                DebtType.CURRENCY_DEBT, DebtType.GOLD_DEBT ->
                    ValidationUtils.validateQuantity(etTotalDebt, "Miktar")
                else ->
                    ValidationUtils.validateAmount(etTotalDebt, "Borç tutarı")
            }

            if (!ValidationUtils.validateMultiple(requireContext(), nameValidation, descValidation, amountValidation, installmentsValidation)) {
                return@setOnClickListener
            }

            // Validated değerleri al
            val debtName = nameValidation.value as String
            val description = descValidation.value as String
            val installments = installmentsValidation.value as Int

            // Borç tipine göre tutar hesapla
            val (totalDebt, currencyAmount, goldAmount) = when (debt.type) {
                DebtType.CURRENCY_DEBT -> {
                    val amount = amountValidation.value as Double
                    val rate = debt.currencyRate ?: 1.0
                    Triple(amount * rate, amount, null)
                }
                DebtType.GOLD_DEBT -> {
                    val amount = amountValidation.value as Double
                    val rate = debt.goldRate ?: 1.0
                    Triple(amount * rate, null, amount)
                }
                else -> {
                    val amount = amountValidation.value as Double
                    Triple(amount, null, null)
                }
            }

            val monthlyPayment = if (installments > 1) totalDebt / installments else totalDebt

            // Kalan taksit sayısını yeniden hesapla
            val totalPaid = dataManager.getTotalPaidAmount(debt.id)
            val paidInstallments = if (monthlyPayment > 0) (totalPaid / monthlyPayment).toInt() else 0
            val newRemainingInstallments = maxOf(0, installments - paidInstallments)

            val updatedDebt = debt.copy(
                name = debtName,
                description = description,
                monthlyPayment = monthlyPayment,
                totalDebt = totalDebt,
                currencyAmount = currencyAmount,
                goldAmount = goldAmount,
                installments = installments,
                remainingInstallments = newRemainingInstallments,
                paymentDay = paymentDay,
                paymentMonth = paymentMonth,
                paymentYear = paymentYear
            )

            dataManager.saveDebt(updatedDebt)

            Toast.makeText(requireContext(), "Borç güncellendi", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            viewModel.loadData()
        }

        dialog.show()
    }
    
    // Detail Dialog
    private fun showDetailDialog(card: CreditCard) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_detail_view, null)
        
        val tvDetailTitle = dialogView.findViewById<TextView>(R.id.tv_detail_title)
        val tvDetailTotal = dialogView.findViewById<TextView>(R.id.tv_detail_total)
        val tvDetailPaid = dialogView.findViewById<TextView>(R.id.tv_detail_paid)
        val tvDetailRemaining = dialogView.findViewById<TextView>(R.id.tv_detail_remaining)
        val tvDetailInstallments = dialogView.findViewById<TextView>(R.id.tv_detail_installments)
        val paymentHistoryContainer = dialogView.findViewById<LinearLayout>(R.id.payment_history_container)
        val updateHistoryContainer = dialogView.findViewById<LinearLayout>(R.id.update_history_container)
        val tvNoPayments = dialogView.findViewById<TextView>(R.id.tv_no_payments)
        val tvNoUpdates = dialogView.findViewById<TextView>(R.id.tv_no_updates)
        
        tvDetailTitle.text = "${card.name} - Detaylar"
        
        val totalPaid = dataManager.getTotalPaidAmount(card.id)
        val remaining = dataManager.getRemainingDebtAmount(card.totalDebt, totalPaid)
        
        tvDetailTotal.text = "₺${String.format("%,.0f", card.totalDebt)}"
        tvDetailPaid.text = "₺${String.format("%,.0f", totalPaid)}"
        tvDetailRemaining.text = "₺${String.format("%,.0f", remaining)}"
        tvDetailInstallments.text = "${card.remainingInstallments}/${card.installments}"
        
        // Create dialog first so we can reference it in listeners
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()
        
        // Payment History
        val payments = dataManager.getPaymentsForItem(card.id)
        if (payments.isEmpty()) {
            tvNoPayments.visibility = View.VISIBLE
        } else {
            tvNoPayments.visibility = View.GONE
            val dateFormat = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("tr", "TR"))
            payments.sortedByDescending { it.paidDate }.forEach { payment ->
                val itemView = layoutInflater.inflate(android.R.layout.simple_list_item_2, paymentHistoryContainer, false)
                val text1 = itemView.findViewById<TextView>(android.R.id.text1)
                val text2 = itemView.findViewById<TextView>(android.R.id.text2)
                
                text1.text = "₺${String.format("%,.0f", payment.amount)} - ${dateFormat.format(Date(payment.paidDate))}"
                text2.text = if (payment.note.isNotEmpty()) payment.note else "Not yok"
                text2.setTextColor(resources.getColor(R.color.text_secondary, null))
                
                // Long press to delete payment
                itemView.setOnLongClickListener {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Ödemeyi Sil")
                        .setMessage("Bu ödemeyi silmek istediğinizden emin misiniz?\n\n₺${String.format("%,.0f", payment.amount)}\n${dateFormat.format(Date(payment.paidDate))}")
                        .setPositiveButton("Sil") { _, _ ->
                            dataManager.deletePayment(payment.id)
                            Toast.makeText(requireContext(), "Ödeme silindi", Toast.LENGTH_SHORT).show()
                            dialog.dismiss()
                            viewModel.loadData()
                        }
                        .setNegativeButton("İptal", null)
                        .show()
                    true
                }
                
                paymentHistoryContainer.addView(itemView)
            }
        }
        
        // Update History
        val histories = dataManager.getHistoriesForItem(card.id)
        if (histories.isEmpty()) {
            tvNoUpdates.visibility = View.VISIBLE
        } else {
            tvNoUpdates.visibility = View.GONE
            val dateFormat = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("tr", "TR"))
            histories.sortedByDescending { it.updatedAt }.forEach { history ->
                val itemView = layoutInflater.inflate(android.R.layout.simple_list_item_2, updateHistoryContainer, false)
                val text1 = itemView.findViewById<TextView>(android.R.id.text1)
                val text2 = itemView.findViewById<TextView>(android.R.id.text2)
                
                text1.text = "${history.fieldName}: ${history.oldValue} → ${history.newValue}"
                text2.text = dateFormat.format(Date(history.updatedAt))
                text2.setTextColor(resources.getColor(R.color.text_secondary, null))
                
                updateHistoryContainer.addView(itemView)
            }
        }
        
        dialogView.findViewById<Button>(R.id.btn_close_detail).setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    private fun showDetailDialog(debt: Debt) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_detail_view, null)
        
        val tvDetailTitle = dialogView.findViewById<TextView>(R.id.tv_detail_title)
        val tvDetailTotal = dialogView.findViewById<TextView>(R.id.tv_detail_total)
        val tvDetailPaid = dialogView.findViewById<TextView>(R.id.tv_detail_paid)
        val tvDetailRemaining = dialogView.findViewById<TextView>(R.id.tv_detail_remaining)
        val tvDetailInstallments = dialogView.findViewById<TextView>(R.id.tv_detail_installments)
        val paymentHistoryContainer = dialogView.findViewById<LinearLayout>(R.id.payment_history_container)
        val updateHistoryContainer = dialogView.findViewById<LinearLayout>(R.id.update_history_container)
        val tvNoPayments = dialogView.findViewById<TextView>(R.id.tv_no_payments)
        val tvNoUpdates = dialogView.findViewById<TextView>(R.id.tv_no_updates)
        
        tvDetailTitle.text = "${debt.name} - Detaylar"
        
        val totalPaid = dataManager.getTotalPaidAmount(debt.id)
        val remaining = dataManager.getRemainingDebtAmount(debt.totalDebt, totalPaid)
        
        tvDetailTotal.text = "₺${String.format("%,.0f", debt.totalDebt)}"
        tvDetailPaid.text = "₺${String.format("%,.0f", totalPaid)}"
        tvDetailRemaining.text = "₺${String.format("%,.0f", remaining)}"
        tvDetailInstallments.text = "${debt.remainingInstallments}/${debt.installments}"
        
        // Create dialog first so we can reference it in listeners
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()
        
        // Payment History
        val payments = dataManager.getPaymentsForItem(debt.id)
        if (payments.isEmpty()) {
            tvNoPayments.visibility = View.VISIBLE
        } else {
            tvNoPayments.visibility = View.GONE
            val dateFormat = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("tr", "TR"))
            payments.sortedByDescending { it.paidDate }.forEach { payment ->
                val itemView = layoutInflater.inflate(android.R.layout.simple_list_item_2, paymentHistoryContainer, false)
                val text1 = itemView.findViewById<TextView>(android.R.id.text1)
                val text2 = itemView.findViewById<TextView>(android.R.id.text2)
                
                text1.text = "₺${String.format("%,.0f", payment.amount)} - ${dateFormat.format(Date(payment.paidDate))}"
                text2.text = if (payment.note.isNotEmpty()) payment.note else "Not yok"
                text2.setTextColor(resources.getColor(R.color.text_secondary, null))
                
                // Long press to delete payment
                itemView.setOnLongClickListener {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Ödemeyi Sil")
                        .setMessage("Bu ödemeyi silmek istediğinizden emin misiniz?\n\n₺${String.format("%,.0f", payment.amount)}\n${dateFormat.format(Date(payment.paidDate))}")
                        .setPositiveButton("Sil") { _, _ ->
                            dataManager.deletePayment(payment.id)
                            Toast.makeText(requireContext(), "Ödeme silindi", Toast.LENGTH_SHORT).show()
                            dialog.dismiss()
                            viewModel.loadData()
                        }
                        .setNegativeButton("İptal", null)
                        .show()
                    true
                }
                
                paymentHistoryContainer.addView(itemView)
            }
        }
        
        // Update History
        val histories = dataManager.getHistoriesForItem(debt.id)
        if (histories.isEmpty()) {
            tvNoUpdates.visibility = View.VISIBLE
        } else {
            tvNoUpdates.visibility = View.GONE
            val dateFormat = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("tr", "TR"))
            histories.sortedByDescending { it.updatedAt }.forEach { history ->
                val itemView = layoutInflater.inflate(android.R.layout.simple_list_item_2, updateHistoryContainer, false)
                val text1 = itemView.findViewById<TextView>(android.R.id.text1)
                val text2 = itemView.findViewById<TextView>(android.R.id.text2)
                
                text1.text = "${history.fieldName}: ${history.oldValue} → ${history.newValue}"
                text2.text = dateFormat.format(Date(history.updatedAt))
                text2.setTextColor(resources.getColor(R.color.text_secondary, null))
                
                updateHistoryContainer.addView(itemView)
            }
        }
        
        dialogView.findViewById<Button>(R.id.btn_close_detail).setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    private fun showInstallmentDetailsDialog(card: CreditCard) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_installment_details, null)
        
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvCardInfo = dialogView.findViewById<TextView>(R.id.tv_card_info)
        val installmentsContainer = dialogView.findViewById<LinearLayout>(R.id.installments_container)
        
        val bank = BankList.getBankByName(card.bank) ?: BankList.getBankByCode(card.bank)
        tvDialogTitle.text = "${bank?.name ?: card.bank} - ${card.name}"
        tvCardInfo.text = "Toplam Borç: ₺${String.format("%,.0f", card.totalDebt)}\n" +
                "Aylık Taksit: ₺${String.format("%,.0f", card.monthlyPayment)}\n" +
                "Kalan Taksit: ${card.remainingInstallments}/${card.installments}"
        
        // Taksitleri hesapla
        val totalPaid = dataManager.getTotalPaidAmount(card.id)
        val remainingDebt = dataManager.getRemainingDebtAmount(card.totalDebt, totalPaid)
        val totalInstallments = card.installments
        val monthlyPayment = card.monthlyPayment
        
        // Ödenmiş taksit sayısını hesapla
        val paidInstallments = (totalPaid / monthlyPayment).toInt()
        val remainingInstallments = card.remainingInstallments
        
        // Dialog'u önce oluştur
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create()
        
        // Her taksit için item oluştur
        val calendar = Calendar.getInstance()
        calendar.set(card.statementYear, card.statementMonth - 1, card.dueDay)
        
        for (i in 1..totalInstallments) {
            val installmentView = layoutInflater.inflate(R.layout.item_installment, installmentsContainer, false)
            
            val tvInstallmentNumber = installmentView.findViewById<TextView>(R.id.tv_installment_number)
            val tvInstallmentDate = installmentView.findViewById<TextView>(R.id.tv_installment_date)
            val tvInstallmentAmount = installmentView.findViewById<TextView>(R.id.tv_installment_amount)
            val tvInstallmentStatus = installmentView.findViewById<TextView>(R.id.tv_installment_status)
            val buttonsContainer = installmentView.findViewById<LinearLayout>(R.id.buttons_container)
            val btnPayInstallment = installmentView.findViewById<Button>(R.id.btn_pay_installment)
            val btnPayFull = installmentView.findViewById<Button>(R.id.btn_pay_full)
            
            // Taksit tarihini hesapla
            val installmentCalendar = calendar.clone() as Calendar
            installmentCalendar.add(Calendar.MONTH, i - 1)
            val monthFormat = SimpleDateFormat("MMMM yyyy", Locale("tr", "TR"))
            val dateText = "${card.dueDay} ${monthFormat.format(installmentCalendar.time)}"
            
            tvInstallmentNumber.text = "$i. Taksit"
            tvInstallmentDate.text = dateText
            tvInstallmentAmount.text = "₺${String.format("%,.0f", monthlyPayment)}"
            
            // Taksit durumunu belirle
            val isPaid = i <= paidInstallments
            val isCurrent = i == paidInstallments + 1 && remainingInstallments > 0
            
            if (isPaid) {
                tvInstallmentStatus.text = "✓ Ödendi"
                tvInstallmentStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
                buttonsContainer.visibility = View.GONE
            } else if (isCurrent) {
                tvInstallmentStatus.text = "● Bu Ay"
                tvInstallmentStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
                buttonsContainer.visibility = View.VISIBLE
                btnPayInstallment.visibility = View.VISIBLE
                btnPayFull.visibility = View.VISIBLE
            } else {
                tvInstallmentStatus.text = "○ Bekliyor"
                tvInstallmentStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                buttonsContainer.visibility = View.VISIBLE
                btnPayInstallment.visibility = View.VISIBLE
                btnPayFull.visibility = View.GONE // Sadece bu ay için tam ödeme
            }
            
            // Ödeme butonları
            btnPayInstallment.setOnClickListener {
                dialog.dismiss()
                showInstallmentPaymentDialog(card, i, monthlyPayment, false)
            }
            
            if (btnPayFull.visibility == View.VISIBLE) {
                btnPayFull.setOnClickListener {
                    dialog.dismiss()
                    showInstallmentPaymentDialog(card, i, remainingDebt, true)
                }
            }
            
            installmentsContainer.addView(installmentView)
        }
        
        dialogView.findViewById<Button>(R.id.btn_close).setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_edit).setOnClickListener {
            dialog.dismiss()
            showEditCardDialog(card)
        }
        
        dialog.show()
    }
    
    private fun showInstallmentPaymentDialog(card: CreditCard, installmentNumber: Int, amount: Double, isFullPayment: Boolean) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_payment, null)
        
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvItemInfo = dialogView.findViewById<TextView>(R.id.tv_item_info)
        val etPaymentAmount = dialogView.findViewById<TextInputEditText>(R.id.et_payment_amount)
        val etPaymentNote = dialogView.findViewById<TextInputEditText>(R.id.et_payment_note)
        
        val paymentType = if (isFullPayment) "Tam Ödeme" else "$installmentNumber. Taksit Ödemesi"
        tvDialogTitle.text = paymentType
        tvItemInfo.text = "${card.name} - ${card.bank}\n$paymentType"
        
        etPaymentAmount.setText(amount.toString())
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
            .create()
        
        dialogView.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_delete_item).setOnClickListener {
            dialog.dismiss()
            showDeleteConfirmDialog(card)
        }
        
        dialogView.findViewById<Button>(R.id.btn_mark_paid).visibility = View.GONE
        
        dialogView.findViewById<Button>(R.id.btn_save_payment).setOnClickListener {
            val paymentAmount = etPaymentAmount.text.toString().toDoubleOrNull() ?: 0.0
            val note = etPaymentNote.text.toString()
            
            if (paymentAmount <= 0) {
                Toast.makeText(requireContext(), "Geçerli bir tutar giriniz", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            val payment = Payment(
                id = UUID.randomUUID().toString(),
                itemId = card.id,
                itemType = PaymentType.CREDIT_CARD,
                amount = paymentAmount,
                paidDate = System.currentTimeMillis(),
                note = if (note.isNotEmpty()) "$paymentType - $note" else paymentType
            )
            
            dataManager.savePayment(payment)
            
            // Kalan taksit sayısını güncelle
            val totalPaid = dataManager.getTotalPaidAmount(card.id)
            val newPaidInstallments = (totalPaid / card.monthlyPayment).toInt()
            val newRemainingInstallments = maxOf(0, card.installments - newPaidInstallments)
            
            // Taksitler tamamen ödendi mi kontrol et (1 = peşin, 2+ = taksitli)
            if (newRemainingInstallments == 0 && card.installments > 1) {
                // Tüm taksitler ödendi, kartı ödenenler sayfasına taşı
                dataManager.markCreditCardPaid(card.id)
                Toast.makeText(requireContext(), "Tüm taksitler ödendi, kart ödenenler sayfasına taşındı", Toast.LENGTH_SHORT).show()
            } else if (newRemainingInstallments != card.remainingInstallments && card.installments > 1) {
                dataManager.updateCreditCard(
                    card.copy(remainingInstallments = newRemainingInstallments)
                )
                Toast.makeText(requireContext(), "Ödeme kaydedildi ($newRemainingInstallments taksit kaldı)", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Ödeme kaydedildi", Toast.LENGTH_SHORT).show()
            }
            
            dialog.dismiss()
            viewModel.loadData()
        }
        
        dialog.show()
    }
    
      // Refresh currency and gold prices from multiple sources
      private fun refreshCurrenciesAndGold() {
          swipeRefresh.isRefreshing = true

          Thread {
              var currenciesUpdated = false
              var goldUpdated = false
              var currencies = listOf<CurrencyRate>()
              var gramPrice = 0.0
              var dataSource = ""
              var goldMap = mutableMapOf<GoldType, Pair<Double, Double>>() // Store API gold prices

              // Try Source 1: finans.truncgil.com (both currency & gold)
              try {
                  android.util.Log.i("HomeFragment", "Trying truncgil API...")
                  val url = java.net.URL("https://finans.truncgil.com/v4/today.json")
                  val connection = url.openConnection()
                  connection.setRequestProperty("User-Agent", "Mozilla/5.0")
                  connection.connectTimeout = 8000
                  connection.readTimeout = 8000

                  val jsonData = connection.getInputStream().bufferedReader().use { it.readText() }
                  android.util.Log.d("HomeFragment", "Truncgil response length: ${jsonData.length}")

                  // Parse currencies: USD, EUR, GBP (API uses "Buying"/"Selling", not Turkish)
                  val usdMatch = Regex("\"USD\"[^}]*\"Buying\"\\s*:\\s*([0-9.]+)[^}]*\"Selling\"\\s*:\\s*([0-9.]+)").find(jsonData)
                  val eurMatch = Regex("\"EUR\"[^}]*\"Buying\"\\s*:\\s*([0-9.]+)[^}]*\"Selling\"\\s*:\\s*([0-9.]+)").find(jsonData)
                  val gbpMatch = Regex("\"GBP\"[^}]*\"Buying\"\\s*:\\s*([0-9.]+)[^}]*\"Selling\"\\s*:\\s*([0-9.]+)").find(jsonData)

                  val tempCurrencies = mutableListOf<CurrencyRate>()
                  usdMatch?.let {
                      tempCurrencies.add(CurrencyRate("usd", "USD", "Amerikan Doları",
                          it.groupValues[1].toDouble(), it.groupValues[2].toDouble()))
                      android.util.Log.d("HomeFragment", "✓ USD: ${it.groupValues[1]}")
                  }
                  eurMatch?.let {
                      tempCurrencies.add(CurrencyRate("eur", "EUR", "Euro",
                          it.groupValues[1].toDouble(), it.groupValues[2].toDouble()))
                      android.util.Log.d("HomeFragment", "✓ EUR: ${it.groupValues[1]}")
                  }
                  gbpMatch?.let {
                      tempCurrencies.add(CurrencyRate("gbp", "GBP", "İngiliz Sterlini",
                          it.groupValues[1].toDouble(), it.groupValues[2].toDouble()))
                      android.util.Log.d("HomeFragment", "✓ GBP: ${it.groupValues[1]}")
                  }

                  // Parse HAS - Use directly as gram price
                  Regex("\"HAS\"\\s*:\\s*\\{([^}]+)\\}").find(jsonData)?.let { match ->
                      val block = match.groupValues[1]
                      val buy = Regex("\"Buying\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      val sell = Regex("\"Selling\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      
                      if (buy > 4500) {
                          goldMap[GoldType.GRAM_24] = Pair(buy, sell)
                          gramPrice = buy
                          goldUpdated = true
                          
                          android.util.Log.i("HomeFragment", "✓ HAS (Gram): Alış=$buy, Satış=$sell")
                      }
                  }

                  Regex("\"YIA\"\\s*:\\s*\\{([^}]+)\\}").find(jsonData)?.let { match ->
                      val block = match.groupValues[1]
                      val buy = Regex("\"Buying\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      val sell = Regex("\"Selling\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      
                      if (buy > 4000) {
                          goldMap[GoldType.GRAM_22] = Pair(buy, sell)
                          android.util.Log.d("HomeFragment", "✓ YIA (22 Ayar): $buy")
                      }
                  }

                  Regex("\"14AYARALTIN\"\\s*:\\s*\\{([^}]+)\\}").find(jsonData)?.let { match ->
                      val block = match.groupValues[1]
                      val buy = Regex("\"Buying\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      val sell = Regex("\"Selling\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      
                      if (buy > 2000) {
                          goldMap[GoldType.GRAM_14] = Pair(buy, sell)
                          android.util.Log.d("HomeFragment", "✓ 14AYARALTIN: $buy")
                      }
                  }

                  Regex("\"CEYREKALTIN\"\\s*:\\s*\\{([^}]+)\\}").find(jsonData)?.let { match ->
                      val block = match.groupValues[1]
                      val buy = Regex("\"Buying\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      val sell = Regex("\"Selling\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      
                      if (buy > 7000) {
                          goldMap[GoldType.QUARTER] = Pair(buy, sell)
                          android.util.Log.d("HomeFragment", "✓ CEYREKALTIN: Alış=$buy, Satış=$sell")
                      }
                  }

                  Regex("\"YARIMALTIN\"\\s*:\\s*\\{([^}]+)\\}").find(jsonData)?.let { match ->
                      val block = match.groupValues[1]
                      val buy = Regex("\"Buying\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      val sell = Regex("\"Selling\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      
                      if (buy > 15000) {
                          goldMap[GoldType.HALF] = Pair(buy, sell)
                          android.util.Log.d("HomeFragment", "✓ YARIMALTIM: Alış=$buy, Satış=$sell")
                      }
                  }

                  Regex("\"TAMALTIN\"\\s*:\\s*\\{([^}]+)\\}").find(jsonData)?.let { match ->
                      val block = match.groupValues[1]
                      val buy = Regex("\"Buying\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      val sell = Regex("\"Selling\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      
                      if (buy > 30000) {
                          goldMap[GoldType.FULL] = Pair(buy, sell)
                          android.util.Log.d("HomeFragment", "✓ TAMALTIN: Alış=$buy, Satış=$sell")
                      }
                  }

                  Regex("\"CUMHURIYETALTINI\"\\s*:\\s*\\{([^}]+)\\}").find(jsonData)?.let { match ->
                      val block = match.groupValues[1]
                      val buy = Regex("\"Buying\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      val sell = Regex("\"Selling\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      
                      if (buy > 30000) {
                          goldMap[GoldType.REPUBLIC] = Pair(buy, sell)
                          android.util.Log.d("HomeFragment", "✓ CUMHURIYETALTINI: Alış=$buy, Satış=$sell")
                      }
                  }

                  // GÜMÜŞ
                  Regex("\"GUMUS\"\\s*:\\s*\\{([^}]+)\\}").find(jsonData)?.let { match ->
                      val block = match.groupValues[1]
                      val buy = Regex("\"Buying\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      val sell = Regex("\"Selling\"\\s*:\\s*([0-9.]+)").find(block)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                      
                      if (buy in 10.0..500.0) {
                          goldMap[GoldType.SILVER_GRAM] = Pair(buy, sell)
                          android.util.Log.i("HomeFragment", "✓ GUMUS: Alış=$buy, Satış=$sell")
                      }
                  }

                  if (tempCurrencies.size == 3) {
                      currencies = tempCurrencies
                      currenciesUpdated = true
                      dataSource = "Truncgil"
                      android.util.Log.i("HomeFragment", "✓ Truncgil currencies: OK")
                  }
              } catch (e: Exception) {
                  android.util.Log.e("HomeFragment", "Truncgil failed: ${e.message}")
              }

              // Try Source 2: TCMB for currencies (if truncgil failed)
              if (!currenciesUpdated) {
                  try {
                      android.util.Log.i("HomeFragment", "Trying TCMB...")
                      val url = java.net.URL("https://www.tcmb.gov.tr/kurlar/today.xml")
                      val connection = url.openConnection()
                      connection.connectTimeout = 8000
                      connection.readTimeout = 8000
                      val xmlData = connection.getInputStream().bufferedReader().use { it.readText() }

                      currencies = parseTCMBCurrencies(xmlData)
                      if (currencies.isNotEmpty()) {
                          currenciesUpdated = true
                          dataSource = "TCMB"
                          android.util.Log.i("HomeFragment", "✓ TCMB currencies: OK")
                      }
                  } catch (e: Exception) {
                      android.util.Log.e("HomeFragment", "TCMB failed: ${e.message}")
                  }
              }

              // Gold sources removed: Only Truncgil API used (no Bigpara, no genelpara)

              // Fallback prices
              if (gramPrice < 4500) {
                  gramPrice = 5500.0 // Updated Nov 2024 fallback
                  android.util.Log.w("HomeFragment", "Using fallback gold price: $gramPrice")
              }

              val goldPrices = calculateGoldPrices(gramPrice, goldMap)

              activity?.runOnUiThread {
                  // Save currencies
                  if (currenciesUpdated) {
                      currencies.forEach { dataManager.saveCurrencyRate(it) }
                  }

                  // Save gold prices
                  goldPrices.forEach { dataManager.saveGoldPrice(it) }

                  // Reload data
                  viewModel.loadData()
                  swipeRefresh.isRefreshing = false

                  val message = if (currenciesUpdated && goldUpdated) {
                      "✓ Fiyatlar güncellendi ($dataSource)"
                  } else if (currenciesUpdated) {
                      "✓ Döviz kurları güncellendi ($dataSource)"
                  } else if (goldUpdated) {
                      "✓ Altın fiyatları güncellendi"
                  } else {
                      "⚠ Bazı fiyatlar güncel değil"
                  }

                  Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
              }
          }.start()
      }
    
    private fun parseTCMBCurrencies(xml: String): List<CurrencyRate> {
        val rates = mutableListOf<CurrencyRate>()
        
        try {
            // USD
            Regex("<Currency[^>]*Code=\"USD\"[^>]*>.*?<ForexBuying>([0-9.]+)</ForexBuying>.*?<ForexSelling>([0-9.]+)</ForexSelling>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)?.let {
                    rates.add(CurrencyRate("usd", "USD", "Amerikan Doları", 
                        it.groupValues[1].toDouble(), it.groupValues[2].toDouble()))
                }
            
            // EUR
            Regex("<Currency[^>]*Code=\"EUR\"[^>]*>.*?<ForexBuying>([0-9.]+)</ForexBuying>.*?<ForexSelling>([0-9.]+)</ForexSelling>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)?.let {
                    rates.add(CurrencyRate("eur", "EUR", "Euro", 
                        it.groupValues[1].toDouble(), it.groupValues[2].toDouble()))
                }
            
            // GBP
            Regex("<Currency[^>]*Code=\"GBP\"[^>]*>.*?<ForexBuying>([0-9.]+)</ForexBuying>.*?<ForexSelling>([0-9.]+)</ForexSelling>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)?.let {
                    rates.add(CurrencyRate("gbp", "GBP", "İngiliz Sterlini", 
                        it.groupValues[1].toDouble(), it.groupValues[2].toDouble()))
                }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        return rates
    }
    
    private fun parseGoldPrice(xml: String): Double {
        try {
            // Try XAU format from TCMB
            var xauMatch = Regex("<Currency[^>]*Code=\"XAU\"[^>]*>.*?<ForexBuying>([0-9.]+)</ForexBuying>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)
            
            if (xauMatch != null) {
                val onsPrice = xauMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                if (onsPrice > 0) {
                    return onsPrice / 31.1035 // Convert ounce to gram
                }
            }
            
            // Try alternative XAU format (Unit attribute)
            xauMatch = Regex("<Currency[^>]*Code=\"XAU\"[^>]*Unit=\"([0-9]+)\"[^>]*>.*?<ForexBuying>([0-9.]+)</ForexBuying>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)
            
            if (xauMatch != null) {
                val unit = xauMatch.groupValues[1].toIntOrNull() ?: 1
                val price = xauMatch.groupValues[2].toDoubleOrNull() ?: 0.0
                if (price > 0) {
                    val onsPrice = price / unit
                    return onsPrice / 31.1035
                }
            }
            
            // Try alternative API
            try {
                val altPrice = fetchGoldFromAlternativeSource()
                if (altPrice > 2000) return altPrice
            } catch (e: Exception) {
                android.util.Log.e("HomeFragment", "Alternative gold API failed: ${e.message}")
            }
            
            // Fallback to approximate current price (Nov 2024)
            return 5400.0
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return 5400.0
    }
    
    private fun fetchGoldFromAlternativeSource(): Double {
        // Try doviz.com API
        try {
            val url = java.net.URL("https://www.doviz.com/api/v1/golds/all/latest")
            val connection = url.openConnection()
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            
            val jsonData = connection.getInputStream().bufferedReader().use { it.readText() }
            
            val gramMatch = Regex("\"code\"\\s*:\\s*\"gram-altin\"[^}]*\"buying\"\\s*:\\s*([0-9.]+)").find(jsonData)
            if (gramMatch != null) {
                val price = gramMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                if (price > 4000) return price
            }
        } catch (e: Exception) {
            android.util.Log.e("HomeFragment", "Doviz.com failed: ${e.message}")
        }
        
        // Try HTML scraping as fallback
        try {
            val url = java.net.URL("https://www.doviz.com/altin-fiyatlari")
            val connection = url.openConnection()
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            
            val htmlData = connection.getInputStream().bufferedReader().use { it.readText() }
            
            val priceMatch = Regex("Gram Altın[^0-9]*([0-9]{4,5})[.,]([0-9]{2})").find(htmlData)
            if (priceMatch != null) {
                val priceStr = "${priceMatch.groupValues[1]}.${priceMatch.groupValues[2]}"
                val price = priceStr.toDoubleOrNull() ?: 0.0
                if (price > 4000) return price
            }
        } catch (e: Exception) {
            android.util.Log.e("HomeFragment", "HTML scraping failed: ${e.message}")
        }
        
        return 0.0
    }
    
    private fun calculateGoldPrices(gram24Price: Double, goldMap: Map<GoldType, Pair<Double, Double>>): List<GoldPrice> {
        val prices = mutableListOf<GoldPrice>()
        
        // Gram prices
        val gram22Price = gram24Price * 0.9167 // 22/24
        val gram14Price = gram24Price * 0.5833 // 14/24
        
        prices.add(GoldPrice("gram_24", GoldType.GRAM_24, gram24Price, gram24Price * 1.015))
        prices.add(GoldPrice("gram_22", GoldType.GRAM_22, gram22Price, gram22Price * 1.02))
        prices.add(GoldPrice("gram_14", GoldType.GRAM_14, gram14Price, gram14Price * 1.02))
        prices.add(GoldPrice("gram", GoldType.GRAM, gram24Price, gram24Price * 1.015))
        
        // Coins: Use API prices if available, otherwise calculate
        goldMap[GoldType.QUARTER]?.let {
            prices.add(GoldPrice("quarter", GoldType.QUARTER, it.first, it.second))
        } ?: run {
            prices.add(GoldPrice("quarter", GoldType.QUARTER, gram22Price * 1.65, gram22Price * 1.65 * 1.02))
        }
        
        goldMap[GoldType.HALF]?.let {
            prices.add(GoldPrice("half", GoldType.HALF, it.first, it.second))
        } ?: run {
            prices.add(GoldPrice("half", GoldType.HALF, gram22Price * 3.30, gram22Price * 3.30 * 1.02))
        }
        
        goldMap[GoldType.FULL]?.let {
            prices.add(GoldPrice("full", GoldType.FULL, it.first, it.second))
        } ?: run {
            prices.add(GoldPrice("full", GoldType.FULL, gram22Price * 7.20, gram22Price * 7.20 * 1.02))
        }
        
        goldMap[GoldType.REPUBLIC]?.let {
            prices.add(GoldPrice("republic", GoldType.REPUBLIC, it.first, it.second))
        } ?: run {
            prices.add(GoldPrice("republic", GoldType.REPUBLIC, gram22Price * 7.50, gram22Price * 7.50 * 1.02))
        }
        
        // Gümüş
        goldMap[GoldType.SILVER_GRAM]?.let {
            prices.add(GoldPrice("silver_gram", GoldType.SILVER_GRAM, it.first, it.second))
        } ?: run {
            prices.add(GoldPrice("silver_gram", GoldType.SILVER_GRAM, 102.0, 103.0))
        }
        
        return prices
    }
    
    private fun showCurrencyGoldPaymentDialog(debt: Debt) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_currency_gold_payment, null)
        
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvDebtName = dialogView.findViewById<TextView>(R.id.tv_debt_name)
        val tvRemainingAmount = dialogView.findViewById<TextView>(R.id.tv_remaining_amount)
        val tvTotalInfo = dialogView.findViewById<TextView>(R.id.tv_total_info)
        val tvCurrentRate = dialogView.findViewById<TextView>(R.id.tv_current_rate)
        
        val rgPaymentType = dialogView.findViewById<android.widget.RadioGroup>(R.id.rg_payment_type)
        val rbPayTL = dialogView.findViewById<android.widget.RadioButton>(R.id.rb_pay_tl)
        val rbPayCurrency = dialogView.findViewById<android.widget.RadioButton>(R.id.rb_pay_currency)
        
        val layoutTlPayment = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_tl_payment)
        val layoutCurrencyPayment = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_currency_payment)
        
        val etTlAmount = dialogView.findViewById<TextInputEditText>(R.id.et_tl_amount)
        val etCurrencyAmount = dialogView.findViewById<TextInputEditText>(R.id.et_currency_amount)
        val etPaymentNote = dialogView.findViewById<TextInputEditText>(R.id.et_payment_note)
        
        // Calculate remaining amounts
        val totalPaid = dataManager.getTotalPaidAmount(debt.id)
        val remainingTL = debt.totalDebt - totalPaid
        
        tvDialogTitle.text = "Ödeme İşlemi"
        tvDebtName.text = debt.name
        
        // Set currency/gold specific info
        if (debt.type == DebtType.CURRENCY_DEBT) {
            val currencyCode = debt.currencyCode ?: "USD"
            val originalAmount = debt.currencyAmount ?: 0.0
            val currentRate = dataManager.getAllCurrencyRates().find { it.code == currencyCode }?.buyRate ?: debt.currencyRate ?: 1.0
            
            // Kalan döviz miktarını direkt al (kendi cinsinden takip)
            val remainingCurrency = dataManager.getRemainingCurrencyAmount(debt.id)
            val remainingTLCalc = remainingCurrency * (debt.currencyRate ?: currentRate)
            
            tvRemainingAmount.text = "Kalan: ${String.format("%.2f", remainingCurrency)} $currencyCode (₺${String.format("%,.0f", remainingTLCalc)})"
            tvTotalInfo.text = "Toplam: ${String.format("%.2f", originalAmount)} $currencyCode (₺${String.format("%,.0f", debt.totalDebt)})"
            tvCurrentRate.text = "💱 Güncel: 1 $currencyCode = ₺${String.format("%.2f", currentRate)}"
            
            rbPayCurrency.text = "$currencyCode ile"
            layoutCurrencyPayment.hint = "$currencyCode Miktarı"
            
        } else if (debt.type == DebtType.GOLD_DEBT) {
            val goldType = debt.goldType ?: GoldType.GRAM_24
            val goldTypeName = when (goldType) {
                GoldType.GRAM_24 -> "Gram (24 Ayar)"
                GoldType.GRAM_22 -> "Gram (22 Ayar)"
                GoldType.GRAM_14 -> "Gram (14 Ayar)"
                GoldType.GRAM -> "Gram"
                GoldType.QUARTER -> "Çeyrek"
                GoldType.HALF -> "Yarım"
                GoldType.FULL -> "Tam"
                GoldType.REPUBLIC -> "Cumhuriyet"
                GoldType.SILVER_GRAM -> "Gümüş"
            }
            
            val originalAmount = debt.goldAmount ?: 0.0
            val currentPrice = dataManager.getAllGoldPrices().find { it.type == goldType }?.buyPrice ?: debt.goldRate ?: 1.0
            
            // Kalan altın miktarını direkt al (kendi cinsinden takip)
            val remainingGold = dataManager.getRemainingGoldAmount(debt.id)
            val remainingTLCalc = remainingGold * (debt.goldRate ?: currentPrice)
            
            tvRemainingAmount.text = "Kalan: ${String.format("%.2f", remainingGold)} $goldTypeName (₺${String.format("%,.0f", remainingTLCalc)})"
            tvTotalInfo.text = "Toplam: ${String.format("%.2f", originalAmount)} $goldTypeName (₺${String.format("%,.0f", debt.totalDebt)})"
            tvCurrentRate.text = "💰 Güncel: 1 $goldTypeName = ₺${String.format("%,.0f", currentPrice)}"
            
            rbPayCurrency.text = "$goldTypeName ile"
            layoutCurrencyPayment.hint = "$goldTypeName Miktarı"
        }
        
        // Radio button listeners
        rgPaymentType.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rb_pay_tl -> {
                    layoutTlPayment.visibility = View.VISIBLE
                    layoutCurrencyPayment.visibility = View.GONE
                }
                R.id.rb_pay_currency -> {
                    layoutTlPayment.visibility = View.GONE
                    layoutCurrencyPayment.visibility = View.VISIBLE
                }
            }
        }
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()
        
        dialogView.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_delete_item).setOnClickListener {
            dialog.dismiss()
            showDeleteConfirmDialog(debt)
        }
        
        dialogView.findViewById<Button>(R.id.btn_mark_paid).setOnClickListener {
            val remainingAmount = debt.totalDebt - totalPaid
            
            if (remainingAmount > 0) {
                val finalPayment = Payment(
                    id = UUID.randomUUID().toString(),
                    itemId = debt.id,
                    itemType = PaymentType.DEBT,
                    amount = remainingAmount,
                    paidDate = System.currentTimeMillis(),
                    note = "Kalan tutar ödendi"
                )
                dataManager.savePayment(finalPayment)
            }
            
            dataManager.markDebtPaid(debt.id)
            Toast.makeText(requireContext(), "Tamamen ödendi (₺${String.format("%,.0f", remainingAmount)} kaydedildi)", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            viewModel.loadData()
        }
        
        dialogView.findViewById<Button>(R.id.btn_save_payment).setOnClickListener {
            val note = etPaymentNote.text.toString()
            
            // Determine payment method
            val paymentInTL = rbPayTL.isChecked
            
            var paymentAmount = 0.0
            var currencyCode: String? = null
            var currencyAmount: Double? = null
            var currencyRate: Double? = null
            var goldType: GoldType? = null
            var goldAmount: Double? = null
            var goldRate: Double? = null
            
            if (paymentInTL) {
                val tlAmount = etTlAmount.text.toString().toDoubleOrNull()
                if (tlAmount == null || tlAmount <= 0) {
                    Toast.makeText(requireContext(), "Geçerli bir TL tutarı girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                paymentAmount = tlAmount
                
            } else {
                val unitAmount = etCurrencyAmount.text.toString().toDoubleOrNull()
                if (unitAmount == null || unitAmount <= 0) {
                    Toast.makeText(requireContext(), "Geçerli bir miktar girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                
                if (debt.type == DebtType.CURRENCY_DEBT) {
                    currencyCode = debt.currencyCode
                    currencyAmount = unitAmount
                    // Kendi cinsiyle ödeme - kur farkı yok, birebir düşülecek
                    currencyRate = debt.currencyRate ?: 1.0 // Borç alındığındaki kur
                    paymentAmount = unitAmount * currencyRate
                    
                    // Kalan döviz miktarı kontrolü
                    val remainingCurrency = dataManager.getRemainingCurrencyAmount(debt.id)
                    if (unitAmount > remainingCurrency + 0.001) {
                        Toast.makeText(requireContext(), "Kalan borç: ${String.format("%.2f", remainingCurrency)} ${currencyCode}", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    
                } else if (debt.type == DebtType.GOLD_DEBT) {
                    goldType = debt.goldType
                    goldAmount = unitAmount
                    // Kendi cinsiyle ödeme - kur farkı yok, birebir düşülecek
                    goldRate = debt.goldRate ?: 1.0 // Borç alındığındaki fiyat
                    paymentAmount = unitAmount * goldRate
                    
                    // Kalan altın miktarı kontrolü
                    val remainingGold = dataManager.getRemainingGoldAmount(debt.id)
                    if (unitAmount > remainingGold + 0.001) {
                        val goldTypeName = when (goldType) {
                            GoldType.GRAM_24 -> "Gram (24 Ayar)"
                            GoldType.GRAM_22 -> "Gram (22 Ayar)"
                            GoldType.QUARTER -> "Çeyrek"
                            GoldType.HALF -> "Yarım"
                            GoldType.FULL -> "Tam"
                            else -> "Gram"
                        }
                        Toast.makeText(requireContext(), "Kalan borç: ${String.format("%.2f", remainingGold)} $goldTypeName", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                }
            }
            
            // TL ile ödeme için validation
            if (paymentInTL) {
                val remainingDebt = dataManager.getRemainingDebtAmount(debt.totalDebt, totalPaid)
                if (paymentAmount > remainingDebt + 0.01) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Uyarı")
                        .setMessage("Girdiğiniz tutar (₺${String.format("%,.0f", paymentAmount)}) kalan borçtan (₺${String.format("%,.0f", remainingDebt)}) fazla!")
                        .setPositiveButton("Tamam", null)
                        .show()
                    return@setOnClickListener
                }
            }
            
            // Save payment
            val payment = Payment(
                id = UUID.randomUUID().toString(),
                itemId = debt.id,
                itemType = PaymentType.DEBT,
                amount = paymentAmount,
                paidDate = System.currentTimeMillis(),
                note = note,
                currencyCode = currencyCode,
                currencyAmount = currencyAmount,
                currencyRate = currencyRate,
                goldType = goldType,
                goldAmount = goldAmount,
                goldRate = goldRate
            )
            
            dataManager.savePayment(payment)
            
            // Altın/döviz kendi cinsiyle ödendiyse, kalan miktarı güncelle
            if (debt.type == DebtType.GOLD_DEBT && goldAmount != null) {
                dataManager.updateDebtRemainingGold(debt.id, goldAmount)
            } else if (debt.type == DebtType.CURRENCY_DEBT && currencyAmount != null) {
                dataManager.updateDebtRemainingCurrency(debt.id, currencyAmount)
            }
            
            // Borç tamamlandı mı kontrol et
            dataManager.checkAndMarkDebtPaidIfComplete(debt.id)
            
            val updatedDebt = dataManager.getAllDebts().find { it.id == debt.id }
            if (updatedDebt?.isPaid == true) {
                Toast.makeText(requireContext(), "✅ Ödeme kaydedildi ve borç tamamlandı!", Toast.LENGTH_SHORT).show()
            } else {
                val paymentDesc = when {
                    currencyAmount != null -> "${String.format("%.2f", currencyAmount)} $currencyCode"
                    goldAmount != null -> "${String.format("%.2f", goldAmount)} ${goldType?.name}"
                    else -> "₺${String.format("%,.0f", paymentAmount)}"
                }
                Toast.makeText(requireContext(), "Ödeme kaydedildi: $paymentDesc", Toast.LENGTH_SHORT).show()
            }
            
            dialog.dismiss()
            viewModel.loadData()
        }
        
        dialog.show()
    }
    
    private fun showIncomeDetailsDialog() {
        showIncomeDetailsForMonth(null, null) // null = mevcut ay
    }
    
    private fun showIncomeDetailsForMonth(month: Int?, year: Int?) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_income_expense_details, null)
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvTotalAmount = dialogView.findViewById<TextView>(R.id.tv_total_amount)
        val itemsContainer = dialogView.findViewById<LinearLayout>(R.id.items_container)
        val emptyStateContainer = dialogView.findViewById<LinearLayout>(R.id.empty_state_container)
        val tvEmptyState = dialogView.findViewById<TextView>(R.id.tv_empty_state)
        val btnExportMonthly = dialogView.findViewById<Button>(R.id.btn_export_monthly_pdf)
        val btnExportYearly = dialogView.findViewById<Button>(R.id.btn_export_yearly_pdf)
        val btnExportCSV = dialogView.findViewById<Button>(R.id.btn_export_csv)

        val calendar = Calendar.getInstance()
        val targetMonth = month ?: (calendar.get(Calendar.MONTH) + 1)
        val targetYear = year ?: calendar.get(Calendar.YEAR)

        val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        tvDialogTitle.text = "Gelir Detayları - ${monthNames[targetMonth]} $targetYear"

        // Eski Income sisteminden gelirleri al
        val incomes = dataManager.getAllIncomes()
            .filter { it.month == targetMonth && it.year == targetYear }
            .sortedByDescending { it.createdAt }

        // Yeni Transaction sisteminden gelirleri al
        val categoryIncomes = dataManager.getTransactionsByMonth(targetMonth, targetYear)
            .filter { it.type == CategoryType.INCOME }
            .sortedByDescending { it.date }

        val totalIncome = incomes.sumOf { it.amount } + categoryIncomes.sumOf { it.amount }

        tvTotalAmount.text = "Toplam: ₺${String.format("%,.0f", totalIncome)}"
        tvTotalAmount.visibility = View.VISIBLE

        if (incomes.isEmpty() && categoryIncomes.isEmpty()) {
            emptyStateContainer.visibility = View.VISIBLE
            tvEmptyState.text = "Bu ay gelir bulunmuyor"
            itemsContainer.visibility = View.GONE
        } else {
            emptyStateContainer.visibility = View.GONE
            itemsContainer.visibility = View.VISIBLE
            
            // Eski gelir sisteminden olanları göster (alındı butonu aktif)
            incomes.forEach { income ->
                val itemView = createIncomeItemViewWithActions(income, itemsContainer)
                itemsContainer.addView(itemView)
            }
            
            // Yeni kategori gelirlerini göster
            categoryIncomes.forEach { transaction ->
                val category = dataManager.getAllCategories().find { it.id == transaction.categoryId }
                val itemView = createIncomeItemView(null, transaction, category?.name ?: "Kategori")
                itemsContainer.addView(itemView)
            }
        }
        
        // PDF Export butonları
        val salaryDay = dataManager.getSalaryDay()
        btnExportMonthly.setOnClickListener {
            exportMonthlyPdf(salaryDay, targetMonth, targetYear)
        }
        btnExportYearly.setOnClickListener {
            exportYearlyPdf(salaryDay, targetYear)
        }
        btnExportCSV.setOnClickListener {
            exportMonthlyCSV(targetMonth, targetYear)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        // Modern layout'taki butonları bağla
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_close)?.setOnClickListener {
            dialog.dismiss()
        }
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_previous_months)?.setOnClickListener {
            dialog.dismiss()
            showMonthlyHistoryDialog(isExpense = false)
        }
        // Gelir detaylarında "Ayı Sıfırla" butonu gizli
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_reset_month)?.visibility = View.GONE

        dialog.show()
    }
    
    private fun showExpenseDetailsDialog() {
        showExpenseDetailsForMonth(null, null) // null = mevcut ay
    }
    
    private fun showExpenseDetailsForMonth(month: Int?, year: Int?) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_income_expense_details, null)
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvTotalAmount = dialogView.findViewById<TextView>(R.id.tv_total_amount)
        val itemsContainer = dialogView.findViewById<LinearLayout>(R.id.items_container)
        val emptyStateContainer = dialogView.findViewById<LinearLayout>(R.id.empty_state_container)
        val tvEmptyState = dialogView.findViewById<TextView>(R.id.tv_empty_state)
        val btnExportMonthly = dialogView.findViewById<Button>(R.id.btn_export_monthly_pdf)
        val btnExportYearly = dialogView.findViewById<Button>(R.id.btn_export_yearly_pdf)
        val btnExportCSV = dialogView.findViewById<Button>(R.id.btn_export_csv)

        val calendar = Calendar.getInstance()
        val targetMonth = month ?: (calendar.get(Calendar.MONTH) + 1)
        val targetYear = year ?: calendar.get(Calendar.YEAR)

        val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        tvDialogTitle.text = "Gider Detayları - ${monthNames[targetMonth]} $targetYear"

        // Tüm giderleri getir (Payment + Transaction)
        val expenseDetails = dataManager.getMonthExpenseDetails(targetMonth, targetYear)
        val totalExpense = expenseDetails.sumOf { it.amount }

        tvTotalAmount.text = "Toplam: ₺${String.format("%,.0f", totalExpense)}"
        tvTotalAmount.visibility = View.VISIBLE

        if (expenseDetails.isEmpty()) {
            emptyStateContainer.visibility = View.VISIBLE
            tvEmptyState.text = "Bu ay gider bulunmuyor"
            itemsContainer.visibility = View.GONE
        } else {
            emptyStateContainer.visibility = View.GONE
            itemsContainer.visibility = View.VISIBLE
            
            expenseDetails.forEach { item ->
                val itemView = createExpenseItemViewFromRecord(item)
                itemsContainer.addView(itemView)
            }
        }
        
        // PDF Export butonları
        val salaryDay = dataManager.getSalaryDay()
        btnExportMonthly.setOnClickListener {
            exportMonthlyPdf(salaryDay, targetMonth, targetYear)
        }
        btnExportYearly.setOnClickListener {
            exportYearlyPdf(salaryDay, targetYear)
        }
        btnExportCSV.setOnClickListener {
            exportMonthlyCSV(targetMonth, targetYear)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        // Modern layout'taki butonları bağla
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_close)?.setOnClickListener {
            dialog.dismiss()
        }
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_previous_months)?.setOnClickListener {
            dialog.dismiss()
            showMonthlyHistoryDialog(isExpense = true)
        }
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_reset_month)?.setOnClickListener {
            dialog.dismiss()
            showResetMonthConfirmation()
        }

        dialog.show()
    }
    
    private fun createExpenseItemViewFromRecord(item: MonthlyRecordItem): View {
        val itemView = layoutInflater.inflate(R.layout.item_income_expense, null)
        
        val tvDescription = itemView.findViewById<TextView>(R.id.tv_description)
        val tvDate = itemView.findViewById<TextView>(R.id.tv_date)
        val tvDetails = itemView.findViewById<TextView>(R.id.tv_details)
        val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
        val tvStatus = itemView.findViewById<TextView>(R.id.tv_status)
        val btnMarkReceived = itemView.findViewById<Button>(R.id.btn_mark_received)
        val btnEdit = itemView.findViewById<Button>(R.id.btn_edit)
        val btnDelete = itemView.findViewById<Button>(R.id.btn_delete)
        
        // Kategori emojisini göster
        val categoryName = item.category ?: ""
        tvDescription.text = "$categoryName - ${item.description}"
        
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        tvDate.text = dateFormat.format(Date(item.date))
        
        // Döviz/Altın detayları
        val details = mutableListOf<String>()
        if (item.currencyAmount != null && item.currencyCode != null) {
            details.add("${String.format("%.2f", item.currencyAmount)} ${item.currencyCode}")
        }
        if (item.goldAmount != null && item.goldType != null) {
            val goldTypeText = when (item.goldType) {
                "GRAM_24" -> "Gram Has Altın"
                "GRAM_22" -> "22 Ayar Bilezik"
                "QUARTER" -> "Çeyrek Altın"
                "HALF" -> "Yarım Altın"
                "FULL" -> "Tam Altın"
                "REPUBLIC" -> "Cumhuriyet Altını"
                "SILVER_GRAM" -> "Gümüş"
                else -> item.goldType
            }
            details.add("${String.format("%.2f", item.goldAmount)} $goldTypeText")
        }
        if (details.isNotEmpty()) {
            tvDetails.text = details.joinToString(", ")
            tvDetails.visibility = View.VISIBLE
        } else {
            tvDetails.visibility = View.GONE
        }
        
        tvAmount.text = "₺${String.format("%,.0f", item.amount)}"
        tvAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.expense))
        
        // Durum
        tvStatus.text = if (item.type == "PAYMENT") "Ödendi" else "Harcandı"
        tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
        tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_success)
        
        // Butonları gizle (sadece görüntüleme)
        btnMarkReceived.visibility = View.GONE
        btnEdit.visibility = View.GONE
        btnDelete.visibility = View.GONE
        
        return itemView
    }
    
    private fun showResetMonthConfirmation() {
        AlertDialog.Builder(requireContext())
            .setTitle("Ayı Sıfırla")
            .setMessage("Bu ayki tüm gelir ve gider verileri arşivlenecek ve temizlenecek.\n\nArşivlenen veriler 'Geçmiş Aylar' bölümünden görüntülenebilir.\n\nDevam etmek istiyor musunuz?")
            .setPositiveButton("Sıfırla") { _, _ ->
                dataManager.resetCurrentMonth(archiveFirst = true)
                Toast.makeText(requireContext(), "Ay sıfırlandı ve arşivlendi", Toast.LENGTH_SHORT).show()
                viewModel.loadData()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
    
    private fun showMonthlyHistoryDialog(isExpense: Boolean) {
        val archivedMonths = dataManager.getArchivedMonths()
        
        if (archivedMonths.isEmpty()) {
            Toast.makeText(requireContext(), "Arşivlenmiş ay bulunmuyor", Toast.LENGTH_SHORT).show()
            return
        }
        
        val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", 
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        
        val items = archivedMonths.map { (month, year) ->
            val record = dataManager.getMonthlyRecord(month, year)
            val total = if (isExpense) record?.totalExpense ?: 0.0 else record?.totalIncome ?: 0.0
            "${monthNames[month]} $year - ₺${String.format("%,.0f", total)}"
        }.toTypedArray()
        
        AlertDialog.Builder(requireContext())
            .setTitle(if (isExpense) "Geçmiş Giderler" else "Geçmiş Gelirler")
            .setItems(items) { _, which ->
                val (month, year) = archivedMonths[which]
                if (isExpense) {
                    showArchivedExpenseDetails(month, year)
                } else {
                    showArchivedIncomeDetails(month, year)
                }
            }
            .setNegativeButton("Kapat", null)
            .show()
    }
    
    private fun showArchivedExpenseDetails(month: Int, year: Int) {
        val record = dataManager.getMonthlyRecord(month, year) ?: return
        
        val dialogView = layoutInflater.inflate(R.layout.dialog_income_expense_details, null)
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvTotalAmount = dialogView.findViewById<TextView>(R.id.tv_total_amount)
        val itemsContainer = dialogView.findViewById<LinearLayout>(R.id.items_container)
        val tvEmptyState = dialogView.findViewById<TextView>(R.id.tv_empty_state)
        
        val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", 
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        tvDialogTitle.text = "📁 ${monthNames[month]} $year - Giderler"
        tvTotalAmount.text = "Toplam: ₺${String.format("%,.0f", record.totalExpense)}"
        tvTotalAmount.visibility = View.VISIBLE
        
        if (record.expenseDetails.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            tvEmptyState.text = "Bu ayda gider kaydı yok"
            itemsContainer.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            itemsContainer.visibility = View.VISIBLE
            
            record.expenseDetails.forEach { item ->
                val itemView = createExpenseItemViewFromRecord(item)
                itemsContainer.addView(itemView)
            }
        }
        
        AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Kapat", null)
            .create()
            .show()
    }
    
    private fun showArchivedIncomeDetails(month: Int, year: Int) {
        val record = dataManager.getMonthlyRecord(month, year) ?: return
        
        val dialogView = layoutInflater.inflate(R.layout.dialog_income_expense_details, null)
        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvTotalAmount = dialogView.findViewById<TextView>(R.id.tv_total_amount)
        val itemsContainer = dialogView.findViewById<LinearLayout>(R.id.items_container)
        val tvEmptyState = dialogView.findViewById<TextView>(R.id.tv_empty_state)
        
        val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", 
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        tvDialogTitle.text = "📁 ${monthNames[month]} $year - Gelirler"
        tvTotalAmount.text = "Toplam: ₺${String.format("%,.0f", record.totalIncome)}"
        tvTotalAmount.visibility = View.VISIBLE
        
        if (record.incomeDetails.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            tvEmptyState.text = "Bu ayda gelir kaydı yok"
            itemsContainer.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            itemsContainer.visibility = View.VISIBLE
            
            record.incomeDetails.forEach { item ->
                val itemView = createIncomeItemViewFromRecord(item)
                itemsContainer.addView(itemView)
            }
        }
        
        AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Kapat", null)
            .create()
            .show()
    }
    
    private fun createIncomeItemViewWithActions(income: Income, container: LinearLayout): View {
        val itemView = layoutInflater.inflate(R.layout.item_income_expense, null)
        
        val tvDescription = itemView.findViewById<TextView>(R.id.tv_description)
        val tvDate = itemView.findViewById<TextView>(R.id.tv_date)
        val tvDetails = itemView.findViewById<TextView>(R.id.tv_details)
        val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
        val tvStatus = itemView.findViewById<TextView>(R.id.tv_status)
        val btnMarkReceived = itemView.findViewById<Button>(R.id.btn_mark_received)
        val btnEdit = itemView.findViewById<Button>(R.id.btn_edit)
        val btnDelete = itemView.findViewById<Button>(R.id.btn_delete)
        
        // Kategori/tip emojisi belirle
        val typeEmoji = when (income.type) {
            IncomeType.SALARY -> "💰"
            IncomeType.SIDE_INCOME -> "💵"
            IncomeType.CURRENCY -> "💱"
            IncomeType.GOLD -> "🥇"
            else -> "💵"
        }
        val typeName = when (income.type) {
            IncomeType.SALARY -> "Maaş"
            IncomeType.SIDE_INCOME -> "Yan Gelir"
            IncomeType.CURRENCY -> "Döviz Geliri"
            IncomeType.GOLD -> "Altın Geliri"
            else -> "Gelir"
        }
        
        tvDescription.text = "$typeEmoji $typeName - ${income.description}"
        
        val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", 
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        tvDate.text = dateFormat.format(Date(income.createdAt))
        
        // Döviz/Altın detayları
        val details = mutableListOf<String>()
        if (income.currencyAmount != null && income.currencyCode != null) {
            details.add("${String.format("%.2f", income.currencyAmount)} ${income.currencyCode}")
        }
        if (income.goldAmount != null && income.goldType != null) {
            val goldTypeText = when (income.goldType) {
                GoldType.GRAM_24 -> "Gram Has Altın"
                GoldType.GRAM_22 -> "22 Ayar Bilezik"
                GoldType.QUARTER -> "Çeyrek Altın"
                GoldType.HALF -> "Yarım Altın"
                GoldType.FULL -> "Tam Altın"
                GoldType.REPUBLIC -> "Cumhuriyet Altını"
                GoldType.SILVER_GRAM -> "Gümüş"
                else -> income.goldType.name
            }
            details.add("${String.format("%.2f", income.goldAmount)} $goldTypeText")
        }
        if (details.isNotEmpty()) {
            tvDetails.text = details.joinToString(", ")
            tvDetails.visibility = View.VISIBLE
        } else {
            tvDetails.visibility = View.GONE
        }
        
        tvAmount.text = "₺${String.format("%,.0f", income.amount)}"
        tvAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.income))
        
        // Maaş otomatik alındı, diğerleri kullanıcı işaretleyebilir
        val isSalary = income.type == IncomeType.SALARY
        
        if (income.isReceived || isSalary) {
            tvStatus.text = "✅ Alındı"
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
            tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_success)
            itemView.alpha = 0.7f
            btnMarkReceived.visibility = View.GONE
            
            // Maaş ise otomatik işaretle (veritabanında değilse)
            if (isSalary && !income.isReceived) {
                dataManager.markIncomeReceived(income.id)
            }
        } else {
            tvStatus.text = "Bekliyor"
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
            tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_warning)
            itemView.alpha = 1.0f
            btnMarkReceived.text = "Alındı"
            btnMarkReceived.visibility = View.VISIBLE
            
            btnMarkReceived.setOnClickListener {
                dataManager.markIncomeReceived(income.id)
                Toast.makeText(requireContext(), "✅ ${income.description} alındı olarak işaretlendi", Toast.LENGTH_SHORT).show()
                
                // UI güncelle
                tvStatus.text = "✅ Alındı"
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
                tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_success)
                itemView.alpha = 0.7f
                btnMarkReceived.visibility = View.GONE
                
                viewModel.loadData()
            }
        }
        
        // Erteleme butonu (sadece alınmamışlar için)
        if (!income.isReceived && !isSalary) {
            btnEdit.text = "Ertele"
            btnEdit.visibility = View.VISIBLE
            btnEdit.setOnClickListener {
                showPostponeDialog("income", income.id, income.description, income.month, income.year)
            }
        } else {
            btnEdit.visibility = View.GONE
        }
        
        btnDelete.visibility = View.VISIBLE
        btnDelete.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Geliri Sil")
                .setMessage("${income.description} gelirini silmek istediğinizden emin misiniz?")
                .setPositiveButton("Sil") { _, _ ->
                    dataManager.deleteIncome(income.id)
                    Toast.makeText(requireContext(), "Gelir silindi", Toast.LENGTH_SHORT).show()
                    container.removeView(itemView)
                    viewModel.loadData()
                }
                .setNegativeButton("İptal", null)
                .show()
        }
        
        return itemView
    }
    
    private fun createIncomeItemViewFromRecord(item: MonthlyRecordItem): View {
        val itemView = layoutInflater.inflate(R.layout.item_income_expense, null)
        
        val tvDescription = itemView.findViewById<TextView>(R.id.tv_description)
        val tvDate = itemView.findViewById<TextView>(R.id.tv_date)
        val tvDetails = itemView.findViewById<TextView>(R.id.tv_details)
        val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
        val tvStatus = itemView.findViewById<TextView>(R.id.tv_status)
        val btnMarkReceived = itemView.findViewById<Button>(R.id.btn_mark_received)
        val btnEdit = itemView.findViewById<Button>(R.id.btn_edit)
        val btnDelete = itemView.findViewById<Button>(R.id.btn_delete)
        
        val categoryName = item.category ?: ""
        tvDescription.text = "$categoryName - ${item.description}"
        
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        tvDate.text = dateFormat.format(Date(item.date))
        
        // Döviz/Altın detayları
        val details = mutableListOf<String>()
        if (item.currencyAmount != null && item.currencyCode != null) {
            details.add("${String.format("%.2f", item.currencyAmount)} ${item.currencyCode}")
        }
        if (item.goldAmount != null && item.goldType != null) {
            val goldTypeText = when (item.goldType) {
                "GRAM_24" -> "Gram Has Altın"
                "QUARTER" -> "Çeyrek Altın"
                "HALF" -> "Yarım Altın"
                "FULL" -> "Tam Altın"
                "SILVER_GRAM" -> "Gümüş"
                else -> item.goldType
            }
            details.add("${String.format("%.2f", item.goldAmount)} $goldTypeText")
        }
        if (details.isNotEmpty()) {
            tvDetails.text = details.joinToString(", ")
            tvDetails.visibility = View.VISIBLE
        } else {
            tvDetails.visibility = View.GONE
        }
        
        tvAmount.text = "₺${String.format("%,.0f", item.amount)}"
        tvAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.income))
        
        tvStatus.text = "Alındı"
        tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
        tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_success)
        
        btnMarkReceived.visibility = View.GONE
        btnEdit.visibility = View.GONE
        btnDelete.visibility = View.GONE
        
        return itemView
    }
    
    private fun createIncomeItemView(income: Income?, transaction: Transaction?, categoryName: String = ""): View {
        val itemView = layoutInflater.inflate(R.layout.item_income_expense, null)
        
        val tvDescription = itemView.findViewById<TextView>(R.id.tv_description)
        val tvDate = itemView.findViewById<TextView>(R.id.tv_date)
        val tvDetails = itemView.findViewById<TextView>(R.id.tv_details)
        val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
        val tvStatus = itemView.findViewById<TextView>(R.id.tv_status)
        val btnMarkReceived = itemView.findViewById<Button>(R.id.btn_mark_received)
        val btnEdit = itemView.findViewById<Button>(R.id.btn_edit)
        val btnDelete = itemView.findViewById<Button>(R.id.btn_delete)
        
        if (income != null) {
            // Old income system
            tvDescription.text = income.description
            val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", 
                "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
            tvDate.text = "${monthNames[income.month]} ${income.year}"
            
            // Details for currency/gold
            val details = mutableListOf<String>()
            if (income.currencyAmount != null && income.currencyCode != null) {
                details.add("${String.format("%.2f", income.currencyAmount)} ${income.currencyCode}")
            }
            if (income.goldAmount != null && income.goldType != null) {
                details.add("${String.format("%.2f", income.goldAmount)} ${income.goldType.name}")
            }
            if (details.isNotEmpty()) {
                tvDetails.text = details.joinToString(", ")
                tvDetails.visibility = View.VISIBLE
            }
            
            tvAmount.text = "₺${String.format("%,.0f", income.amount)}"
            
            if (income.isReceived) {
                tvStatus.text = "Geldi"
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
                tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_success)
                itemView.alpha = 0.6f // Silik
                btnMarkReceived.visibility = View.GONE
            } else {
                tvStatus.text = "Bekleniyor"
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
                tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_warning)
                itemView.alpha = 1.0f // Renkli
                btnMarkReceived.visibility = View.VISIBLE
            }
            
            btnMarkReceived.setOnClickListener {
                dataManager.markIncomeReceived(income.id)
                Toast.makeText(requireContext(), "Gelir 'Geldi' olarak işaretlendi", Toast.LENGTH_SHORT).show()
                viewModel.loadData()
                // Update UI
                tvStatus.text = "Geldi"
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
                tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_success)
                itemView.alpha = 0.6f
                btnMarkReceived.visibility = View.GONE
            }
            
            btnEdit.setOnClickListener {
                showEditIncomeDialog(income)
            }
            
            btnDelete.setOnClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("Geliri Sil")
                    .setMessage("Bu geliri silmek istediğinizden emin misiniz?")
                    .setPositiveButton("Sil") { _, _ ->
                        dataManager.deleteIncome(income.id)
                        Toast.makeText(requireContext(), "Gelir silindi", Toast.LENGTH_SHORT).show()
                        viewModel.loadData()
                        (itemView.parent as? ViewGroup)?.removeView(itemView)
                        // Check if empty
                        val container = itemView.parent as? LinearLayout
                        if (container != null && container.childCount == 0) {
                            container.parent?.let { parent ->
                                if (parent is ViewGroup) {
                                    val emptyState = parent.findViewById<TextView>(R.id.tv_empty_state)
                                    val itemsContainer = parent.findViewById<LinearLayout>(R.id.items_container)
                                    emptyState?.visibility = View.VISIBLE
                                    itemsContainer?.visibility = View.GONE
                                }
                            }
                        }
                    }
                    .setNegativeButton("İptal", null)
                    .show()
            }
        } else if (transaction != null) {
            // Category transaction
            val categoryNameWithoutEmoji = removeEmojiFromCategoryName(categoryName)
            tvDescription.text = "$categoryNameWithoutEmoji - ${transaction.description}"
            val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
            tvDate.text = dateFormat.format(Date(transaction.date))
            tvAmount.text = "₺${String.format("%,.0f", transaction.amount)}"
            
            // Category transactions are always "received" (paid)
            tvStatus.text = "Tamamlandı"
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
            tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_success)
            itemView.alpha = 0.6f
            btnMarkReceived.visibility = View.GONE
            
            btnEdit.setOnClickListener {
                showEditTransactionDialog(transaction)
            }
            
            btnDelete.setOnClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("İşlemi Sil")
                    .setMessage("Bu işlemi silmek istediğinizden emin misiniz?")
                    .setPositiveButton("Sil") { _, _ ->
                        dataManager.deleteTransaction(transaction.id)
                        Toast.makeText(requireContext(), "İşlem silindi", Toast.LENGTH_SHORT).show()
                        viewModel.loadData()
                        (itemView.parent as? ViewGroup)?.removeView(itemView)
                        // Check if empty
                        val container = itemView.parent as? LinearLayout
                        if (container != null && container.childCount == 0) {
                            container.parent?.let { parent ->
                                if (parent is ViewGroup) {
                                    val emptyState = parent.findViewById<TextView>(R.id.tv_empty_state)
                                    val itemsContainer = parent.findViewById<LinearLayout>(R.id.items_container)
                                    emptyState?.visibility = View.VISIBLE
                                    itemsContainer?.visibility = View.GONE
                                }
                            }
                        }
                    }
                    .setNegativeButton("İptal", null)
                    .show()
            }
        }
        
        return itemView
    }
    
    private fun createExpenseItemView(transaction: Transaction, categoryName: String): View {
        val itemView = layoutInflater.inflate(R.layout.item_income_expense, null)
        
        val tvDescription = itemView.findViewById<TextView>(R.id.tv_description)
        val tvDate = itemView.findViewById<TextView>(R.id.tv_date)
        val tvDetails = itemView.findViewById<TextView>(R.id.tv_details)
        val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
        val tvStatus = itemView.findViewById<TextView>(R.id.tv_status)
        val btnMarkReceived = itemView.findViewById<Button>(R.id.btn_mark_received)
        val btnEdit = itemView.findViewById<Button>(R.id.btn_edit)
        val btnDelete = itemView.findViewById<Button>(R.id.btn_delete)
        
        val categoryNameWithoutEmoji = removeEmojiFromCategoryName(categoryName)
        tvDescription.text = "$categoryNameWithoutEmoji - ${transaction.description}"
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        tvDate.text = dateFormat.format(Date(transaction.date))
        tvAmount.text = "₺${String.format("%,.0f", transaction.amount)}"
        
        // Expenses are always "paid" (completed)
        tvStatus.text = "Tamamlandı"
        tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
        tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_success)
        itemView.alpha = 0.6f
        btnMarkReceived.visibility = View.GONE
        
        btnEdit.setOnClickListener {
            showEditTransactionDialog(transaction)
        }
        
        btnDelete.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("İşlemi Sil")
                .setMessage("Bu işlemi silmek istediğinizden emin misiniz?")
                .setPositiveButton("Sil") { _, _ ->
                    dataManager.deleteTransaction(transaction.id)
                    Toast.makeText(requireContext(), "İşlem silindi", Toast.LENGTH_SHORT).show()
                    viewModel.loadData()
                    (itemView.parent as? ViewGroup)?.removeView(itemView)
                    // Check if empty
                    val container = itemView.parent as? LinearLayout
                    if (container != null && container.childCount == 0) {
                        container.parent?.let { parent ->
                            if (parent is ViewGroup) {
                                val emptyState = parent.findViewById<TextView>(R.id.tv_empty_state)
                                val itemsContainer = parent.findViewById<LinearLayout>(R.id.items_container)
                                emptyState?.visibility = View.VISIBLE
                                itemsContainer?.visibility = View.GONE
                            }
                        }
                    }
                }
                .setNegativeButton("İptal", null)
                .show()
        }
        
        return itemView
    }
    
    private fun showEditIncomeDialog(income: Income) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_income, null)
        val etAmount = dialogView.findViewById<TextInputEditText>(R.id.et_amount)
        val etAmountCurrency = dialogView.findViewById<TextInputEditText>(R.id.et_amount_currency)
        val etCurrentRate = dialogView.findViewById<TextInputEditText>(R.id.et_current_rate)
        val tvCalculatedTL = dialogView.findViewById<TextView>(R.id.tv_calculated_tl)
        val layoutAmountTL = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_amount_tl)
        val layoutAmountCurrency = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_amount_currency)
        val layoutCurrentRate = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_current_rate)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.et_description)
        val spinnerIncomeType = dialogView.findViewById<Spinner>(R.id.spinner_income_type)
        val spinnerCurrencyOrGold = dialogView.findViewById<Spinner>(R.id.spinner_currency_or_gold)
        
        // Setup income type spinner
        val incomeTypes = listOf("Net Gelir (Maaş)", "Yan Gelir", "Döviz Geliri", "Altın Geliri")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, incomeTypes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerIncomeType.adapter = adapter
        
        // Pre-fill with existing data
        etDescription.setText(income.description)
        val incomeTypeIndex = when (income.type) {
            IncomeType.SALARY -> 0
            IncomeType.SIDE_INCOME -> 1
            IncomeType.CURRENCY -> 2
            IncomeType.GOLD -> 3
            null -> 0
        }
        spinnerIncomeType.setSelection(incomeTypeIndex)
        
        // Pre-fill amount based on type
        when (income.type) {
            IncomeType.CURRENCY -> {
                income.currencyAmount?.let { etAmountCurrency.setText(it.toString()) }
                income.currencyRate?.let { etCurrentRate.setText(it.toString()) }
                income.currencyCode?.let { 
                    val currencies = listOf("USD", "EUR", "GBP")
                    val index = currencies.indexOf(it)
                    if (index >= 0) spinnerCurrencyOrGold.setSelection(index)
                }
            }
            IncomeType.GOLD -> {
                income.goldAmount?.let { etAmountCurrency.setText(it.toString()) }
                income.goldRate?.let { etCurrentRate.setText(it.toString()) }
                income.goldType?.let { goldType ->
                    val goldTypes = listOf(
                        "Gram Has Altın (24 Ayar)",
                        "22 Ayar Bilezik",
                        "14 Ayar Altın",
                        "Çeyrek Altın",
                        "Yarım Altın",
                        "Tam Altın",
                        "Cumhuriyet Altını"
                    )
                    val index = when (goldType) {
                        GoldType.GRAM_24 -> 0
                        GoldType.GRAM_22 -> 1
                        GoldType.GRAM_14 -> 2
                        GoldType.QUARTER -> 3
                        GoldType.HALF -> 4
                        GoldType.FULL -> 5
                        GoldType.REPUBLIC -> 6
                        else -> 0
                    }
                    spinnerCurrencyOrGold.setSelection(index)
                }
            }
            else -> {
                etAmount.setText(income.amount.toString())
            }
        }
        
        // Auto-calculate TL when amount or rate changes
        val calculateTL = {
            val amount = etAmountCurrency.text.toString().toDoubleOrNull() ?: 0.0
            val rate = etCurrentRate.text.toString().toDoubleOrNull() ?: 0.0
            val total = amount * rate
            tvCalculatedTL.text = "= ₺${String.format("%,.2f", total)}"
        }
        
        etAmountCurrency.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { calculateTL() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        
        etCurrentRate.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { calculateTL() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        
        // Show currency/gold spinner based on selection
        spinnerIncomeType.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                when (position) {
                    2 -> { // Döviz
                        layoutAmountTL.visibility = View.GONE
                        layoutAmountCurrency.visibility = View.VISIBLE
                        layoutCurrentRate.visibility = View.VISIBLE
                        tvCalculatedTL.visibility = View.VISIBLE
                        spinnerCurrencyOrGold.visibility = View.VISIBLE
                        val currencies = listOf("USD", "EUR", "GBP")
                        val currencyAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, currencies)
                        currencyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spinnerCurrencyOrGold.adapter = currencyAdapter
                        
                        // Restore selection if exists
                        income.currencyCode?.let { 
                            val index = currencies.indexOf(it)
                            if (index >= 0) spinnerCurrencyOrGold.setSelection(index)
                        }
                        
                        spinnerCurrencyOrGold.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, pos: Int, i: Long) {
                                val currency = currencies[pos]
                                loadCurrencyRate(currency, etCurrentRate, etAmountCurrency, tvCalculatedTL)
                            }
                            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
                        }
                    }
                    3 -> { // Altın
                        layoutAmountTL.visibility = View.GONE
                        layoutAmountCurrency.visibility = View.VISIBLE
                        layoutCurrentRate.visibility = View.VISIBLE
                        tvCalculatedTL.visibility = View.VISIBLE
                        spinnerCurrencyOrGold.visibility = View.VISIBLE
                        val goldTypes = listOf(
                            "Gram Has Altın (24 Ayar)",
                            "22 Ayar Bilezik",
                            "14 Ayar Altın",
                            "Çeyrek Altın",
                            "Yarım Altın",
                            "Tam Altın",
                            "Cumhuriyet Altını"
                        )
                        val goldAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, goldTypes)
                        goldAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spinnerCurrencyOrGold.adapter = goldAdapter
                        
                        // Restore selection if exists
                        income.goldType?.let { goldType ->
                            val index = when (goldType) {
                                GoldType.GRAM_24 -> 0
                                GoldType.GRAM_22 -> 1
                                GoldType.GRAM_14 -> 2
                                GoldType.QUARTER -> 3
                                GoldType.HALF -> 4
                                GoldType.FULL -> 5
                                GoldType.REPUBLIC -> 6
                                else -> 0
                            }
                            spinnerCurrencyOrGold.setSelection(index)
                        }
                        
                        spinnerCurrencyOrGold.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, pos: Int, i: Long) {
                                val goldType = when (pos) {
                                    0 -> GoldType.GRAM_24
                                    1 -> GoldType.GRAM_22
                                    2 -> GoldType.GRAM_14
                                    3 -> GoldType.QUARTER
                                    4 -> GoldType.HALF
                                    5 -> GoldType.FULL
                                    6 -> GoldType.REPUBLIC
                                    else -> GoldType.GRAM_24
                                }
                                loadGoldPrice(goldType, etCurrentRate, etAmountCurrency, tvCalculatedTL)
                            }
                            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
                        }
                    }
                    else -> {
                        layoutAmountTL.visibility = View.VISIBLE
                        layoutAmountCurrency.visibility = View.GONE
                        layoutCurrentRate.visibility = View.GONE
                        tvCalculatedTL.visibility = View.GONE
                        spinnerCurrencyOrGold.visibility = View.GONE
                    }
                }
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
        
        // Trigger initial visibility setup
        spinnerIncomeType.setSelection(incomeTypeIndex)
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
            .setTitle("Geliri Düzenle")
            .create()
        
        dialogView.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }
        
        dialogView.findViewById<Button>(R.id.btn_save).setOnClickListener {
            val description = etDescription.text.toString()
            
            if (description.isBlank()) {
                Toast.makeText(requireContext(), "Açıklama girin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            val calendar = Calendar.getInstance()
            val incomeType = when (spinnerIncomeType.selectedItemPosition) {
                0 -> IncomeType.SALARY
                1 -> IncomeType.SIDE_INCOME
                2 -> IncomeType.CURRENCY
                3 -> IncomeType.GOLD
                else -> IncomeType.SALARY
            }
            
            // For currency/gold income
            var currencyCode: String? = null
            var currencyAmount: Double? = null
            var currencyRate: Double? = null
            var goldType: GoldType? = null
            var goldAmount: Double? = null
            var goldRate: Double? = null
            var actualAmount = 0.0
            
            if (incomeType == IncomeType.CURRENCY) {
                val amount = etAmountCurrency.text.toString().toDoubleOrNull()
                val rate = etCurrentRate.text.toString().toDoubleOrNull()
                
                if (amount == null || amount <= 0) {
                    Toast.makeText(requireContext(), "Geçerli bir adet girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                
                if (rate == null || rate <= 0) {
                    Toast.makeText(requireContext(), "Geçerli bir kur girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                
                currencyCode = listOf("USD", "EUR", "GBP")[spinnerCurrencyOrGold.selectedItemPosition]
                currencyAmount = amount
                currencyRate = rate
                actualAmount = currencyAmount * rate
            } else if (incomeType == IncomeType.GOLD) {
                val amount = etAmountCurrency.text.toString().toDoubleOrNull()
                val rate = etCurrentRate.text.toString().toDoubleOrNull()
                
                if (amount == null || amount <= 0) {
                    Toast.makeText(requireContext(), "Geçerli bir adet girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                
                if (rate == null || rate <= 0) {
                    Toast.makeText(requireContext(), "Geçerli bir fiyat girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                
                goldType = when (spinnerCurrencyOrGold.selectedItemPosition) {
                    0 -> GoldType.GRAM_24
                    1 -> GoldType.GRAM_22
                    2 -> GoldType.GRAM_14
                    3 -> GoldType.QUARTER
                    4 -> GoldType.HALF
                    5 -> GoldType.FULL
                    6 -> GoldType.REPUBLIC
                    else -> GoldType.GRAM_24
                }
                goldAmount = amount
                goldRate = rate
                actualAmount = goldAmount * rate
            } else {
                val amount = etAmount.text.toString().toDoubleOrNull()
                
                if (amount == null || amount <= 0) {
                    Toast.makeText(requireContext(), "Geçerli bir tutar girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                
                actualAmount = amount
            }
            
            val updatedIncome = income.copy(
                amount = actualAmount,
                description = description,
                type = incomeType,
                currencyCode = currencyCode,
                currencyAmount = currencyAmount,
                currencyRate = currencyRate,
                goldType = goldType,
                goldAmount = goldAmount,
                goldRate = goldRate
            )
            
            dataManager.saveIncome(updatedIncome)
            Toast.makeText(requireContext(), "Gelir güncellendi", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            viewModel.loadData()
            // Refresh dialog
            showIncomeDetailsDialog()
        }
        
        dialog.show()
    }
    
    private fun showEditTransactionDialog(transaction: Transaction) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_transaction, null)
        val spinnerCategory = dialogView.findViewById<Spinner>(R.id.spinner_category)
        val spinnerCurrencyGoldType = dialogView.findViewById<Spinner>(R.id.spinner_currency_gold_type)
        val tvCurrencyGoldTypeLabel = dialogView.findViewById<TextView>(R.id.tv_currency_gold_type_label)
        val etAmount = dialogView.findViewById<TextInputEditText>(R.id.et_amount)
        val etAmountCurrency = dialogView.findViewById<TextInputEditText>(R.id.et_amount_currency)
        val etCurrentRate = dialogView.findViewById<TextInputEditText>(R.id.et_current_rate)
        val tvCalculatedTL = dialogView.findViewById<TextView>(R.id.tv_calculated_tl)
        val layoutAmountTL = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_amount_tl)
        val layoutAmountCurrency = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_amount_currency)
        val layoutCurrentRate = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_current_rate)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.et_description)
        
        val selectedType = transaction.type
        var categories = dataManager.getCategoriesByType(selectedType)
        
        // Pre-fill with existing data
        etDescription.setText(transaction.description)
        val categoryIndex = categories.indexOfFirst { it.id == transaction.categoryId }
        if (categoryIndex >= 0) {
            spinnerCategory.setSelection(categoryIndex)
        }
        
        val selectedCategory = categories.getOrNull(categoryIndex)
        val categoryName = selectedCategory?.name ?: ""
        val isCurrencyOrGold = isCurrencyOrGoldCategory(categoryName)
        
        if (isCurrencyOrGold) {
            // For currency/gold, we need to extract from description or use amount
            layoutAmountTL.visibility = View.GONE
            layoutAmountCurrency.visibility = View.VISIBLE
            layoutCurrentRate.visibility = View.VISIBLE
            tvCalculatedTL.visibility = View.VISIBLE
            tvCurrencyGoldTypeLabel.visibility = View.VISIBLE
            spinnerCurrencyGoldType.visibility = View.VISIBLE
            
            // Try to extract from transaction (if we stored it)
            // For now, just show the TL amount divided by a default rate
            etAmountCurrency.setText((transaction.amount / 34.5).toString()) // Default USD rate
            etCurrentRate.setText("34.5")
            tvCalculatedTL.text = "= ₺${String.format("%,.2f", transaction.amount)}"
        } else {
            etAmount.setText(transaction.amount.toString())
        }
        
        // Auto-calculate TL when amount or rate changes
        val calculateTL = {
            val amount = etAmountCurrency.text.toString().toDoubleOrNull() ?: 0.0
            val rate = etCurrentRate.text.toString().toDoubleOrNull() ?: 0.0
            val total = amount * rate
            tvCalculatedTL.text = "= ₺${String.format("%,.2f", total)}"
        }
        
        etAmountCurrency.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { calculateTL() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        
        etCurrentRate.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { calculateTL() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        
        spinnerCategory.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedCategory = categories[position]
                val categoryName = selectedCategory.name
                
                if (isCurrencyOrGoldCategory(categoryName)) {
                    layoutAmountTL.visibility = View.GONE
                    layoutAmountCurrency.visibility = View.VISIBLE
                    layoutCurrentRate.visibility = View.VISIBLE
                    tvCalculatedTL.visibility = View.VISIBLE
                    tvCurrencyGoldTypeLabel.visibility = View.VISIBLE
                    spinnerCurrencyGoldType.visibility = View.VISIBLE
                    
                    if (categoryName.contains("Altın") || categoryName.contains("🪙")) {
                        val goldTypes = listOf(
                            "Gram Has Altın (24 Ayar)",
                            "22 Ayar Bilezik",
                            "14 Ayar Altın",
                            "Çeyrek Altın",
                            "Yarım Altın",
                            "Tam Altın",
                            "Cumhuriyet Altını"
                        )
                        val goldAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, goldTypes)
                        goldAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spinnerCurrencyGoldType.adapter = goldAdapter
                        
                        val goldPrices = dataManager.getAllGoldPrices()
                        val goldPrice = goldPrices.find { it.type == GoldType.GRAM_24 }
                        val price = goldPrice?.buyPrice ?: 5400.0
                        etCurrentRate.setText(price.toString())
                        calculateTL()
                    } else {
                        val currencies = listOf("USD", "EUR", "GBP")
                        val currencyAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, currencies)
                        currencyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spinnerCurrencyGoldType.adapter = currencyAdapter
                        
                        val currencyRates = dataManager.getAllCurrencyRates()
                        val usdRate = currencyRates.find { it.code == "USD" }?.buyRate ?: 34.50
                        etCurrentRate.setText(usdRate.toString())
                        calculateTL()
                    }
                } else {
                    layoutAmountTL.visibility = View.VISIBLE
                    layoutAmountCurrency.visibility = View.GONE
                    layoutCurrentRate.visibility = View.GONE
                    tvCalculatedTL.visibility = View.GONE
                    tvCurrencyGoldTypeLabel.visibility = View.GONE
                    spinnerCurrencyGoldType.visibility = View.GONE
                }
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
            .setTitle(if (selectedType == CategoryType.EXPENSE) "Gideri Düzenle" else "Geliri Düzenle")
            .setPositiveButton("Kaydet", null)
            .setNegativeButton("İptal", null)
            .create()
        
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val description = etDescription.text.toString()
                
                if (description.isBlank()) {
                    Toast.makeText(requireContext(), "Açıklama girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                
                val selectedCategory = categories[spinnerCategory.selectedItemPosition]
                val categoryName = selectedCategory.name
                val isCurrencyOrGold = isCurrencyOrGoldCategory(categoryName)
                
                val amount = if (isCurrencyOrGold) {
                    val amountCurrency = etAmountCurrency.text.toString().toDoubleOrNull()
                    val rate = etCurrentRate.text.toString().toDoubleOrNull()
                    
                    if (amountCurrency == null || amountCurrency <= 0) {
                        Toast.makeText(requireContext(), "Geçerli bir adet girin", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    
                    if (rate == null || rate <= 0) {
                        Toast.makeText(requireContext(), "Geçerli bir fiyat/kur girin", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    
                    amountCurrency * rate
                } else {
                    val amountTL = etAmount.text.toString().toDoubleOrNull()
                    
                    if (amountTL == null || amountTL <= 0) {
                        Toast.makeText(requireContext(), "Geçerli bir tutar girin", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    
                    amountTL
                }
                
                val updatedTransaction = transaction.copy(
                    categoryId = selectedCategory.id,
                    amount = amount,
                    description = description
                )
                
                dataManager.saveTransaction(updatedTransaction)
                
                Toast.makeText(requireContext(), "İşlem güncellendi", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                viewModel.loadData()
                // Refresh dialog
                if (selectedType == CategoryType.INCOME) {
                    showIncomeDetailsDialog()
                } else {
                    showExpenseDetailsDialog()
                }
            }
        }
        
        dialog.show()
    }
    
    private fun isCurrencyOrGoldCategory(categoryName: String): Boolean {
        val lowerName = categoryName.lowercase()
        return lowerName.contains("döviz") || lowerName.contains("altın") || 
               lowerName.contains("usd") || lowerName.contains("eur") || 
               lowerName.contains("gbp") || lowerName.contains("🪙") || 
               lowerName.contains("💵")
    }
    
    private fun removeEmojiFromCategoryName(categoryName: String): String {
        // Remove emoji from category name (format: "🍔 Yemek İçecek" -> "Yemek İçecek")
        // Split by space and take everything after the first part (emoji)
        val parts = categoryName.trim().split(" ", limit = 2)
        return if (parts.size > 1) parts[1] else categoryName.trim()
    }
    
    private fun loadCurrencyRate(code: String, etRate: TextInputEditText, etAmount: TextInputEditText, tvCalculated: TextView) {
        val savedRates = dataManager.getAllCurrencyRates()
        val savedRate = savedRates.find { it.code == code }
        
        val rate = when {
            savedRate != null -> savedRate.buyRate
            code == "USD" -> 34.50
            code == "EUR" -> 37.80
            code == "GBP" -> 43.50
            else -> 0.0
        }
        
        etRate.setText(rate.toString())
        
        val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
        if (amount > 0) {
            tvCalculated.text = "= ₺${String.format("%,.2f", amount * rate)}"
        }
    }
    
    private fun loadGoldPrice(type: GoldType, etPrice: TextInputEditText, etAmount: TextInputEditText, tvCalculated: TextView) {
        val savedPrices = dataManager.getAllGoldPrices()
        val savedPrice = savedPrices.find { it.type == type }
        
        val price = when {
            savedPrice != null -> savedPrice.buyPrice
            type == GoldType.GRAM_24 -> 3100.0
            type == GoldType.GRAM_22 -> 3100.0 * 0.9167
            type == GoldType.GRAM_14 -> 3100.0 * 0.5833
            type == GoldType.QUARTER -> (3100.0 * 0.9167) * 1.75
            type == GoldType.HALF -> (3100.0 * 0.9167) * 3.50
            type == GoldType.FULL -> (3100.0 * 0.9167) * 7.20
            type == GoldType.REPUBLIC -> (3100.0 * 0.9167) * 7.50
            type == GoldType.SILVER_GRAM -> 102.0
            else -> 3100.0
        }
        
        etPrice.setText(price.toString())
        
        val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
        if (amount > 0) {
            tvCalculated.text = "= ₺${String.format("%,.2f", amount * price)}"
        }
    }
    
    private fun exportMonthlyPdf(salaryDay: Int, month: Int, year: Int) {
        val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", 
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        val fileName = "BTS_Rapor_${monthNames[month]}_${year}.pdf"
        
        Toast.makeText(requireContext(), "PDF oluşturuluyor...", Toast.LENGTH_SHORT).show()
        
        val pdfExporter = com.bts.app.utils.PdfExporter(requireContext())
        val file = pdfExporter.exportMonthlyReport(salaryDay, month, year)
        
        if (file != null) {
            AlertDialog.Builder(requireContext())
                .setTitle("Başarılı")
                .setMessage("PDF dosyanız telefon yöneticisinde Downloads > BTS klasöründe kaydedildi.\n\nDosya: $fileName")
                .setPositiveButton("Tamam", null)
                .show()
        } else {
            Toast.makeText(requireContext(), "PDF oluşturulamadı", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun exportYearlyPdf(salaryDay: Int, year: Int) {
        val fileName = "BTS_Yillik_Rapor_${year}.pdf"
        
        Toast.makeText(requireContext(), "PDF oluşturuluyor...", Toast.LENGTH_SHORT).show()
        
        val pdfExporter = com.bts.app.utils.PdfExporter(requireContext())
        val file = pdfExporter.exportYearlyReport(salaryDay, year)
        
        if (file != null) {
            AlertDialog.Builder(requireContext())
                .setTitle("Başarılı")
                .setMessage("PDF dosyanız telefon yöneticisinde Downloads > BTS klasöründe kaydedildi.\n\nDosya: $fileName")
                .setPositiveButton("Tamam", null)
                .show()
        } else {
            Toast.makeText(requireContext(), "PDF oluşturulamadı", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun exportMonthlyCSV(month: Int, year: Int) {
        val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", 
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        val fileName = "BTS_Rapor_${monthNames[month]}_${year}.csv"
        
        Toast.makeText(requireContext(), "CSV oluşturuluyor...", Toast.LENGTH_SHORT).show()
        
        val csvExporter = com.bts.app.utils.CSVExporter(requireContext())
        val file = csvExporter.exportMonthlyData(month, year)

        if (file != null) {
            AlertDialog.Builder(requireContext())
                .setTitle("Başarılı")
                .setMessage("CSV dosyanız telefon yöneticisinde Downloads > BTS klasöründe kaydedildi.\n\nDosya: $fileName")
                .setPositiveButton("Tamam", null)
                .show()
        } else {
            Toast.makeText(requireContext(), "CSV oluşturulamadı", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Bütçe limit uyarısı gösterir
     */
    private fun showBudgetWarningDialog(warning: BudgetLimitManager.BudgetWarning, onContinue: () -> Unit) {
        val titleIcon = when (warning.severity) {
            BudgetLimitManager.BudgetSeverity.CRITICAL -> "🚨"
            BudgetLimitManager.BudgetSeverity.HIGH -> "⚠️"
            BudgetLimitManager.BudgetSeverity.MEDIUM -> "📊"
            else -> "ℹ️"
        }

        AlertDialog.Builder(requireContext())
            .setTitle("$titleIcon Bütçe Uyarısı")
            .setMessage(warning.message)
            .setPositiveButton("Yine de Kaydet") { _, _ ->
                onContinue()
            }
            .setNegativeButton("İptal", null)
            .setCancelable(false)
            .show()
    }
}
