package com.bts.app.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.bts.app.utils.ErrorHandler

/**
 * Şifrelenmiş SharedPreferences yönetim sınıfı
 * Android Security-Crypto kütüphanesi kullanır
 */
object EncryptionManager {

    private var encryptedPrefs: SharedPreferences? = null
    private var fallbackPrefs: SharedPreferences? = null

    /**
     * Şifrelenmiş SharedPreferences'ı al
     * Hata durumunda fallback olarak normal SharedPreferences kullan
     */
    fun getSecurePreferences(context: Context): SharedPreferences {
        // Zaten oluşturulmuşsa döndür
        encryptedPrefs?.let { return it }

        return try {
            // MasterKey oluştur (AES256_GCM)
            val masterKey = MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            // EncryptedSharedPreferences oluştur
            val prefs = EncryptedSharedPreferences.create(
                context.applicationContext,
                "bts_secure_data",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            encryptedPrefs = prefs
            ErrorHandler.logInfo("EncryptionManager", "Encrypted SharedPreferences başarıyla oluşturuldu")
            prefs
        } catch (e: Exception) {
            // Encryption başarısız olursa fallback kullan
            ErrorHandler.logError("EncryptionManager", "Encryption hatası, fallback kullanılıyor: ${e.message}")
            getFallbackPreferences(context)
        }
    }

    /**
     * Fallback (normal) SharedPreferences
     */
    private fun getFallbackPreferences(context: Context): SharedPreferences {
        fallbackPrefs?.let { return it }

        val prefs = context.applicationContext.getSharedPreferences("bts_data", Context.MODE_PRIVATE)
        fallbackPrefs = prefs
        return prefs
    }

    /**
     * Mevcut verileri şifrelenmiş depolamaya migrate et
     */
    fun migrateToEncrypted(context: Context): Boolean {
        return try {
            val oldPrefs = context.getSharedPreferences("bts_data", Context.MODE_PRIVATE)
            val newPrefs = getSecurePreferences(context)

            // Tüm verileri kopyala
            val allData = oldPrefs.all
            val editor = newPrefs.edit()

            allData.forEach { (key, value) ->
                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                }
            }

            editor.apply()

            // Migration başarılı, migration flag'i set et
            oldPrefs.edit().putBoolean("migrated_to_encrypted", true).apply()

            ErrorHandler.logInfo("EncryptionManager", "Migration tamamlandı: ${allData.size} kayıt")
            true
        } catch (e: Exception) {
            ErrorHandler.logError("EncryptionManager", "Migration hatası: ${e.message}")
            false
        }
    }

    /**
     * Migration gerekli mi kontrol et
     */
    fun isMigrationNeeded(context: Context): Boolean {
        val oldPrefs = context.getSharedPreferences("bts_data", Context.MODE_PRIVATE)
        val alreadyMigrated = oldPrefs.getBoolean("migrated_to_encrypted", false)
        val hasData = oldPrefs.all.isNotEmpty()

        return !alreadyMigrated && hasData
    }

    /**
     * Encryption kullanılabilir mi kontrol et
     */
    fun isEncryptionAvailable(context: Context): Boolean {
        return try {
            MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            true
        } catch (e: Exception) {
            ErrorHandler.logError("EncryptionManager", "Encryption kullanılamıyor: ${e.message}")
            false
        }
    }

    /**
     * Cache'i temizle
     */
    fun clearCache() {
        encryptedPrefs = null
        fallbackPrefs = null
    }

    /**
     * Encryption bilgilerini al
     */
    fun getEncryptionInfo(context: Context): EncryptionInfo {
        val isAvailable = isEncryptionAvailable(context)
        val isMigrated = !isMigrationNeeded(context)
        val isUsing = encryptedPrefs != null

        return EncryptionInfo(
            isAvailable = isAvailable,
            isMigrated = isMigrated,
            isCurrentlyUsing = isUsing
        )
    }

    data class EncryptionInfo(
        val isAvailable: Boolean,
        val isMigrated: Boolean,
        val isCurrentlyUsing: Boolean
    ) {
        fun getStatusText(): String {
            return when {
                !isAvailable -> "❌ Cihaz desteklemiyor"
                !isMigrated -> "⚠️ Migration gerekli"
                isCurrentlyUsing -> "✅ Şifreleme aktif"
                else -> "⏸️ Şifreleme hazır"
            }
        }

        fun getStatusColor(): String {
            return when {
                !isAvailable -> "error"
                !isMigrated -> "warning"
                isCurrentlyUsing -> "success"
                else -> "primary"
            }
        }
    }
}
