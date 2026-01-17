# Taksit Seçim Sistemi Güncelleme

## 📋 Değişiklik Özeti

Taksitli kredi kartı ödemelerinde "Kaç taksit ödenecek?" seçiminden "Hangi ayları ödeyeceksiniz?" seçimine geçildi.

## 🎯 Amaç

Kullanıcıların taksitli ödemelerde:
- Belirli sayıda taksit yerine
- Belirli ayları seçerek ödeme yapabilmesi
- Her ayı görebilmesi (Ocak 2026, Şubat 2026, vb.)
- İstediği ayları checkbox ile seçebilmesi

## 📝 Değişiklikler

### 1. dialog_payment.xml

**Önce:**
```xml
<TextView
    android:text="Kaç Taksit Ödenecek?" />
<LinearLayout
    android:id="@+id/installment_buttons_container"
    android:orientation="horizontal" />
```

**Sonra:**
```xml
<TextView
    android:text="Hangi Ayları Ödeyeceksiniz?" />
<ScrollView
    android:maxHeight="200dp">
    <LinearLayout
        android:id="@+id/installment_months_container"
        android:orientation="vertical">
        <!-- Ay checkboxları dinamik olarak eklenecek -->
    </LinearLayout>
</ScrollView>
```

**Değişiklikler:**
- Başlık değişti: "Kaç Taksit Ödenecek?" → "Hangi Ayları Ödeyeceksiniz?"
- Container ID değişti: `installment_buttons_container` → `installment_months_container`
- Orientation değişti: `horizontal` → `vertical`
- ScrollView eklendi (çok ay olduğunda scroll edilebilir)
- maxHeight="200dp" eklendi

---

### 2. HomeFragment.kt

#### 2.1 Import Eklendi
```kotlin
import android.widget.CheckBox
```

#### 2.2 Container Referansı Güncellendi
**Satır 2061:**
```kotlin
// Önce
val installmentButtonsContainer = dialogView.findViewById<LinearLayout>(R.id.installment_buttons_container)

// Sonra
val installmentMonthsContainer = dialogView.findViewById<LinearLayout>(R.id.installment_months_container)
```

#### 2.3 Checkbox Oluşturma Kodu (Satır 2077-2131)

**Önce:**
```kotlin
// Taksitli kart ise taksit seçici göster
var selectedInstallmentCount = 1
if (card.installments > 1 && remainingInstallments > 0) {
    installmentContainer.visibility = View.VISIBLE
    installmentButtonsContainer.removeAllViews()

    // Kalan taksitleri buton olarak ekle (maksimum 6 taksit göster)
    val maxInstallmentsToShow = minOf(remainingInstallments, 6)
    for (i in 1..maxInstallmentsToShow) {
        val button = MaterialButton(requireContext()).apply {
            text = "$i"
            // Button styling...
            setOnClickListener { btn ->
                // Select button logic
                selectedInstallmentCount = i
                val paymentAmount = i * card.monthlyPayment
                etPaymentAmount.setText(paymentAmount.toString())
            }
        }
        installmentButtonsContainer.addView(button)
    }
}
```

**Sonra:**
```kotlin
// Taksitli kart ise ay seçici göster
val selectedMonths = mutableListOf<Int>() // Track indices of selected checkboxes
if (card.installments > 1 && remainingInstallments > 0) {
    installmentContainer.visibility = View.VISIBLE
    installmentMonthsContainer.removeAllViews()

    val monthNames = arrayOf("", "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
                            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")

    // Calculate starting month for remaining installments
    val startMonth = Calendar.getInstance().apply {
        set(Calendar.MONTH, card.statementMonth - 1)
        set(Calendar.YEAR, card.statementYear)
        // Add paid installments to get to first unpaid month
        add(Calendar.MONTH, paidInstallmentCount)
    }

    // Generate checkboxes for each remaining installment month
    for (i in 0 until remainingInstallments) {
        val installmentMonth = (startMonth.clone() as Calendar).apply {
            add(Calendar.MONTH, i)
        }

        val monthIndex = installmentMonth.get(Calendar.MONTH) + 1 // 1-based
        val year = installmentMonth.get(Calendar.YEAR)
        val monthName = monthNames[monthIndex]

        val checkbox = CheckBox(requireContext()).apply {
            text = "$monthName $year - ${card.monthlyPayment.toTurkishLira()}"
            textSize = 16f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
            setPadding(16, 16, 16, 16)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 8)
            }

            setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    selectedMonths.add(i)
                } else {
                    selectedMonths.remove(i)
                }

                // Update payment amount based on selected months
                val totalAmount = selectedMonths.size * card.monthlyPayment
                etPaymentAmount.setText(ValidationUtils.roundToTwoDecimals(totalAmount).toString())
            }
        }
        installmentMonthsContainer.addView(checkbox)
    }
}
```

---

## 🔧 Teknik Detaylar

### Ay Hesaplama Mantığı

1. **Başlangıç Ayı:**
   ```kotlin
   val startMonth = Calendar.getInstance().apply {
       set(Calendar.MONTH, card.statementMonth - 1)
       set(Calendar.YEAR, card.statementYear)
       add(Calendar.MONTH, paidInstallmentCount)
   }
   ```
   - Kartın hesap kesim ayından başla
   - Ödenen taksit sayısı kadar ay ekle
   - İlk ödenmemiş aya ulaş

2. **Her Taksit İçin Ay Hesapla:**
   ```kotlin
   val installmentMonth = (startMonth.clone() as Calendar).apply {
       add(Calendar.MONTH, i)
   }
   ```
   - Başlangıç ayından itibaren her taksit için bir ay ekle

3. **Ay İsmi:**
   ```kotlin
   val monthIndex = installmentMonth.get(Calendar.MONTH) + 1 // 1-based
   val monthName = monthNames[monthIndex]
   ```
   - Calendar.MONTH (0-based) → monthNames indeksi (1-based)

### Checkbox Metni Formatı

```kotlin
text = "$monthName $year - ${card.monthlyPayment.toTurkishLira()}"
```

**Örnek:**
- "Ocak 2026 - ₺1.234,56"
- "Şubat 2026 - ₺1.234,56"
- "Mart 2026 - ₺1.234,56"

### Çoklu Seçim Takibi

```kotlin
val selectedMonths = mutableListOf<Int>()

setOnCheckedChangeListener { _, isChecked ->
    if (isChecked) {
        selectedMonths.add(i)
    } else {
        selectedMonths.remove(i)
    }

    val totalAmount = selectedMonths.size * card.monthlyPayment
    etPaymentAmount.setText(ValidationUtils.roundToTwoDecimals(totalAmount).toString())
}
```

- Seçili checkbox'lar `selectedMonths` listesinde tutulur
- Her değişiklikte toplam tutar güncellenir
- 2 ay seçili → `etPaymentAmount = 2 * monthlyPayment`

---

## ✅ Kullanıcı Deneyimi

### Önce:
1. Dialog açılır
2. "Kaç Taksit Ödenecek?" sorusu
3. 1, 2, 3, 4, 5, 6 butonları (yatay)
4. Kullanıcı bir sayı seçer (örn: 3)
5. Tutar otomatik hesaplanır (3 * aylık taksit)

### Sonra:
1. Dialog açılır
2. "Hangi Ayları Ödeyeceksiniz?" sorusu
3. Her ay için checkbox (dikey scroll):
   - ☐ Ocak 2026 - ₺1.234,56
   - ☐ Şubat 2026 - ₺1.234,56
   - ☐ Mart 2026 - ₺1.234,56
   - ☐ Nisan 2026 - ₺1.234,56
4. Kullanıcı istediği ayları seçer (örn: Ocak + Mart)
5. Tutar otomatik hesaplanır (2 * aylık taksit)

---

## 📊 Avantajlar

| Özellik | Önce | Sonra |
|---------|------|-------|
| Seçim Yöntemi | Sayı seçimi (1,2,3...) | Ay seçimi (Ocak, Şubat...) |
| Görünürlük | Hangi aylar olduğu belli değil | Her ay açıkça görünüyor |
| Esneklik | Sadece ardışık taksitler | İstediği ayları seçebilir |
| Bilgilendirme | Sadece sayı | Ay, yıl ve tutar |
| Scroll | Yatay (sınırlı alan) | Dikey (scroll edilebilir) |

---

## 🧪 Test Senaryoları

### Senaryo 1: 4 Taksitli Kart
**Durum:**
- Toplam taksit: 4
- Kalan taksit: 4
- Başlangıç: Ocak 2026

**Beklenen:**
- ☐ Ocak 2026 - ₺1.000,00
- ☐ Şubat 2026 - ₺1.000,00
- ☐ Mart 2026 - ₺1.000,00
- ☐ Nisan 2026 - ₺1.000,00

**Test:**
1. Ocak + Mart seç → Tutar: ₺2.000,00
2. Hepsini seç → Tutar: ₺4.000,00
3. Sadece Nisan seç → Tutar: ₺1.000,00

### Senaryo 2: 12 Taksitli Kart, 2 Ödendi
**Durum:**
- Toplam taksit: 12
- Ödenen: 2
- Kalan: 10
- Başlangıç: Ocak 2026 (ama 2 ödendi → Mart 2026'dan başlar)

**Beklenen:**
- ☐ Mart 2026 - ₺500,00
- ☐ Nisan 2026 - ₺500,00
- ☐ Mayıs 2026 - ₺500,00
- ... (10 ay)
- ☐ Aralık 2026 - ₺500,00

**Test:**
- Scroll çalışıyor mu?
- maxHeight="200dp" uygulanıyor mu?

### Senaryo 3: Yıl Değişimi
**Durum:**
- Başlangıç: Kasım 2026
- Kalan: 4 taksit

**Beklenen:**
- ☐ Kasım 2026 - ₺800,00
- ☐ Aralık 2026 - ₺800,00
- ☐ Ocak 2027 - ₺800,00
- ☐ Şubat 2027 - ₺800,00

**Test:**
- Yıl geçişi doğru hesaplanıyor mu?

---

## 🐛 Potansiyel Sorunlar ve Çözümleri

### Sorun 1: Checkbox'lar görünmüyor
**Çözüm:** textSize ve padding eklendi
```kotlin
textSize = 16f
setPadding(16, 16, 16, 16)
```

### Sorun 2: Çok fazla ay varsa taşma
**Çözüm:** ScrollView ve maxHeight eklendi
```xml
<ScrollView android:maxHeight="200dp">
```

### Sorun 3: Tutar güncellenmesi
**Çözüm:** Her checkbox değişiminde güncelle
```kotlin
setOnCheckedChangeListener { _, isChecked ->
    // Update selectedMonths list
    val totalAmount = selectedMonths.size * card.monthlyPayment
    etPaymentAmount.setText(...)
}
```

### Sorun 4: Yanlış ay hesaplanması
**Çözüm:** Calendar.clone() kullan
```kotlin
val installmentMonth = (startMonth.clone() as Calendar).apply {
    add(Calendar.MONTH, i)
}
```

---

## 📅 Tarih

**Tarih:** 13 Ocak 2026
**Durum:** ✅ Tamamlandı
**Etkilenen Dosyalar:**
- `dialog_payment.xml` (layout değişikliği)
- `HomeFragment.kt` (checkbox mantığı)

---

## 🔄 Sonraki Adımlar

1. ✅ Build kontrolü
2. ⏳ UI test (gerçek cihaz/emulator)
3. ⏳ Edge case testleri:
   - 1 taksitli kart (checkbox gösterilmemeli)
   - 0 kalan taksit (container gizli)
   - 20+ taksitli kart (scroll test)
   - Yıl değişimi (2026→2027)
4. ⏳ Kullanıcı geri bildirimi

---

## 💡 Notlar

- `selectedMonths` bir **MutableList<Int>** olarak tanımlandı (index takibi için)
- Her checkbox'un `i` değeri (0-based) liste içinde tutulur
- Tutar hesaplama: `selectedMonths.size * card.monthlyPayment`
- Number formatting: `toTurkishLira()` extension kullanılıyor
- Ay isimleri: Türkçe (Ocak, Şubat, Mart...)
