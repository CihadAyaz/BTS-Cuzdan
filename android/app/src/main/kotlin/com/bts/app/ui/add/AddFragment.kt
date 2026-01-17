package com.bts.app.ui.add

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.bts.app.R
import com.bts.app.data.*
import com.bts.app.databinding.FragmentAddBinding
import com.bts.app.notification.NotificationHelper
import com.bts.app.utils.ValidationUtils
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.*

class AddFragment : Fragment() {

    private var _binding: FragmentAddBinding? = null
    private val binding get() = _binding!!

    private lateinit var dataManager: DataManager
    
    private var statementDay = 0
    private var statementMonth = 0
    private var statementYear = 0
    
    private var dueDay = 0
    private var dueMonth = 0
    private var dueYear = 0
    
    private var paymentDay = 0
    private var paymentMonth = 0
    private var paymentYear = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dataManager = DataManager(requireContext())

        binding.cardAddIncome.setOnClickListener {
            showAddIncomeDialog()
        }

        binding.cardAddCreditCard.setOnClickListener {
            showAddCreditCardDialog()
        }

        binding.cardAddDebt.setOnClickListener {
            showAddDebtDialog()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun showAddIncomeDialog() {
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
                        
                        // Auto-load current rate
                        loadCurrencyRate("USD", etCurrentRate, etAmountCurrency, tvCalculatedTL)
                        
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
                            "Cumhuriyet Altını",
                            "Gümüş (Gram)"
                        )
                        val goldAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, goldTypes)
                        goldAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spinnerCurrencyOrGold.adapter = goldAdapter
                        
                        // Auto-load current gold price
                        loadGoldPrice(GoldType.GRAM_24, etCurrentRate, etAmountCurrency, tvCalculatedTL)
                        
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
                                    7 -> GoldType.SILVER_GRAM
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
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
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
                    7 -> GoldType.SILVER_GRAM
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
            
            val income = Income(
                id = UUID.randomUUID().toString(),
                amount = actualAmount,
                description = description,
                type = incomeType,
                month = calendar.get(Calendar.MONTH) + 1,
                year = calendar.get(Calendar.YEAR),
                currencyCode = currencyCode,
                currencyAmount = currencyAmount,
                currencyRate = currencyRate,
                goldType = goldType,
                goldAmount = goldAmount,
                goldRate = goldRate,
                isReceived = (incomeType == IncomeType.SALARY) // Maaş direkt onaylı, diğerleri bekliyor
            )
            
            dataManager.saveIncome(income)
            Toast.makeText(requireContext(), "Gelir eklendi", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            findNavController().navigate(R.id.navigation_home)
        }
        
        dialog.show()
    }

    private fun showAddCreditCardDialog() {
        // Reset dates
        statementDay = 0
        dueDay = 0
        
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_credit_card, null)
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
        
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        
        btnSelectStatementDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    statementDay = day
                    statementMonth = month + 1
                    statementYear = year
                    calendar.set(year, month, day)
                    btnSelectStatementDate.text = "📅 Kesim: ${dateFormat.format(calendar.time)}"
                    
                    // Otomatik olarak son ödeme tarihini 10 gün sonraya ayarla
                    if (dueDay == 0) {
                        val dueCalendar = calendar.clone() as Calendar
                        dueCalendar.add(Calendar.DAY_OF_MONTH, 10)
                        dueDay = dueCalendar.get(Calendar.DAY_OF_MONTH)
                        dueMonth = dueCalendar.get(Calendar.MONTH) + 1
                        dueYear = dueCalendar.get(Calendar.YEAR)
                        btnSelectDueDate.text = "📅 Son Ödeme: ${dateFormat.format(dueCalendar.time)}"
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
        
        btnSelectDueDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    dueDay = day
                    dueMonth = month + 1
                    dueYear = year
                    calendar.set(year, month, day)
                    btnSelectDueDate.text = "📅 Son Ödeme: ${dateFormat.format(calendar.time)}"
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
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
            // Validation
            val nameValidation = ValidationUtils.validateTextField(etCardName, "Kart adı", maxLength = 50)
            val amountValidation = ValidationUtils.validateAmount(etTotalDebt, "Borç tutarı")
            val installmentsValidation = ValidationUtils.validateInstallments(etInstallments)

            if (!ValidationUtils.validateMultiple(requireContext(), nameValidation, amountValidation, installmentsValidation)) {
                return@setOnClickListener
            }

            if (statementDay == 0) {
                ValidationUtils.showError(requireContext(), "Hesap kesim tarihini seçin")
                return@setOnClickListener
            }

            if (dueDay == 0) {
                ValidationUtils.showError(requireContext(), "Son ödeme tarihini seçin")
                return@setOnClickListener
            }

            // Validated değerleri al
            val cardName = nameValidation.value as String
            val bank = spinnerBank.selectedItem.toString()
            val totalDebt = amountValidation.value as Double
            val installments = installmentsValidation.value as Int
            
            // 1 = peşin, 2+ = taksitli
            val monthlyPayment = if (installments > 1) totalDebt / installments else totalDebt
            
            val card = CreditCard(
                id = UUID.randomUUID().toString(),
                name = cardName,
                bank = bank,
                monthlyPayment = monthlyPayment,
                totalDebt = totalDebt,
                installments = installments,
                remainingInstallments = installments,
                statementDay = statementDay,
                dueDay = dueDay,
                statementMonth = statementMonth,
                statementYear = statementYear
            )
            
            dataManager.saveCreditCard(card)
            
            // Schedule notifications
            val notificationHelper = NotificationHelper(requireContext())
            notificationHelper.scheduleCardNotifications(card)
            
            Toast.makeText(requireContext(), "Kredi kartı eklendi (Bildirimler ayarlandı)", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            findNavController().navigate(R.id.navigation_home)
        }
        
        dialog.show()
    }

    private fun showAddDebtDialog() {
        // Reset date
        paymentDay = 0
        
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_debt, null)
        val etDebtName = dialogView.findViewById<TextInputEditText>(R.id.et_debt_name)
        val spinnerDebtType = dialogView.findViewById<Spinner>(R.id.spinner_debt_type)
        val tvCurrencyGoldLabel = dialogView.findViewById<TextView>(R.id.tv_currency_gold_label)
        val spinnerCurrencyOrGold = dialogView.findViewById<Spinner>(R.id.spinner_currency_or_gold)
        val layoutAmount = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_amount)
        val etAmount = dialogView.findViewById<TextInputEditText>(R.id.et_amount)
        val layoutCurrentRate = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layout_current_rate)
        val etCurrentRate = dialogView.findViewById<TextInputEditText>(R.id.et_current_rate)
        val tvCalculatedTL = dialogView.findViewById<TextView>(R.id.tv_calculated_tl)
        val etTotalDebt = dialogView.findViewById<TextInputEditText>(R.id.et_total_debt)
        val etInstallments = dialogView.findViewById<TextInputEditText>(R.id.et_installments)
        val btnSelectPaymentDate = dialogView.findViewById<Button>(R.id.btn_select_payment_date)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.et_description)
        
        // Setup debt type spinner
        val debtTypes = listOf("Şahıs", "Kurum", "Döviz Borcu", "Altın Borcu")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, debtTypes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerDebtType.adapter = adapter
        
        // Handle debt type selection
        spinnerDebtType.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                when (position) {
                    2 -> { // Döviz Borcu
                        tvCurrencyGoldLabel.visibility = View.VISIBLE
                        spinnerCurrencyOrGold.visibility = View.VISIBLE
                        layoutAmount.visibility = View.VISIBLE
                        layoutCurrentRate.visibility = View.VISIBLE
                        tvCalculatedTL.visibility = View.VISIBLE
                        etTotalDebt.visibility = View.GONE
                        
                        // Load currency types
                        val currencies = listOf("USD", "EUR", "GBP")
                        val currencyAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, currencies)
                        currencyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spinnerCurrencyOrGold.adapter = currencyAdapter
                        
                        // Auto-load current rate
                        loadCurrencyRate("USD", etCurrentRate, etAmount, tvCalculatedTL)
                        
                        spinnerCurrencyOrGold.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, pos: Int, i: Long) {
                                val currency = currencies[pos]
                                loadCurrencyRate(currency, etCurrentRate, etAmount, tvCalculatedTL)
                            }
                            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
                        }
                    }
                    3 -> { // Altın Borcu
                        tvCurrencyGoldLabel.visibility = View.VISIBLE
                        spinnerCurrencyOrGold.visibility = View.VISIBLE
                        layoutAmount.visibility = View.VISIBLE
                        layoutCurrentRate.visibility = View.VISIBLE
                        tvCalculatedTL.visibility = View.VISIBLE
                        etTotalDebt.visibility = View.GONE
                        
                          // Load gold types (API names)
                          val goldTypes = listOf(
                              "Gram Has Altın (24 Ayar)",
                              "22 Ayar Bilezik",
                              "14 Ayar Altın",
                              "Çeyrek Altın",
                              "Yarım Altın",
                              "Tam Altın",
                              "Cumhuriyet Altını",
                              "Gümüş (Gram)"
                          )
                        val goldAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, goldTypes)
                        goldAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spinnerCurrencyOrGold.adapter = goldAdapter
                        
                        // Auto-load current gold price
                        loadGoldPrice(GoldType.GRAM_24, etCurrentRate, etAmount, tvCalculatedTL)
                        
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
                                    7 -> GoldType.SILVER_GRAM
                                    else -> GoldType.GRAM_24
                                }
                                loadGoldPrice(goldType, etCurrentRate, etAmount, tvCalculatedTL)
                            }
                            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
                        }
                    }
                    else -> { // Şahıs / Kurum
                        tvCurrencyGoldLabel.visibility = View.GONE
                        spinnerCurrencyOrGold.visibility = View.GONE
                        layoutAmount.visibility = View.GONE
                        layoutCurrentRate.visibility = View.GONE
                        tvCalculatedTL.visibility = View.GONE
                        etTotalDebt.visibility = View.VISIBLE
                    }
                }
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
        
        // Auto-calculate TL when amount or rate changes
        val calculateTL = {
            val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
            val rate = etCurrentRate.text.toString().toDoubleOrNull() ?: 0.0
            val total = amount * rate
            tvCalculatedTL.text = "= ₺${String.format("%,.2f", total)}"
        }
        
        etAmount.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { calculateTL() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        
        etCurrentRate.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { calculateTL() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
        
        btnSelectPaymentDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    paymentDay = day
                    paymentMonth = month + 1
                    paymentYear = year
                    calendar.set(year, month, day)
                    btnSelectPaymentDate.text = "📅 ${dateFormat.format(calendar.time)}"
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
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
            // Temel validasyonlar
            val nameValidation = ValidationUtils.validateTextField(etDebtName, "Borç adı", maxLength = 100)
            val installmentsValidation = ValidationUtils.validateInstallments(etInstallments)
            val descValidation = ValidationUtils.validateTextField(etDescription, "Açıklama", maxLength = 500, required = false)

            if (!ValidationUtils.validateMultiple(requireContext(), nameValidation, installmentsValidation, descValidation)) {
                return@setOnClickListener
            }

            if (paymentDay == 0) {
                ValidationUtils.showError(requireContext(), "Ödeme tarihini seçin")
                return@setOnClickListener
            }

            // Validated değerleri al
            val debtName = nameValidation.value as String
            val installments = installmentsValidation.value as Int
            val description = descValidation.value as String

            val selectedTypeIndex = spinnerDebtType.selectedItemPosition
            val debtType = when (selectedTypeIndex) {
                0 -> DebtType.PERSONAL
                1 -> DebtType.CORPORATE
                2 -> DebtType.CURRENCY_DEBT
                3 -> DebtType.GOLD_DEBT
                else -> DebtType.PERSONAL
            }
            
            val debt: Debt
            
            when (debtType) {
                DebtType.CURRENCY_DEBT -> {
                    // Döviz validasyonları
                    val amountValidation = ValidationUtils.validateQuantity(etAmount, "Döviz miktarı")
                    val rateValidation = ValidationUtils.validateAmount(etCurrentRate, "Kur")

                    if (!ValidationUtils.validateMultiple(requireContext(), amountValidation, rateValidation)) {
                        return@setOnClickListener
                    }

                    val amount = amountValidation.value as Double
                    val rate = rateValidation.value as Double
                    
                    val totalDebt = amount * rate
                    // 1 = peşin, 2+ = taksitli
                    val monthlyPayment = if (installments > 1) totalDebt / installments else totalDebt
                    val currencyCode = listOf("USD", "EUR", "GBP")[spinnerCurrencyOrGold.selectedItemPosition]
                    
                    debt = Debt(
                        id = UUID.randomUUID().toString(),
                        name = debtName,
                        type = debtType,
                        monthlyPayment = monthlyPayment,
                        totalDebt = totalDebt,
                        installments = installments,
                        remainingInstallments = installments,
                        paymentDay = paymentDay,
                        paymentMonth = paymentMonth,
                        paymentYear = paymentYear,
                        description = description,
                        currencyCode = currencyCode,
                        currencyAmount = amount,
                        remainingCurrencyAmount = amount,
                        currencyRate = rate
                    )
                }
                DebtType.GOLD_DEBT -> {
                    // Altın validasyonları
                    val amountValidation = ValidationUtils.validateQuantity(etAmount, "Altın miktarı")
                    val rateValidation = ValidationUtils.validateAmount(etCurrentRate, "Altın fiyatı")

                    if (!ValidationUtils.validateMultiple(requireContext(), amountValidation, rateValidation)) {
                        return@setOnClickListener
                    }

                    val amount = amountValidation.value as Double
                    val rate = rateValidation.value as Double
                    
                    val totalDebt = amount * rate
                    // 1 = peşin, 2+ = taksitli
                    val monthlyPayment = if (installments > 1) totalDebt / installments else totalDebt
                    val goldType = when (spinnerCurrencyOrGold.selectedItemPosition) {
                        0 -> GoldType.GRAM_24
                        1 -> GoldType.GRAM_22
                        2 -> GoldType.GRAM_14
                        3 -> GoldType.QUARTER
                        4 -> GoldType.HALF
                        5 -> GoldType.FULL
                        6 -> GoldType.REPUBLIC
                        7 -> GoldType.SILVER_GRAM
                        else -> GoldType.GRAM_24
                    }
                    
                    debt = Debt(
                        id = UUID.randomUUID().toString(),
                        name = debtName,
                        type = debtType,
                        monthlyPayment = monthlyPayment,
                        totalDebt = totalDebt,
                        installments = installments,
                        remainingInstallments = installments,
                        paymentDay = paymentDay,
                        paymentMonth = paymentMonth,
                        paymentYear = paymentYear,
                        description = description,
                        goldType = goldType,
                        goldAmount = amount,
                        remainingGoldAmount = amount,
                        goldRate = rate
                    )
                }
                else -> {
                    // Kişisel ve kurumsal borç validasyonu
                    val debtValidation = ValidationUtils.validateAmount(etTotalDebt, "Borç tutarı")

                    if (!debtValidation.isValid) {
                        ValidationUtils.showError(requireContext(), debtValidation.errorMessage)
                        return@setOnClickListener
                    }

                    val totalDebt = debtValidation.value as Double
                    
                    // 1 = peşin, 2+ = taksitli
                    val monthlyPayment = if (installments > 1) totalDebt / installments else totalDebt
                    
                    debt = Debt(
                        id = UUID.randomUUID().toString(),
                        name = debtName,
                        type = debtType,
                        monthlyPayment = monthlyPayment,
                        totalDebt = totalDebt,
                        installments = installments,
                        remainingInstallments = installments,
                        paymentDay = paymentDay,
                        paymentMonth = paymentMonth,
                        paymentYear = paymentYear,
                        description = description
                    )
                }
            }
            
            dataManager.saveDebt(debt)
            Toast.makeText(requireContext(), "Borç eklendi", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            findNavController().navigate(R.id.navigation_home)
        }
        
        dialog.show()
    }
    
    private fun loadCurrencyRate(code: String, etRate: TextInputEditText, etAmount: TextInputEditText, tvCalculated: TextView) {
        // Try to get from saved rates first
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
        
        // Calculate if amount exists
        val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
        if (amount > 0) {
            tvCalculated.text = "= ₺${String.format("%,.2f", amount * rate)}"
        }
    }
    
    private fun loadGoldPrice(type: GoldType, etPrice: TextInputEditText, etAmount: TextInputEditText, tvCalculated: TextView) {
        // Try to get from saved prices first
        val savedPrices = dataManager.getAllGoldPrices()
        val savedPrice = savedPrices.find { it.type == type }
        
        val price = when {
            savedPrice != null -> savedPrice.buyPrice
            type == GoldType.GRAM_24 -> 5400.0
            type == GoldType.GRAM_22 -> 5400.0 * 0.9167 // 22 ayar
            type == GoldType.GRAM_14 -> 5400.0 * 0.5833 // 14 ayar (bilezik)
            type == GoldType.GRAM -> 5400.0
            type == GoldType.QUARTER -> (5400.0 * 0.9167) * 1.65
            type == GoldType.HALF -> (5400.0 * 0.9167) * 3.30
            type == GoldType.FULL -> (5400.0 * 0.9167) * 7.20
            type == GoldType.REPUBLIC -> (5400.0 * 0.9167) * 7.50
            type == GoldType.SILVER_GRAM -> 102.0
            else -> 5400.0
        }
        
        etPrice.setText(price.toString())
        
        // Calculate if amount exists
        val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
        if (amount > 0) {
            tvCalculated.text = "= ₺${String.format("%,.2f", amount * price)}"
        }
    }
}
