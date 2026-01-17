package com.bts.app.ui.paid

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ImageView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.bts.app.data.*
import java.text.SimpleDateFormat
import java.util.*

class PaidFragment : Fragment() {

    private lateinit var dataManager: DataManager
    private lateinit var paidItemsContainer: LinearLayout
    private lateinit var emptyState: View

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_paid, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        dataManager = DataManager(requireContext())
        
        paidItemsContainer = view.findViewById(R.id.paid_items_container)
        emptyState = view.findViewById(R.id.tv_empty_state)
        
        loadPaidItems()
    }
    
    override fun onResume() {
        super.onResume()
        loadPaidItems()
    }
    
    private fun loadPaidItems() {
        paidItemsContainer.removeAllViews()

        val cards = dataManager.getAllCreditCards().filter { it.isPaid }
        val debts = dataManager.getAllDebts().filter { it.isPaid }
        val bills = dataManager.getAllBillReminders().filter { it.isPaid }

        if (cards.isEmpty() && debts.isEmpty() && bills.isEmpty()) {
            emptyState.visibility = View.VISIBLE
            paidItemsContainer.visibility = View.GONE
        } else {
            emptyState.visibility = View.GONE
            paidItemsContainer.visibility = View.VISIBLE

            displayPaidItems(cards, debts, bills)
        }
    }
    
    private fun displayPaidItems(cards: List<CreditCard>, debts: List<Debt>, bills: List<BillReminder>) {
        cards.forEach { card ->
            val itemView = layoutInflater.inflate(R.layout.item_paid, paidItemsContainer, false)
            
            val tvName = itemView.findViewById<TextView>(R.id.tv_paid_name)
            val tvInfo = itemView.findViewById<TextView>(R.id.tv_paid_info)
            val tvAmount = itemView.findViewById<TextView>(R.id.tv_paid_amount)
            val tvPaidDate = itemView.findViewById<TextView>(R.id.tv_paid_date)
            val ivIcon = itemView.findViewById<ImageView>(R.id.iv_paid_icon)
            val btnActivate = itemView.findViewById<View>(R.id.btn_activate)
            
            ivIcon.setImageResource(R.drawable.ic_nav_paid)
            
            val bank = BankList.getBankByName(card.bank) ?: BankList.getBankByCode(card.bank)
            tvName.text = "${bank?.name ?: card.bank} - ${card.name}"
            tvInfo.text = "Kredi Kartı • Tamamlandı"
            tvAmount.text = "₺${String.format("%,.0f", card.totalDebt)}"
            
            // Son ödeme tarihini bul
            val payments = dataManager.getPaymentsForItem(card.id)
            if (payments.isNotEmpty()) {
                val lastPayment = payments.maxByOrNull { it.paidDate }
                lastPayment?.let {
                    val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
                    tvPaidDate.text = dateFormat.format(Date(it.paidDate))
                    tvPaidDate.visibility = View.VISIBLE
                }
            } else {
                tvPaidDate.visibility = View.INVISIBLE
            }
            
            // Aktif Et butonu
            btnActivate.setOnClickListener {
                showReactivateDialog(card)
            }
            
            paidItemsContainer.addView(itemView)
        }
        
        debts.forEach { debt ->
            val itemView = layoutInflater.inflate(R.layout.item_paid, paidItemsContainer, false)
            
            val tvName = itemView.findViewById<TextView>(R.id.tv_paid_name)
            val tvInfo = itemView.findViewById<TextView>(R.id.tv_paid_info)
            val tvAmount = itemView.findViewById<TextView>(R.id.tv_paid_amount)
            val tvPaidDate = itemView.findViewById<TextView>(R.id.tv_paid_date)
            val ivIcon = itemView.findViewById<ImageView>(R.id.iv_paid_icon)
            val btnActivate = itemView.findViewById<View>(R.id.btn_activate)
            
            ivIcon.setImageResource(R.drawable.ic_nav_bills)
            
            tvName.text = debt.name
            tvInfo.text = when (debt.type) {
                DebtType.PERSONAL -> "Şahıs • Tamamlandı"
                DebtType.CORPORATE -> "Kurum • Tamamlandı"
                DebtType.CURRENCY_DEBT -> "Döviz Borcu • Tamamlandı"
                DebtType.GOLD_DEBT -> "Altın Borcu • Tamamlandı"
            }
            
            // Display with currency/gold info
            tvAmount.text = when (debt.type) {
                DebtType.CURRENCY_DEBT -> "${debt.currencyAmount?.toInt()} ${debt.currencyCode}"
                DebtType.GOLD_DEBT -> {
                      val goldTypeText = when (debt.goldType) {
                          GoldType.GRAM_24 -> "24A"
                          GoldType.GRAM_22 -> "22A"
                          GoldType.GRAM_14 -> "14A"
                          GoldType.QUARTER -> "Çeyrek"
                          GoldType.HALF -> "Yarım"
                          GoldType.FULL -> "Tam"
                          GoldType.REPUBLIC -> "Cumhuriyet"
                          else -> "Altın"
                      }
                    "${debt.goldAmount?.toInt()} $goldTypeText"
                }
                else -> "₺${String.format("%,.0f", debt.totalDebt)}"
            }
            
            // Son ödeme tarihini bul
            val payments = dataManager.getPaymentsForItem(debt.id)
            if (payments.isNotEmpty()) {
                val lastPayment = payments.maxByOrNull { it.paidDate }
                lastPayment?.let {
                    val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
                    tvPaidDate.text = dateFormat.format(Date(it.paidDate))
                    tvPaidDate.visibility = View.VISIBLE
                }
            } else {
                tvPaidDate.visibility = View.INVISIBLE
            }
            
            // Aktif Et butonu
            btnActivate.setOnClickListener {
                showReactivateDialog(debt)
            }
            
            paidItemsContainer.addView(itemView)
        }

        bills.forEach { bill ->
            val itemView = layoutInflater.inflate(R.layout.item_paid, paidItemsContainer, false)

            val tvName = itemView.findViewById<TextView>(R.id.tv_paid_name)
            val tvInfo = itemView.findViewById<TextView>(R.id.tv_paid_info)
            val tvAmount = itemView.findViewById<TextView>(R.id.tv_paid_amount)
            val tvPaidDate = itemView.findViewById<TextView>(R.id.tv_paid_date)
            val ivIcon = itemView.findViewById<ImageView>(R.id.iv_paid_icon)
            val btnActivate = itemView.findViewById<View>(R.id.btn_activate)

            ivIcon.setImageResource(R.drawable.ic_nav_bills)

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

            tvName.text = "$billTypeEmoji ${bill.name}"
            tvInfo.text = "$billTypeName • Ödendi"
            tvAmount.text = "₺${String.format("%,.0f", bill.amount)}"

            // Son ödeme tarihini göster
            bill.lastPaidDate?.let {
                val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
                tvPaidDate.text = dateFormat.format(Date(it))
                tvPaidDate.visibility = View.VISIBLE
            } ?: run {
                tvPaidDate.visibility = View.INVISIBLE
            }

            // Aktif Et butonu - faturalar için gizle (çünkü tekrarlayan)
            btnActivate.visibility = View.GONE

            paidItemsContainer.addView(itemView)
        }
    }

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
            loadPaidItems()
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
            loadPaidItems()
        }
        
        dialog.show()
    }
}

