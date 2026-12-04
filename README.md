# Rebag Harian (Android)

Aplikasi Android untuk input hasil rebag harian: tanggal, jumlah koli per hari,
lokasi tumpukan (A01.1.1 sampai D04.1.1), total hasil rebag akumulatif, dan
kuantum. Data disinkronkan ke Google Sheet melalui Apps Script Web App.

## Build

```bat
set JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot
gradlew assembleDebug
```

APK hasil build: `app/build/outputs/apk/debug/RebagHarian-v<versi>.apk`
(nama mengikuti aplikasi dan versi, diatur di `app/build.gradle.kts`).

Contoh versi 2.0: `RebagHarian-v3.0.apk`.

## Rilis & OTA

Rilis APK terbaru ada di halaman GitHub Releases. Aplikasi mengecek update
**langsung dari GitHub Releases API** (tag `vX.Y` dan aset `.apk`), sehingga
rilis APK baru tidak perlu deploy ulang Apps Script.

Untuk rilis baru:
1. Naikkan `versionCode` dan `versionName` di `app/build.gradle.kts`.
2. Build APK, lalu buat Release GitHub `vX.Y` dan unggah APK sebagai aset.
3. Selesai — aplikasi akan menampilkan dialog update otomatis.

Apps Script hanya perlu di-deploy ulang kalau **logika script**-nya yang berubah.
`APP_VERSION` / `APK_URL` di script tidak dipakai untuk OTA selama pengaturan
"URL Update" di aplikasi kosong (default: repo GitHub).
- Setiap rilis GitHub menaikkan versi (lihat `PANDUAN.txt`).

### Catatan penting OTA
- Unggah APK sebagai **binary mentah** (drag-and-drop di GitHub, `gh release upload`,
  atau `curl --data-binary @file`). **Jangan** pakai `curl -F` / `--form`: GitHub akan
  menyimpan body `multipart/form-data` beserta boundary-nya, sehingga Android menolak
  file dengan "Failed to parse APK file". `UpdateManager` sudah membungkus pertahanan
  dengan membersihkan boundary tersebut, tetapi tetap unggah dengan benar.
- Rilis ditandatangani dengan **private keystore** (`keystore/release.keystore`),
  kredensialnya ada di `keystore.properties` (keduanya gitignored). Simpan cadangan
  keduanya di tempat aman — tanpa kunci itu rilis berikutnya tidak bisa ditandatangani
  dan OTA tidak bisa memperbarui aplikasi. Kunci lama (debug key) hanya dipakai sampai
  v12; mulai v13 kunci privat dipakai, jadi perlu uninstall/reinstall sekali.
- Setiap rilis GitHub menaikkan `versionCode`/`versionName` dan `APP_VERSION` di Apps Script.

## Pengaturan

Tombol **Pengaturan** di aplikasi berisi URL Web App, URL Update (opsional),
dan opsi cek update otomatis saat aplikasi dibuka.

Detail pemakaian ada di `PANDUAN.txt`.
