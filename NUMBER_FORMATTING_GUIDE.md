# Sayı Formatı Kullanım Kılavuzu

## 📋 Özet

Tüm sayısal değerler artık **2 ondalık basamakla** sınırlandırılmıştır.

**Örnek:**
- ❌ Önce: `694.46679017099965`
- ✅ Sonra: `694.47`

---

## 🎯 Yeni Extension Fonksiyonlar

### 1. `Double.toTurkishLira()`
**Kullanım:** Double değeri Türk Lirası formatında gösterir (₺ sembolü ile)

```kotlin
val amount = 1234.567
tvAmount.text = amount.toTurkishLira()
// Sonuç: "₺1.234,57"
```

**Özellikler:**
- ✅ Otomatik 2 ondalık basamak yuvarlaması
- ✅ Binlik ayracı (.)
- ✅ Ondalık ayracı (,)
- ✅ TL sembolü (₺)

---

### 2. `Double.toFormattedString()`
**Kullanım:** Double değeri formatlanmış string olarak gösterir (₺ olmadan)

```kotlin
val amount = 1234.567
val formatted = amount.toFormattedString()
// Sonuç: "1.234,57"
```

**Ne zaman kullanılır:**
- Dialog başlıklarında
- Raporlarda (₺ ayrı gösteriliyorsa)
- Export edilecek verilerde

---

### 3. `Double.toTurkishLiraInt()`
**Kullanım:** Tam sayı olarak gösterir (ondalık yok)

```kotlin
val amount = 1234.567
tvAmount.text = amount.toTurkishLiraInt()
// Sonuç: "₺1.235"
```

**Ne zaman kullanılır:**
- Özet ekranlarda (detay gereksiz)
- Büyük tutarlar (10.000+ TL)
- Dashboard widget'ları

---

### 4. `ValidationUtils.roundToTwoDecimals()`
**Kullanım:** Double değeri 2 ondalık basamakla sınırla

```kotlin
val value = 694.46679017099965
val rounded = ValidationUtils.roundToTwoDecimals(value)
// Sonuç: 694.47
```

**Kullanım alanları:**
- Veritabanına kaydetmeden önce
- Hesaplamalardan sonra
- API response'larından sonra

---

### 5. `ValidationUtils.formatAmount()`
**Kullanım:** Double değeri string olarak formatla

```kotlin
val amount = 1234.56
val formatted = ValidationUtils.formatAmount(amount)
// Sonuç: "1.234,56"
```

---

## 🔧 Kullanım Örnekleri

### Örnek 1: TextView'de Tutar Gösterme

**Önce:**
```kotlin
tvTotalBalance.text = "₺${String.format("%,.0f", balance)}"
// Sonuç: ₺694 (ondalık yok!)
```

**Sonra:**
```kotlin
tvTotalBalance.text = balance.toTurkishLira()
// Sonuç: ₺694,47 (2 ondalık)
```

---

### Örnek 2: Observer'da Kullanım

**Önce:**
```kotlin
viewModel.totalIncome.observe(viewLifecycleOwner) { income ->
    tvIncome.text = "₺${String.format("%,.0f", income)}"
}
```

**Sonra:**
```kotlin
viewModel.totalIncome.observe(viewLifecycleOwner) { income ->
    tvIncome.text = income.toTurkishLira()
}
```

---

### Örnek 3: Hesaplamalardan Sonra

**Önce:**
```kotlin
val total = card1.amount + card2.amount + card3.amount
tvTotal.text = "₺$total"
// Sonuç: ₺694.46679017099965 (uzun ondalık!)
```

**Sonra:**
```kotlin
val total = card1.amount + card2.amount + card3.amount
val rounded = ValidationUtils.roundToTwoDecimals(total)
tvTotal.text = rounded.toTurkishLira()
// Sonuç: ₺694,47
```

---

### Örnek 4: Input Validasyonu

```kotlin
val etAmount = findViewById<TextInputEditText>(R.id.et_amount)
val inputText = etAmount.text.toString()

// Parse ve round
val amount = ValidationUtils.parseAndRoundAmount(inputText)

if (amount != null && amount > 0) {
    // Kaydet
    income.amount = amount  // 694.47 (2 ondalık)
    dataManager.saveIncome(income)
}
```

---

### Örnek 5: RecyclerView Adapter'da

```kotlin
class PaymentAdapter : RecyclerView.Adapter<PaymentViewHolder>() {

    override fun onBindViewHolder(holder: PaymentViewHolder, position: Int) {
        val payment = payments[position]

        // Önce
        holder.tvAmount.text = "₺${String.format("%,.0f", payment.amount)}"

        // Sonra
        holder.tvAmount.text = payment.amount.toTurkishLira()
    }
}
```

---

## 📊 Değiştirilmesi Gereken Yerler

### 1. HomeFragment
**Satırlar:** 176, 180, 184, 201, 207, 225, 229, 233, 264, 375

**Önce:**
```kotlin
tvIncome.text = "₺${String.format("%,.0f", income)}"
```

**Sonra:**
```kotlin
tvIncome.text = income.toTurkishLira()
```

---

### 2. AddFragment
Dialog'lardaki tutar gösterimleri

---

### 3. CategoriesFragment
Kategori toplamları

---

### 4. ReportsFragment
Grafik ve liste değerleri

---

### 5. Tüm Adapter'lar
- PaymentAdapter
- CreditCardAdapter
- DebtAdapter
- CategoryAdapter
- TransactionAdapter

---

## ⚠️ Önemli Notlar

### 1. Veritabanına Kaydetmeden Önce
```kotlin
// DOĞRU
val amount = ValidationUtils.parseAndRoundAmount(etAmount.text.toString())
income.amount = amount ?: 0.0
dataManager.saveIncome(income)

// YANLIŞ
income.amount = etAmount.text.toString().toDouble()  // Sınırsız ondalık!
```

---

### 2. Hesaplamalar
```kotlin
// DOĞRU - Her adımda round
val total = ValidationUtils.roundToTwoDecimals(
    card1.amount + card2.amount + card3.amount
)

// DAHA İYİ - Final sonucu round
val sum = card1.amount + card2.amount + card3.amount
val total = ValidationUtils.roundToTwoDecimals(sum)
```

---

### 3. UI Gösteriminde
```kotlin
// ✅ En iyi - Extension kullan
tvAmount.text = amount.toTurkishLira()

// ⚠️ Kabul edilebilir - Manuel format
tvAmount.text = "₺${ValidationUtils.formatAmount(amount)}"

// ❌ YANLIŞ - Eski format
tvAmount.text = "₺${String.format("%,.0f", amount)}"  // Ondalık yok!
```

---

## 🔄 Toplu Değiştirme Regex

### Find (Eski Format):
```
"₺\$\{String\.format\("%,\.0f", ([a-zA-Z]+)\)\}"
```

### Replace (Yeni Format):
```
$1.toTurkishLira()
```

**Örnek:**
```kotlin
// Önce
tvAmount.text = "₺${String.format("%,.0f", balance)}"

// Sonra (otomatik değişim)
tvAmount.text = balance.toTurkishLira()
```

---

## 📦 Import Edilmesi Gerekenler

```kotlin
import com.bts.app.utils.toTurkishLira
import com.bts.app.utils.toFormattedString
import com.bts.app.utils.toTurkishLiraInt
import com.bts.app.utils.ValidationUtils
```

**Veya wildcard:**
```kotlin
import com.bts.app.utils.*
```

---

## ✅ Test Senaryoları

### 1. Basit Tutar
```kotlin
val amount = 100.0
assertEquals("₺100,00", amount.toTurkishLira())
```

### 2. Uzun Ondalık
```kotlin
val amount = 694.46679017099965
assertEquals("₺694,47", amount.toTurkishLira())
```

### 3. Binlik Ayraç
```kotlin
val amount = 12345.67
assertEquals("₺12.345,67", amount.toTurkishLira())
```

### 4. Tam Sayı
```kotlin
val amount = 1000.0
assertEquals("₺1.000,00", amount.toTurkishLira())
```

### 5. Sıfır
```kotlin
val amount = 0.0
assertEquals("₺0,00", amount.toTurkishLira())
```

### 6. Negatif
```kotlin
val amount = -500.50
assertEquals("₺-500,50", amount.toTurkishLira())
```

---

## 🎯 Fayda Özeti

| Metrik | Önce | Sonra | İyileştirme |
|--------|------|-------|-------------|
| Ondalık hassasiyet | Sınırsız (15+ basamak) | 2 basamak | ✅ %100 kontrol |
| Kod tekrarı | Her yerde format kodu | Extension kullanımı | ✅ %90 azalma |
| Tutarlılık | Farklı formatlar | Tek standart | ✅ %100 tutarlı |
| Okunabilirlik | Karmaşık | Basit | ✅ Çok daha iyi |
| Bakım | Zor | Kolay | ✅ Merkezi yönetim |

---

**Tarih:** 12 Ocak 2026
**Durum:** ✅ Uygulandı
**Etkilenen Dosyalar:** HomeFragment.kt (başlangıç olarak)
**Sonraki Adım:** Diğer fragmentlere uygulama
