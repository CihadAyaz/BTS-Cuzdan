# BTS Shared Module

Bu klasör iOS ve Android arasında paylaşılacak kod yapısını içerir.

## Yapı

```
shared/
├── models/          # Veri modelleri (JSON uyumlu)
├── api/            # API tanımları
├── constants/      # Sabitler
└── utils/          # Yardımcı fonksiyonlar
```

## iOS Entegrasyonu

iOS projesi için bu yapı Swift'e dönüştürülmelidir:

1. **Models**: Codable protokolü ile
2. **API**: URLSession veya Alamofire ile
3. **Storage**: UserDefaults + Keychain

## Veri Senkronizasyonu

Firebase veya custom backend ile senkronizasyon için:

```swift
// iOS Örnek
struct SyncService {
    func syncData() async throws {
        // Pull from server
        // Merge with local
        // Push changes
    }
}
```

## API Endpoints

| Endpoint | Method | Description |
|----------|--------|-------------|
| /auth/login | POST | Kullanıcı girişi |
| /auth/register | POST | Kayıt |
| /sync/pull | GET | Veri çekme |
| /sync/push | POST | Veri gönderme |
| /rates/gold | GET | Altın fiyatları |
| /rates/currency | GET | Döviz kurları |


