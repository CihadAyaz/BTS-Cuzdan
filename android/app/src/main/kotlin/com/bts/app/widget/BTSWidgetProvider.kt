package com.bts.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.bts.app.MainActivity
import com.bts.app.R
import com.bts.app.data.DataManager
import java.util.*

class BTSWidgetProvider : AppWidgetProvider() {
    
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }
    
    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val dataManager = DataManager(context)
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        // Gelir/Gider hesapla
        val incomes = dataManager.getAllIncomes().filter { it.month == currentMonth && it.year == currentYear && it.isReceived }
        val totalIncome = incomes.sumOf { it.amount }
        
        val expenseDetails = dataManager.getMonthExpenseDetails(currentMonth, currentYear)
        val totalExpense = expenseDetails.sumOf { it.amount }
        
        val net = totalIncome - totalExpense
        
        // Bekleyen borçlar
        val pendingDebts = dataManager.getAllDebts().filter { !it.isPaid }.size
        val pendingCards = dataManager.getAllCreditCards().filter { !it.isPaid }.size
        val totalPending = pendingDebts + pendingCards
        
        val views = RemoteViews(context.packageName, R.layout.widget_bts)
        
        views.setTextViewText(R.id.widget_income, "₺${String.format("%,.0f", totalIncome)}")
        views.setTextViewText(R.id.widget_expense, "₺${String.format("%,.0f", totalExpense)}")
        views.setTextViewText(R.id.widget_net, "₺${String.format("%,.0f", net)}")
        views.setTextViewText(R.id.widget_pending, "$totalPending öğe")
        
        // Click intent
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)
        
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}

