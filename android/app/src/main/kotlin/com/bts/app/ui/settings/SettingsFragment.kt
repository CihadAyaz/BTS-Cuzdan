package com.bts.app.ui.settings

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.bts.app.backup.BackupManager
import com.bts.app.data.DataManager
import com.bts.app.databinding.FragmentSettingsBinding
import com.bts.app.security.BiometricAuthManager
import com.bts.app.security.PINActivity
import com.bts.app.security.SecurityManager
import com.bts.app.ui.theme.ThemeManager
import com.bts.app.utils.TestDataGenerator
import com.google.android.material.switchmaterial.SwitchMaterial
import java.io.File

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var backupManager: BackupManager
    private lateinit var securityManager: SecurityManager
    private lateinit var dataManager: DataManager
    
    private val selectFileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                restoreFromUri(uri)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        backupManager = BackupManager(requireContext())
        securityManager = SecurityManager(requireContext())
        dataManager = DataManager(requireContext())

        loadUserInfo()

        // Theme settings
        setupThemeSettings()

        // Security settings
        setupSecuritySettings()

        // Salary day setting
        loadSalaryDay()
        binding.btnChangeSalaryDay.setOnClickListener {
            showSalaryDayPicker()
        }

        binding.cardCreateBackup.setOnClickListener {
            createBackup()
        }

        binding.cardRestoreBackup.setOnClickListener {
            selectBackupFile()
        }

        // Test mode buttons
        binding.btnCreateTestData.setOnClickListener {
            createTestData()
        }

        binding.btnClearTestData.setOnClickListener {
            clearTestData()
        }

        binding.cardClearAllData.setOnClickListener {
            showClearAllDataDialog()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupThemeSettings() {
        // Set current dark mode state
        val currentMode = ThemeManager.getThemeMode(requireContext())
        binding.switchDarkMode.isChecked = currentMode == ThemeManager.ThemeMode.DARK

        // Set current color theme display
        val currentTheme = ThemeManager.getColorTheme(requireContext())
        binding.tvCurrentTheme.text = when (currentTheme) {
            ThemeManager.ColorTheme.BLUE -> "Mavi"
            ThemeManager.ColorTheme.GREEN -> "Yeşil"
            ThemeManager.ColorTheme.PURPLE -> "Mor"
            ThemeManager.ColorTheme.ORANGE -> "Turuncu"
            ThemeManager.ColorTheme.RED -> "Kırmızı"
        }

        // Handle dark mode toggle
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            val newMode = if (isChecked) {
                ThemeManager.ThemeMode.DARK
            } else {
                ThemeManager.ThemeMode.LIGHT
            }
            ThemeManager.setThemeMode(requireContext(), newMode)
            requireActivity().recreate()
        }

        // Handle color theme click
        binding.layoutColorTheme.setOnClickListener {
            showColorThemePicker()
        }
    }

    private fun showColorThemePicker() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_theme_picker, null)
        val radioGroup = dialogView.findViewById<RadioGroup>(R.id.radio_group_themes)

        // Set current selection
        val currentTheme = ThemeManager.getColorTheme(requireContext())
        when (currentTheme) {
            ThemeManager.ColorTheme.BLUE -> dialogView.findViewById<RadioButton>(R.id.radio_theme_blue).isChecked = true
            ThemeManager.ColorTheme.GREEN -> dialogView.findViewById<RadioButton>(R.id.radio_theme_green).isChecked = true
            ThemeManager.ColorTheme.PURPLE -> dialogView.findViewById<RadioButton>(R.id.radio_theme_purple).isChecked = true
            ThemeManager.ColorTheme.ORANGE -> dialogView.findViewById<RadioButton>(R.id.radio_theme_orange).isChecked = true
            ThemeManager.ColorTheme.RED -> dialogView.findViewById<RadioButton>(R.id.radio_theme_red).isChecked = true
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialogView.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }

        dialogView.findViewById<Button>(R.id.btn_apply).setOnClickListener {
            val selectedId = radioGroup.checkedRadioButtonId
            val selectedTheme = when (selectedId) {
                R.id.radio_theme_blue -> ThemeManager.ColorTheme.BLUE
                R.id.radio_theme_green -> ThemeManager.ColorTheme.GREEN
                R.id.radio_theme_purple -> ThemeManager.ColorTheme.PURPLE
                R.id.radio_theme_orange -> ThemeManager.ColorTheme.ORANGE
                R.id.radio_theme_red -> ThemeManager.ColorTheme.RED
                else -> ThemeManager.ColorTheme.BLUE
            }

            dialog.dismiss()

            // Save theme
            ThemeManager.setColorTheme(requireContext(), selectedTheme)

            // Restart activity completely
            val intent = Intent(requireContext(), requireActivity()::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            startActivity(intent)
            requireActivity().finish()
        }

        dialog.show()
    }

    private fun setupSecuritySettings() {
        // Load PIN status
        binding.switchPin.isChecked = securityManager.isPINEnabled()
        binding.tvPinStatus.text = if (binding.switchPin.isChecked) "Açık" else "Kapalı"

        // PIN toggle
        binding.switchPin.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                val intent = Intent(requireContext(), PINActivity::class.java)
                intent.putExtra("setup", true)
                startActivity(intent)
            } else {
                AlertDialog.Builder(requireContext())
                    .setTitle("PIN Korumasını Kapat")
                    .setMessage("PIN korumasını kaldırmak istediğinizden emin misiniz?")
                    .setPositiveButton("Kapat") { _, _ ->
                        securityManager.removePIN()
                        binding.tvPinStatus.text = "Kapalı"
                        Toast.makeText(requireContext(), "PIN koruması kaldırıldı", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("İptal") { _, _ ->
                        binding.switchPin.isChecked = true
                    }
                    .show()
            }
        }

        // Biometric toggle
        val biometricCapability = BiometricAuthManager.canAuthenticate(requireContext())
        binding.switchBiometric.isEnabled = biometricCapability == BiometricAuthManager.BiometricCapability.AVAILABLE
        binding.switchBiometric.isChecked = BiometricAuthManager.isBiometricEnabled(requireContext())

        // Show message if biometric not available
        if (biometricCapability != BiometricAuthManager.BiometricCapability.AVAILABLE) {
            Toast.makeText(requireContext(),
                BiometricAuthManager.getCapabilityMessage(biometricCapability),
                Toast.LENGTH_LONG).show()
        }

        binding.switchBiometric.setOnCheckedChangeListener { _, isChecked ->
            BiometricAuthManager.setBiometricEnabled(requireContext(), isChecked)
            Toast.makeText(requireContext(),
                if (isChecked) "Biyometrik giriş açıldı" else "Biyometrik giriş kapatıldı",
                Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadUserInfo() {
        val prefs = requireContext().getSharedPreferences("bts_data", Context.MODE_PRIVATE)
        val firstName = prefs.getString("user_first_name", "")
        val lastName = prefs.getString("user_last_name", "")
        val email = prefs.getString("user_email", "")

        if (!firstName.isNullOrEmpty() && !lastName.isNullOrEmpty()) {
            binding.tvUserName.text = "$firstName $lastName"
        } else {
            binding.tvUserName.text = "Kullanıcı"
        }

        if (!email.isNullOrEmpty()) {
            binding.tvUserEmail.text = email
        } else {
            binding.tvUserEmail.visibility = View.GONE
        }
    }

    private fun loadSalaryDay() {
        val prefs = requireContext().getSharedPreferences("bts_data", Context.MODE_PRIVATE)
        val salaryDay = prefs.getInt("salary_day", 1)
        binding.tvSalaryDay.text = "Her ayın $salaryDay. günü"
    }
    
    private fun showSalaryDayPicker() {
        val prefs = requireContext().getSharedPreferences("bts_data", Context.MODE_PRIVATE)
        val currentSalaryDay = prefs.getInt("salary_day", 25)
        
        val picker = NumberPicker(requireContext()).apply {
            minValue = 1
            maxValue = 28 // Safer to use 1-28 for all months
            value = currentSalaryDay
            wrapSelectorWheel = false
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("Maaş Günü Seçin")
            .setMessage("Her ayın kaçında maaş alıyorsunuz?")
            .setView(picker)
            .setPositiveButton("Kaydet") { _, _ ->
                val newSalaryDay = picker.value
                prefs.edit().putInt("salary_day", newSalaryDay).apply()
                loadSalaryDay()
                Toast.makeText(requireContext(), "Maaş günü $newSalaryDay olarak kaydedildi", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
    
    private fun createBackup() {
        try {
            val backupFile = backupManager.createBackup()
            
            // Share backup file
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                backupFile
            )
            
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "BTS Yedek - ${backupFile.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            startActivity(Intent.createChooser(shareIntent, "Yedeği Kaydet"))
            
            Toast.makeText(requireContext(), "✓ Yedek oluşturuldu: ${backupFile.name}", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            android.util.Log.e("SettingsFragment", "Backup failed: ${e.message}")
            e.printStackTrace()
            Toast.makeText(requireContext(), "❌ Yedek oluşturulamadı: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun selectBackupFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "application/json"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        selectFileLauncher.launch(intent)
    }
    
    private fun restoreFromUri(uri: Uri) {
        try {
            val json = requireContext().contentResolver.openInputStream(uri)?.bufferedReader().use { it?.readText() }
            
            if (json == null) {
                Toast.makeText(requireContext(), "❌ Dosya okunamadı", Toast.LENGTH_SHORT).show()
                return
            }
            
            // Show backup info
            val backupInfo = backupManager.getBackupInfo(json)
            if (backupInfo == null) {
                Toast.makeText(requireContext(), "❌ Geçersiz yedek dosyası", Toast.LENGTH_LONG).show()
                return
            }
            
            // Confirm restore
            AlertDialog.Builder(requireContext())
                .setTitle("Yedeği Geri Yükle")
                .setMessage("$backupInfo\n\n⚠️ Mevcut tüm veriler silinecek ve yedekteki veriler geri yüklenecek!\n\nDevam etmek istiyor musunuz?")
                .setPositiveButton("Geri Yükle") { _, _ ->
                    if (backupManager.restoreBackup(json)) {
                        // Reload app
                        Toast.makeText(requireContext(), "✓ Yedek geri yüklendi. Uygulama yenileniyor...", Toast.LENGTH_SHORT).show()
                        requireActivity().recreate()
                    }
                }
                .setNegativeButton("İptal", null)
                .show()
        } catch (e: Exception) {
            android.util.Log.e("SettingsFragment", "Restore failed: ${e.message}")
            e.printStackTrace()
            Toast.makeText(requireContext(), "❌ Hata: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun showClearAllDataDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("⚠️ TEHLİKELİ İŞLEM")
            .setMessage("TÜM VERİLER SİLİNECEK!\n\n• Tüm gelirler\n• Tüm kredi kartları\n• Tüm borçlar\n• Tüm ödemeler\n• Tüm geçmiş\n\nBu işlem GERİ ALINAMAZ!\n\nDevam etmek istediğinizden EMİN MİSİNİZ?")
            .setPositiveButton("EVET, TÜM VERİLERİ SİL") { _, _ ->
                showFinalConfirmation()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
    
    private fun showFinalConfirmation() {
        AlertDialog.Builder(requireContext())
            .setTitle("SON ONAY")
            .setMessage("Bu işlem geri alınamaz!\n\nSon kez soruyoruz: Tüm verileri silmek istediğinizden emin misiniz?")
            .setPositiveButton("EVET, EMİNİM") { _, _ ->
                clearAllData()
            }
            .setNegativeButton("Hayır", null)
            .show()
    }
    
    private fun clearAllData() {
        try {
            val prefs = requireContext().getSharedPreferences("bts_data", Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
            
            Toast.makeText(requireContext(), "✓ Tüm veriler silindi", Toast.LENGTH_SHORT).show()
            requireActivity().recreate()
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "❌ Hata: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun createTestData() {
        AlertDialog.Builder(requireContext())
            .setTitle("🧪 Test Verisi Oluştur")
            .setMessage("Son 6 ay için otomatik test verisi oluşturulacak:\n\n• Aylık gelir (maaş)\n• Rastgele yan gelirler\n• 5-15 gider/ay\n• 2-3 kredi kartı\n• 1-2 borç\n• Otomatik ödemeler\n\nMevcut verileriniz silinmeyecek, yeni veriler eklenecek.\n\nDevam etmek istiyor musunuz?")
            .setPositiveButton("Oluştur") { _, _ ->
                try {
                    val prefs = requireContext().getSharedPreferences("bts_data", Context.MODE_PRIVATE)
                    val salaryDay = prefs.getInt("salary_day", 25)
                    
                    val result = TestDataGenerator.generateTestData(dataManager, salaryDay)
                    
                    val message = "✅ Test verisi oluşturuldu!\n\n" +
                            "📊 ${result.incomesCreated} gelir\n" +
                            "💸 ${result.expensesCreated} gider\n" +
                            "💳 ${result.cardsCreated} kredi kartı\n" +
                            "🏦 ${result.debtsCreated} borç\n" +
                            "✔️ ${result.paymentsCreated} ödeme\n\n" +
                            "Ana sayfaya dönüp verileri kontrol edin!"
                    
                    AlertDialog.Builder(requireContext())
                        .setTitle("🎉 Başarılı")
                        .setMessage(message)
                        .setPositiveButton("Tamam") { _, _ ->
                            requireActivity().recreate()
                        }
                        .show()
                        
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "❌ Hata: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }
    
    private fun clearTestData() {
        AlertDialog.Builder(requireContext())
            .setTitle("🗑️ Test Verisini Temizle")
            .setMessage("Tüm test verileri silinecek:\n\n• Test gelirleri\n• Test giderleri\n• Test kredi kartları\n• Test borçları\n• Test ödemeleri\n\n⚠️ Sadece 'test_' ile başlayan veriler silinecek. Kendi eklediğiniz gerçek veriler etkilenmeyecek.\n\nDevam etmek istiyor musunuz?")
            .setPositiveButton("Temizle") { _, _ ->
                try {
                    val result = TestDataGenerator.clearTestData(dataManager)
                    
                    val message = "✅ Test verisi temizlendi!\n\n" +
                            "🗑️ ${result.incomesCreated} gelir\n" +
                            "🗑️ ${result.expensesCreated} gider\n" +
                            "🗑️ ${result.cardsCreated} kredi kartı\n" +
                            "🗑️ ${result.debtsCreated} borç\n" +
                            "🗑️ ${result.paymentsCreated} ödeme silindi"
                    
                    AlertDialog.Builder(requireContext())
                        .setTitle("🎉 Temizlendi")
                        .setMessage(message)
                        .setPositiveButton("Tamam") { _, _ ->
                            requireActivity().recreate()
                        }
                        .show()
                        
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "❌ Hata: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}

