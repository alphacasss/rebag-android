# Desain: Rekap per tanggal di aplikasi

## Maksud
Tabel rekap per tanggal yang selama ini hanya ada di sheet (K:N) tampil juga di
aplikasi, supaya di HP tidak perlu membuka sheet untuk melihat ringkasan harian.

## Tujuan
- Satu kartu `REKAP PER TANGGAL` menampilkan `Tanggal | Koli Masuk | Keluar | Kuantum`.
- Tampil di kedua mode: Banpang dan SPHP.
- Angka dihitung dari data lokal `rows`, sama seperti kartu `KELUAR PER TANGGAL` sekarang.

## Non-tujuan
- Mengubah format sheet, tab, huruf, atau rumus rekap di sheet.
- Menambah aksi baru ke Apps Script.
- Menyimpan rekap ke penyimpanan baru (dihitung ulang dari `rows` setiap `refresh()`).

## Kendala
- UI dibuat seluruhnya secara programatis di `MainActivity.onCreate()`; tidak ada file layout XML.
- `ringkasKeluar()` saat ini hanya dipakai kartu `KELUAR PER TANGGAL` (SPHP saja).
- `normalisasiTanggal()` bersifat private; tanggal di `rows` sudah berbentuk `dd-MM-yyyy`.
- Baris lama bisa menyimpan `keluar` sebagai `col4` negatif; `refresh()` sudah menanganinya.

## Pendekatan
1. **Ubah kartu existing menjadi `REKAP PER TANGGAL`** (dipilih): kartu yang sudah ada
   diperluas jadi empat kolom dan ditampilkan di dua mode. Tanpa kartu dobel, tanpa
   scroll tambahan, tanpa perubahan script.
2. Kartu baru terpisah, kartu lama dibiarkan: dua tabel per-tanggal di satu layar.
3. Aksi script baru `bacaRekap`: angka persis sheet, tapi butuh deploy ulang dan
   sinkronisasi dua salinan `TanpaToken.gs`. Ditolak karena data sudah ada lokal.

## Desain terpilih

### Helper murni (`MainActivity.Companion`)
- `data class RekapTanggal(val tanggal: String, val masuk: Double, val keluar: Double,
  val kuantum: Double)` di samping `RingkasKeluar`.
- `fun rekapPerTanggal(rows: JSONArray, mode: String): List<RekapTanggal>`:
  - Kelompokkan berdasarkan `col1` dengan `LinkedHashMap` (urutan kemunculan pertama).
  - `masuk` = jumlah `col4` (nilai negatif pada baris lama dibaca sebagai `keluar`).
  - `keluar` = jumlah `col7`.
  - `kuantum` = `(masuk - keluar) * RebagMode.pengali(mode)` — sama dengan
    rumus kolom N di sheet.
  - Baris dengan tanggal kosong dilewati; tanggal kosong tidak dibuat grup.

### UI
- Kartu `KELUAR PER TANGGAL` (MainActivity.kt:597-604) diganti judulnya menjadi
  `REKAP PER TANGGAL`, `keluarRingkasLayout` tetap dipakai.
- Header satu baris: `Tanggal | Koli Masuk | Keluar | Kuantum`, dibuat dengan
  `TextView` berbobot agar rata di layar sempit.
- Satu baris per tanggal, empat `TextView`, angka lewat `rapih()`.
- Banpang: kolom `Keluar` disembunyikan di header dan di baris (tiga kolom).
- `updateModeUi()`: kartu tidak lagi hanya terlihat di SPHP — terlihat di dua mode.
- `refresh()`: panggil `rekapPerTanggal(rows, mode)` menggantikan `ringkasKeluar()`;
  teks kosong tetap `"Belum ada data."`.
- `ringkasKeluar()` dan tesnya dibiarkan (tidak dihapus) agar perubahan tetap kecil.

### Apps Script
- Tidak ada perubahan. Dua salinan `TanpaToken.gs` tetap identik.

## Urutan kerja
1. Tulis tes JUnit untuk `rekapPerTanggal` (RED), lalu helper (GREEN).
2. Ubah judul kartu, header, dan rendering di `refresh()`.
3. Sesuaikan `updateModeUi()` agar kartu tampil di dua mode.
4. Jalankan `gradlew testDebugUnitTest assembleDebug`.

## Estimasi
Sekitar 45 menit termasuk tes. Rilis APK diputuskan terpisah setelah hijau.
