package com.bts.app.utils

import android.content.Context
import android.widget.Toast
import com.google.android.material.textfield.TextInputEditText
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

/**
 * Kapsamlı input validation utility sınıfı
 * Tüm formlar için tutarlı validation mantığı sağlar
 */
object ValidationUtils {

    // Maksimum değerler (overflow protection)
    private const val MAX_AMOUNT = 999_999_999.99
    private const val MAX_QUANTITY = 999_999.0
    private const val MAX_INSTALLMENTS = 360 // 30 yıl maksimum taksit
    private const val MAX_NAME_LENGTH = 100
    private const val MAX_DESCRIPTION_LENGTH = 500

    // Minimum değerler
    private const val MIN_AMOUNT = 0.01
    private const val MIN_INSTALLMENTS = 1

    /**
     * Validation sonucu için data class
     */
    data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String? = null,
        val value: Any? = null
    )

    /**
     * String'in boş olup olmadığını kontrol eder (whitespace dahil)
     */
    fun isNotEmpty(text: String?): Boolean {
        return !text.isNullOrBlank()
    }

    /**
     * String uzunluğunu kontrol eder
     */
    fun isValidLength(text: String?, maxLength: Int): Boolean {
        return text != null && text.length <= maxLength
    }

    /**
     * TextInputEditText için boş kontrol + uzunluk kontrolü
     */
    fun validateTextField(
        editText: TextInputEditText?,
        fieldName: String,
        maxLength: Int = MAX_NAME_LENGTH,
        required: Boolean = true
    ): ValidationResult {
        val text = editText?.text?.toString()

        if (required && text.isNullOrBlank()) {
            return ValidationResult(false, "$fieldName boş bırakılamaz")
        }

        if (!required && text.isNullOrBlank()) {
            return ValidationResult(true, null, "")
        }

        if (text != null && text.length > maxLength) {
            return ValidationResult(false, "$fieldName en fazla $maxLength karakter olabilir")
        }

        // Özel karakterleri temizle (sadece güvenli karakterler bırak)
        val sanitized = text?.trim()?.replace(Regex("[<>\"';\\\\]"), "")

        return ValidationResult(true, null, sanitized)
    }

    /**
     * Para tutarı validasyonu
     */
    fun validateAmount(
        editText: TextInputEditText?,
        fieldName: String = "Tutar",
        allowZero: Boolean = false,
        maxAmount: Double = MAX_AMOUNT
    ): ValidationResult {
        val text = editText?.text?.toString()

        if (text.isNullOrBlank()) {
            return ValidationResult(false, "$fieldName giriniz")
        }

        // Türkçe sayı formatını parse et (virgül -> nokta)
        val normalized = text.replace(",", ".").replace(" ", "").trim()

        val amount = normalized.toDoubleOrNull()

        if (amount == null) {
            return ValidationResult(false, "Geçerli bir $fieldName giriniz")
        }

        if (!allowZero && amount < MIN_AMOUNT) {
            return ValidationResult(false, "$fieldName en az ${formatCurrency(MIN_AMOUNT)} olmalıdır")
        }

        if (allowZero && amount < 0) {
            return ValidationResult(false, "$fieldName negatif olamaz")
        }

        if (amount > maxAmount) {
            return ValidationResult(false, "$fieldName çok büyük (maksimum: ${formatCurrency(maxAmount)})")
        }

        // Ondalık basamak kontrolü (en fazla 2 basamak)
        val decimalPart = normalized.substringAfter(".", "")
        if (decimalPart.length > 2) {
            return ValidationResult(false, "$fieldName en fazla 2 ondalık basamak içerebilir")
        }

        return ValidationResult(true, null, amount)
    }

    /**
     * Miktar validasyonu (altın, döviz vb.)
     */
    fun validateQuantity(
        editText: TextInputEditText?,
        fieldName: String = "Miktar",
        maxQuantity: Double = MAX_QUANTITY
    ): ValidationResult {
        val text = editText?.text?.toString()

        if (text.isNullOrBlank()) {
            return ValidationResult(false, "$fieldName giriniz")
        }

        val normalized = text.replace(",", ".").replace(" ", "").trim()
        val quantity = normalized.toDoubleOrNull()

        if (quantity == null) {
            return ValidationResult(false, "Geçerli bir $fieldName giriniz")
        }

        if (quantity <= 0) {
            return ValidationResult(false, "$fieldName sıfırdan büyük olmalıdır")
        }

        if (quantity > maxQuantity) {
            return ValidationResult(false, "$fieldName çok büyük (maksimum: $maxQuantity)")
        }

        return ValidationResult(true, null, quantity)
    }

    /**
     * Taksit sayısı validasyonu
     */
    fun validateInstallments(
        editText: TextInputEditText?,
        fieldName: String = "Taksit sayısı"
    ): ValidationResult {
        val text = editText?.text?.toString()

        if (text.isNullOrBlank()) {
            return ValidationResult(false, "$fieldName giriniz")
        }

        val installments = text.toIntOrNull()

        if (installments == null) {
            return ValidationResult(false, "Geçerli bir $fieldName giriniz")
        }

        if (installments < MIN_INSTALLMENTS) {
            return ValidationResult(false, "$fieldName en az $MIN_INSTALLMENTS olmalıdır")
        }

        if (installments > MAX_INSTALLMENTS) {
            return ValidationResult(false, "$fieldName en fazla $MAX_INSTALLMENTS olabilir")
        }

        return ValidationResult(true, null, installments)
    }

    /**
     * Yüzde validasyonu
     */
    fun validatePercentage(
        editText: TextInputEditText?,
        fieldName: String = "Yüzde",
        allowZero: Boolean = true
    ): ValidationResult {
        val text = editText?.text?.toString()

        if (text.isNullOrBlank()) {
            return ValidationResult(false, "$fieldName giriniz")
        }

        val normalized = text.replace(",", ".").replace(" ", "").replace("%", "").trim()
        val percentage = normalized.toDoubleOrNull()

        if (percentage == null) {
            return ValidationResult(false, "Geçerli bir $fieldName giriniz")
        }

        if (!allowZero && percentage <= 0) {
            return ValidationResult(false, "$fieldName sıfırdan büyük olmalıdır")
        }

        if (allowZero && percentage < 0) {
            return ValidationResult(false, "$fieldName negatif olamaz")
        }

        if (percentage > 100) {
            return ValidationResult(false, "$fieldName 100'den büyük olamaz")
        }

        return ValidationResult(true, null, percentage)
    }

    /**
     * Telefon numarası validasyonu (Türkiye formatı)
     */
    fun validatePhoneNumber(
        editText: TextInputEditText?,
        fieldName: String = "Telefon numarası",
        required: Boolean = false
    ): ValidationResult {
        val text = editText?.text?.toString()?.trim()

        if (!required && text.isNullOrBlank()) {
            return ValidationResult(true, null, "")
        }

        if (required && text.isNullOrBlank()) {
            return ValidationResult(false, "$fieldName giriniz")
        }

        // Türkiye telefon formatları: 05XX XXX XX XX veya +90 5XX XXX XX XX
        val phoneRegex = Regex("^(\\+90|0)?\\s?5\\d{2}\\s?\\d{3}\\s?\\d{2}\\s?\\d{2}$")

        if (!phoneRegex.matches(text ?: "")) {
            return ValidationResult(false, "Geçerli bir $fieldName giriniz (örn: 05XX XXX XX XX)")
        }

        // Sadece rakamları al
        val digitsOnly = text?.replace(Regex("[^0-9]"), "") ?: ""

        return ValidationResult(true, null, digitsOnly)
    }

    /**
     * Email validasyonu
     */
    fun validateEmail(
        editText: TextInputEditText?,
        fieldName: String = "E-posta",
        required: Boolean = false
    ): ValidationResult {
        val text = editText?.text?.toString()?.trim()

        if (!required && text.isNullOrBlank()) {
            return ValidationResult(true, null, "")
        }

        if (required && text.isNullOrBlank()) {
            return ValidationResult(false, "$fieldName giriniz")
        }

        val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        if (!emailRegex.matches(text ?: "")) {
            return ValidationResult(false, "Geçerli bir $fieldName giriniz")
        }

        return ValidationResult(true, null, text)
    }

    /**
     * Tarih karşılaştırması - başlangıç tarihinin bitiş tarihinden önce olup olmadığını kontrol eder
     */
    fun validateDateRange(
        startYear: Int, startMonth: Int, startDay: Int,
        endYear: Int, endMonth: Int, endDay: Int
    ): ValidationResult {
        val startDate = startYear * 10000 + startMonth * 100 + startDay
        val endDate = endYear * 10000 + endMonth * 100 + endDay

        if (startDate > endDate) {
            return ValidationResult(false, "Başlangıç tarihi bitiş tarihinden sonra olamaz")
        }

        return ValidationResult(true)
    }

    /**
     * Kredi kartı numarası validasyonu (Luhn algoritması)
     */
    fun validateCreditCardNumber(
        cardNumber: String?,
        required: Boolean = false
    ): ValidationResult {
        if (!required && cardNumber.isNullOrBlank()) {
            return ValidationResult(true, null, "")
        }

        if (required && cardNumber.isNullOrBlank()) {
            return ValidationResult(false, "Kart numarası giriniz")
        }

        val digitsOnly = cardNumber?.replace(Regex("[^0-9]"), "") ?: ""

        if (digitsOnly.length < 13 || digitsOnly.length > 19) {
            return ValidationResult(false, "Geçerli bir kart numarası giriniz (13-19 rakam)")
        }

        // Luhn algoritması
        if (!isValidLuhn(digitsOnly)) {
            return ValidationResult(false, "Geçersiz kart numarası")
        }

        return ValidationResult(true, null, digitsOnly)
    }

    /**
     * Luhn algoritması (kredi kartı doğrulama)
     */
    private fun isValidLuhn(cardNumber: String): Boolean {
        var sum = 0
        var alternate = false

        for (i in cardNumber.length - 1 downTo 0) {
            var digit = cardNumber[i].toString().toInt()

            if (alternate) {
                digit *= 2
                if (digit > 9) {
                    digit -= 9
                }
            }

            sum += digit
            alternate = !alternate
        }

        return sum % 10 == 0
    }

    /**
     * IBAN validasyonu (Türkiye)
     */
    fun validateIBAN(
        editText: TextInputEditText?,
        required: Boolean = false
    ): ValidationResult {
        val text = editText?.text?.toString()?.trim()?.replace(" ", "")?.uppercase()

        if (!required && text.isNullOrBlank()) {
            return ValidationResult(true, null, "")
        }

        if (required && text.isNullOrBlank()) {
            return ValidationResult(false, "IBAN giriniz")
        }

        // Türkiye IBAN formatı: TR + 2 kontrol hanesi + 5 banka kodu + 1 reserved + 16 hesap numarası = 26 karakter
        if (!text!!.startsWith("TR")) {
            return ValidationResult(false, "IBAN 'TR' ile başlamalıdır")
        }

        if (text.length != 26) {
            return ValidationResult(false, "Türkiye IBAN'ı 26 karakter olmalıdır")
        }

        val digitsOnly = text.substring(2)
        if (!digitsOnly.all { it.isDigit() }) {
            return ValidationResult(false, "Geçersiz IBAN formatı")
        }

        return ValidationResult(true, null, text)
    }

    /**
     * Para formatı için helper
     */
    fun formatCurrency(amount: Double): String {
        val format = NumberFormat.getCurrencyInstance(Locale("tr", "TR"))
        return format.format(amount)
    }

    /**
     * Sayı formatı için helper (binlik ayraçlı)
     */
    fun formatNumber(number: Double, decimalPlaces: Int = 2): String {
        val pattern = if (decimalPlaces > 0) {
            "#,##0." + "0".repeat(decimalPlaces)
        } else {
            "#,##0"
        }
        val format = DecimalFormat(pattern)
        return format.format(number)
    }

    /**
     * Validation hatası gösterme helper
     */
    fun showError(context: Context?, message: String?) {
        if (context != null && message != null) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Çoklu alan validasyonu - tüm alanları doğrular ve ilk hatayı gösterir
     */
    fun validateMultiple(context: Context, vararg validations: ValidationResult): Boolean {
        for (validation in validations) {
            if (!validation.isValid) {
                showError(context, validation.errorMessage)
                return false
            }
        }
        return true
    }

    /**
     * TextInputEditText için hata gösterme
     */
    fun setError(editText: TextInputEditText?, errorMessage: String?) {
        editText?.error = errorMessage
        editText?.requestFocus()
    }

    /**
     * Double değeri 2 ondalık basamakla formatla
     */
    fun formatAmount(amount: Double): String {
        val formatter = DecimalFormat("#,##0.00", java.text.DecimalFormatSymbols(Locale("tr")))
        return formatter.format(amount)
    }

    /**
     * Double değeri 2 ondalık basamakla sınırla
     */
    fun roundToTwoDecimals(value: Double): Double {
        return Math.round(value * 100.0) / 100.0
    }

    /**
     * String'i Double'a çevir ve 2 ondalık basamakla sınırla
     */
    fun parseAndRoundAmount(text: String?): Double? {
        val cleanText = text?.trim()?.replace(",", ".")?.replace(" ", "") ?: return null
        val value = cleanText.toDoubleOrNull() ?: return null
        return roundToTwoDecimals(value)
    }
}
