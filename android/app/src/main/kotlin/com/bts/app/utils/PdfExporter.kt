package com.bts.app.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.bts.app.data.DataManager
import com.bts.app.data.DebtType
import com.bts.app.data.PaymentType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class PdfExporter(private val context: Context) {
    
    private val dataManager = DataManager(context)
    
    fun exportMonthlyReport(salaryDay: Int, targetMonth: Int, targetYear: Int): File? {
        return try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas
            val paint = Paint()
            
            val (startDate, endDate) = calculateSalaryPeriod(salaryDay, targetMonth, targetYear)
            val sdf = SimpleDateFormat("dd.MM.yyyy", Locale("tr"))
            
            // Header arka plan
            paint.color = Color.parseColor("#1976D2")
            canvas.drawRect(0f, 0f, 595f, 100f, paint)
            
            // Logo/Uygulama ismi
            paint.color = Color.WHITE
            paint.textSize = 14f
            paint.isFakeBoldText = false
            canvas.drawText("BTS - Gelir Gider Takibi", 450f, 25f, paint)
            
            // Başlık
            paint.textSize = 24f
            paint.isFakeBoldText = true
            canvas.drawText("Aylık Finansal Rapor", 50f, 50f, paint)
            
            paint.textSize = 12f
            paint.isFakeBoldText = false
            canvas.drawText("Dönem: ${sdf.format(startDate.time)} - ${sdf.format(endDate.time)}", 50f, 75f, paint)
            
            var yPos = 130f
            
            // Gelirler bölümü
            paint.color = Color.parseColor("#4CAF50")
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(RectF(40f, yPos - 10f, 555f, yPos + 15f), 5f, 5f, paint)
            
            paint.color = Color.WHITE
            paint.textSize = 14f
            paint.isFakeBoldText = true
            canvas.drawText("GELİRLER", 50f, yPos + 7f, paint)
            yPos += 35f
            
            paint.color = Color.BLACK
            paint.textSize = 11f
            paint.isFakeBoldText = false
            
            val incomes = dataManager.getAllIncomes().filter { income ->
                val incomeMonth = if (income.postponedToMonth != null && income.postponedToYear != null) {
                    income.postponedToMonth
                } else {
                    income.month
                }
                val incomeYear = if (income.postponedToYear != null) {
                    income.postponedToYear
                } else {
                    income.year
                }
                incomeMonth == targetMonth && incomeYear == targetYear && income.isReceived
            }
            
            var totalIncome = 0.0
            incomes.forEach { income ->
                val incomeDetails = mutableListOf<String>()
                if (income.goldAmount != null && income.goldType != null) {
                    val goldTypeText = when (income.goldType.toString()) {
                        "GRAM_24" -> "Gram Has Altın"
                        "GRAM_22" -> "22 Ayar"
                        "QUARTER" -> "Çeyrek"
                        "HALF" -> "Yarım"
                        "FULL" -> "Tam"
                        "REPUBLIC" -> "Cumhuriyet"
                        "SILVER_GRAM" -> "Gümüş"
                        else -> "Altın"
                    }
                    incomeDetails.add("${String.format("%.2f", income.goldAmount)} $goldTypeText")
                }
                if (income.currencyAmount != null && income.currencyCode != null) {
                    incomeDetails.add("${String.format("%.2f", income.currencyAmount)} ${income.currencyCode}")
                }
                
                paint.color = Color.parseColor("#E8F5E9")
                canvas.drawRoundRect(RectF(60f, yPos - 12f, 535f, yPos + 5f), 3f, 3f, paint)
                
                paint.color = Color.parseColor("#2E7D32")
                val description = if (incomeDetails.isNotEmpty()) {
                    truncateText("• ${income.description} (${incomeDetails.joinToString(", ")})", 55)
                } else {
                    truncateText("• ${income.description}", 55)
                }
                canvas.drawText(description, 70f, yPos, paint)
                paint.color = Color.parseColor("#1B5E20")
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("${String.format("%.2f", income.amount)} TL", 525f, yPos, paint)
                paint.textAlign = Paint.Align.LEFT
                yPos += 20f
                totalIncome += income.amount
            }
            
            if (incomes.isEmpty()) {
                paint.color = Color.GRAY
                canvas.drawText("Gelir bulunmuyor", 70f, yPos, paint)
                yPos += 20f
            }
            
            paint.color = Color.parseColor("#F1F8E9")
            canvas.drawRoundRect(RectF(40f, yPos, 555f, yPos + 25f), 5f, 5f, paint)
            
            paint.color = Color.parseColor("#1B5E20")
            paint.textSize = 13f
            paint.isFakeBoldText = true
            canvas.drawText("Toplam Gelir:", 50f, yPos + 17f, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${String.format("%.2f", totalIncome)} TL", 545f, yPos + 17f, paint)
            paint.textAlign = Paint.Align.LEFT
            yPos += 40f
            
            // Giderler bölümü
            paint.color = Color.parseColor("#F44336")
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(RectF(40f, yPos - 10f, 555f, yPos + 15f), 5f, 5f, paint)
            
            paint.color = Color.WHITE
            paint.textSize = 14f
            paint.isFakeBoldText = true
            canvas.drawText("GİDERLER", 50f, yPos + 7f, paint)
            yPos += 35f
            
            paint.color = Color.BLACK
            paint.textSize = 11f
            paint.isFakeBoldText = false
            
            val cal = Calendar.getInstance()
            val transactions = dataManager.getAllTransactions().filter { 
                cal.time = Date(it.date)
                val txMonth = cal.get(Calendar.MONTH) + 1
                val txYear = cal.get(Calendar.YEAR)
                txMonth == targetMonth && txYear == targetYear
            }
            val payments = dataManager.getAllPayments().filter { 
                cal.time = Date(it.paidDate)
                val pyMonth = cal.get(Calendar.MONTH) + 1
                val pyYear = cal.get(Calendar.YEAR)
                pyMonth == targetMonth && pyYear == targetYear
            }
            
            var totalExpense = 0.0
            transactions.forEach { transaction ->
                val category = dataManager.getAllCategories().find { it.id == transaction.categoryId }
                val categoryName = category?.name?.let { name ->
                    name.split(" ").drop(1).joinToString(" ")
                } ?: ""
                
                paint.color = Color.parseColor("#FFEBEE")
                canvas.drawRoundRect(RectF(60f, yPos - 12f, 535f, yPos + 5f), 3f, 3f, paint)
                
                paint.color = Color.parseColor("#C62828")
                val description = if (categoryName.isNotEmpty()) {
                    truncateText("• ${transaction.description} [$categoryName]", 55)
                } else {
                    truncateText("• ${transaction.description}", 55)
                }
                canvas.drawText(description, 70f, yPos, paint)
                paint.color = Color.parseColor("#B71C1C")
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("${String.format("%.2f", transaction.amount)} TL", 525f, yPos, paint)
                paint.textAlign = Paint.Align.LEFT
                yPos += 20f
                totalExpense += transaction.amount
            }
            
            payments.forEach { payment ->
                val itemName = when (payment.itemType) {
                    PaymentType.CREDIT_CARD -> {
                        dataManager.getAllCreditCards().find { it.id == payment.itemId }?.name ?: "Kredi Kartı"
                    }
                    PaymentType.DEBT -> {
                        dataManager.getAllDebts().find { it.id == payment.itemId }?.name ?: "Borç"
                    }
                    PaymentType.BILL -> {
                        dataManager.getAllBillReminders().find { it.id == payment.billId }?.name ?: "Fatura"
                    }
                }
                
                val paymentDetails = mutableListOf<String>()
                if (payment.goldAmount != null && payment.goldType != null) {
                    val goldTypeText = when (payment.goldType.toString()) {
                        "GRAM_24" -> "Gram Has Altın"
                        "GRAM_22" -> "22 Ayar"
                        "QUARTER" -> "Çeyrek"
                        "HALF" -> "Yarım"
                        "FULL" -> "Tam"
                        "REPUBLIC" -> "Cumhuriyet"
                        "SILVER_GRAM" -> "Gümüş"
                        else -> "Altın"
                    }
                    paymentDetails.add("${String.format("%.2f", payment.goldAmount)} $goldTypeText")
                }
                if (payment.currencyAmount != null && payment.currencyCode != null) {
                    paymentDetails.add("${String.format("%.2f", payment.currencyAmount)} ${payment.currencyCode}")
                }
                
                paint.color = Color.parseColor("#FFEBEE")
                canvas.drawRoundRect(RectF(60f, yPos - 12f, 535f, yPos + 5f), 3f, 3f, paint)
                
                paint.color = Color.parseColor("#C62828")
                val description = if (paymentDetails.isNotEmpty()) {
                    truncateText("• $itemName (${paymentDetails.joinToString(", ")})", 55)
                } else {
                    truncateText("• $itemName", 55)
                }
                canvas.drawText(description, 70f, yPos, paint)
                paint.color = Color.parseColor("#B71C1C")
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("${String.format("%.2f", payment.amount)} TL", 525f, yPos, paint)
                paint.textAlign = Paint.Align.LEFT
                yPos += 20f
                totalExpense += payment.amount
            }
            
            if (transactions.isEmpty() && payments.isEmpty()) {
                paint.color = Color.GRAY
                canvas.drawText("Gider bulunmuyor", 70f, yPos, paint)
                yPos += 20f
            }
            
            paint.color = Color.parseColor("#FFCDD2")
            canvas.drawRoundRect(RectF(40f, yPos, 555f, yPos + 25f), 5f, 5f, paint)
            
            paint.color = Color.parseColor("#B71C1C")
            paint.textSize = 13f
            paint.isFakeBoldText = true
            canvas.drawText("Toplam Gider:", 50f, yPos + 17f, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${String.format("%.2f", totalExpense)} TL", 545f, yPos + 17f, paint)
            paint.textAlign = Paint.Align.LEFT
            yPos += 40f
            
            // Net
            val net = totalIncome - totalExpense
            val netColor = if (net >= 0) Color.parseColor("#4CAF50") else Color.parseColor("#F44336")
            paint.color = netColor
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(RectF(40f, yPos - 10f, 555f, yPos + 20f), 5f, 5f, paint)
            
            paint.color = Color.WHITE
            paint.textSize = 15f
            paint.isFakeBoldText = true
            canvas.drawText("NET DURUM:", 50f, yPos + 10f, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${String.format("%.2f", net)} TL", 545f, yPos + 10f, paint)
            paint.textAlign = Paint.Align.LEFT
            yPos += 45f
            
            // Borçlar
            paint.color = Color.parseColor("#FF9800")
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(RectF(40f, yPos - 10f, 555f, yPos + 15f), 5f, 5f, paint)
            
            paint.color = Color.WHITE
            paint.textSize = 14f
            paint.isFakeBoldText = true
            canvas.drawText("AKTİF BORÇLAR", 50f, yPos + 7f, paint)
            yPos += 35f
            
            paint.color = Color.BLACK
            paint.textSize = 11f
            paint.isFakeBoldText = false
            
            val debts = dataManager.getAllDebts().filter { !it.isPaid }
            debts.forEach { debt ->
                val remaining = when(debt.type) {
                    DebtType.GOLD_DEBT -> String.format("%.2f gr", debt.remainingGoldAmount ?: debt.goldAmount ?: 0.0)
                    DebtType.CURRENCY_DEBT -> String.format("%.2f %s", debt.remainingCurrencyAmount ?: debt.currencyAmount ?: 0.0, debt.currencyCode ?: "")
                    else -> String.format("%.2f TL", debt.totalDebt)
                }
                
                paint.color = Color.parseColor("#FFF3E0")
                canvas.drawRoundRect(RectF(60f, yPos - 12f, 535f, yPos + 5f), 3f, 3f, paint)
                
                paint.color = Color.parseColor("#E65100")
                canvas.drawText(truncateText("• ${debt.name}", 45), 70f, yPos, paint)
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(remaining, 525f, yPos, paint)
                paint.textAlign = Paint.Align.LEFT
                yPos += 20f
            }
            
            if (debts.isEmpty()) {
                paint.color = Color.GRAY
                canvas.drawText("Aktif borç bulunmuyor", 70f, yPos, paint)
                yPos += 20f
            }
            
            pdfDocument.finishPage(page)
            
            val monthNames = arrayOf("", "Ocak", "Subat", "Mart", "Nisan", "Mayis", "Haziran", 
                "Temmuz", "Agustos", "Eylul", "Ekim", "Kasim", "Aralik")
            val fileName = "BTS_Rapor_${monthNames[targetMonth]}_${targetYear}.pdf"
            
            val file = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BTS")
                }
                
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                uri?.let {
                    context.contentResolver.openOutputStream(it)?.use { outputStream ->
                        pdfDocument.writeTo(outputStream)
                    }
                    pdfDocument.close()
                    
                    val cursor = context.contentResolver.query(it, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)
                    cursor?.use { c ->
                        if (c.moveToFirst()) {
                            val pathIndex = c.getColumnIndex(MediaStore.MediaColumns.DATA)
                            if (pathIndex >= 0) File(c.getString(pathIndex)) else null
                        } else null
                    }
                }
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "BTS")
                if (!dir.exists()) dir.mkdirs()
                
                val file = File(dir, fileName)
                FileOutputStream(file).use { fos ->
                    pdfDocument.writeTo(fos)
                }
                pdfDocument.close()
                file
            }
            
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    fun exportYearlyReport(salaryDay: Int, targetYear: Int): File? {
        return try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas
            val paint = Paint()
            
            // Header arka plan
            paint.color = Color.parseColor("#1976D2")
            canvas.drawRect(0f, 0f, 595f, 100f, paint)
            
            // Logo/Uygulama ismi
            paint.color = Color.WHITE
            paint.textSize = 14f
            paint.isFakeBoldText = false
            canvas.drawText("BTS - Gelir Gider Takibi", 450f, 25f, paint)
            
            // Başlık
            paint.textSize = 24f
            paint.isFakeBoldText = true
            canvas.drawText("Yıllık Finansal Rapor", 50f, 50f, paint)
            
            paint.textSize = 16f
            canvas.drawText(targetYear.toString(), 50f, 75f, paint)
            
            var yPos = 130f
            
            var totalYearIncome = 0.0
            var totalYearExpense = 0.0
            
            paint.color = Color.BLACK
            paint.textSize = 11f
            paint.isFakeBoldText = false
            
            for (month in 1..12) {
                val incomes = dataManager.getAllIncomes().filter { 
                    val incomeMonth = if (it.postponedToMonth != null && it.postponedToYear != null) {
                        it.postponedToMonth
                    } else {
                        it.month
                    }
                    val incomeYear = if (it.postponedToYear != null) {
                        it.postponedToYear
                    } else {
                        it.year
                    }
                    incomeMonth == month && incomeYear == targetYear && it.isReceived
                }
                val monthIncome = incomes.sumOf { it.amount }
                
                val cal = Calendar.getInstance()
                val transactions = dataManager.getAllTransactions().filter { 
                    cal.time = Date(it.date)
                    val txMonth = cal.get(Calendar.MONTH) + 1
                    val txYear = cal.get(Calendar.YEAR)
                    txMonth == month && txYear == targetYear
                }
                val payments = dataManager.getAllPayments().filter { 
                    cal.time = Date(it.paidDate)
                    val pyMonth = cal.get(Calendar.MONTH) + 1
                    val pyYear = cal.get(Calendar.YEAR)
                    pyMonth == month && pyYear == targetYear
                }
                val monthExpense = transactions.sumOf { it.amount } + payments.sumOf { it.amount }
                
                // Ay kartı
                paint.color = Color.parseColor("#E3F2FD")
                canvas.drawRoundRect(RectF(40f, yPos - 10f, 555f, yPos + 20f), 5f, 5f, paint)
                
                paint.color = Color.parseColor("#1565C0")
                paint.textSize = 12f
                paint.isFakeBoldText = true
                canvas.drawText(getMonthName(month), 50f, yPos + 7f, paint)
                
                paint.textSize = 10f
                paint.isFakeBoldText = false
                paint.color = Color.parseColor("#4CAF50")
                canvas.drawText("G: ${String.format("%.0f", monthIncome)}", 200f, yPos + 7f, paint)
                paint.color = Color.parseColor("#F44336")
                canvas.drawText("G: ${String.format("%.0f", monthExpense)}", 300f, yPos + 7f, paint)
                
                val monthNet = monthIncome - monthExpense
                paint.color = if (monthNet >= 0) Color.parseColor("#4CAF50") else Color.parseColor("#F44336")
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("Net: ${String.format("%.0f", monthNet)} TL", 545f, yPos + 7f, paint)
                paint.textAlign = Paint.Align.LEFT
                
                yPos += 35f
                
                totalYearIncome += monthIncome
                totalYearExpense += monthExpense
            }
            
            yPos += 10f
            
            // Yıllık toplam header
            paint.color = Color.parseColor("#1976D2")
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(RectF(40f, yPos - 10f, 555f, yPos + 15f), 5f, 5f, paint)
            
            paint.color = Color.WHITE
            paint.textSize = 14f
            paint.isFakeBoldText = true
            canvas.drawText("YILLIK TOPLAM", 50f, yPos + 7f, paint)
            yPos += 35f
            
            // Gelir
            paint.color = Color.parseColor("#E8F5E9")
            canvas.drawRoundRect(RectF(40f, yPos - 10f, 555f, yPos + 15f), 5f, 5f, paint)
            paint.color = Color.parseColor("#2E7D32")
            paint.textSize = 13f
            canvas.drawText("Toplam Gelir:", 50f, yPos + 7f, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${String.format("%.2f", totalYearIncome)} TL", 545f, yPos + 7f, paint)
            paint.textAlign = Paint.Align.LEFT
            yPos += 30f
            
            // Gider
            paint.color = Color.parseColor("#FFEBEE")
            canvas.drawRoundRect(RectF(40f, yPos - 10f, 555f, yPos + 15f), 5f, 5f, paint)
            paint.color = Color.parseColor("#C62828")
            canvas.drawText("Toplam Gider:", 50f, yPos + 7f, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${String.format("%.2f", totalYearExpense)} TL", 545f, yPos + 7f, paint)
            paint.textAlign = Paint.Align.LEFT
            yPos += 30f
            
            // Net
            val yearNet = totalYearIncome - totalYearExpense
            val netColor = if (yearNet >= 0) Color.parseColor("#4CAF50") else Color.parseColor("#F44336")
            paint.color = netColor
            canvas.drawRoundRect(RectF(40f, yPos - 10f, 555f, yPos + 20f), 5f, 5f, paint)
            paint.color = Color.WHITE
            paint.textSize = 15f
            canvas.drawText("Yıllık Net:", 50f, yPos + 10f, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${String.format("%.2f", yearNet)} TL", 545f, yPos + 10f, paint)
            paint.textAlign = Paint.Align.LEFT
            
            pdfDocument.finishPage(page)
            
            val fileName = "BTS_Yillik_Rapor_${targetYear}.pdf"
            
            val file = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BTS")
                }
                
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                uri?.let {
                    context.contentResolver.openOutputStream(it)?.use { outputStream ->
                        pdfDocument.writeTo(outputStream)
                    }
                    pdfDocument.close()
                    
                    val cursor = context.contentResolver.query(it, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)
                    cursor?.use { c ->
                        if (c.moveToFirst()) {
                            val pathIndex = c.getColumnIndex(MediaStore.MediaColumns.DATA)
                            if (pathIndex >= 0) File(c.getString(pathIndex)) else null
                        } else null
                    }
                }
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "BTS")
                if (!dir.exists()) dir.mkdirs()
                
                val file = File(dir, fileName)
                FileOutputStream(file).use { fos ->
                    pdfDocument.writeTo(fos)
                }
                pdfDocument.close()
                file
            }
            
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    private fun calculateSalaryPeriod(salaryDay: Int, month: Int, year: Int): Pair<Calendar, Calendar> {
        val startDate = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, salaryDay)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        
        val endDate = Calendar.getInstance().apply {
            timeInMillis = startDate.timeInMillis
            add(Calendar.MONTH, 1)
            add(Calendar.DAY_OF_MONTH, -1)
        }
        
        return Pair(startDate, endDate)
    }
    
    private fun getMonthName(month: Int): String {
        return when(month) {
            1 -> "Ocak"
            2 -> "Şubat"
            3 -> "Mart"
            4 -> "Nisan"
            5 -> "Mayıs"
            6 -> "Haziran"
            7 -> "Temmuz"
            8 -> "Ağustos"
            9 -> "Eylül"
            10 -> "Ekim"
            11 -> "Kasım"
            12 -> "Aralık"
            else -> ""
        }
    }
    
    private fun truncateText(text: String, maxLength: Int = 50): String {
        return if (text.length > maxLength) {
            text.substring(0, maxLength - 3) + "..."
        } else {
            text
        }
    }
}

