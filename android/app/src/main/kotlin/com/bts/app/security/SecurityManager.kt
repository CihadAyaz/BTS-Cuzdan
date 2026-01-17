package com.bts.app.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class SecurityManager(private val context: Context) {
    
    companion object {
        private const val PBKDF2_ITERATIONS = 10000
        private const val SALT_LENGTH = 32
        private const val KEY_LENGTH = 256
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION = 5 * 60 * 1000L // 5 dakika
    }
    
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
    
    private val securePrefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "bts_secure",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
    
    // PIN Management with PBKDF2 + Salt
    fun setPIN(pin: String) {
        val salt = generateSalt()
        val hashedPin = hashPINWithSalt(pin, salt)
        securePrefs.edit()
            .putString("pin_hash", hashedPin)
            .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putBoolean("pin_enabled", true)
            .putInt("failed_attempts", 0)
            .apply()
    }
    
    fun verifyPIN(pin: String): Boolean {
        // Kilitleme kontrolü
        if (isLockedOut()) {
            return false
        }
        
        val storedHash = securePrefs.getString("pin_hash", null) ?: return false
        val storedSalt = securePrefs.getString("pin_salt", null)
        
        val isValid = if (storedSalt != null) {
            // Yeni PBKDF2 yöntemi
            val salt = Base64.decode(storedSalt, Base64.NO_WRAP)
            hashPINWithSalt(pin, salt) == storedHash
        } else {
            // Eski SHA-256 yöntemi (geriye uyumluluk)
            hashPINLegacy(pin) == storedHash
        }
        
        if (isValid) {
            // Başarılı giriş - sayacı sıfırla
            securePrefs.edit().putInt("failed_attempts", 0).apply()
        } else {
            // Başarısız giriş - sayacı artır
            val attempts = securePrefs.getInt("failed_attempts", 0) + 1
            securePrefs.edit()
                .putInt("failed_attempts", attempts)
                .putLong("last_failed_attempt", System.currentTimeMillis())
                .apply()
        }
        
        return isValid
    }
    
    fun isPINEnabled(): Boolean {
        return securePrefs.getBoolean("pin_enabled", false)
    }
    
    fun removePIN() {
        securePrefs.edit()
            .remove("pin_hash")
            .remove("pin_salt")
            .putBoolean("pin_enabled", false)
            .putInt("failed_attempts", 0)
            .apply()
    }
    
    fun isLockedOut(): Boolean {
        val attempts = securePrefs.getInt("failed_attempts", 0)
        if (attempts < MAX_FAILED_ATTEMPTS) return false
        
        val lastAttempt = securePrefs.getLong("last_failed_attempt", 0)
        val elapsed = System.currentTimeMillis() - lastAttempt
        
        if (elapsed >= LOCKOUT_DURATION) {
            // Kilitleme süresi doldu
            securePrefs.edit().putInt("failed_attempts", 0).apply()
            return false
        }
        return true
    }
    
    fun getRemainingLockoutTime(): Long {
        val lastAttempt = securePrefs.getLong("last_failed_attempt", 0)
        val elapsed = System.currentTimeMillis() - lastAttempt
        return maxOf(0, LOCKOUT_DURATION - elapsed)
    }
    
    fun getFailedAttempts(): Int {
        return securePrefs.getInt("failed_attempts", 0)
    }
    
    private fun generateSalt(): ByteArray {
        val salt = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(salt)
        return salt
    }
    
    private fun hashPINWithSalt(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }
    
    // Geriye uyumluluk için eski hash yöntemi
    private fun hashPINLegacy(pin: String): String {
        val bytes = pin.toByteArray()
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.fold("") { str, it -> str + "%02x".format(it) }
    }
    
    // Session Management
    fun startSession() {
        securePrefs.edit().putLong("session_start", System.currentTimeMillis()).apply()
    }
    
    fun isSessionValid(): Boolean {
        if (!isPINEnabled()) return true
        
        val sessionStart = securePrefs.getLong("session_start", 0)
        val now = System.currentTimeMillis()
        val timeout = 5 * 60 * 1000L // 5 minutes
        
        return (now - sessionStart) < timeout
    }
    
    fun endSession() {
        securePrefs.edit().remove("session_start").apply()
    }
    
    // Biometric Settings
    fun setBiometricEnabled(enabled: Boolean) {
        securePrefs.edit().putBoolean("biometric_enabled", enabled).apply()
    }
    
    fun isBiometricEnabled(): Boolean {
        return securePrefs.getBoolean("biometric_enabled", false)
    }
}

