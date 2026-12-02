# Şube Satış ve Envanter Takip Sistemi (Java OOP + MySQL)

Çok şubeli ürün envanteri ve satış süreçlerini Nesne Yönelimli Programlama (OOP) prensipleri ve MySQL (JDBC) ile yöneten web arayüzlü (`localhost:8080`) Java uygulaması.

## Proje Yapısı
* `src/model`: `Sube`, `Urun` (abstract), `ElektronikUrun`, `GidaUrun`
* `src/db`: `Baglanti` (JDBC bağlantı yönetimi)
* `src/app`: `SunucuApp` (`HttpServer` REST uçları ve statik arayüz sunumu)
* `web`: `index.html`, `style.css`, `app.js`
* `lib`: MySQL Connector/J sürücüsü

## OOP Kuralları
* **ElektronikUrun:** Garanti süresi (`garantiAy`) ve `%20` KDV hesaplama kuralı.
* **GidaUrun:** Son kullanma tarihi (`sonKullanmaTarihi`), `%1` KDV ve `5` adet ve üzeri alımlarda `%10` indirim kuralı.

## Çalıştırma
1. `sube_envanter_db` veritabanında `subeler`, `urunler` ve `satislar` tablolarını hazırla.
2. `src/db/Baglanti.java` içindeki bağlantı bilgilerini kontrol et.
3. Terminalde derleyip çalıştır:
   ```cmd
   javac -cp "lib/*" -d bin src/model/*.java src/db/Baglanti.java src/app/SunucuApp.java
   java -cp "bin;lib/*" app.SunucuApp