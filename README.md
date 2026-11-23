# Şifre Kasam (Android & Windows)

**Zero-Knowledge (Sıfır Bilgi)** güvenlik mimarisine sahip, **internete hiç çıkmayan**, Android ve Windows masaüstü arasında QR kod + yerel şifreli tünel üzerinden çift taraflı senkronizasyon yapabilen kişisel şifre, link, banka ve kart kasası uygulaması.

---

## Temel Özellikler

### Güvenlik ve Kriptografi
- **Zero-Knowledge Mimari:** Ana Şifre hiçbir yerde (ne düz metin ne de doğrudan hash olarak) saklanmaz. Girişte **Argon2id** (64 MB bellek, 3 iterasyon) ile türetilen anahtar (KEK), yalnızca rastgele 256-bit veri anahtarını (DEK) çözmek için kullanılır.
- **Tam Şifreleme:** Tüm kasa verileri diskte (`vault.skv`) **AES-256-GCM** ile şifrelenmiş olarak tutulur.
- **Anti-Debug ve Ekran Koruması:**
  - **Android:** `FLAG_SECURE` (ekran görüntüsü ve son uygulamalar önizleme engeli), `Debug.isDebuggerConnected()` + `TracerPid` tespiti, arka plana atıldığında otomatik kilit ve RAM anahtar temizliği.
  - **Windows:** `SetWindowDisplayAffinity` (`WDA_EXCLUDEFROMCAPTURE`) ile ekran yakalama koruması, `IsDebuggerPresent()` ve JDWP kontrolleri.
- **Pano Koruması:** Kopyalanan şifre/IBAN bilgileri **30 saniye** sonra panodan otomatik silinir.
- **Biyometrik Giriş (Android):** Android Keystore donanım çipi (`setUserAuthenticationRequired`) üzerinden Parmak İzi / Yüz Tanıma ile kilit açma.

### İnternetsiz Çift Taraflı Senkronizasyon
- **QR Kod El Sıkışmalı Yerel Tünel:** Aynı Wi-Fi veya mobil Hotspot üzerinde geçici **X25519 + HKDF-SHA256 + AES-256-GCM** şifreli yerel ağ tüneli kurulur.
- **Laptop & Telefon Kamera Desteği:** Android'de CameraX + ZXing, Windows'ta `webcam-capture` + ZXing ile canlı QR okuma.
- **Akıllı Mükerrer Kontrolü:** Domain + Kullanıcı Adı, IBAN, Banka + Müşteri No, Kart No ve Kategori + Başlık imzalarıyla mükerrer kayıtları yakalar; *"Bendeki Kalsın / Diğerini Al / İkisini de Tut"* seçenekleri sunar.

### Kullanım Kolaylığı
- **Kategoriler:** Web & Link, Banka Hesabı (otomatik `TR` + 24 rakam IBAN), Kart & PIN (16 hane kart no, `AA/YY` SKT, 3 hane CVV), Gizli Notlar ve dahili Güçlü Şifre Üretici.
- **Hızlı İşlemler:** Sağa sürükleyerek düzenleme, sola sürükleyerek onaylı silme, Güçlü Şifre Üretici.
- **Güvenlik Merkezi:** Güvenlik Denetimi (zayıf ve açılır-kapanır tekrarlanan şifre grupları), Şifreli `.skv` Yedek Al / Yedekten Yükle, Chrome / Edge / Bitwarden `.csv` İçe Aktarma, Otomatik Kilit Süresi (1/3/5 dk), Ana Şifre Değiştirme, Tüm Kayıtları Sil.

---

## Teknoloji Yığını
- **Ortak Çekirdek & UI:** Kotlin Multiplatform (KMP) + Compose Multiplatform (Material 3 — *Obsidian & Gold* tema)
- **Kriptografi:** BouncyCastle (`Argon2id`, `X25519`, `HKDF-SHA256`) + `AES-256-GCM`
- **QR & Kamera:** ZXing, AndroidX CameraX, Sarxos Webcam Capture
- **Biyometrik:** AndroidX Biometric + Android Keystore

---

## Kurulum ve Derleme

### Hazır Sürümler
- **Android APK:** [releases/SifreKasam-v1.0.0.apk](releases/SifreKasam-v1.0.0.apk)

### Kaynaktan Derleme
```powershell
# Birim testlerini çalıştır
.\gradlew.bat :composeApp:desktopTest

# Android Debug APK oluştur
.\gradlew.bat :composeApp:assembleDebug

# Windows taşınabilir .exe oluştur (JDK 21 gerekir)
.\gradlew.bat :composeApp:createDistributable
```

---

**Geliştirici:** ByTuna • **Sürüm:** v1.0.0
