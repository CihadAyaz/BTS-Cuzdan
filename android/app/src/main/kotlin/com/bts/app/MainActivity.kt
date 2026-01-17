package com.bts.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.drawerlayout.widget.DrawerLayout
import androidx.navigation.findNavController
import androidx.navigation.ui.setupWithNavController
import com.bts.app.data.DataManager
import com.bts.app.notification.PaymentReminderScheduler
import com.bts.app.security.BiometricAuthManager
import com.bts.app.security.PINActivity
import com.bts.app.security.SecurityManager
import com.bts.app.ui.theme.ThemeManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var securityManager: SecurityManager
    private lateinit var dataManager: DataManager
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navViewSide: NavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply theme before super.onCreate
        ThemeManager.applyTheme(this)
        val themeId = ThemeManager.getThemeResId(this)
        setTheme(themeId)

        super.onCreate(savedInstanceState)

        securityManager = SecurityManager(this)
        dataManager = DataManager(this)

        // Initialize default categories on first launch
        dataManager.initializeDefaultCategories()

        // Schedule payment reminders
        PaymentReminderScheduler.scheduleDaily(this)

        // Check biometric authentication first
        if (BiometricAuthManager.isBiometricEnabled(this) && !securityManager.isSessionValid()) {
            showBiometricAuthentication()
            return
        }

        // Check PIN security
        if (securityManager.isPINEnabled() && !securityManager.isSessionValid()) {
            val intent = Intent(this, PINActivity::class.java)
            startActivity(intent)
            finish()
            return
        }
        
        // Hide ActionBar
        supportActionBar?.hide()
        
        setContentView(R.layout.activity_main)

        drawerLayout = findViewById(R.id.drawer_layout)
        navViewSide = findViewById(R.id.nav_view_side)
        
        val navView: BottomNavigationView = findViewById(R.id.nav_view)
        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        navView.setupWithNavController(navController)
        
        // Ensure navigation works properly
        navView.setOnItemSelectedListener { item ->
            navController.navigate(item.itemId)
            true
        }
        
        // Setup drawer navigation
        navViewSide.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_category -> {
                    navController.navigate(R.id.navigation_category)
                    drawerLayout.closeDrawers()
                    true
                }
                R.id.nav_budget -> {
                    navController.navigate(R.id.navigation_budget)
                    drawerLayout.closeDrawers()
                    true
                }
                R.id.nav_currency -> {
                    navController.navigate(R.id.navigation_currency)
                    drawerLayout.closeDrawers()
                    true
                }
                R.id.nav_gold -> {
                    navController.navigate(R.id.navigation_gold)
                    drawerLayout.closeDrawers()
                    true
                }
                R.id.nav_paid -> {
                    navController.navigate(R.id.navigation_paid)
                    drawerLayout.closeDrawers()
                    true
                }
                R.id.nav_recurring -> {
                    navController.navigate(R.id.navigation_recurring)
                    drawerLayout.closeDrawers()
                    true
                }
                R.id.nav_bills -> {
                    navController.navigate(R.id.navigation_bills)
                    drawerLayout.closeDrawers()
                    true
                }
                R.id.nav_search -> {
                    navController.navigate(R.id.navigation_search)
                    drawerLayout.closeDrawers()
                    true
                }
                R.id.nav_settings -> {
                    navController.navigate(R.id.navigation_settings)
                    drawerLayout.closeDrawers()
                    true
                }
                else -> false
            }
        }
    }
    
    override fun onPause() {
        super.onPause()
        if (securityManager.isPINEnabled()) {
            securityManager.endSession()
        }
    }
    
    fun openDrawer() {
        drawerLayout.openDrawer(navViewSide)
    }

    private fun showBiometricAuthentication() {
        BiometricAuthManager.authenticate(
            activity = this,
            title = "BTS Kilit",
            subtitle = "Uygulamaya erişmek için kimliğinizi doğrulayın",
            negativeButtonText = "İptal",
            onSuccess = {
                // Authentication successful, mark session as valid
                securityManager.startSession()
                // Restart onCreate to show main content
                recreate()
            },
            onError = { errorMessage ->
                Toast.makeText(this, "Hata: $errorMessage", Toast.LENGTH_SHORT).show()
                finish()
            },
            onFailed = {
                Toast.makeText(this, "Kimlik doğrulama başarısız", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

