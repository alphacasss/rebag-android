# Desain: Notifikasi data baru dari Google Sheet

## Maksud
Saat ada baris baru masuk ke sheet dari perangkat/orang lain, aplikasi Android
menampilkan notifikasi di status bar: **"Ada data baru — tekan Tarik Data"**.
Pengguna tidak perlu membuka aplikasi untuk mengetahui ada pembaruan.

## Tujuan
- Pengecekan berjalan walau aplikasi tertutup.
- Notifikasi hanya muncul saat benar-benar ada baris baru (tidak spam).
- Tidak mengubah format sheet, saldo, atau alur simpan yang sudah ada.

## Non-tujuan
- Push real-time via FCM/server (di luar cakupan Apps Script).
- Mengambil data otomatis ke aplikasi — pengguna tetap menekan **Tarik Data**.
- Mengubah daftar sheet/tab atau nomor baris.

## Kendala
- Apps Script Web App hanya bisa menerima request, tidak bisa mengirim push.
- Android 13+ memerlukan izin `POST_NOTIFICATIONS`.
- WorkManager minimal interval periodik 15 menit.
- binary WorkManager 2.9.1 dan androidx.core 1.13.1 sudah ada di cache Gradle.

## Pendekatan
1. **WorkManager + NotificationCompat** (dipilih): Worker periodik menanyakan
   jumlah baris ke sheet, membandingkan dengan baseline lokal, lalu notifikasi.
   Tahan restart HP, dependency sudah tersedia.
2. AlarmManager + BroadcastReceiver: tanpa dependency, tapi boilerplate banyak
   dan lebih mudah terlewat di Android modern.
3. FCM push: real-time, tapi butuh server tambahan — ditolak karena di luar
   cakupan proyek ini.

## Desain terpilih

### Apps Script (`TanpaToken.gs`, dua salinan identik)
- Aksi baru **read-only** `cekbaru`: kembalikan
  `{ ok: true, masuk: <jumlah baris tab pemasukan>, keluar: <jumlah baris tab PENGELUARAN> }`.
- Penghitungan berhenti di baris sebelum `RINGKASAN`, hanya baris berisi.
- Tidak ada penulisan sama sekali; hanya ditambahkan ke allowlist `doPost`.

### Android
- `build.gradle.kts`: `implementation("androidx.work:work-runtime-ktx:2.9.1")`.
- `AndroidManifest.xml`: `android.permission.POST_NOTIFICATIONS`.
- File baru `DataBaruWorker.kt` (Worker):
  - POST body `{token, action:"cekbaru", sheet:<tab aktif>, spreadsheetId, rows:[]}`.
  - Baca baseline dari prefs (`notif_masuk_<mode>`, `notif_keluar_<mode>`).
  - Kalau jumlah sheet > baseline, tampilkan notifikasi dengan channel
    `data_baru`, `PendingIntent` membuka `MainActivity`, `autoCancel=true`,
    lalu perbarui baseline ke jumlah sheet (mencegah notifikasi berulang).
  - Kalau baseline belum ada (first run), simpan tanpa notifikasi.
- `MainActivity.kt`:
  - Minta izin `POST_NOTIFICATIONS` sekali saat pertama dibuka (Android 13+).
  - Enqueue `PeriodicWorkRequest` 15 menit dengan constraint `CONNECTED`.
  - Perbarui baseline setelah **Tarik Data**, simpan, edit, hapus, dan hapus semua
    supaya notifikasi hilang setelah data tersinkron.
- Helper murni untuk tes: `fun adaDataBaru(masukLokal, keluarLokal, masukSheet, keluarSheet): Boolean`.

## Urutan kerja
1. Tambah aksi `cekbaru` di kedua `TanpaToken.gs`; tes kontrak.
2. Tambah helper + tes JUnit.
3. Tambah dependency, izin, Worker, enqueue + update baseline di MainActivity.
4. Tes + build + rilis APK baru.
5. User deploy ulang Apps Script.

## Yang masih jadi keputusan implementasi
- Interval 15 menit (batas minimum WorkManager).
- Izin notifikasi diminta saat aplikasi pertama dibuka; kalau ditolak, Worker
  tetap jalan tapi tidak menampilkan notifikasi.
- Teks notifikasi tetap: "Ada data baru — tekan Tarik Data".
