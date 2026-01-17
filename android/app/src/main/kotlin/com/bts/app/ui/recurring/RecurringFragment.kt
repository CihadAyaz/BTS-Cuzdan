package com.bts.app.ui.recurring

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.bts.app.data.*
import com.bts.app.utils.ValidationUtils
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.*

class RecurringFragment : Fragment() {

    private lateinit var dataManager: DataManager
    private lateinit var recurringContainer: LinearLayout
    private lateinit var tvEmptyState: TextView
    private lateinit var fabAdd: FloatingActionButton

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_recurring, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        dataManager = DataManager(requireContext())
        
        recurringContainer = view.findViewById(R.id.recurring_container)
        tvEmptyState = view.findViewById(R.id.tv_empty_state)
        fabAdd = view.findViewById(R.id.fab_add_recurring)
        
        fabAdd.setOnClickListener {
            showAddRecurringDialog()
        }
        
        loadRecurringTransactions()
    }
    
    override fun onResume() {
        super.onResume()
        loadRecurringTransactions()
    }
    
    private fun loadRecurringTransactions() {
        recurringContainer.removeAllViews()
        
        val recurrings = dataManager.getActiveRecurringTransactions()
            .sortedBy { it.nextExecution }
        
        if (recurrings.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            recurringContainer.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            recurringContainer.visibility = View.VISIBLE
            
            recurrings.forEach { recurring ->
                val itemView = createRecurringItemView(recurring)
                recurringContainer.addView(itemView)
            }
        }
    }
    
    private fun createRecurringItemView(recurring: RecurringTransaction): View {
        val itemView = layoutInflater.inflate(R.layout.item_recurring, recurringContainer, false)
        
        val tvName = itemView.findViewById<TextView>(R.id.tv_recurring_name)
        val tvAmount = itemView.findViewById<TextView>(R.id.tv_recurring_amount)
        val tvFrequency = itemView.findViewById<TextView>(R.id.tv_recurring_frequency)
        val tvNextExecution = itemView.findViewById<TextView>(R.id.tv_next_execution)
        val tvType = itemView.findViewById<TextView>(R.id.tv_recurring_type)
        val btnEdit = itemView.findViewById<Button>(R.id.btn_edit_recurring)
        val btnDelete = itemView.findViewById<Button>(R.id.btn_delete_recurring)
        val btnToggle = itemView.findViewById<Button>(R.id.btn_toggle_recurring)
        
        tvName.text = recurring.name
        tvAmount.text = "₺${String.format("%,.0f", recurring.amount)}"
        
        val frequencyText = when (recurring.frequency) {
            RecurringFrequency.DAILY -> "Günlük"
            RecurringFrequency.WEEKLY -> "Haftalık"
            RecurringFrequency.MONTHLY -> "Aylık"
            RecurringFrequency.YEARLY -> "Yıllık"
        }
        tvFrequency.text = frequencyText
        
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        tvNextExecution.text = "Sonraki: ${dateFormat.format(Date(recurring.nextExecution))}"
        
        tvType.text = if (recurring.type == RecurringType.INCOME) "Gelir" else "Gider"
        tvType.setTextColor(
            if (recurring.type == RecurringType.INCOME)
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.success)
            else
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.error)
        )
        
        btnToggle.text = if (recurring.isActive) "Duraklat" else "Aktif Et"
        
        btnEdit.setOnClickListener {
            showEditRecurringDialog(recurring)
        }
        
        btnDelete.setOnClickListener {
            showDeleteRecurringDialog(recurring)
        }
        
        btnToggle.setOnClickListener {
            val updated = recurring.copy(isActive = !recurring.isActive)
            dataManager.saveRecurringTransaction(updated)
            loadRecurringTransactions()
        }
        
        return itemView
    }
    
    private fun showAddRecurringDialog() {
        showRecurringDialog(null)
    }
    
    private fun showEditRecurringDialog(recurring: RecurringTransaction) {
        showRecurringDialog(recurring)
    }
    
    private fun showRecurringDialog(existing: RecurringTransaction?) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_recurring, null)
        
        val etName = dialogView.findViewById<TextInputEditText>(R.id.et_recurring_name)
        val etAmount = dialogView.findViewById<TextInputEditText>(R.id.et_recurring_amount)
        val spinnerType = dialogView.findViewById<Spinner>(R.id.spinner_recurring_type)
        val spinnerFrequency = dialogView.findViewById<Spinner>(R.id.spinner_recurring_frequency)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.et_recurring_description)
        val layoutDayOfMonth = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_day_of_month)
        val etDayOfMonth = dialogView.findViewById<TextInputEditText>(R.id.et_day_of_month)
        
        val types = listOf("Gelir", "Gider")
        spinnerType.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, types).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        
        val frequencies = listOf("Günlük", "Haftalık", "Aylık", "Yıllık")
        spinnerFrequency.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, frequencies).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        
        // Show/hide day of month based on frequency
        layoutDayOfMonth.visibility = View.GONE
        spinnerFrequency.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                layoutDayOfMonth.visibility = if (position == 2) View.VISIBLE else View.GONE // 2 = Aylık
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        
        if (existing != null) {
            etName.setText(existing.name)
            etAmount.setText(existing.amount.toString())
            spinnerType.setSelection(if (existing.type == RecurringType.INCOME) 0 else 1)
            spinnerFrequency.setSelection(when (existing.frequency) {
                RecurringFrequency.DAILY -> 0
                RecurringFrequency.WEEKLY -> 1
                RecurringFrequency.MONTHLY -> 2
                RecurringFrequency.YEARLY -> 3
            })
            etDescription.setText(existing.description)
            etDayOfMonth.setText(existing.dayOfMonth?.toString() ?: "")
        }
        
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(if (existing != null) "Tekrarlayan İşlemi Düzenle" else "Tekrarlayan İşlem Ekle")
            .setView(dialogView)
            .setPositiveButton("Kaydet", null)
            .setNegativeButton("İptal", null)
            .setCancelable(false)
            .create()
        
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = etName.text.toString().trim()
                val amount = etAmount.text.toString().toDoubleOrNull()
                val description = etDescription.text.toString().trim()
                
                if (name.isBlank()) {
                    Toast.makeText(requireContext(), "İsim girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                
                if (amount == null || amount <= 0) {
                    Toast.makeText(requireContext(), "Geçerli bir tutar girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                
                val type = if (spinnerType.selectedItemPosition == 0) RecurringType.INCOME else RecurringType.EXPENSE
                val frequency = when (spinnerFrequency.selectedItemPosition) {
                    0 -> RecurringFrequency.DAILY
                    1 -> RecurringFrequency.WEEKLY
                    2 -> RecurringFrequency.MONTHLY
                    3 -> RecurringFrequency.YEARLY
                    else -> RecurringFrequency.MONTHLY
                }
                
                val dayOfMonth = if (frequency == RecurringFrequency.MONTHLY) {
                    etDayOfMonth.text.toString().toIntOrNull()?.takeIf { it in 1..31 } ?: Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                } else null
                
                // Calculate start date (today) and next execution
                val calendar = Calendar.getInstance()
                val startDate = existing?.startDate ?: calendar.timeInMillis
                
                // nextExecution: bu ayki ödeme günü (geçmişte veya gelecekte olabilir)
                // Aylık işlemler için: bu ayın belirtilen günü
                val nextExecution = when (frequency) {
                    RecurringFrequency.DAILY -> {
                        // Yarın
                        calendar.add(Calendar.DAY_OF_MONTH, 1)
                        calendar.timeInMillis
                    }
                    RecurringFrequency.WEEKLY -> {
                        // Gelecek hafta
                        calendar.add(Calendar.WEEK_OF_YEAR, 1)
                        calendar.timeInMillis
                    }
                    RecurringFrequency.MONTHLY -> {
                        // Bu ayın belirtilen günü (ayın 25'i gibi)
                        val today = calendar.get(Calendar.DAY_OF_MONTH)
                        dayOfMonth?.let { day ->
                            calendar.set(Calendar.DAY_OF_MONTH, day)
                            // Eğer gün zaten geçtiyse, bu ay hala gösterilsin (ödenmemişse)
                        }
                        calendar.timeInMillis
                    }
                    RecurringFrequency.YEARLY -> {
                        calendar.add(Calendar.YEAR, 1)
                        calendar.timeInMillis
                    }
                }
                
                val recurring = (existing ?: RecurringTransaction(
                    id = UUID.randomUUID().toString(),
                    name = "",
                    amount = 0.0,
                    type = RecurringType.INCOME,
                    frequency = RecurringFrequency.MONTHLY,
                    startDate = 0,
                    nextExecution = 0
                )).copy(
                    name = name,
                    amount = amount,
                    type = type,
                    frequency = frequency,
                    startDate = startDate,
                    endDate = null, // Süresiz
                    dayOfMonth = dayOfMonth,
                    description = description,
                    nextExecution = nextExecution
                )
                
                dataManager.saveRecurringTransaction(recurring)
                Toast.makeText(requireContext(), "Tekrarlayan işlem kaydedildi", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                loadRecurringTransactions()
            }
        }
        
        dialog.show()
    }
    
    private fun showDeleteRecurringDialog(recurring: RecurringTransaction) {
        AlertDialog.Builder(requireContext())
            .setTitle("Silme Onayı")
            .setMessage("${recurring.name} tekrarlayan işlemini silmek istediğinizden emin misiniz?")
            .setPositiveButton("Sil") { _, _ ->
                dataManager.deleteRecurringTransaction(recurring.id)
                Toast.makeText(requireContext(), "Tekrarlayan işlem silindi", Toast.LENGTH_SHORT).show()
                loadRecurringTransactions()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}

