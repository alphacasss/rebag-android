# Desain: Ekspor/cadangan data CSV

## Maksud
Sebelum "Hapus Semua", pengguna bisa menyimpan salinan data lokal sebagai CSV
dan membagikannya ke penyimpanan/Drive.

## Tujuan
- Satu tombol `Ekspor CSV` di kartu `HAPUS DATA`.
- CSV berisi semua baris mode aktif dengan 9 kolom sesuai sheet.
- Tidak memerlukan izin Android baru.

## Non-tujuan
- Mengubah sheet, script, atau format baris.
- Mengimpor CSV kembali ke aplikasi.
- Menyimpan otomatis ke folder publik tanpa tindakan pengguna.

## Kendala
- `minSdk = 24`, `targetSdk = 34`; `FileProvider` sudah terdaftar dengan
  `cache-path` dan `external-cache-path` di `res/xml/file_paths.xml`.
- `rows` menyimpan 9 kolom; baris lama bisa lebih pendek dan sudah dinormalisasi
  oleh `normalisasiBaris()`.
- Teks keterangan bisa memuat koma dan tanda kutip.

## Pendekatan
1. **Tulis ke cache + `ACTION_SEND`** (dipilih): memakai FileProvider yang sudah ada,
   tanpa izin penyimpanan, pengguna bebas menyimpan ke mana saja.
2. `MediaStore.Downloads`: muncul otomatis di Downloads, tapi API 29+ dan
   lebih banyak boilerplate.
3. `getExternalFilesDir`: tanpa izin, tapi sulit ditemukan pengguna.

## Desain terpilih

### Helper murni (`MainActivity.Companion`)
- `fun csvTeks(teks: String): String` — duakan tanda kutip, bungkus dengan
  tanda kutip bila mengandung koma, kutip, atau baris baru.
- `fun csvBaris(rows: JSONArray): String` — baris header 9 kolom
  (`No,Tanggal,Total Hasil Rebag,Kuantum,Koli Masuk,Kuantum Masuk,Lokasi Tumpukan,Beras Keluar,Keterangan`)
  diikuti satu baris per entri `rows` lewat `normalisasiBaris()`, diakhiri `\n`.

### UI
- Tombol `Batal` yang tidak berfungsi di kartu `HAPUS DATA` diganti `Ekspor CSV`.
- `eksporCsv()`: tulis `csvBaris(rows)` ke `File(cacheDir, "rebag-<mode>-<tanggal>.csv")`,
  dapatkan URI lewat `FileProvider.getUriForFile`, buat `Intent.ACTION_SEND`
  bertipe `text/csv` dengan `FLAG_GRANT_READ_URI_PERMISSION`, tampilkan chooser,
  dan set `statusText` ke `"CSV siap dibagikan."`.

### Apps Script
- Tidak ada perubahan; dua salinan tetap identik.

## Urutan kerja
1. Tes JUnit `csvTeks`/`csvBaris` (RED), lalu helper (GREEN).
2. Ganti tombol dan tambah `eksporCsv()`.
3. Jalankan tes + `assembleDebug`; review; push + rilis APK.

## Estimasi
Sekitar 45 menit.
