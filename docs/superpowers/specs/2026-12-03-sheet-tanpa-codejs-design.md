# Desain: Buat sheet baru dari Android tanpa `code.js`

Tanggal: 2026-12-03
Status: disetujui 2026-12-03

## Maksud dan alasan

Aplikasi Android saat ini bisa membuat tab baru dan mengambil daftar tab lewat Web App Apps Script (`action: buat` dan `action: daftar` di `TanpaToken.gs`). Pengguna ingin fitur ini **tidak bergantung pada `code.js`**, dengan syarat boleh menambahkan login akun Google di aplikasi. Login Google disetujui, jadi pendekatan OAuth + Sheets API dipakai.

Yang diubah hanya **pembuatan tab baru**. Ambil daftar tab, sinkronisasi data harian, dan aplikasi Windows tetap lewat Web App.

## Tujuan

- Tombol "Buat Sheet Baru" di `SettingsActivity` berjalan lewat Google Sheets API dengan akun Google yang login, bukan lagi memanggil Web App. Login hanya diperlukan untuk tombol ini.
- Tombol "Sync Sheet List" **tetap** memanggil Web App (`action: daftar`) seperti sekarang — tidak perlu login.
- Tab baru mendapat format 7 kolom yang **sama persis** seperti `_formatTab()` dan `_tulisRingkasan()` di `TanpaToken.gs`. Sumber kebenarannya adalah file `.gs` itu, bukan ringkasan di dokumen ini: area data **`A5:G34`**, ringkasan **baris 38–44**, `A2` akhirnya **ditimpa rumus dinamis** oleh `_tulisRingkasan()` (bukan subtitle statis), dan semua atribut lain ikut disalin — font size/weight, alignment, wrap, `rowHeight = 32`, selang warna `#FFF2CC`, serta rumus persis.
- Sesi login bertahan antar pembukaan aplikasi (silent sign-in / akun tersimpan).
- Jika belum login, pengguna diarahkan ke alur login Google dengan pesan yang jelas, bukan error mentah.

## Non-goal

- Tidak mengubah alur `tambah`, `baca`, `edit`, `hapus`, `clear` di `MainActivity` — semua itu tetap lewat Web App (`prefs["url"]`).
- Tidak mengubah "Sync Sheet List" — tetap `action: daftar` lewat Web App.
- Tidak mengubah aplikasi Windows di `rebag-simple`.
- Tidak menghapus atau menonaktifkan `code.js`.
- Tidak memigrasikan tab yang sudah ada.

## Anti-goal (yang harus dihindari)

- Menyimpan service-account private key di APK (key bisa diekstrak).
- Meminta scope Google yang lebih luas dari `https://www.googleapis.com/auth/spreadsheets`.
- Membuat tab otomatis tanpa konfirmasi pengguna.

## Kendala

- Spreadsheet yang dipakai: ID `17GjcoLD8i5gmUa0G2fnJaD17naeiT24RPM5obgB0mQI`.
- Akun Google yang dipakai login **harus di-share sebagai Editor** pada spreadsheet itu. Ini langkah manual satu kali oleh pemilik sheet.
- OAuth client Android harus didaftarkan di Google Cloud Console:
  - package `id.cctv.rebag`
  - SHA-1 sertifikat `42:9A:0C:F9:12:2A:8E:AB:40:41:00:26:8F:C5:A9:18:5C:99:F2:74`
  - scope `.../auth/spreadsheets`
  - Sheets API harus diaktifkan.
  - Beruntungnya build release sekarang memakai `debug.keystore` yang sama dengan debug, jadi cukup satu SHA-1.
- **Keputusan pengguna:** aplikasi dipakai di satu HP dengan satu akun Google. Jadi tidak perlu pemilihan akun maupun verifikasi email; cukup akun yang sudah di-share Editor. Pesan 403 dibuat sederhana: "Share spreadsheet ke akun Google Anda sebagai Editor."
- `minSdk = 24`, `targetSdk = 34`. Play Services tersedia di perangkat uji.
- Nama tab Google Sheets: maksimal 100 karakter, tidak boleh mengandung `[ ] * ? / \`, tidak boleh diawali/diakhiri tanda kutip tunggal.
- **Keputusan (reviewer):** koma juga dilarang. `prefs["sheetNames"]` dan `action: daftar` memakai format string dipisah koma, jadi nama `Jan, Feb` akan pecah jadi dua entri. Mengubah ke JSON mengharuskan migrasi prefs dan menyentuh aplikasi Windows — di luar scope ini. Validasi di UI ditambah pesan "Nama sheet tidak boleh mengandung koma (,)".
- **Keputusan (reviewer):** duplikat dicek dengan `spreadsheets.get` **langsung sebelum** `batchUpdate`, bukan dari cache prefs. Cache `sheetNames` hanya dipakai untuk mengisi spinner. Error dari `batchUpdate` tetap ditangani sebagai fallback.

## Pendekatan yang dipertimbangkan

**A. Google Sign-In + Sheets API hanya untuk buat sheet** — *dipilih*
`SettingsActivity` menambah tombol login Google. "Buat Sheet Baru" memanggil `spreadsheets.batchUpdate` (`addSheet` + request formatting). "Sync Sheet List" tetap memanggil Web App (`action: daftar`). Kelebihan: perubahan terbatas di Android, login hanya muncul saat membuat sheet, Windows dan alur data tidak tersentuh, risiko kecil. Kekurangan: tetap butuh `code.js` untuk data dan daftar sheet, dan ada langkah setup Cloud Console sekali di awal.

**B. Semua operasi pindah ke Sheets API, Apps Script ditinggalkan**
Kelebihan: tidak ada `code.js` sama sekali. Kekurangan: menulis ulang semua operasi data di Android **dan** mengubah aplikasi Windows; jauh lebih besar dan risiko merusak sinkron lebih tinggi. Ditolak karena permintaan hanya soal fitur sheet baru.

## Rencana implementasi (yang sudah diputuskan)

1. **Dependensi**: `play-services-auth`, Google API client untuk Android, dan Google Sheets API client. Versi tepat dipilih saat implementasi agar kompatibel dengan AGP 8.10.1 / Kotlin 2.1.21 / Java 17. Aktifkan multidex bila diperlukan (minSdk 24 sudah mendukung native multidex).
2. **Konfigurasi**: konstanta `SPREADSHEET_ID` dan scope Sheets di objek baru (mis. `SheetsManager`) — jangan disimpan di UI.
3. **Login**: `GoogleSignInOptions` dengan `requestEmail()` + scope Sheets. Tombol "Login Google" di card Manajemen Sheet. Simpan/restore akun lewat `GoogleSignIn.getLastSignedInAccount(this)`; tampilkan email akun yang sedang dipakai. Tombol "Logout" opsional.
4. **Buat sheet**: validasi nama → jika belum login, minta login → `batchUpdate` dengan `addSheet(title)` lalu serangkaian request untuk mereplikasi `_formatTab()`:
   - baris 1–3 merge + judul/subtitle/catatan, warna `#DCE6F1`, teks `#1F3A5F`
   - baris 4 header 7 kolom `No, Tanggal, Total Hasil Rebag, Kuantum, Jumlah Koli per Hari, Kuantum, Lokasi Tumpukan` + border `#8FAADC`
   - area A5:G34 border `#B7C9E2`, background putih, number format `#,##0`
   - lebar kolom 55/115/165/120/165/120/165, `frozenRowCount = 4`
   - baris 38–44 tabel ringkasan: judul, header KETERANGAN/NILAI, 5 label + 5 rumus persis seperti `_tulisRingkasan()` (rentang rumus mengikuti `akhirData`, border `#D6B656`, `rowHeight = 32`, selang `#FFF2CC`)
   - rumus A2 seperti di `_tulisRingkasan()`
   - Hasil sukses: simpan nama ke `prefs["sheetName"]`, tambahkan ke `prefs["sheetNames"]`, refresh spinner, Toast sukses. Duplikat nama → pesan "Sheet sudah ada".
5. **Daftar sheet**: tidak diubah — tombol "Sync Sheet List" tetap memanggil `action: daftar` lewat Web App, lalu `prefs["sheetNames"]` diperbarui dan spinner di-refresh seperti sekarang.
6. **Fallback**: kalau login gagal / API error (jaringan, 403 karena sheet belum di-share, quota), tampilkan Toast yang menjelaskan penyebabnya, jangan biarkan exception memecah activity. Tidak ada fallback diam-diam ke Web App untuk tombol "Buat Sheet Baru" (biar jelas bahwa fitur benar-benar lewat Sheets API).
7. **UI**: mengikuti pola `Ui.card`, `Ui.button`, `Ui.hint` yang sudah ada. Tombol login ditaruh di card "MANAJEMEN SHEET", sebelum tombol "Buat Sheet Baru". Tombol "Sync Sheet List" tetap apa adanya.

## Diserahkan ke implementator

- Versi pustaka yang tepat dan apakah perlu `multiDexEnabled = true`.
- Susunan persis `batchUpdate` request (banyak kecil vs digabung) dan penanganan `HttpURLConnection`/client error.
- Detail string pesan error dan penempatan tombol login.
- Unit test untuk validasi nama tab; pengujian manual di HP dengan WiFi ADB untuk alur login → buat sheet → daftar sheet.
- Langkah Cloud Console dan share spreadsheet dilakukan oleh pengguna (tidak bisa diotomatiskan dari repo).
