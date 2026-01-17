package com.bts.app.ui.budget

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.bts.app.data.*
import com.bts.app.utils.ValidationUtils
import com.google.android.material.textfield.TextInputEditText
import java.util.*

class BudgetFragment : Fragment() {
    
    private lateinit var dataManager: DataManager
    private lateinit var budgetContainer: LinearLayout
    private lateinit var tvEmptyState: TextView
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_budget, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        dataManager = DataManager(requireContext())
        
        budgetContainer = view.findViewById(R.id.budget_container)
        tvEmptyState = view.findViewById(R.id.tv_empty_state)
        
        view.findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fab_add_budget)
            .setOnClickListener {
                showAddBudgetDialog()
            }
        
        loadBudgets()
    }
    
    private fun loadBudgets() {
        budgetContainer.removeAllViews()
        
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        val categories = dataManager.getCategoriesByType(CategoryType.EXPENSE)
        val budgets = dataManager.getAllBudgets().filter { it.month == currentMonth && it.year == currentYear }
        
        if (budgets.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            budgetContainer.visibility = View.GONE
            return
        }
        
        tvEmptyState.visibility = View.GONE
        budgetContainer.visibility = View.VISIBLE
        
        budgets.forEach { budget ->
            val category = categories.find { it.id == budget.categoryId } ?: return@forEach
            
            val itemView = layoutInflater.inflate(R.layout.item_budget, budgetContainer, false)
            
            itemView.findViewById<TextView>(R.id.tv_category_name).text = category.name
            itemView.findViewById<TextView>(R.id.tv_budget_amount).text = 
                "₺${String.format("%,.0f", budget.spent)} / ₺${String.format("%,.0f", budget.amount)}"
            
            val progress = ((budget.spent / budget.amount) * 100).toInt()
            itemView.findViewById<ProgressBar>(R.id.progress_budget).progress = progress
            itemView.findViewById<TextView>(R.id.tv_progress).text = "$progress%"
            
            // Warning color
            val progressColor = when {
                progress >= 100 -> android.graphics.Color.parseColor("#FF6B6B")
                progress >= 80 -> android.graphics.Color.parseColor("#FFB347")
                else -> android.graphics.Color.parseColor("#00B894")
            }
            itemView.findViewById<ProgressBar>(R.id.progress_budget).progressTintList = 
                android.content.res.ColorStateList.valueOf(progressColor)
            
            itemView.setOnLongClickListener {
                showDeleteBudgetDialog(budget)
                true
            }
            
            budgetContainer.addView(itemView)
        }
    }
    
    private fun showAddBudgetDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_budget, null)
        
        val spinnerCategory = dialogView.findViewById<Spinner>(R.id.spinner_category)
        val etAmount = dialogView.findViewById<TextInputEditText>(R.id.et_budget_amount)
        
        val categories = dataManager.getCategoriesByType(CategoryType.EXPENSE)
        val categoryNames = categories.map { it.name }
        
        spinnerCategory.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categoryNames)
        
        AlertDialog.Builder(requireContext())
            .setTitle("Bütçe Ekle")
            .setView(dialogView)
            .setPositiveButton("Kaydet") { _, _ ->
                val selectedCategory = categories[spinnerCategory.selectedItemPosition]
                val amount = etAmount.text.toString().toDoubleOrNull()
                
                if (amount == null || amount <= 0) {
                    Toast.makeText(requireContext(), "Geçerli bir tutar girin", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                
                val calendar = Calendar.getInstance()
                val budget = Budget(
                    id = UUID.randomUUID().toString(),
                    categoryId = selectedCategory.id,
                    amount = amount,
                    month = calendar.get(Calendar.MONTH) + 1,
                    year = calendar.get(Calendar.YEAR)
                )
                
                dataManager.saveBudget(budget)
                dataManager.updateBudgetSpent(selectedCategory.id, budget.month, budget.year)
                
                Toast.makeText(requireContext(), "Bütçe eklendi", Toast.LENGTH_SHORT).show()
                loadBudgets()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
    
    private fun showDeleteBudgetDialog(budget: Budget) {
        AlertDialog.Builder(requireContext())
            .setTitle("Bütçeyi Sil")
            .setMessage("Bu bütçeyi silmek istediğinizden emin misiniz?")
            .setPositiveButton("Sil") { _, _ ->
                dataManager.deleteBudget(budget.id)
                Toast.makeText(requireContext(), "Bütçe silindi", Toast.LENGTH_SHORT).show()
                loadBudgets()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}

