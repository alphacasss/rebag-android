# Desain: Perbaikan mode gelap dan penguatan mode standalone

## Temuan (root cause)
1. **Mode gelap tidak terlihat di layar utama setelah diubah.** Preferensi
   `tema_gelap` hanya dibaca di `onCreate`. Setelah pengguna menyimpan
   pengaturan, `SettingsActivity` recreate tetapi `MainActivity` tidak, sehingga
   semua view yang sudah dibuat tetap memakai palet terang. Selain itu kedua
   activity selalu memakai `Theme_Material_Light_NoActionBar`, sehingga dialog,
   spinner, status bar, dan widget standar tetap terang; widget mentah di
   `SettingsActivity` (EditText/CheckBox) tidak mengikuti palet `Ui`.
2. **Mode standalone masih membocorkan jaringan di beberapa jalur.**
   `UpdateManager.cek` dipanggil tombol "Cek Update" tanpa memeriksa
   `standalone`; `retryAntrean` mengirim ulang antrean walau standalone;
   `SettingsActivity.simpan` tetap mewajibkan URL https; aksi manajemen sheet
   (login, buat/hapus, sync, migrasi) tetap bisa memanggil jaringan; dan
   mengaktifkan standalone tidak langsung membatalkan worker notifikasi.

## Perbaikan
### Mode gelap
- `Ui.ON_ACCENT` untuk teks di atas warna aksen (terang: putih, gelap: slate
  gelap); semua `Color.WHITE` di `MainActivity` diganti agar kontras di kedua
  tema.
- `MainActivity` dan `SettingsActivity` memilih `Theme_Material_NoActionBar`
  (gelap) atau `Theme_Material_Light_NoActionBar` sesuai preferensi, sehingga
  dialog/date picker/spinner/widget standar ikut gelap.
- `MainActivity.onResume` mendeteksi perubahan `tema_gelap` dan `standalone`
  lalu `recreate()` agar seluruh layar langsung memakai tema/mode baru.
- `SettingsActivity` memakai `Ui.input(this)` untuk semua EditText, dan
  `Ui.rapikanCheckBox()` untuk semua CheckBox; input pencarian `MainActivity`
  juga memakai `Ui.input`. Header memakai `Ui.ON_ACCENT` dan tombol Pengaturan
  memakai latar translusen yang sesuai tema.
- Checkbox "Mode gelap" langsung menyimpan preferensi dan memanggil
  `recreate()` saat diubah (tanpa menunggu tombol Simpan), sehingga tema
  berganti seketika; MainActivity ikut recreate saat kembali dari Pengaturan.

### Mode standalone
- `UpdateManager.cek` berhenti dengan pesan bila standalone aktif; tombol
  "Cek Update" tidak menyentuh jaringan.
- `MainActivity.retryAntrean` menolak mengirim antrean saat standalone.
- `SettingsActivity.pilih tolakStandalone()` memblokir login Google, buat sheet,
  hapus sheet, sync sheet, dan migrasi pengeluaran saat standalone.
- `simpan()` tidak mewajibkan URL https saat standalone.
- Saat standalone aktif, `DataBaruWorker` dibatalkan; saat dinonaktifkan,
  jadwal notifikasi dipasang lagi bila notifikasi aktif.
- Saat kembali dari Pengaturan dengan status standalone berubah, `MainActivity`
  recreate sehingga penjadwalan worker/cek update mengikuti mode terbaru.

## Verifikasi
- Tes unit `UiThemeTest` (palet gelap/terang dan `ON_ACCENT`).
- Tes kontrak `temaGelapDiterapkanPenuh` dan
  `standaloneMematikanSemuaJaringan`.
- Versi naik ke **44.0** (`versionCode 44`); tidak ada perubahan Apps Script.
