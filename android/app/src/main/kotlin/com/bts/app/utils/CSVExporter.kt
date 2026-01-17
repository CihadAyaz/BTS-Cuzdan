package com.bts.app.utils

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.bts.app.data.DataManager
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class CSVExporter(private val context: Context) {
    
    private val dataManager = DataManager(context)
    
    fun exportMonthlyData(month: Int, year: Int): File? {
        return try {
            val csv = buildCSV(month, year)
            saveCSV(csv, month, year)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    private fun buildCSV(month: Int, year: Int): String {
        val csv = StringBuilder()
        csv.append("Tarih;Tip;Kategori;Açıklama;Tutar (TL);Döviz/Altın Miktar;Birim\n")
        
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("tr"))
        
        // Gelirler
        val incomes = dataManager.getAllIncomes().filter { 
            val incomeMonth = if (it.postponedToMonth != null) it.postponedToMonth else it.month
            val incomeYear = if (it.postponedToYear != null) it.postponedToYear else it.year
            incomeMonth == month && incomeYear == year && it.isReceived
        }
        
        incomes.forEach { income ->
            val date = sdf.format(Date(income.createdAt))
            val category = removeEmojis(income.type?.toString() ?: "Gelir")
            val description = removeEmojis(income.description)
            val amount = String.format("%.2f", income.amount)
            val extra = when {
                income.goldAmount != null -> "${String.format("%.2f", income.goldAmount)};${income.goldType}"
                income.currencyAmount != null -> "${String.format("%.2f", income.currencyAmount)};${income.currencyCode}"
                else -> ";"
            }
            csv.append("$date;Gelir;$category;$description;$amount;$extra\n")
        }
        
        // Giderler (Transaction)
        val transactions = dataManager.getAllTransactions().filter {
            val cal = Calendar.getInstance()
            cal.time = Date(it.date)
            cal.get(Calendar.MONTH) + 1 == month && cal.get(Calendar.YEAR) == year
        }
        
        transactions.forEach { tx ->
            val date = sdf.format(Date(tx.date))
            val categoryName = dataManager.getAllCategories().find { it.id == tx.categoryId }?.name ?: "Gider"
            val category = removeEmojis(categoryName)
            val description = removeEmojis(tx.description)
            val amount = String.format("%.2f", tx.amount)
            csv.append("$date;Gider;$category;$description;$amount;;\n")
        }
        
        // Borç Ödemeleri
        val payments = dataManager.getAllPayments().filter {
            val cal = Calendar.getInstance()
            cal.time = Date(it.paidDate)
            cal.get(Calendar.MONTH) + 1 == month && cal.get(Calendar.YEAR) == year
        }
        
        payments.forEach { payment ->
            val date = sdf.format(Date(payment.paidDate))
            val itemName = removeEmojis(when {
                payment.itemType.toString() == "CREDIT_CARD" -> {
                    dataManager.getAllCreditCards().find { it.id == payment.itemId }?.name ?: "Kredi Kartı"
                }
                else -> {
                    dataManager.getAllDebts().find { it.id == payment.itemId }?.name ?: "Borç"
                }
            })
            val note = removeEmojis(payment.note)
            val amount = String.format("%.2f", payment.amount)
            val extra = when {
                payment.goldAmount != null -> "${String.format("%.2f", payment.goldAmount)};${payment.goldType}"
                payment.currencyAmount != null -> "${String.format("%.2f", payment.currencyAmount)};${payment.currencyCode}"
                else -> ";"
            }
            csv.append("$date;Ödeme;$itemName;$note;$amount;$extra\n")
        }
        
        return csv.toString()
    }
    
    private fun saveCSV(csvContent: String, month: Int, year: Int): File? {
        val monthNames = arrayOf("", "Ocak", "Subat", "Mart", "Nisan", "Mayis", "Haziran", 
            "Temmuz", "Agustos", "Eylul", "Ekim", "Kasim", "Aralik")
        val fileName = "BTS_Rapor_${monthNames[month]}_${year}.csv"
        
        val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val contentBytes = csvContent.toByteArray(Charsets.UTF_8)
        
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BTS")
            }
            
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            uri?.let {
                context.contentResolver.openOutputStream(it)?.use { outputStream ->
                    outputStream.write(utf8Bom)
                    outputStream.write(contentBytes)
                }
                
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
                fos.write(utf8Bom)
                fos.write(contentBytes)
            }
            file
        }
    }
    
    private fun removeEmojis(text: String): String {
        val cleanText = StringBuilder()
        text.forEach { char ->
            val charInt = char.code
            if (charInt in 32..126 || 
                charInt in 0x00C0..0x00FF || 
                charInt in 0x011E..0x011F || 
                charInt in 0x0130..0x0131 || 
                charInt in 0x015E..0x015F) {
                cleanText.append(char)
            }
        }
        return cleanText.toString().trim()
    }
}

