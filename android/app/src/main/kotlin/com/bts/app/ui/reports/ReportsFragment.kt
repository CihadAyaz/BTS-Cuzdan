package com.bts.app.ui.reports

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.bts.app.data.CategoryType
import com.bts.app.data.DataManager
import com.bts.app.data.Income
import com.bts.app.data.IncomeType
import com.bts.app.data.DebtType
import com.bts.app.data.GoldType
import com.bts.app.data.PaymentType
import com.bts.app.databinding.FragmentReportsBinding
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.text.SimpleDateFormat
import java.util.*

@Suppress("SetTextI18n")
class ReportsFragment : Fragment() {

    private var _binding: FragmentReportsBinding? = null
    private val binding get() = _binding!!

    private lateinit var dataManager: DataManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dataManager = DataManager(requireContext())

        loadData()
    }
    
    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)

        // Net ve Yan Gelir
        val netIncome = dataManager.getNetIncome(currentMonth, currentYear)
        val sideIncome = dataManager.getSideIncome(currentMonth, currentYear)
        val totalIncome = netIncome + sideIncome

        val totalExpense = dataManager.getTotalExpense(currentMonth, currentYear)
        val balance = dataManager.getTotalBalance(currentMonth, currentYear)

        // Update header
        val monthName = SimpleDateFormat("MMMM yyyy", Locale("tr", "TR")).format(calendar.time)
        binding.tvHeaderSubtitle.text = "$monthName Özeti"

        binding.tvReportIncome.text = "₺${String.format("%,.0f", totalIncome)}"
        binding.tvReportExpense.text = "₺${String.format("%,.0f", totalExpense)}"
        binding.tvReportBalance.text = "₺${String.format("%,.0f", balance)}"

        // Bu ay yapılan gerçek ödemeler
        val allPayments = dataManager.getAllPayments()
        val calendar2 = Calendar.getInstance()
        
        val cardPayments = allPayments.filter { payment ->
            calendar2.timeInMillis = payment.paidDate
            payment.itemType == PaymentType.CREDIT_CARD && 
            calendar2.get(Calendar.MONTH) + 1 == currentMonth && 
            calendar2.get(Calendar.YEAR) == currentYear
        }.sumOf { it.amount }
        
        val debtPayments = allPayments.filter { payment ->
            calendar2.timeInMillis = payment.paidDate
            payment.itemType == PaymentType.DEBT && 
            calendar2.get(Calendar.MONTH) + 1 == currentMonth && 
            calendar2.get(Calendar.YEAR) == currentYear
        }.sumOf { it.amount }
        
        // Kategori bazlı harcamalar
        val categoryExpenses = dataManager.getTransactionsByMonth(currentMonth, currentYear)
            .filter { it.type == CategoryType.EXPENSE }
            .sumOf { it.amount }

        // Detailed breakdown
        binding.tvCardExpense.text = "₺${String.format("%,.0f", cardPayments)}"
        binding.tvDebtExpense.text = "₺${String.format("%,.0f", debtPayments)}"
        binding.tvCategoryExpense.text = "₺${String.format("%,.0f", categoryExpenses)}"

        val cardCount = dataManager.getAllCreditCards().size
        val debtCount = dataManager.getAllDebts().size
        binding.tvCardCount.text = "$cardCount Kart"
        binding.tvDebtCount.text = "$debtCount Borç"

        // Setup chart
        setupChart(netIncome, sideIncome, totalExpense)

        // Load income list
        loadIncomeList(currentMonth, currentYear)

        // Load advanced statistics
        loadCurrencyGoldStats()
        loadInstallmentStats()
        loadPaymentStats(currentMonth, currentYear)
    }

    private fun loadIncomeList(month: Int, year: Int) {
        binding.incomeListContainer.removeAllViews()

        val incomes = dataManager.getAllIncomes().filter { it.month == month && it.year == year }

        if (incomes.isEmpty()) {
            binding.tvNoIncomes.visibility = View.VISIBLE
        } else {
            binding.tvNoIncomes.visibility = View.GONE
            val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale("tr", "TR"))
            
            incomes.sortedWith(compareByDescending<Income> { !it.isReceived }.thenByDescending { it.createdAt }).forEach { income ->
                val itemView = layoutInflater.inflate(R.layout.item_report_entry, binding.incomeListContainer, false)
                val ivIcon = itemView.findViewById<ImageView>(R.id.iv_icon)
                val viewBg = itemView.findViewById<View>(R.id.view_icon_bg)
                val tvTitle = itemView.findViewById<TextView>(R.id.tv_title)
                val tvSubtitle = itemView.findViewById<TextView>(R.id.tv_subtitle)
                val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
                val tvStatus = itemView.findViewById<TextView>(R.id.tv_status)
                
                // Icon and color mapping
                val iconRes = when (income.type) {
                    IncomeType.SALARY -> R.drawable.ic_nav_home
                    IncomeType.SIDE_INCOME -> R.drawable.ic_nav_report
                    IncomeType.CURRENCY -> R.drawable.ic_nav_currency
                    IncomeType.GOLD -> R.drawable.ic_nav_gold
                    else -> R.drawable.ic_income
                }
                ivIcon.setImageResource(iconRes)
                
                val incomeTypeText = when (income.type) {
                    IncomeType.SALARY -> "Maaş"
                    IncomeType.SIDE_INCOME -> "Yan Gelir"
                    IncomeType.CURRENCY -> "Döviz (${income.currencyCode ?: ""})"
                    IncomeType.GOLD -> "Altın"
                    else -> "Gelir"
                }
                
                tvTitle.text = incomeTypeText
                tvSubtitle.text = "${income.description} • ${dateFormat.format(Date(income.createdAt))}"
                tvStatus.text = if (income.isReceived) "✓ Alındı" else "⏳ Bekliyor"
                tvStatus.setTextColor(if (income.isReceived) 
                    Color.parseColor("#2ECC71") else Color.parseColor("#E67E22"))
                
                // Amount formatting
                tvAmount.text = when {
                    income.currencyAmount != null && income.currencyCode != null -> {
                        "${String.format("%.0f", income.currencyAmount)} ${income.currencyCode}"
                    }
                    income.goldAmount != null && income.goldType != null -> {
                        "${String.format("%.1f", income.goldAmount)} Birim"
                    }
                    else -> "₺${String.format("%,.0f", income.amount)}"
                }
                
                // Click to mark as received
                itemView.setOnClickListener {
                    if (!income.isReceived) {
                        android.app.AlertDialog.Builder(requireContext())
                            .setTitle("Geliri Onayla")
                            .setMessage("Bu gelir alındı mı?\n\n${tvAmount.text} - $incomeTypeText")
                            .setPositiveButton("Alındı") { _, _ ->
                                dataManager.markIncomeReceived(income.id)
                                android.widget.Toast.makeText(requireContext(), "Gelir onaylandı", android.widget.Toast.LENGTH_SHORT).show()
                                loadData()
                            }
                            .setNegativeButton("İptal", null)
                            .show()
                    }
                }
                
                // Long press to delete
                itemView.setOnLongClickListener {
                    showDeleteIncomeDialog(income)
                    true
                }
                
                binding.incomeListContainer.addView(itemView)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    private fun showDeleteIncomeDialog(income: Income) {
        val incomeTypeText = when (income.type) {
            IncomeType.SALARY -> "Maaş"
            IncomeType.SIDE_INCOME -> "Yan Gelir"
            IncomeType.CURRENCY -> "Döviz Geliri"
            IncomeType.GOLD -> "Altın Geliri"
            null -> "Bilinmeyen"
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("Geliri Sil")
            .setMessage("Bu geliri silmek istediğinizden emin misiniz?\n\n₺${String.format("%,.0f", income.amount)} - $incomeTypeText\n${income.description}")
            .setPositiveButton("Sil") { _, _ ->
                dataManager.deleteIncome(income.id)
                Toast.makeText(requireContext(), "Gelir silindi", Toast.LENGTH_SHORT).show()
                loadData()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun setupChart(netIncome: Double, sideIncome: Double, totalExpense: Double) {
        val entries = ArrayList<BarEntry>()
        entries.add(BarEntry(0f, netIncome.toFloat()))
        entries.add(BarEntry(1f, sideIncome.toFloat()))
        entries.add(BarEntry(2f, totalExpense.toFloat()))

        val dataSet = BarDataSet(entries, "")
        dataSet.colors = listOf(
            Color.parseColor("#2ECC71"), // Net gelir - Yeşil
            Color.parseColor("#3498DB"), // Yan gelir - Mavi
            Color.parseColor("#E74C30")  // Gider - Kırmızı
        )
        dataSet.valueTextSize = 10f
        dataSet.valueTextColor = Color.GRAY

        val barData = BarData(dataSet)
        barData.barWidth = 0.5f

        binding.barChart.data = barData
        binding.barChart.description.isEnabled = false
        binding.barChart.legend.isEnabled = false
        binding.barChart.setFitBars(true)
        binding.barChart.animateY(1000)

        // X axis
        val xAxis = binding.barChart.xAxis
        xAxis.valueFormatter = IndexAxisValueFormatter(listOf("Net Gelir", "Yan Gelir", "Gider"))
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.granularity = 1f
        xAxis.textSize = 12f
        xAxis.textColor = Color.BLACK

        // Y axis
        binding.barChart.axisLeft.textSize = 12f
        binding.barChart.axisLeft.textColor = Color.BLACK
        binding.barChart.axisLeft.setDrawGridLines(true)
        binding.barChart.axisLeft.gridColor = Color.LTGRAY
        binding.barChart.axisRight.isEnabled = false

        binding.barChart.invalidate()
    }

    private fun loadCurrencyGoldStats() {
        binding.currencyGoldStatsContainer.removeAllViews()

        val debts = dataManager.getAllDebts().filter { !it.isPaid }
        val currencyDebts = debts.filter { it.type == DebtType.CURRENCY_DEBT }
        val goldDebts = debts.filter { it.type == DebtType.GOLD_DEBT }

        if (currencyDebts.isEmpty() && goldDebts.isEmpty()) {
            binding.tvCurrencyGoldLabel.visibility = View.GONE
            return
        }

        binding.tvCurrencyGoldLabel.visibility = View.VISIBLE
        
        // Currency summary
        val currencyGroups = currencyDebts.groupBy { it.currencyCode }
        currencyGroups.forEach { (code, debtsInCurrency) ->
            val totalAmount = debtsInCurrency.sumOf { it.currencyAmount ?: 0.0 }
            val totalTL = debtsInCurrency.sumOf { it.totalDebt }

            val itemView = layoutInflater.inflate(R.layout.item_report_entry, binding.currencyGoldStatsContainer, false)
            val ivIcon = itemView.findViewById<ImageView>(R.id.iv_icon)
            val tvTitle = itemView.findViewById<TextView>(R.id.tv_title)
            val tvSubtitle = itemView.findViewById<TextView>(R.id.tv_subtitle)
            val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
            val tvStatus = itemView.findViewById<TextView>(R.id.tv_status)
            
            ivIcon.setImageResource(R.drawable.ic_nav_currency)
            tvTitle.text = "$code Borç Toplamı"
            tvSubtitle.text = "${debtsInCurrency.size} adet borç kaydı"
            tvAmount.text = "${String.format("%.0f", totalAmount)} $code"
            tvStatus.text = "₺${String.format("%,.0f", totalTL)}"
            tvStatus.setTextColor(Color.parseColor("#E74C3C")) // Red for debt

            binding.currencyGoldStatsContainer.addView(itemView)
        }

        // Gold summary
        val goldGroups = goldDebts.groupBy { it.goldType }
        goldGroups.forEach { (goldType, debtsInGold) ->
            val totalAmount = debtsInGold.sumOf { it.goldAmount ?: 0.0 }
            val totalTL = debtsInGold.sumOf { it.totalDebt }

            val goldTypeText = when (goldType) {
                GoldType.GRAM_24 -> "24A Altın"
                GoldType.GRAM_22 -> "22A Altın"
                GoldType.GRAM_14 -> "14A Altın"
                GoldType.GRAM -> "Gram"
                GoldType.QUARTER -> "Çeyrek"
                GoldType.HALF -> "Yarım"
                GoldType.FULL -> "Tam"
                GoldType.REPUBLIC -> "Cumhuriyet"
                else -> "Altın"
            }

            val itemView = layoutInflater.inflate(R.layout.item_report_entry, binding.currencyGoldStatsContainer, false)
            val ivIcon = itemView.findViewById<ImageView>(R.id.iv_icon)
            val tvTitle = itemView.findViewById<TextView>(R.id.tv_title)
            val tvSubtitle = itemView.findViewById<TextView>(R.id.tv_subtitle)
            val tvAmount = itemView.findViewById<TextView>(R.id.tv_amount)
            val tvStatus = itemView.findViewById<TextView>(R.id.tv_status)
            
            ivIcon.setImageResource(R.drawable.ic_nav_gold)
            tvTitle.text = "$goldTypeText Toplamı"
            tvSubtitle.text = "${debtsInGold.size} adet borç kaydı"
            tvAmount.text = "${String.format("%.1f", totalAmount)} Birim"
            tvStatus.text = "₺${String.format("%,.0f", totalTL)}"
            tvStatus.setTextColor(Color.parseColor("#E74C3C"))

            binding.currencyGoldStatsContainer.addView(itemView)
        }
    }

    private fun loadInstallmentStats() {
        val cards = dataManager.getAllCreditCards().filter { !it.isPaid }
        val debts = dataManager.getAllDebts().filter { !it.isPaid && it.installments > 0 }
        
        val totalInstallments = cards.sumOf { it.installments } + debts.sumOf { it.installments }
        val remainingInstallments = cards.sumOf { it.remainingInstallments } + debts.sumOf { it.remainingInstallments }
        
        val progress = if (totalInstallments > 0) {
            ((totalInstallments - remainingInstallments).toDouble() / totalInstallments * 100).toInt()
        } else {
            0
        }

        binding.tvInstallmentProgress.text = "$progress%"
        binding.tvRemainingInstallmentsText.text = "$remainingInstallments taksit kaldı"
    }

    private fun loadPaymentStats(month: Int, year: Int) {
        val allPayments = dataManager.getAllPayments()
        
        // Filter payments for current month
        val calendar = Calendar.getInstance()
        val monthlyPayments = allPayments.filter { payment ->
            calendar.timeInMillis = payment.paidDate
            calendar.get(Calendar.MONTH) + 1 == month && calendar.get(Calendar.YEAR) == year
        }
        
        val paymentCount = monthlyPayments.size
        val totalPaid = monthlyPayments.sumOf { it.amount }
        val avgPayment = if (paymentCount > 0) totalPaid / paymentCount else 0.0

        binding.tvPaymentCount.text = paymentCount.toString()
        binding.tvTotalPayments.text = "₺${String.format("%,.0f", totalPaid)}"
        binding.tvAvgPayment.text = "₺${String.format("%,.0f", avgPayment)}"
    }
}
