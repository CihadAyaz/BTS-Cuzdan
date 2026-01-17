package com.bts.app.ui.category

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.bts.app.data.*
import com.bts.app.databinding.FragmentCategoryBinding
import com.bts.app.utils.ValidationUtils
import com.google.android.material.tabs.TabLayout
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.*

class CategoryFragment : Fragment() {

    private var _binding: FragmentCategoryBinding? = null
    private val binding get() = _binding!!

    private lateinit var dataManager: DataManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCategoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dataManager = DataManager(requireContext())

        binding.fabAddTransaction.setOnClickListener {
            showAddTransactionDialog()
        }
        
        setupTabs()
        loadCategories(CategoryType.EXPENSE)
    }
    
    private fun setupTabs() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Gider"))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Gelir"))

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                when (tab.position) {
                    0 -> loadCategories(CategoryType.EXPENSE)
                    1 -> loadCategories(CategoryType.INCOME)
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun loadCategories(type: CategoryType) {
        binding.categoryContainer.removeAllViews()
        
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        val categories = dataManager.getCategoriesByType(type)
        val transactions = dataManager.getTransactionsByMonth(currentMonth, currentYear)
        
        var monthTotal = 0.0
        
        categories.forEach { category ->
            val categoryTransactions = transactions.filter { it.categoryId == category.id }
            val spent = categoryTransactions.sumOf { it.amount }
            
            if (type == CategoryType.EXPENSE) {
                monthTotal += spent
            }
            
            val itemView = layoutInflater.inflate(R.layout.item_category, binding.categoryContainer, false)
            
            // Icon and background tint
            val tvIcon = itemView.findViewById<TextView>(R.id.tv_category_icon)
            val viewBg = itemView.findViewById<View>(R.id.view_icon_bg)
            tvIcon.text = category.icon
            
            try {
                val color = android.graphics.Color.parseColor(category.color)
                viewBg.backgroundTintList = android.content.res.ColorStateList.valueOf(color)
            } catch (e: Exception) {
                viewBg.backgroundTintList = android.content.res.ColorStateList.valueOf(
                    androidx.core.content.ContextCompat.getColor(requireContext(), R.color.primary)
                )
            }
            
            // Category Name - Clean up emojis if present
            val categoryNameClean = category.name.trim().split(" ", limit = 2).let { 
                if (it.size > 1 && it[0].length <= 2) it[1] else category.name.trim() 
            }
            itemView.findViewById<TextView>(R.id.tv_category_name).text = categoryNameClean
            
            // Stats
            val count = categoryTransactions.size
            itemView.findViewById<TextView>(R.id.tv_transaction_count).text = if (count > 0) "$count işlem" else "İşlem yok"

            itemView.findViewById<TextView>(R.id.tv_category_amount).text =
                "₺${String.format("%,.0f", spent)}"

            // Average per transaction
            val tvAvgPerTransaction = itemView.findViewById<TextView>(R.id.tv_avg_per_transaction)
            if (count > 0) {
                val average = spent / count
                tvAvgPerTransaction.text = "Ort: ₺${String.format("%,.0f", average)}"
                tvAvgPerTransaction.visibility = View.VISIBLE
            } else {
                tvAvgPerTransaction.visibility = View.GONE
            }

            // Budget Progress
            val layoutProgress = itemView.findViewById<LinearLayout>(R.id.layout_progress)
            val progressBar = itemView.findViewById<ProgressBar>(R.id.progress_category)
            val tvBudgetLeft = itemView.findViewById<TextView>(R.id.tv_budget_left)
            val tvBudgetTotal = itemView.findViewById<TextView>(R.id.tv_budget_total)
            
            val tvBudgetPercentage = itemView.findViewById<TextView>(R.id.tv_budget_percentage)

            if (type == CategoryType.EXPENSE && category.monthlyBudget > 0) {
                layoutProgress.visibility = View.VISIBLE
                val progress = ((spent / category.monthlyBudget) * 100).toInt()
                progressBar.progress = minOf(progress, 100)

                tvBudgetPercentage.text = "${minOf(progress, 100)}%"

                val left = (category.monthlyBudget - spent).coerceAtLeast(0.0)
                tvBudgetLeft.text = "₺${String.format("%,.0f", left)} kaldı"
                tvBudgetTotal.text = "Toplam: ₺${String.format("%,.0f", category.monthlyBudget)}"

                // Color based on budget usage
                val progressColor = when {
                    progress >= 100 -> android.graphics.Color.parseColor("#FF6B6B") // Danger
                    progress >= 80 -> android.graphics.Color.parseColor("#FFB347")  // Warning
                    else -> android.graphics.Color.parseColor("#2ECC71")           // Success
                }
                progressBar.progressTintList = android.content.res.ColorStateList.valueOf(progressColor)
                tvBudgetPercentage.setTextColor(progressColor)

                if (progress >= 100) {
                    tvBudgetLeft.setTextColor(android.graphics.Color.parseColor("#FF6B6B"))
                    tvBudgetLeft.text = "Bütçe aşıldı! (₺${String.format("%,.0f", spent - category.monthlyBudget)})"
                } else {
                    tvBudgetLeft.setTextColor(progressColor)
                }
            } else {
                layoutProgress.visibility = View.GONE
            }

            // Expandable transactions list
            val transactionsContainer = itemView.findViewById<LinearLayout>(R.id.transactions_container)
            val transactionsList = itemView.findViewById<LinearLayout>(R.id.transactions_list)
            val btnToggle = itemView.findViewById<LinearLayout>(R.id.btn_toggle_transactions)
            val tvToggleText = itemView.findViewById<TextView>(R.id.tv_toggle_text)
            val ivToggleArrow = itemView.findViewById<ImageView>(R.id.iv_toggle_arrow)

            // Hide toggle button if no transactions
            if (count == 0) {
                btnToggle.visibility = View.GONE
            } else {
                btnToggle.visibility = View.VISIBLE

                // Toggle click listener
                var isExpanded = false
                btnToggle.setOnClickListener {
                    isExpanded = !isExpanded

                    if (isExpanded) {
                        // Expand - show transactions
                        transactionsContainer.visibility = View.VISIBLE
                        tvToggleText.text = "İşlemleri Gizle"
                        ivToggleArrow.rotation = 180f

                        // Populate transactions list
                        transactionsList.removeAllViews()
                        categoryTransactions.sortedByDescending { it.date }.forEach { transaction ->
                            val transactionItemView = layoutInflater.inflate(
                                R.layout.item_category_transaction,
                                transactionsList,
                                false
                            )

                            val tvDesc = transactionItemView.findViewById<TextView>(R.id.tv_description)
                            val tvDate = transactionItemView.findViewById<TextView>(R.id.tv_date)
                            val tvAmount = transactionItemView.findViewById<TextView>(R.id.tv_amount)

                            tvDesc.text = transaction.description
                            tvAmount.text = "₺${String.format("%,.0f", transaction.amount)}"

                            val dateFormat = java.text.SimpleDateFormat("dd MMM", Locale("tr", "TR"))
                            tvDate.text = dateFormat.format(Date(transaction.date))

                            transactionItemView.setOnLongClickListener {
                                showDeleteTransactionDialog(transaction, type)
                                true
                            }

                            transactionsList.addView(transactionItemView)
                        }
                    } else {
                        // Collapse - hide transactions
                        transactionsContainer.visibility = View.GONE
                        tvToggleText.text = "İşlemleri Göster"
                        ivToggleArrow.rotation = 0f
                    }
                }
            }

            itemView.setOnClickListener {
                showCategoryDetails(category, categoryTransactions)
            }

            binding.categoryContainer.addView(itemView)
        }
        
        binding.tvMonthTotal.text = if (type == CategoryType.EXPENSE) {
            "Bu Ay Toplam Gider: ₺${String.format("%,.0f", monthTotal)}"
        } else {
            "Bu Ay Toplam Gelir: ₺${String.format("%,.0f", monthTotal)}"
        }
    }
    
    private fun showAddTransactionDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_transaction, null)
        
        val spinnerCategory = dialogView.findViewById<Spinner>(R.id.spinner_category)
        val spinnerCurrencyGoldType = dialogView.findViewById<Spinner>(R.id.spinner_currency_gold_type)
        val tvCurrencyGoldTypeLabel = dialogView.findViewById<TextView>(R.id.tv_currency_gold_type_label)
        val etAmount = dialogView.findViewById<TextInputEditText>(R.id.et_amount)
        val etAmountCurrency = dialogView.findViewById<TextInputEditText>(R.id.et_amount_currency)
        val etCurrentRate = dialogView.findViewById<TextInputEditText>(R.id.et_current_rate)
        val tvCalculatedTL = dialogView.findViewById<TextView>(R.id.tv_calculated_tl)
        val layoutAmountTL = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_amount_tl)
        val layoutCurrencyGold = dialogView.findViewById<LinearLayout>(R.id.layout_currency_gold)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.et_description)
        
        // Mevcut tab'a göre tip belirle (0 = Gider, 1 = Gelir)
        val selectedType = if (binding.tabLayout.selectedTabPosition == 0) CategoryType.EXPENSE else CategoryType.INCOME
        var categories = dataManager.getCategoriesByType(selectedType)
        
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
        
        spinnerCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedCategory = categories[position]
                val categoryName = selectedCategory.name // name zaten emoji içeriyor
                
                if (isCurrencyOrGoldCategory(categoryName)) {
                    layoutAmountTL.visibility = View.GONE
                    layoutCurrencyGold.visibility = View.VISIBLE
                    tvCurrencyGoldTypeLabel.visibility = View.VISIBLE
                    spinnerCurrencyGoldType.visibility = View.VISIBLE
                    
                    // Load current rate/price
                    if (categoryName.contains("Altın") || categoryName.contains("🪙")) {
                        // Altın tipleri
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
                        
                        // Load initial price (24 ayar)
                        val goldPrices = dataManager.getAllGoldPrices()
                        val goldPrice = goldPrices.find { it.type == GoldType.GRAM_24 }
                        val price = goldPrice?.buyPrice ?: 5400.0
                        etCurrentRate.setText(price.toString())
                        calculateTL()
                        
                        // Altın tipi değişince fiyatı güncelle
                        spinnerCurrencyGoldType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, i: Long) {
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
                                
                                val goldPrices = dataManager.getAllGoldPrices()
                                val goldPrice = goldPrices.find { it.type == goldType }
                                val price = goldPrice?.buyPrice ?: when (goldType) {
                                    GoldType.GRAM_24 -> 5400.0
                                    GoldType.GRAM_22 -> 5400.0 * 0.9167
                                    GoldType.GRAM_14 -> 5400.0 * 0.5833
                                    GoldType.QUARTER -> (5400.0 * 0.9167) * 1.65
                                    GoldType.HALF -> (5400.0 * 0.9167) * 3.30
                                    GoldType.FULL -> (5400.0 * 0.9167) * 7.20
                                    GoldType.REPUBLIC -> (5400.0 * 0.9167) * 7.50
                                    else -> 5400.0
                                }
                                etCurrentRate.setText(price.toString())
                                calculateTL()
                            }
                            override fun onNothingSelected(p: AdapterView<*>?) {}
                        }
                    } else {
                        // Döviz tipleri
                        val currencies = listOf("USD", "EUR", "GBP")
                        val currencyAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, currencies)
                        currencyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spinnerCurrencyGoldType.adapter = currencyAdapter
                        
                        // Load initial rate (USD)
                        val currencyRates = dataManager.getAllCurrencyRates()
                        val usdRate = currencyRates.find { it.code == "USD" }?.buyRate ?: 34.50
                        etCurrentRate.setText(usdRate.toString())
                        calculateTL()
                        
                        // Döviz tipi değişince kuru güncelle
                        spinnerCurrencyGoldType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, i: Long) {
                                val currency = currencies[pos]
                                val currencyRates = dataManager.getAllCurrencyRates()
                                val rate = currencyRates.find { it.code == currency }?.buyRate ?: when (currency) {
                                    "USD" -> 34.50
                                    "EUR" -> 37.80
                                    "GBP" -> 43.50
                                    else -> 34.50
                                }
                                etCurrentRate.setText(rate.toString())
                                calculateTL()
                            }
                            override fun onNothingSelected(p: AdapterView<*>?) {}
                        }
                    }
                } else {
                    layoutAmountTL.visibility = View.VISIBLE
                    layoutCurrencyGold.visibility = View.GONE
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        
        // Initial category load - remove emoji from category names
        val categoryNames = categories.map { category ->
            category.name.trim().split(" ", limit = 2).let { 
                if (it.size > 1) it[1] else category.name.trim() 
            }
        }
        spinnerCategory.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categoryNames)
        
        val dialogTitle = if (selectedType == CategoryType.EXPENSE) "Gider Ekle" else "Gelir Ekle"
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(dialogTitle)
            .setView(dialogView)
            .setCancelable(false)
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
                val categoryName = selectedCategory.name // name zaten emoji içeriyor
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
                    
                    amountCurrency * rate // TL karşılığı
                } else {
                    val amountTL = etAmount.text.toString().toDoubleOrNull()
                    
                    if (amountTL == null || amountTL <= 0) {
                        Toast.makeText(requireContext(), "Geçerli bir tutar girin", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    
                    amountTL
                }
                
                val transaction = Transaction(
                    id = UUID.randomUUID().toString(),
                    categoryId = selectedCategory.id,
                    amount = amount,
                    description = description,
                    date = System.currentTimeMillis(),
                    type = selectedType
                )
                
                dataManager.saveTransaction(transaction)
                
                // Update budget if expense
                if (selectedType == CategoryType.EXPENSE) {
                    val calendar = Calendar.getInstance()
                    dataManager.updateBudgetSpent(
                        selectedCategory.id,
                        calendar.get(Calendar.MONTH) + 1,
                        calendar.get(Calendar.YEAR)
                    )
                }
                
                Toast.makeText(requireContext(), "İşlem kaydedildi", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                loadCategories(selectedType)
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
    
    private fun showCategoryDetails(category: Category, transactions: List<Transaction>) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_category_details, null)
        
        val tvCategoryName = dialogView.findViewById<TextView>(R.id.tv_category_name)
        val tvTotal = dialogView.findViewById<TextView>(R.id.tv_total)
        val transactionContainer = dialogView.findViewById<LinearLayout>(R.id.transaction_container)
        
        // Remove emoji from category name to avoid duplicate
        val categoryNameWithoutEmoji = category.name.trim().split(" ", limit = 2).let { 
            if (it.size > 1) it[1] else category.name.trim() 
        }
        tvCategoryName.text = category.icon + " " + categoryNameWithoutEmoji
        val total = transactions.sumOf { it.amount }
        tvTotal.text = "Toplam: ₺${String.format("%,.0f", total)}"
        
        transactions.sortedByDescending { it.date }.forEach { transaction ->
            val itemView = layoutInflater.inflate(R.layout.item_category_transaction, transactionContainer, false)
            
            val tvDesc = itemView.findViewById<TextView>(R.id.tv_description)
            val tvDate = itemView.findViewById<TextView>(R.id.tv_date)
            val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
            
            tvDesc.text = transaction.description
            tvAmount.text = "₺${String.format("%,.0f", transaction.amount)}"
            
            val dateFormat = java.text.SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
            tvDate.text = dateFormat.format(Date(transaction.date))
            
            itemView.setOnLongClickListener {
                showDeleteTransactionDialog(transaction, category.type)
                true
            }
            
            transactionContainer.addView(itemView)
        }
        
        AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Kapat", null)
            .show()
    }
    
    private fun showDeleteTransactionDialog(transaction: Transaction, type: CategoryType) {
        AlertDialog.Builder(requireContext())
            .setTitle("İşlemi Sil")
            .setMessage("Bu işlemi silmek istediğinizden emin misiniz?")
            .setPositiveButton("Sil") { _, _ ->
                dataManager.deleteTransaction(transaction.id)
                Toast.makeText(requireContext(), "İşlem silindi", Toast.LENGTH_SHORT).show()
                loadCategories(type)
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

