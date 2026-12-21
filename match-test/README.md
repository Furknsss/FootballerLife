# Footballer Life • Maç

Bu bağımsız Android uygulaması ana oyundaki `InteractiveMatchScreen`, `Match3DView`,
`SetPieceOverlayView`, `MatchSimulationEngine` ve fizik modellerini doğrudan derler.
`matchSources` bu dosyaları her derlemede ana projeden alır. Değişiklikleri
`build/generated` altında değil, `app/src/main` altında yapın.

Test sürümünün paket adı `com.footballerlife.matchtest`. Örnek takımlar ve oyuncu
bellekte tutulur; kariyer kaydı gerekmez. Ses ve kariyer ekranları test akışına
dahil değildir.

## Kullanım

- Açılışta rastgele bir pozisyon gelir. Topun üzerinden kaleye veya takım arkadaşına doğru çiz. Parmağını
  kaldırınca vuruş yapılır. Turuncu hedef, savunmanın yolu kapatabileceğini gösterir.
- Android'in Geri hareketi pozisyon menüsünü açar ve maçı duraklatır.
- **Aynı pozisyonu tekrar oyna** aynı oyuncu dizilimini ve rüzgârı geri yükler.
  Senaryoyu listeden tekrar seçmek yeni bir maçta o pozisyonu bulur.
- **2D • Önemli an** yapay zekânın atağıyla başlar. **Maçı baştan oyna** ile
  canlı yayın ve oynanabilir anlar arasındaki geçişleri deneyebilirsin.

### 1.2 saha denemesi

- Topun dışındaki alanda sağa veya sola kaydırarak sahayı incele. **Kaleye dön**
  kamerayı ortalar. Pas ya da şut çizgisine topun üzerinden başla.
- Açık oyunda ilk üç saniye yavaş çekimde koşular ve markaj gelişir. Sonrasında
  sahadaki diziliş sabitlenir; karar vermek için süre kısıtlaması yoktur.
- **Yeni pozisyon** farklı bir maçtan rastgele bir an getirir. **Aynı pozisyonu
  tekrar oyna** atak başlangıcına döner; çizime başlama anın pas yolunu etkiler.

1. Penaltıda sağ üst köşeyi hedefle. Sonra aynı pozisyonu açıp direğin
   üstüne doğru çiz. Yükseklik ve direk teması sonucu değiştirmeli.
2. Serbest vuruşta önce barajın ortasına, sonra barajın dışından dönerek
   kaleye çiz. Top ayaktan çıkana kadar kamera sabit kalmalı.
3. Karşı karşıya pozisyonda kaleciye doğru yerden vur, ardından uzak
   köşeye sert bir kavis çiz. Kaleci müdahalesi ve seken topu karşılaştır.
4. Aynı pozisyonda takım arkadaşının koşu yoluna çiz. Pasın ardından gelişen
   pozisyonun kesilmeden canlı maça ya da sonraki oynanabilir ana döndüğünü kontrol et.

## Derleme

JDK 17, Gradle 8.14.3, Android SDK 36 ve Build Tools 35.0.0 ile proje kökünden:

```sh
gradle -p match-test --no-daemon assembleDebug
```

ARM Linux üzerinde yerel AAPT2 gerekirse `-Pandroid.aapt2FromMavenOverride=/tam/yol/aapt2`
ekleyin. Çıktı `match-test/build/outputs/apk/debug/` dizinindedir.
