# 💰 BTS - Bütçe Takip Sistemi

<div align="center">

![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-0095D5?&style=for-the-badge&logo=kotlin&logoColor=white)
![Material Design](https://img.shields.io/badge/Material%20Design-757575?style=for-the-badge&logo=material-design&logoColor=white)

**Modern Android Bütçe Takip Uygulaması **

[Özellikler](#-özellikler) • [Kurulum](#-kurulum) • [Ekran Görüntüleri](#-ekran-görüntüleri) • [Lisans](#-lisans)

</div>

---

## 📱 Hakkında

BTS (Bütçe Takip Sistemi), kişisel finanslarınızı yönetmenize yardımcı olan kapsamlı bir Android uygulamasıdır. Kredi kartı borçları, kişisel borçlar, faturalar ve günlük harcamalarınızı tek bir yerden takip edebilirsiniz.

---

## ✨ Özellikler

### 🔐 Güvenlik
- **Biyometrik Kilitleme**: Parmak izi ve yüz tanıma desteği
- **PIN Koruması**: 4 haneli PIN ile uygulama kilidi
- **Veri Şifreleme**: AES256-GCM ile şifrelenmiş veri depolama

### 💳 Kredi Kartı Yönetimi
- Kredi kartı ekleme ve takibi
- Taksitli alışveriş desteği
- Hesap kesim ve son ödeme tarihi takibi
- Aylık taksit ödemeleri
- Kart bazlı ödeme geçmişi

### 💸 Borç Takibi
- Kişisel borç yönetimi
- Taksitli/tek seferde ödeme
- Vadeli/vadesiz borç seçenekleri
- Kişi bazlı borç takibi

### 💰 Bütçe Yönetimi
- **Kategori Bazlı Bütçe Limitleri** (Yeni!)
- Aylık harcama limitleri
- Bütçe aşım uyarıları
- Gerçek zamanlı bütçe kontrolü

### 🔔 Hatırlatıcılar
- **Otomatik Ödeme Bildirimleri** (Yeni!)
- Günlük ödeme kontrolleri (her gün 09:00)
- Vade yaklaşım uyarıları (3 gün öncesinden)
- Gecikmiş ödeme uyarıları

### 📊 Raporlama
- Gelir/Gider analizi
- Kategori bazlı harcama raporları
- Aylık/yıllık özetler
- PDF ve CSV export

### 🧾 Fatura Yönetimi
- Tekrarlayan faturalar
- Otomatik ödeme kaydı
- Fatura türleri (Elektrik, Su, Doğalgaz, İnternet vb.)

### 🎨 Özelleştirme
- **5 Farklı Renk Teması**:
  - 🔵 Mavi (Varsayılan)
  - 🟢 Yeşil
  - 🟣 Mor
  - 🟠 Turuncu
  - 🔴 Kırmızı
- 🌙 Karanlık Mod
- Özelleştirilebilir kategoriler

### 💾 Yedekleme & Geri Yükleme
- JSON formatında yedekleme
- Tam veri geri yükleme
- Manuel yedekleme sistemi

---

## 🆕 Yeni Özellikler (v1.2.0)

### 1. 🔐 Biyometrik Kilitleme
- Parmak izi ile uygulama açma
- Yüz tanıma desteği
- Cihaz uyumluluğu kontrolü
- Ayarlardan aktif/pasif yapabilme

### 2. 💰 Kategori Bütçe Limitleri
- Her kategori için aylık limit belirleme
- Gerçek zamanlı bütçe takibi
- 4 seviyeli uyarı sistemi:
  - 📊 %50-75: Dikkat
  - ⚠️ %75-90: Uyarı
  - 🚨 %90+: Kritik
  - 🔴 %100+: Limit Aşıldı
- Limit aşımında onay dialogu

### 3. 🔔 Android Bildirimleri
- WorkManager ile günlük kontrol
- Her sabah 09:00'da otomatik çalışma
- 3 tip bildirim:
  - Vade yaklaşım (1-3 gün)
  - Bugün ödenecek
  - Gecikmiş ödemeler
- Bildirime tıklayınca uygulama açılır

---

## 🛠 Teknolojiler

### Core
- **Language**: Kotlin
- **Min SDK**: 24 (Android 7.0)
- **Target SDK**: 34 (Android 14)
- **Architecture**: MVVM

### Libraries
- **UI**: Material Design 3
- **Navigation**: Navigation Component
- **Lifecycle**: ViewModel, LiveData
- **Security**:
  - EncryptedSharedPreferences
  - BiometricPrompt API
- **Background**: WorkManager
- **Charts**: MPAndroidChart
- **Storage**: SharedPreferences (Encrypted)
- **Serialization**: Gson

### Gradle Dependencies
```gradle
// Core
implementation 'androidx.core:core-ktx:1.12.0'
implementation 'com.google.android.material:material:1.11.0'

// Architecture
implementation 'androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0'
implementation 'androidx.navigation:navigation-fragment-ktx:2.7.6'

// Security
implementation 'androidx.security:security-crypto:1.1.0-alpha06'
implementation 'androidx.biometric:biometric:1.1.0'

// Background Tasks
implementation 'androidx.work:work-runtime-ktx:2.9.0'

// Charts
implementation 'com.github.PhilJay:MPAndroidChart:v3.1.0'
```

---

## 📥 Kurulum

### Gereksinimler
- Android Studio Arctic Fox (2020.3.1) veya üzeri
- JDK 17
- Android SDK 34
- Gradle 8.0+

### Adımlar

1. **Projeyi klonlayın**
```bash
git clone https://github.com/KULLANICI_ADINIZ/BTS-Budget-App.git
cd BTS-Budget-App
```

2. **Android Studio'da açın**
- Android Studio → Open → `android` klasörünü seçin

3. **Gradle Sync**
- Otomatik başlayacaktır
- Veya: File → Sync Project with Gradle Files

4. **Build & Run**
- Run → Run 'app'
- Veya kısayol: `Shift + F10`

---

## 📸 Ekran Görüntüleri

*(Buraya ekran görüntüleri ekleyin)*

---

## 📁 Proje Yapısı

```
BTS2 - Claude/
├── android/
│   ├── app/
│   │   ├── src/
│   │   │   ├── main/
│   │   │   │   ├── kotlin/com/bts/app/
│   │   │   │   │   ├── data/              # Data models & DataManager
│   │   │   │   │   ├── ui/                # UI (Fragments, ViewModels)
│   │   │   │   │   ├── security/          # PIN, Biometric, Encryption
│   │   │   │   │   ├── notification/      # WorkManager, Notifications
│   │   │   │   │   ├── backup/            # Backup & Restore
│   │   │   │   │   ├── utils/             # Utilities
│   │   │   │   │   └── MainActivity.kt
│   │   │   │   ├── res/                   # Resources
│   │   │   │   └── AndroidManifest.xml
│   │   └── build.gradle
│   ├── build.gradle
│   └── ...
├── NEW_FEATURES.md          # Yeni özellikler dokümantasyonu
├── GITHUB_YUKLE.md          # GitHub yükleme rehberi
└── README.md                # Bu dosya
```

---

## 🎯 Kullanım

### İlk Kurulum
1. Uygulamayı açın
2. İsteğe bağlı: Güvenlik ayarlarından PIN/Biyometrik kilidi aktifleştirin
3. Ana sayfada "+" butonuna basın
4. Kredi kartı, borç veya fatura ekleyin

### Kategori Bütçe Limiti Ekleme
1. Kategoriler → Kategori seç
2. "Aylık Bütçe" alanına limit girin
3. Kaydet
4. Yeni harcama eklerken limit kontrolü otomatik yapılır

### Bildirim Ayarları
- Bildirimler otomatik aktif
- Her gün 09:00'da çalışır
- Android ayarlarından özelleştirebilirsiniz

---

## 🤝 Katkıda Bulunma

Katkılarınızı bekliyoruz! Lütfen şu adımları izleyin:

1. Fork edin
2. Feature branch oluşturun (`git checkout -b feature/AmazingFeature`)
3. Commit edin (`git commit -m 'feat: Add some AmazingFeature'`)
4. Push edin (`git push origin feature/AmazingFeature`)
5. Pull Request açın

---

## 🐛 Bilinen Sorunlar

- [ ] Android 6.0 altında biyometrik çalışmaz (API 23 limiti)
- [ ] Bazı cihazlarda WorkManager gecikme yapabilir (pil optimizasyonu)
- [ ] Çok uzun kategori isimleri taşabilir

---

## 📝 Değişiklik Geçmişi

### v1.2.0 (2026-01-17)
- ✨ Biyometrik kilitleme eklendi
- ✨ Kategori bütçe limitleri
- ✨ Android bildirim sistemi (WorkManager)
- 🐛 Tarih hesaplama hatası düzeltildi
- 🎨 Sayı formatlaması iyileştirildi (max 2 decimal)
- 🔧 Taksit seçimi ay bazlı yapıldı

### v1.1.0
- İlk stabil sürüm
- Temel özellikler

---

## 📄 Lisans

```
MIT License

Copyright (c) 2026 [İsminiz]

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

---

## 👨‍💻 Geliştirici

**İsim:** [İsminiz]
**Email:** [emailiniz@gmail.com]
**GitHub:** [@kullaniciadi](https://github.com/kullaniciadi)

---

## 📞 İletişim

Sorularınız için:
- 📧 Email: [emailiniz@gmail.com]
- 💬 GitHub Issues: [Issues](https://github.com/KULLANICI_ADINIZ/BTS-Budget-App/issues)

---

## 🙏 Teşekkürler

- [Material Design](https://material.io/) - UI/UX
- [MPAndroidChart](https://github.com/PhilJay/MPAndroidChart) - Grafik kütüphanesi
- [Android Jetpack](https://developer.android.com/jetpack) - Architecture components

---

<div align="center">

**⭐ Projeyi beğendiyseniz yıldız vermeyi unutmayın!**

Made with ❤️ in Turkey 🇹🇷

</div>
 
