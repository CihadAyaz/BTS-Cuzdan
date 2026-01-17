package com.bts.app.utils

import android.content.Context
import android.util.Log
import android.widget.Toast
import java.io.IOException
import java.text.ParseException
import com.google.gson.JsonSyntaxException

/**
 * Merkezi error handling ve crash prevention utility
 * Tüm hataları loglar ve kullanıcıya uygun mesaj gösterir
 */
object ErrorHandler {

    private const val TAG = "BTS_ErrorHandler"
    private var isDebugMode = true // Release'de false yapılacak

    /**
     * Debug mode kontrolü
     */
    fun setDebugMode(debug: Boolean) {
        isDebugMode = debug
    }

    /**
     * Genel try-catch wrapper
     * Tüm işlemler için kullanılabilir
     */
    inline fun <T> safely(
        context: Context? = null,
        errorMessage: String = "Bir hata oluştu",
        showToast: Boolean = true,
        logError: Boolean = true,
        defaultValue: T? = null,
        block: () -> T
    ): T? {
        return try {
            block()
        } catch (e: Exception) {
            handleException(e, context, errorMessage, showToast, logError)
            defaultValue
        }
    }

    /**
     * Suspend fonksiyonlar için try-catch wrapper
     */
    suspend inline fun <T> safelySuspend(
        context: Context? = null,
        errorMessage: String = "Bir hata oluştu",
        showToast: Boolean = true,
        logError: Boolean = true,
        defaultValue: T? = null,
        crossinline block: suspend () -> T
    ): T? {
        return try {
            block()
        } catch (e: Exception) {
            handleException(e, context, errorMessage, showToast, logError)
            defaultValue
        }
    }

    /**
     * Data storage işlemleri için özel handler
     */
    fun <T> safelyStorage(
        context: Context,
        operation: String,
        block: () -> T
    ): T? {
        return safely(
            context = context,
            errorMessage = "Veri kaydedilirken hata oluştu",
            showToast = true,
            logError = true
        ) {
            try {
                block()
            } catch (e: JsonSyntaxException) {
                Log.e(TAG, "JSON parsing error in $operation", e)
                throw IOException("Veri formatı hatalı", e)
            } catch (e: IOException) {
                Log.e(TAG, "Storage error in $operation", e)
                throw IOException("Veri kaydedilemedi", e)
            }
        }
    }

    /**
     * Network işlemleri için özel handler
     */
    fun <T> safelyNetwork(
        context: Context,
        operation: String,
        block: () -> T
    ): T? {
        return safely(
            context = context,
            errorMessage = "Bağlantı hatası",
            showToast = true,
            logError = true
        ) {
            try {
                block()
            } catch (e: IOException) {
                Log.e(TAG, "Network error in $operation", e)
                throw IOException("İnternet bağlantısı yok", e)
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected network error in $operation", e)
                throw Exception("Sunucuya bağlanılamadı", e)
            }
        }
    }

    /**
     * UI işlemleri için özel handler
     */
    fun safelyUI(
        context: Context,
        operation: String,
        block: () -> Unit
    ) {
        safely(
            context = context,
            errorMessage = "Ekran yüklenirken hata oluştu",
            showToast = true,
            logError = true
        ) {
            try {
                block()
            } catch (e: NullPointerException) {
                Log.e(TAG, "NPE in UI operation: $operation", e)
                throw NullPointerException("UI bileşeni bulunamadı")
            } catch (e: IllegalStateException) {
                Log.e(TAG, "Illegal state in UI operation: $operation", e)
                throw IllegalStateException("UI durumu geçersiz")
            }
        }
    }

    /**
     * Date/Time parsing için özel handler
     */
    fun <T> safelyParsing(
        context: Context? = null,
        operation: String,
        block: () -> T
    ): T? {
        return safely(
            context = context,
            errorMessage = "Tarih formatı hatalı",
            showToast = false,
            logError = true
        ) {
            try {
                block()
            } catch (e: ParseException) {
                Log.e(TAG, "Parse error in $operation", e)
                throw ParseException("Tarih parse edilemedi", e.errorOffset)
            } catch (e: NumberFormatException) {
                Log.e(TAG, "Number format error in $operation", e)
                throw NumberFormatException("Sayı formatı hatalı")
            }
        }
    }

    /**
     * Exception handling merkezi fonksiyonu
     */
    fun handleException(
        exception: Exception,
        context: Context?,
        customMessage: String,
        showToast: Boolean,
        logError: Boolean
    ) {
        // Log the error
        if (logError) {
            Log.e(TAG, "Error: $customMessage", exception)

            // Debug modda stack trace'i logla
            if (isDebugMode) {
                exception.printStackTrace()
            }
        }

        // User-friendly message
        val userMessage = when (exception) {
            is IOException -> "Dosya okuma/yazma hatası"
            is JsonSyntaxException -> "Veri formatı hatalı"
            is NullPointerException -> "Eksik veri"
            is IllegalArgumentException -> "Geçersiz parametre"
            is IllegalStateException -> "Geçersiz durum"
            is SecurityException -> "İzin hatası"
            is OutOfMemoryError -> "Bellek yetersiz"
            is NumberFormatException -> "Sayı formatı hatalı"
            is ParseException -> "Tarih formatı hatalı"
            else -> customMessage
        }

        // Show toast if requested
        if (showToast && context != null) {
            try {
                Toast.makeText(context, userMessage, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                // Toast gösterilemezse logla
                Log.e(TAG, "Failed to show toast", e)
            }
        }
    }

    /**
     * Critical error - uygulama çalışmaya devam edemez
     */
    fun handleCriticalError(
        context: Context,
        error: Throwable,
        message: String = "Kritik hata oluştu"
    ) {
        Log.e(TAG, "CRITICAL ERROR: $message", error)

        if (isDebugMode) {
            error.printStackTrace()
        }

        Toast.makeText(
            context,
            "$message\nUygulama yeniden başlatılıyor...",
            Toast.LENGTH_LONG
        ).show()

        // TODO: Crash reporting servisi entegrasyonu (Firebase Crashlytics vb.)
        // Crashlytics.logException(error)
    }

    /**
     * Non-fatal error - uygulama çalışmaya devam edebilir
     */
    fun logNonFatalError(
        tag: String,
        message: String,
        error: Throwable? = null
    ) {
        Log.w(TAG, "[$tag] $message", error)

        // TODO: Analytics servisi entegrasyonu
        // Analytics.logEvent("non_fatal_error", bundleOf("tag" to tag, "message" to message))
    }

    /**
     * Error log - kritik hata
     */
    fun logError(tag: String, message: String) {
        Log.e(TAG, "[$tag] ERROR: $message")
    }

    /**
     * Warning log - potansiyel sorun
     */
    fun logWarning(tag: String, message: String) {
        Log.w(TAG, "[$tag] WARNING: $message")
    }

    /**
     * Info log - bilgilendirme
     */
    fun logInfo(tag: String, message: String) {
        if (isDebugMode) {
            Log.i(TAG, "[$tag] $message")
        }
    }

    /**
     * Debug log - sadece debug modda
     */
    fun logDebug(tag: String, message: String) {
        if (isDebugMode) {
            Log.d(TAG, "[$tag] $message")
        }
    }

    /**
     * Safe string conversion
     */
    fun String?.toDoubleOrDefault(default: Double = 0.0): Double {
        return this?.toDoubleOrNull() ?: default
    }

    fun String?.toIntOrDefault(default: Int = 0): Int {
        return this?.toIntOrNull() ?: default
    }

    fun String?.toLongOrDefault(default: Long = 0L): Long {
        return this?.toLongOrNull() ?: default
    }

    /**
     * Safe list access
     */
    fun <T> List<T>?.getOrDefault(index: Int, default: T): T {
        return try {
            this?.getOrNull(index) ?: default
        } catch (e: Exception) {
            logWarning("SafeListAccess", "Index $index out of bounds")
            default
        }
    }

    /**
     * Safe map access
     */
    fun <K, V> Map<K, V>?.getOrDefault(key: K, default: V): V {
        return try {
            this?.get(key) ?: default
        } catch (e: Exception) {
            logWarning("SafeMapAccess", "Key $key not found")
            default
        }
    }

    /**
     * Null-safe context access
     */
    fun Context?.isValid(): Boolean {
        return this != null
    }

    /**
     * Fragment lifecycle check
     */
    fun androidx.fragment.app.Fragment.isFragmentValid(): Boolean {
        return isAdded && !isDetached && !isRemoving && context != null
    }

    /**
     * Safe resource access
     */
    fun Context.getStringOrEmpty(resId: Int): String {
        return try {
            getString(resId)
        } catch (e: Exception) {
            logWarning("ResourceAccess", "String resource $resId not found")
            ""
        }
    }

    /**
     * Safe color resource access
     */
    fun Context.getColorOrDefault(resId: Int, default: Int = 0): Int {
        return try {
            androidx.core.content.ContextCompat.getColor(this, resId)
        } catch (e: Exception) {
            logWarning("ResourceAccess", "Color resource $resId not found")
            default
        }
    }
}
