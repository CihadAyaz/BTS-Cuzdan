# 🚀 GitHub'a Yükleme Rehberi

Bu rehber, BTS projesini GitHub'a yüklemeniz için adım adım talimatlar içermektedir.

---

## 📋 Ön Hazırlık

### 1. Git Kurulumu Kontrolü

Komut sat human:ırında (CMD veya PowerShell) şunu çalıştırın:

```bash
git --version
```

**Eğer hata verirse:**
- [Git'i buradan indirin](https://git-scm.com/download/win)
- Kurulumu tamamlayın
- Bilgisayarı yeniden başlatın

### 2. GitHub Hesabı

Eğer yoksa:
- [GitHub.com](https://github.com)'a gidin
- "Sign up" ile ücretsiz hesap oluşturun
- Email doğrulaması yapın

---

## 🎯 Adım Adım GitHub'a Yükleme

### ADIM 1: Git Ayarları (İlk Defa Kullanıyorsanız)

CMD veya PowerShell'de:

```bash
git config --global user.name "ADINIZ"
git config --global user.email "emailiniz@gmail.com"
```

**Örnek:**
```bash
git config --global user.name "Ahmet Yilmaz"
git config --global user.email "ahmet@gmail.com"
```

---

### ADIM 2: GitHub'da Yeni Repository Oluşturma

1. **GitHub.com**'a giriş yapın
2. Sağ üstte **"+" işaretine** tıklayın
3. **"New repository"** seçin
4. **Repository ayarları:**
   - Repository name: `BTS-Budget-App` (istediğiniz ismi verin)
   - Description: `Android bütçe takip uygulaması`
   - **Public** veya **Private** seçin
   - ❌ **"Add a README file" seçmeyin** (zaten var)
   - ❌ **".gitignore" seçmeyin** (zaten var)
   - ❌ **"Choose a license" seçmeyin**
5. **"Create repository"** butonuna tıklayın

---

### ADIM 3: Proje Klasöründe Git Başlatma

**Windows PowerShell veya CMD açın** ve şu komutları çalıştırın:

```bash
# Proje klasörüne gidin
cd "D:\BTS2 - Claude"

# Git'i başlatın
git init

# Tüm dosyaları ekleyin
git add .

# İlk commit
git commit -m "İlk commit: BTS Budget App v1.2.0 - Biyometrik, Bütçe Limiti, Bildirimler eklendi"
```

---

### ADIM 4: GitHub Repository'ye Bağlama

GitHub'daki repository sayfasından **HTTPS URL'sini** kopyalayın.

**Örnek URL:**
```
https://github.com/KULLANICI_ADINIZ/BTS-Budget-App.git
```

Şu komutları çalıştırın:

```bash
# GitHub repository'yi ekle
git remote add origin https://github.com/KULLANICI_ADINIZ/BTS-Budget-App.git

# Ana branch'i main olarak ayarla
git branch -M main

# Kodu GitHub'a yükle
git push -u origin main
```

---

### ADIM 5: GitHub Kimlik Doğrulama

İlk push'ta **kullanıcı adı ve şifre** isteyecek.

**ÖNEMLİ:** GitHub artık şifre kabul etmiyor, **Personal Access Token (PAT)** kullanmanız gerekiyor.

#### Personal Access Token Oluşturma:

1. GitHub.com → Sağ üst profil → **Settings**
2. Sol menüde en altta → **Developer settings**
3. **Personal access tokens** → **Tokens (classic)**
4. **Generate new token** → **Generate new token (classic)**
5. **Note**: "BTS App Upload"
6. **Expiration**: 90 days (veya No expiration)
7. **Select scopes**: ✅ **repo** (tümünü seçin)
8. **Generate token** butonuna tıklayın
9. **Token'ı kopyalayın** (bir daha gösterilmez!)

#### Token ile Push:

```bash
git push -u origin main
```

- **Username:** GitHub kullanıcı adınız
- **Password:** **PAT token'ınızı** yapıştırın (şifre değil!)

---

## ✅ Başarı Kontrolü

GitHub.com'daki repository sayfanızı yenileyin. Tüm dosyaları görmelisiniz:

```
BTS2 - Claude/
├── android/
│   ├── app/
│   │   ├── src/
│   │   ├── build.gradle
│   │   └── ...
│   ├── build.gradle
│   └── ...
├── NEW_FEATURES.md
├── GITHUB_YUKLE.md
├── README.md
└── ...
```

---

## 🔄 Gelecekte Güncellemeler Yapmak

Kod değiştirdikten sonra GitHub'a yüklemek için:

```bash
# Proje klasöründe
cd "D:\BTS2 - Claude"

# Değişiklikleri ekle
git add .

# Commit mesajı
git commit -m "Açıklama yazın (örn: Kategori bütçe limiti düzeltmesi)"

# GitHub'a yükle
git push
```

---

## 📝 .gitignore (Zaten Var)

Aşağıdaki dosyalar GitHub'a yüklenmez:

```
# Android
*.iml
.gradle
/local.properties
/.idea/
.DS_Store
/build
/captures
.externalNativeBuild
.cxx

# Keystore dosyaları (ASLA yüklemeyin!)
*.jks
*.keystore

# APK dosyaları (opsiyonel)
*.apk
```

---

## 🔒 Güvenlik Uyarıları

### ❌ ASLA GitHub'a Yüklemeyin:
1. **Keystore dosyaları** (.jks, .keystore)
2. **API anahtarları**
3. **Şifreler**
4. **Kişisel veriler**

### ✅ Keystore için Alternatif:
- Keystore dosyasını **güvenli bir yerde** saklayın (USB, şifreli disk)
- GitHub'a **yüklemeyin**
- Build script'te environment variable kullanın

---

## 📚 Git Komutları Özet

| Komut | Açıklama |
|-------|----------|
| `git status` | Değişiklikleri göster |
| `git add .` | Tüm değişiklikleri ekle |
| `git commit -m "mesaj"` | Commit oluştur |
| `git push` | GitHub'a yükle |
| `git pull` | GitHub'dan indir |
| `git log` | Commit geçmişi |
| `git branch` | Branch listesi |

---

## 🆘 Sorun Giderme

### Hata: "remote origin already exists"

```bash
git remote remove origin
git remote add origin https://github.com/KULLANICI_ADINIZ/BTS-Budget-App.git
```

### Hata: "Permission denied"

- Personal Access Token kullandığınızdan emin olun
- Token'ın **repo** yetkisine sahip olduğunu kontrol edin

### Hata: "fatal: not a git repository"

```bash
cd "D:\BTS2 - Claude"
git init
```

### Push Çok Yavaş

İlk push büyük dosyalar yüzünden yavaş olabilir (build klasörleri).

**.gitignore** dosyanızda bunlar zaten var mı kontrol edin:
```
/build
*.apk
```

---

## 🎨 README.md Önerisi

GitHub repository'nizde görünmesi için `README.md` oluşturun:

```markdown
# 💰 BTS - Bütçe Takip Sistemi

Android tabanlı kişisel finans yönetim uygulaması.

## ✨ Özellikler

- 🔐 Biyometrik Kilitleme (Parmak İzi/Yüz Tanıma)
- 💳 Kredi Kartı Takibi
- 💸 Borç Yönetimi
- 📊 Kategori Bazlı Bütçe Limitleri
- 🔔 Otomatik Ödeme Hatırlatıcıları
- 📈 Gelir/Gider Raporları
- 🌙 Karanlık Mod
- 🎨 5 Farklı Renk Teması

## 📱 Ekran Görüntüleri

(Ekran görüntüleri ekleyin)

## 🚀 Kurulum

1. Projeyi clone edin
2. Android Studio'da açın
3. Gradle sync yapın
4. Build edip çalıştırın

## 📄 Lisans

MIT License

## 👨‍💻 Geliştirici

[İsminiz]
```

---

## 🎉 Tebrikler!

Projeniz artık GitHub'da!

**Repository URL'niz:**
```
https://github.com/KULLANICI_ADINIZ/BTS-Budget-App
```

Bu URL'yi:
- CV'nizde gösterebilirsiniz
- Portfolio'nuza ekleyebilirsiniz
- Arkadaşlarınızla paylaşabilirsiniz

---

## 📞 Yardım

Takıldığınız yerler olursa:
- [GitHub Docs](https://docs.github.com)
- [Git Cheat Sheet](https://education.github.com/git-cheat-sheet-education.pdf)
- GitHub community

---

**Hazırlayan:** Claude AI Assistant
**Tarih:** 17 Ocak 2026
