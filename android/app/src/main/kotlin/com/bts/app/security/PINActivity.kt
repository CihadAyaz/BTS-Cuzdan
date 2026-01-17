package com.bts.app.security

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.bts.app.MainActivity
import com.bts.app.R
import com.bts.app.ui.theme.ThemeManager

class PINActivity : AppCompatActivity() {

    private lateinit var securityManager: SecurityManager
    private var enteredPIN = ""
    private val pinLength = 4

    private lateinit var tvTitle: TextView
    private lateinit var tvPINDisplay: TextView
    private lateinit var tvError: TextView

    private var isSettingUp = false
    private var firstPIN = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply theme before super.onCreate
        ThemeManager.applyTheme(this)
        setTheme(ThemeManager.getThemeResId(this))

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pin)
        
        securityManager = SecurityManager(this)
        isSettingUp = intent.getBooleanExtra("setup", false)
        
        tvTitle = findViewById(R.id.tv_pin_title)
        tvPINDisplay = findViewById(R.id.tv_pin_display)
        tvError = findViewById(R.id.tv_pin_error)
        
        tvTitle.text = if (isSettingUp) "PIN Oluştur" else "PIN Girin"
        
        setupNumberPad()
        setupBiometric()
    }
    
    private fun setupNumberPad() {
        val buttons = listOf(
            R.id.btn_0, R.id.btn_1, R.id.btn_2, R.id.btn_3,
            R.id.btn_4, R.id.btn_5, R.id.btn_6, R.id.btn_7,
            R.id.btn_8, R.id.btn_9
        )
        
        buttons.forEach { id ->
            findViewById<Button>(id).setOnClickListener { view ->
                val digit = (view as Button).text.toString()
                onDigitPressed(digit)
            }
        }
        
        findViewById<Button>(R.id.btn_backspace).setOnClickListener {
            onBackspacePressed()
        }
    }
    
    private fun onDigitPressed(digit: String) {
        if (enteredPIN.length < pinLength) {
            enteredPIN += digit
            updateDisplay()
            
            if (enteredPIN.length == pinLength) {
                validatePIN()
            }
        }
    }
    
    private fun onBackspacePressed() {
        if (enteredPIN.isNotEmpty()) {
            enteredPIN = enteredPIN.dropLast(1)
            updateDisplay()
        }
    }
    
    private fun updateDisplay() {
        tvPINDisplay.text = "●".repeat(enteredPIN.length) + "○".repeat(pinLength - enteredPIN.length)
    }
    
    private fun validatePIN() {
        if (isSettingUp) {
            if (firstPIN.isEmpty()) {
                firstPIN = enteredPIN
                enteredPIN = ""
                tvTitle.text = "PIN'i Tekrar Girin"
                updateDisplay()
                tvError.text = ""
            } else {
                if (enteredPIN == firstPIN) {
                    securityManager.setPIN(enteredPIN)
                    Toast.makeText(this, "PIN başarıyla oluşturuldu", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    tvError.text = "PIN'ler eşleşmiyor!"
                    enteredPIN = ""
                    firstPIN = ""
                    tvTitle.text = "PIN Oluştur"
                    updateDisplay()
                }
            }
        } else {
            // Kilitleme kontrolü
            if (securityManager.isLockedOut()) {
                val remainingTime = securityManager.getRemainingLockoutTime() / 1000
                val minutes = remainingTime / 60
                val seconds = remainingTime % 60
                tvError.text = "Çok fazla hatalı deneme! $minutes dk $seconds sn bekleyin"
                enteredPIN = ""
                updateDisplay()
                return
            }
            
            if (securityManager.verifyPIN(enteredPIN)) {
                securityManager.startSession()
                val intent = Intent(this, MainActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                val attempts = securityManager.getFailedAttempts()
                val remaining = 5 - attempts
                tvError.text = if (remaining > 0) {
                    "Yanlış PIN! $remaining deneme hakkınız kaldı"
                } else {
                    "Hesap kilitlendi! 5 dakika bekleyin"
                }
                enteredPIN = ""
                updateDisplay()
            }
        }
    }
    
    private fun setupBiometric() {
        if (!isSettingUp && securityManager.isBiometricEnabled()) {
            val biometricManager = BiometricManager.from(this)
            if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS) {
                showBiometricPrompt()
            }
        }
    }
    
    private fun showBiometricPrompt() {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                securityManager.startSession()
                val intent = Intent(this@PINActivity, MainActivity::class.java)
                startActivity(intent)
                finish()
            }
            
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                Toast.makeText(this@PINActivity, "Kimlik doğrulama iptal edildi", Toast.LENGTH_SHORT).show()
            }
        })
        
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Parmak İzi ile Giriş")
            .setSubtitle("Parmak izinizi okutun")
            .setNegativeButtonText("PIN Kullan")
            .build()
        
        biometricPrompt.authenticate(promptInfo)
    }
    
    override fun onBackPressed() {
        if (!isSettingUp) {
            finishAffinity()
        } else {
            super.onBackPressed()
        }
    }
}

