package com.bts.app.utils

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Sayı formatı için extension fonksiyonlar
 * Tüm uygulamada tutarlı sayı gösterimi sağlar
 */

/**
 * Double değeri Türk Lirası formatında gösterir
 * Örnek: 1234.567 → "₺1.234,57"
 */
fun Double.toTurkishLira(): String {
    val rounded = ValidationUtils.roundToTwoDecimals(this)
    val symbols = DecimalFormatSymbols(Locale("tr")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    val formatter = DecimalFormat("#,##0.00", symbols)
    return "₺${formatter.format(rounded)}"
}

/**
 * Double değeri formatlanmış string olarak gösterir (TL sembolü olmadan)
 * Örnek: 1234.567 → "1.234,57"
 */
fun Double.toFormattedString(): String {
    val rounded = ValidationUtils.roundToTwoDecimals(this)
    val symbols = DecimalFormatSymbols(Locale("tr")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    val formatter = DecimalFormat("#,##0.00", symbols)
    return formatter.format(rounded)
}

/**
 * Double değeri tam sayı olarak formatlar (ondalık yok)
 * Örnek: 1234.567 → "₺1.235"
 */
fun Double.toTurkishLiraInt(): String {
    val rounded = Math.round(this)
    val symbols = DecimalFormatSymbols(Locale("tr")).apply {
        groupingSeparator = '.'
    }
    val formatter = DecimalFormat("#,##0", symbols)
    return "₺${formatter.format(rounded)}"
}

/**
 * Int değeri formatlanmış string olarak gösterir
 * Örnek: 1234 → "₺1.234"
 */
fun Int.toTurkishLira(): String {
    val symbols = DecimalFormatSymbols(Locale("tr")).apply {
        groupingSeparator = '.'
    }
    val formatter = DecimalFormat("#,##0", symbols)
    return "₺${formatter.format(this)}"
}

/**
 * Long değeri formatlanmış string olarak gösterir
 * Örnek: 1234L → "₺1.234"
 */
fun Long.toTurkishLira(): String {
    val symbols = DecimalFormatSymbols(Locale("tr")).apply {
        groupingSeparator = '.'
    }
    val formatter = DecimalFormat("#,##0", symbols)
    return "₺${formatter.format(this)}"
}

/**
 * String'i Double'a çevir ve formatla
 */
fun String?.toDoubleAndFormat(): String {
    val value = this?.toDoubleOrNull() ?: 0.0
    return value.toFormattedString()
}
