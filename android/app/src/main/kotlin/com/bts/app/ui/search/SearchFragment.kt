package com.bts.app.ui.search

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.bts.app.data.*
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.*

class SearchFragment : Fragment() {

    private lateinit var dataManager: DataManager
    private lateinit var etSearch: TextInputEditText
    private lateinit var spinnerType: Spinner
    private lateinit var spinnerCategory: Spinner
    private lateinit var btnSelectDateRange: Button
    private lateinit var btnSelectAmountRange: Button
    private lateinit var resultsContainer: LinearLayout
    private lateinit var tvEmptyState: TextView
    
    private var startDate: Long? = null
    private var endDate: Long? = null
    private var minAmount: Double? = null
    private var maxAmount: Double? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_search, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        dataManager = DataManager(requireContext())
        
        etSearch = view.findViewById(R.id.et_search)
        spinnerType = view.findViewById(R.id.spinner_type)
        spinnerCategory = view.findViewById(R.id.spinner_category)
        btnSelectDateRange = view.findViewById(R.id.btn_select_date_range)
        btnSelectAmountRange = view.findViewById(R.id.btn_select_amount_range)
        resultsContainer = view.findViewById(R.id.results_container)
        tvEmptyState = view.findViewById(R.id.tv_empty_state)
        
        setupSpinners()
        setupListeners()
        performSearch()
    }
    
    private fun setupSpinners() {
        val types = listOf("Tümü", "Gelir", "Gider")
        spinnerType.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, types)
        spinnerType.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, types).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        
        val allCategories = dataManager.getAllCategories()
        val categoryNames = listOf("Tümü") + allCategories.map { 
            it.name.trim().split(" ", limit = 2).let { 
                if (it.size > 1) it[1] else it[0] 
            }
        }
        spinnerCategory.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categoryNames)
        spinnerCategory.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categoryNames).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
    }
    
    private fun setupListeners() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { performSearch() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        
        spinnerType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                performSearch()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        
        spinnerCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                performSearch()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        
        btnSelectDateRange.setOnClickListener {
            showDateRangeDialog()
        }
        
        btnSelectAmountRange.setOnClickListener {
            showAmountRangeDialog()
        }
    }
    
    private fun performSearch() {
        resultsContainer.removeAllViews()
        
        val query = etSearch.text.toString()
        val typeIndex = spinnerType.selectedItemPosition
        val categoryIndex = spinnerCategory.selectedItemPosition
        
        val type = when (typeIndex) {
            1 -> CategoryType.INCOME
            2 -> CategoryType.EXPENSE
            else -> null
        }
        
        var results = dataManager.getAllTransactions().toMutableList()
        
        // Search by query
        if (query.isNotBlank()) {
            results = dataManager.searchTransactions(query, type).toMutableList()
        } else if (type != null) {
            results = results.filter { it.type == type }.toMutableList()
        }
        
        // Filter by category
        if (categoryIndex > 0) {
            val allCategories = dataManager.getAllCategories()
            val selectedCategory = allCategories[categoryIndex - 1]
            results = results.filter { it.categoryId == selectedCategory.id }.toMutableList()
        }
        
        // Filter by date range
        if (startDate != null && endDate != null) {
            results = results.filter { 
                it.date >= startDate!! && it.date <= endDate!! 
            }.toMutableList()
        }
        
        // Filter by amount range
        if (minAmount != null && maxAmount != null) {
            results = results.filter { 
                it.amount >= minAmount!! && it.amount <= maxAmount!! 
            }.toMutableList()
        }
        
        // Sort by date (newest first)
        results = results.sortedByDescending { it.date }.toMutableList()
        
        if (results.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            resultsContainer.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            resultsContainer.visibility = View.VISIBLE
            
            results.forEach { transaction ->
                val itemView = createTransactionItemView(transaction)
                resultsContainer.addView(itemView)
            }
        }
    }
    
    private fun createTransactionItemView(transaction: Transaction): View {
        val itemView = layoutInflater.inflate(android.R.layout.simple_list_item_2, resultsContainer, false)
        
        val text1 = itemView.findViewById<TextView>(android.R.id.text1)
        val text2 = itemView.findViewById<TextView>(android.R.id.text2)
        
        val category = dataManager.getAllCategories().find { it.id == transaction.categoryId }
        val categoryName = category?.name?.trim()?.split(" ", limit = 2)?.let { 
            if (it.size > 1) it[1] else it[0] 
        } ?: "Kategori"
        
        text1.text = "$categoryName - ${transaction.description}"
        text1.textSize = 16f
        
        val dateFormat = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("tr", "TR"))
        val amountText = "₺${String.format("%,.0f", transaction.amount)}"
        val typeText = if (transaction.type == CategoryType.INCOME) "Gelir" else "Gider"
        text2.text = "$amountText • $typeText • ${dateFormat.format(Date(transaction.date))}"
        text2.textSize = 12f
        text2.setTextColor(
            if (transaction.type == CategoryType.INCOME)
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.success)
            else
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.error)
        )
        
        return itemView
    }
    
    private fun showDateRangeDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_date_range, null)
        val btnStartDate = dialogView.findViewById<Button>(R.id.btn_start_date)
        val btnEndDate = dialogView.findViewById<Button>(R.id.btn_end_date)
        
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        
        startDate?.let {
            btnStartDate.text = "Başlangıç: ${dateFormat.format(Date(it))}"
        } ?: run {
            btnStartDate.text = "Başlangıç Tarihi Seç"
        }
        
        endDate?.let {
            btnEndDate.text = "Bitiş: ${dateFormat.format(Date(it))}"
        } ?: run {
            btnEndDate.text = "Bitiş Tarihi Seç"
        }
        
        btnStartDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            startDate?.let { calendar.timeInMillis = it }
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    startDate = calendar.timeInMillis
                    btnStartDate.text = "Başlangıç: ${dateFormat.format(calendar.time)}"
                    performSearch()
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
        
        btnEndDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            endDate?.let { calendar.timeInMillis = it }
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    endDate = calendar.timeInMillis
                    btnEndDate.text = "Bitiş: ${dateFormat.format(calendar.time)}"
                    performSearch()
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("Tarih Aralığı")
            .setView(dialogView)
            .setPositiveButton("Tamam", null)
            .setNeutralButton("Temizle") { _, _ ->
                startDate = null
                endDate = null
                btnSelectDateRange.text = "Tarih Aralığı Seç"
                performSearch()
            }
            .show()
    }
    
    private fun showAmountRangeDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_amount_range, null)
        val etMinAmount = dialogView.findViewById<TextInputEditText>(R.id.et_min_amount)
        val etMaxAmount = dialogView.findViewById<TextInputEditText>(R.id.et_max_amount)
        
        minAmount?.let { etMinAmount.setText(it.toString()) }
        maxAmount?.let { etMaxAmount.setText(it.toString()) }
        
        AlertDialog.Builder(requireContext())
            .setTitle("Tutar Aralığı")
            .setView(dialogView)
            .setPositiveButton("Uygula") { _, _ ->
                minAmount = etMinAmount.text.toString().toDoubleOrNull()
                maxAmount = etMaxAmount.text.toString().toDoubleOrNull()
                
                if (minAmount != null || maxAmount != null) {
                    val min = minAmount ?: 0.0
                    val max = maxAmount ?: Double.MAX_VALUE
                    btnSelectAmountRange.text = "Tutar: ₺${String.format("%,.0f", min)} - ₺${String.format("%,.0f", max)}"
                } else {
                    btnSelectAmountRange.text = "Tutar Aralığı Seç"
                }
                performSearch()
            }
            .setNeutralButton("Temizle") { _, _ ->
                minAmount = null
                maxAmount = null
                btnSelectAmountRange.text = "Tutar Aralığı Seç"
                performSearch()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}

