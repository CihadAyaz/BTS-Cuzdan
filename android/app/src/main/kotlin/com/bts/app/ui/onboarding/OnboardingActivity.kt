package com.bts.app.ui.onboarding

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.viewpager2.widget.ViewPager2
import com.bts.app.MainActivity
import com.bts.app.R
import com.bts.app.ui.theme.ThemeManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.android.material.textfield.TextInputEditText

class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var tabLayout: TabLayout
    private lateinit var btnNext: MaterialButton
    private lateinit var btnSkip: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        // Force light mode for onboarding
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        setTheme(ThemeManager.getThemeResId(this))

        super.onCreate(savedInstanceState)
        
        val prefs = getSharedPreferences("bts_data", MODE_PRIVATE)
        if (prefs.getBoolean("onboarding_completed", false)) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
        
        setContentView(R.layout.activity_onboarding)
        
        viewPager = findViewById(R.id.view_pager)
        tabLayout = findViewById(R.id.tab_layout)
        btnNext = findViewById(R.id.btn_next)
        btnSkip = findViewById(R.id.btn_skip)
        
        val adapter = OnboardingPagerAdapter(this)
        viewPager.adapter = adapter
        
        // Disable swipe gesture
        viewPager.isUserInputEnabled = false
        
        TabLayoutMediator(tabLayout, viewPager) { _, _ -> }.attach()
        
        // Disable clicking on tab indicators
        for (i in 0 until tabLayout.tabCount) {
            val tab = tabLayout.getTabAt(i)
            tab?.view?.isClickable = false
            tab?.view?.isEnabled = false
        }
        
        btnNext.setOnClickListener {
            if (viewPager.currentItem == 0) {
                if (validateUserInfo()) {
                    viewPager.currentItem = 1
                } else {
                    Toast.makeText(this, "Lütfen tüm bilgileri eksiksiz doldurun", Toast.LENGTH_SHORT).show()
                }
            } else if (viewPager.currentItem < 3) {
                viewPager.currentItem = viewPager.currentItem + 1
            } else {
                finishOnboarding()
            }
        }
        
        btnSkip.setOnClickListener {
            finishOnboarding()
        }
        
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                when (position) {
                    0 -> {
                        btnNext.text = "İleri"
                        btnSkip.visibility = android.view.View.GONE
                    }
                    3 -> {
                        btnNext.text = "Başla"
                        btnSkip.visibility = android.view.View.GONE
                    }
                    else -> {
                        btnNext.text = "İleri"
                        btnSkip.visibility = android.view.View.VISIBLE
                    }
                }
            }
        })
    }
    
    private fun validateUserInfo(): Boolean {
        val fragment = supportFragmentManager.findFragmentByTag("f0") ?: return false
        val view = fragment.view ?: return false
        
        val etFirstName = view.findViewById<TextInputEditText>(R.id.et_first_name)
        val etLastName = view.findViewById<TextInputEditText>(R.id.et_last_name)
        val etEmail = view.findViewById<TextInputEditText>(R.id.et_email)
        
        val firstName = etFirstName?.text.toString().trim()
        val lastName = etLastName?.text.toString().trim()
        val email = etEmail?.text.toString().trim()
        
        return firstName.isNotEmpty() && lastName.isNotEmpty() && email.isNotEmpty() && android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
    
    private fun finishOnboarding() {
        val prefs = getSharedPreferences("bts_data", MODE_PRIVATE)
        prefs.edit().putBoolean("onboarding_completed", true).apply()
        
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}

