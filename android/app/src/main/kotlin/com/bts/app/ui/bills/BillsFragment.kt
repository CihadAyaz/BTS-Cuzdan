package com.bts.app.ui.bills

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.bts.app.data.*
import com.bts.app.databinding.FragmentBillsBinding
import com.bts.app.notification.NotificationHelper
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.*

class BillsFragment : Fragment() {

    private var _binding: FragmentBillsBinding? = null
    private val binding get() = _binding!!

    private lateinit var dataManager: DataManager
    private lateinit var notificationHelper: NotificationHelper

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBillsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dataManager = DataManager(requireContext())
        notificationHelper = NotificationHelper(requireContext())

        binding.fabAddBill.setOnClickListener {
            showAddBillDialog()
        }

        loadBills()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    override fun onResume() {
        super.onResume()
        loadBills()
    }
    
    private fun loadBills() {
        binding.billsContainer.removeAllViews()

        val bills = dataManager.getActiveBillReminders()
            .sortedBy { it.nextDueDate }

        if (bills.isEmpty()) {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.billsContainer.visibility = View.GONE
        } else {
            binding.tvEmptyState.visibility = View.GONE
            binding.billsContainer.visibility = View.VISIBLE

            bills.forEach { bill ->
                val itemView = createBillItemView(bill)
                binding.billsContainer.addView(itemView)
            }
        }
    }
    
    private fun createBillItemView(bill: BillReminder): View {
        val itemView = layoutInflater.inflate(R.layout.item_bill, binding.billsContainer, false)
        
        val tvName = itemView.findViewById<TextView>(R.id.tv_bill_name)
        val tvAmount = itemView.findViewById<TextView>(R.id.tv_bill_amount)
        val tvDueDate = itemView.findViewById<TextView>(R.id.tv_bill_due_date)
        val tvStatus = itemView.findViewById<TextView>(R.id.tv_bill_status)
        val btnMarkPaid = itemView.findViewById<Button>(R.id.btn_mark_paid)
        val btnEdit = itemView.findViewById<Button>(R.id.btn_edit_bill)
        val btnDelete = itemView.findViewById<Button>(R.id.btn_delete_bill)
        
        tvName.text = bill.name
        tvAmount.text = "₺${String.format("%,.0f", bill.amount)}"
        
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        tvDueDate.text = "Vade: ${dateFormat.format(Date(bill.nextDueDate))}"
        
        val now = System.currentTimeMillis()
        val daysUntilDue = ((bill.nextDueDate - now) / (24 * 60 * 60 * 1000)).toInt()
        
        if (bill.isPaid) {
            tvStatus.text = "Ödendi"
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
            tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_success)
            btnMarkPaid.visibility = View.GONE
        } else if (daysUntilDue < 0) {
            tvStatus.text = "Gecikmiş"
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
            tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_error)
            btnMarkPaid.visibility = View.VISIBLE
        } else if (daysUntilDue <= bill.reminderDaysBefore) {
            tvStatus.text = "Yakında ($daysUntilDue gün)"
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
            tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_warning)
            btnMarkPaid.visibility = View.VISIBLE
        } else {
            tvStatus.text = "Bekliyor"
            tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            tvStatus.background = ContextCompat.getDrawable(requireContext(), R.drawable.rounded_card)
            btnMarkPaid.visibility = View.VISIBLE
        }
        
        btnMarkPaid.setOnClickListener {
            dataManager.markBillPaid(bill.id)
            Toast.makeText(requireContext(), "Fatura ödendi olarak işaretlendi", Toast.LENGTH_SHORT).show()
            loadBills()
        }
        
        btnEdit.setOnClickListener {
            showEditBillDialog(bill)
        }
        
        btnDelete.setOnClickListener {
            showDeleteBillDialog(bill)
        }
        
        return itemView
    }
    
    private fun showAddBillDialog() {
        showBillDialog(null)
    }
    
    private fun showEditBillDialog(bill: BillReminder) {
        showBillDialog(bill)
    }
    
    private fun showBillDialog(existing: BillReminder?) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_bill, null)

        val spinnerBillType = dialogView.findViewById<Spinner>(R.id.spinner_bill_type)
        val etName = dialogView.findViewById<TextInputEditText>(R.id.et_bill_name)
        val etAmount = dialogView.findViewById<TextInputEditText>(R.id.et_bill_amount)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.et_bill_description)
        val btnSelectDueDate = dialogView.findViewById<LinearLayout>(R.id.btn_select_due_date)
        val tvSelectedDueDate = dialogView.findViewById<TextView>(R.id.tv_selected_due_date)
        val etReminderDays = dialogView.findViewById<TextInputEditText>(R.id.et_reminder_days)

        var selectedDueDate: Long? = null

        // Fatura tipleri
        val billTypes = listOf(
            "💡 Elektrik",
            "💧 Su",
            "🔥 Doğalgaz",
            "🌐 İnternet",
            "📞 Telefon",
            "📱 Cep Telefonu",
            "🏠 Kira",
            "🏢 Aidat",
            "🛡️ Sigorta",
            "🎬 Abonelik (Netflix, Spotify...)",
            "📝 Diğer"
        )

        val billTypeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, billTypes).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerBillType.adapter = billTypeAdapter

        // Tarih seçici
        btnSelectDueDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            if (selectedDueDate != null) {
                calendar.timeInMillis = selectedDueDate!!
            }

            DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val selected = Calendar.getInstance()
                    selected.set(year, month, dayOfMonth)
                    selectedDueDate = selected.timeInMillis

                    val dateFormat = SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr", "TR"))
                    tvSelectedDueDate.text = dateFormat.format(selected.time)
                    tvSelectedDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        if (existing != null) {
            val typeIndex = when (existing.billType ?: BillType.OTHER) {
                BillType.ELECTRICITY -> 0
                BillType.WATER -> 1
                BillType.NATURAL_GAS -> 2
                BillType.INTERNET -> 3
                BillType.PHONE -> 4
                BillType.MOBILE -> 5
                BillType.RENT -> 6
                BillType.BUILDING_FEE -> 7
                BillType.INSURANCE -> 8
                BillType.SUBSCRIPTION -> 9
                BillType.OTHER -> 10
            }
            spinnerBillType.setSelection(typeIndex)
            etName.setText(existing.name)
            etAmount.setText(existing.amount.toString())
            etDescription.setText(existing.description)
            etReminderDays.setText(existing.reminderDaysBefore.toString())

            // Mevcut fatura için vade tarihini göster
            val dueDateCal = Calendar.getInstance()
            dueDateCal.timeInMillis = existing.nextDueDate
            selectedDueDate = existing.nextDueDate
            val dateFormat = SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr", "TR"))
            tvSelectedDueDate.text = dateFormat.format(dueDateCal.time)
            tvSelectedDueDate.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
        } else {
            etReminderDays.setText("3")
        }
        
        val btnSave = dialogView.findViewById<Button>(R.id.btn_save)
        val btnCancel = dialogView.findViewById<Button>(R.id.btn_cancel)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnSave.setOnClickListener {
                val selectedBillType = when (spinnerBillType.selectedItemPosition) {
                    0 -> BillType.ELECTRICITY
                    1 -> BillType.WATER
                    2 -> BillType.NATURAL_GAS
                    3 -> BillType.INTERNET
                    4 -> BillType.PHONE
                    5 -> BillType.MOBILE
                    6 -> BillType.RENT
                    7 -> BillType.BUILDING_FEE
                    8 -> BillType.INSURANCE
                    9 -> BillType.SUBSCRIPTION
                    else -> BillType.OTHER
                }

                val name = etName.text.toString()
                val amount = etAmount.text.toString().toDoubleOrNull()
                val description = etDescription.text.toString()
                val reminderDays = etReminderDays.text.toString().toIntOrNull() ?: 3

                if (name.isBlank()) {
                    Toast.makeText(requireContext(), "Fatura adı girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (amount == null || amount <= 0) {
                    Toast.makeText(requireContext(), "Geçerli bir tutar girin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (selectedDueDate == null) {
                    Toast.makeText(requireContext(), "Vade tarihini seçin", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                // Seçilen tarihten ay bilgilerini al
                val dueDateCal = Calendar.getInstance()
                dueDateCal.timeInMillis = selectedDueDate!!
                val dueDay = dueDateCal.get(Calendar.DAY_OF_MONTH)
                val currentMonth = dueDateCal.get(Calendar.MONTH) + 1
                val currentYear = dueDateCal.get(Calendar.YEAR)

                val bill = (existing ?: BillReminder(
                    id = UUID.randomUUID().toString(),
                    name = "",
                    billType = BillType.OTHER,
                    amount = 0.0,
                    dueDay = 1,
                    nextDueDate = 0
                )).copy(
                    name = name,
                    billType = selectedBillType,
                    amount = amount,
                    description = description,
                    dueDay = dueDay,
                    reminderDaysBefore = reminderDays,
                    nextDueDate = selectedDueDate!!,
                    currentMonth = currentMonth,
                    currentYear = currentYear,
                    isPaid = false
                )

                dataManager.saveBillReminder(bill)
                notificationHelper.scheduleBillNotification(bill)
                Toast.makeText(requireContext(), "Fatura kaydedildi", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                loadBills()
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
    
    private fun showDeleteBillDialog(bill: BillReminder) {
        AlertDialog.Builder(requireContext())
            .setTitle("Silme Onayı")
            .setMessage("${bill.name} faturasını silmek istediğinizden emin misiniz?")
            .setPositiveButton("Sil") { _, _ ->
                notificationHelper.cancelBillNotification(bill.id)
                dataManager.deleteBillReminder(bill.id)
                Toast.makeText(requireContext(), "Fatura silindi", Toast.LENGTH_SHORT).show()
                loadBills()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}

