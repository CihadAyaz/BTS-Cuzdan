package com.bts.app.security

import android.content.Context
import android.content.SharedPreferences
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.bts.app.utils.ErrorHandler

/**
 * Biyometrik kimlik doğrulama yöneticisi
 * Parmak izi/yüz tanıma ile uygulama kilidi
 */
object BiometricAuthManager {

    private const val PREFS_NAME = "biometric_prefs"
    private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"

    /**
     * Biyometrik doğrulamanın etkin olup olmadığını kontrol eder
     */
    fun isBiometricEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
    }

    /**
     * Biyometrik doğrulamayı etkinleştirir/devre dışı bırakır
     */
    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        ErrorHandler.logInfo("BiometricAuth", "Biyometrik doğrulama ${if (enabled) "etkinleştirildi" else "devre dışı bırakıldı"}")
    }

    /**
     * Cihazın biyometrik doğrulamayı destekleyip desteklemediğini kontrol eder
     */
    fun canAuthenticate(context: Context): BiometricCapability {
        val biometricManager = BiometricManager.from(context)
        return when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricCapability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricCapability.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricCapability.HARDWARE_UNAVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricCapability.NO_BIOMETRICS_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricCapability.SECURITY_UPDATE_REQUIRED
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED -> BiometricCapability.UNSUPPORTED
            BiometricManager.BIOMETRIC_STATUS_UNKNOWN -> BiometricCapability.UNKNOWN
            else -> BiometricCapability.UNKNOWN
        }
    }

    /**
     * Biyometrik doğrulama dialog'unu gösterir
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String = "Kimlik Doğrulama",
        subtitle: String = "Devam etmek için kimliğinizi doğrulayın",
        negativeButtonText: String = "İptal",
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onFailed: () -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)

        val biometricPrompt = BiometricPrompt(activity, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    ErrorHandler.logWarning("BiometricAuth", "Doğrulama hatası: $errString")
                    onError(errString.toString())
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    ErrorHandler.logInfo("BiometricAuth", "Doğrulama başarılı")
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    ErrorHandler.logWarning("BiometricAuth", "Doğrulama başarısız")
                    onFailed()
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    /**
     * Biyometrik yetenek durumları
     */
    enum class BiometricCapability {
        AVAILABLE,
        NO_HARDWARE,
        HARDWARE_UNAVAILABLE,
        NO_BIOMETRICS_ENROLLED,
        SECURITY_UPDATE_REQUIRED,
        UNSUPPORTED,
        UNKNOWN
    }

    /**
     * Yetenek durumunu kullanıcı dostu mesaja çevirir
     */
    fun getCapabilityMessage(capability: BiometricCapability): String {
        return when (capability) {
            BiometricCapability.AVAILABLE -> "Biyometrik doğrulama kullanılabilir"
            BiometricCapability.NO_HARDWARE -> "Cihazınızda biyometrik donanım bulunamadı"
            BiometricCapability.HARDWARE_UNAVAILABLE -> "Biyometrik donanım şu anda kullanılamıyor"
            BiometricCapability.NO_BIOMETRICS_ENROLLED -> "Biyometrik veri kaydedilmemiş. Lütfen cihaz ayarlarından parmak izi veya yüz tanıma ekleyin"
            BiometricCapability.SECURITY_UPDATE_REQUIRED -> "Güvenlik güncellemesi gerekli"
            BiometricCapability.UNSUPPORTED -> "Biyometrik doğrulama desteklenmiyor"
            BiometricCapability.UNKNOWN -> "Bilinmeyen durum"
        }
    }
}
