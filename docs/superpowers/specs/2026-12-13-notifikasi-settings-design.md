# Desain: Toggle dan interval notifikasi di Pengaturan

## Maksud
Pengguna bisa mematikan notifikasi data baru dan mengganti interval pengecekan
tanpa membangun ulang aplikasi.

## Tujuan
- Checkbox `Notifikasi data baru aktif` (default aktif).
- Spinner interval `15 / 30 / 60 menit` (default 15).
- Perubahan langsung diterapkan saat `Simpan` ditekan.

## Non-tujuan
- Interval di bawah 15 menit (batas minimum WorkManager).
- Push real-time atau mengubah isi notifikasi.
- Mengubah Apps Script atau sheet.

## Kendala
- WorkManager 2.9.1: `enqueueUniquePeriodicWork` dengan `KEEP` tidak mengganti
  interval yang sudah terpasang; butuh `REPLACE`.
- Izin `POST_NOTIFICATIONS` hanya perlu diminta bila notifikasi aktif.
- Worker sudah membaca prefs `rebag` di `doWork()`.

## Pendekatan
1. **Prefs + jadwal ulang Worker** (dipilih):Pengaturan menyimpan dua kunci,
   lalu memanggil `jadwalkanUlang` atau `batalkan`.
2. AlarmManager: lebih banyak boilerplate dan kurang andal di Android modern.
3. Build-time konfigurasi: tidak bisa diubah pengguna. Ditolak.

## Desain terpilih

### `DataBaruWorker.kt`
- `fun notifikasiAktif(prefs: SharedPreferences): Boolean = prefs.getBoolean("notif_aktif", true)`
- `fun intervalMenit(tersimpan: Int): Long` — 30 → 30, 60 → 60, selain itu 15.
- `fun jadwalkan(context: Context, ganti: Boolean = false)` — interval dari
  `intervalMenit(prefs.getInt("notif_interval", 15))`, policy `REPLACE` bila
  `ganti`, selain itu `KEEP`.
- `fun jadwalkanUlang(context: Context) = jadwalkan(context, true)`
- `fun batalkan(context: Context)` — `cancelUniqueWork(NAMA_WORK)`.
- `doWork()`: kembali `Result.success()` lebih awal bila tidak aktif.

### `SettingsActivity.kt`
- Kartu baru `NOTIFIKASI DATA BARU` berisi CheckBox dan Spinner tiga pilihan.
- `simpan()` menulis `notif_aktif` dan `notif_interval`, lalu
  `DataBaruWorker.jadwalkanUlang(this)` bila aktif, `batalkan(this)` bila tidak.

### `MainActivity.kt`
- Minta izin notifikasi hanya bila aktif.
- `jadwalkan(this)` bila aktif, `batalkan(this)` bila tidak.

### Apps Script
- Tidak ada perubahan.

## Urutan kerja
1. Tes JUnit helper `notifikasiAktif`/`intervalMenit` (RED) lalu implementasi.
2. Tambah kartu Pengaturan dan terapkan jadwal saat simpan.
3. Sesuaikan MainActivity.
4. Tes + build, review, push + rilis.

## Estimasi
Sekitar 45 menit.
