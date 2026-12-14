# Desain: Ketuk notifikasi langsung Tarik Data

## Maksud
Mengetuk notifikasi "Ada data baru" tidak hanya membuka aplikasi, tetapi langsung
menjalankan `Tarik Data`.

## Tujuan
- Satu ketukan → data sheet terbaru di aplikasi.
- Tidak berjalan dua kali saat activity dibuat ulang (rotasi).
- Teks notifikasi tetap persis seperti sebelumnya.

## Non-tujuan
- Mengubah jadwal Worker atau isi sheet.
- Menarik data tanpa izin pengguna (tetap lewat ketukan notifikasi).
- Mengubah Apps Script.

## Kendala
- `PendingIntent` saat ini membuka `MainActivity` tanpa extra.
- `onCreate()` bisa dipanggil ulang; perlu penanda `savedInstanceState == null`.
- `tarik()` sudah menangani baca data dan perbarui baseline.

## Pendekatan
1. **Extra pada PendingIntent** (dipilih): notifikasi mengirim flag, MainActivity
   menjalankan `tarik()` sekali saat first create.
2. BroadcastReceiver: lebih banyak komponen dan izin, tidak perlu.
3. Worker langsung menarik data: melanggar desain notifikasi read-only. Ditolak.

## Desain terpilih

### `DataBaruWorker.kt`
- `const val EXTRA_TARIK = "tarik_data"` di companion.
- Intent notifikasi menambah `.putExtra(EXTRA_TARIK, true)`.
- request code PendingIntent tetap unik agar extra terbaru dipakai.

### `MainActivity.kt`
- Helper murni `fun harusTarikOtomatis(extra: Boolean?, firstCreate: Boolean): Boolean`
  → `extra == true && firstCreate`.
- Di akhir `onCreate()`: bila helper true, panggil `tarik()`, lalu
  `intent.removeExtra(EXTRA_TARIK)`.

### Apps Script
- Tidak ada perubahan.

## Urutan kerja
1. Tes helper (RED) lalu implementasi.
2. Tambah extra di Worker dan pemanggilan di MainActivity + tes kontrak.
3. Tes + build, self-review, push + rilis.

## Estimasi
Sekitar 30 menit.
