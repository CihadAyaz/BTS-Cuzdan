package com.bts.app.data

data class Bank(
    val code: String,
    val name: String,
    val logoResId: Int // Drawable resource ID
)

object BankList {
    val banks = listOf(
        Bank("AKBANK", "Akbank", android.R.drawable.ic_menu_agenda), // Placeholder, gerçek logo eklenebilir
        Bank("GARANTI", "Garanti BBVA", android.R.drawable.ic_menu_agenda),
        Bank("ISBANK", "İş Bankası", android.R.drawable.ic_menu_agenda),
        Bank("YKB", "Yapı Kredi", android.R.drawable.ic_menu_agenda),
        Bank("ZIRAAT", "Ziraat Bankası", android.R.drawable.ic_menu_agenda),
        Bank("HALK", "Halkbank", android.R.drawable.ic_menu_agenda),
        Bank("VAKIF", "Vakıfbank", android.R.drawable.ic_menu_agenda),
        Bank("DENIZ", "Denizbank", android.R.drawable.ic_menu_agenda),
        Bank("QNB", "QNB Finansbank", android.R.drawable.ic_menu_agenda),
        Bank("ING", "ING Bank", android.R.drawable.ic_menu_agenda),
        Bank("HSBC", "HSBC", android.R.drawable.ic_menu_agenda),
        Bank("TEB", "TEB", android.R.drawable.ic_menu_agenda),
        Bank("FIBABANK", "Fibabank", android.R.drawable.ic_menu_agenda),
        Bank("ANADOLU", "Anadolubank", android.R.drawable.ic_menu_agenda),
        Bank("ALTERNATIF", "Alternatifbank", android.R.drawable.ic_menu_agenda),
        Bank("BURGAN", "Burgan Bank", android.R.drawable.ic_menu_agenda),
        Bank("KUVEYT", "Kuveyt Türk", android.R.drawable.ic_menu_agenda),
        Bank("ALBARAKA", "Albaraka Türk", android.R.drawable.ic_menu_agenda),
        Bank("TURKIYE", "Türkiye İş Bankası", android.R.drawable.ic_menu_agenda),
        Bank("DIGER", "Diğer", android.R.drawable.ic_menu_agenda)
    )
    
    fun getBankByCode(code: String): Bank? {
        return banks.find { it.code == code }
    }
    
    fun getBankByName(name: String): Bank? {
        return banks.find { it.name.equals(name, ignoreCase = true) }
    }
}

