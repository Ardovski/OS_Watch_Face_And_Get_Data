# OS Watch Face & Veri Senkronizasyon Projesi

Bu proje, Wearable Data Layer API kullanarak telefon ve akıllı saat arasında gerçek zamanlı veri senkronizasyonu sağlayan özel bir **Wear OS Saat Arayüzü** (Android Native) ve eşlik eden **Mobil Kontrol Uygulaması** (React Native) içerir.

## Özellikler

### ⌚ Saat Arayüzü (Watch Face - Android Native)
- **Tarih ve Saat Gösterimi**: Tarih bilgisiyle birlikte şık dijital saat.
- **Özel Metin**: Mobil uygulamadan gönderilen metni görüntüler.
- **Dinamik Arkaplan**: Mobil uygulamadan gönderilen resmi arkaplan olarak ayarlar (dahili hafızada saklanır).
- **Canlı Veri**: Telefondan senkronize edilen gerçek zamanlı portföy değerini gösterir.
- **Kalıcı Görüntü**: Gelen resimleri yeniden başlatmalarda bile korumak için saklar.

### 📱 Mobil Uygulama (React Native)
- **Metin ve Renk Kontrolü**: Saate özel metin gönderin ve rengini değiştirin.
- **Resim Transferi**: Galeriden bir resim seçip saat arkaplanı olarak gönderin.
- **Canlı API Senkronizasyonu**: `http://100.98.71.49:8000/api/paper/portfolio` (yerel ağ) adresinden her 5 saniyede bir veri çeker ve `total_value` değerini otomatik olarak saate gönderir.
- **Bağlantı Kontrolü**: Saatin bağlı ve görünür olup olmadığını kontrol eden araç.

## Proje Yapısı

- **WatchFace/**: Wear OS saat arayüzü için Android Studio projesi.
  - `androidx.wear.watchface` kütüphanelerini kullanır.
  - `MyRenderer.kt`: Saat arayüzünü çizen ana sınıf.
  - `DataLayerListenerService.kt`: Telefondan gelen veri ve dosyaları (asset) dinler.
  
- **MobileApp/**: Telefon kontrol uygulaması için React Native projesi.
  - `react-native-wear-connectivity` (Özel Native Modül) kullanır.
  - `App.tsx`: Ana arayüz ve API dinleme mantığı.
  - `WearConnectivityModule.kt`: DataLayer API'sini React Native'e bağlayan Native Android modülü.

## Kurulum ve Ayarlar

### Gereksinimler
- Android Studio
- Node.js & React Native ortamı
- Fiziksel bir Android telefon ve Wear OS saat (eşleşmiş) VEYA Emülatörler.
- **Önemli**: Data Layer'ın çalışması için her iki uygulamanın da **aynı imza anahtarı** (keystore) ile imzalanması gerekir. Bu proje ortak bir `debug.keystore` kullanacak şekilde yapılandırılmıştır.

### 1. Saat Arayüzü (Watch Face)
1. Android Studio'da `WatchFace/` klasörünü açın.
2. Wear OS cihazınıza/emülatörünüze yükleyin:
   ```bash
   ./gradlew assembleDebug
   adb -s <watch_ip> install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. Saat arayüzüne basılı tutun ve "My Watch Face"i seçin.

### 2. Mobil Uygulama
1. `MobileApp/` klasörüne gidin.
2. Bağımlılıkları yükleyin:
   ```bash
   npm install
   ```
3. Derleyin ve telefona yükleyin:
   ```bash
   npx react-native run-android --variant=release
   ```
   *Not: Stabilite için release sürümü önerilir.*

## API Entegrasyonu

Mobil uygulama, finansal veri simülasyonu için yerel bir API'yi dinleyecek şekilde ayarlanmıştır.
- **Adres**: `http://100.98.71.49:8000/api/paper/portfolio`
- **Yöntem**: GET
- **Güncelleme Aralığı**: 5 saniye
- **Veri Alanı**: `data.total_value`

API adresini değiştirmek için `MobileApp/App.tsx` dosyasını düzenleyebilirsiniz.

## Sorun Giderme

- **"No connected watches found" hatası**: Telefonunuzda "Wear OS" uygulamasının yüklü olduğundan ve saatin Bluetooth ile bağlı olduğundan emin olun.
- **Veri gitmiyor**: Her iki uygulamanın da aynı imza ile yüklendiğinden emin olun. Birini silip yüklediyseniz diğerini de güncellemeniz gerekebilir.
- **Resim güncellenmiyor**: Saat arayüzü, ekran açıldığında veya yeni veri geldiğinde arkaplanı kontrol eder ve günceller.

## Lisans
MIT
