# Desain: Pembersihan data lokal, hapus tab idempoten, impor CSV Banpang, dan hapus per rentang tanggal

## Maksud
Menutup celah data pada pengelolaan sheet dan impor, lalu menambah cara menghapus
data berdasarkan rentang tanggal tanpa menghapus semuanya.

## Keputusan
1. **Bersihkan data lokal saat sheet dihapus**
   - `SettingsActivity.kunciLokalSheet(mode, sheet, aktif)` menentukan kunci
     prefs yang harus dihapus: baris, draft, dan baseline notifikasi per sheet
     (SPHP), atau kunci dasar Banpang bila sheet aktif dihapus.
   - `hapusDataLokalSheet()` dipanggil di jalur sukses hapus sheet Banpang
     (API) dan SPHP (script). Entri map tab pengeluaran tetap dihapus.
   - Pilihan & entri kalkulator direset saat `muatUlangSheet()` dan `gantiMode()`.
2. **Hapus pasangan tab idempoten (Apps Script)**
   - `hapusTab` menghitung hanya tab yang masih ada. Bila kedua tab sudah tidak
     ada, script mengembalikan `ok:true` (`sudahTerhapus:true`) sehingga retry
     setelah hapus sebagian tetap berhasil.
   - Guard: pasangan hanya boleh dihapus bila sisa tab minimal 2; single tab
     minimal 1.
3. **Impor CSV mode-aware**
   - `DataImporter.csvHasil(teks, mode)` menaruh hasil CSV ke `HasilImpor.sphp`
     atau `.banpang` sesuai mode.
   - `MainActivity.pasanganImpor(...)` memetakan kunci prefs ke isi yang benar:
     CSV Banpang masuk ke `rows_banpang`, CSV SPHP ke kunci sheet aktif SPHP,
     XLSX ke dua kunci seperti sebelumnya.
4. **Tes hash script**
   - `ScriptContractTest.duaSalinanScriptIdentik` membandingkan SHA-256 byte
     isi setelah normalisasi akhir baris (CRLF/LF).
5. **Hapus data per rentang tanggal**
   - Kartu HAPUS DATA mendapat pemilih tanggal **Dari** dan **Sampai** serta
     tombol **Hapus Rentang Tanggal**.
   - `MainActivity.hapusRentangTanggal(rows, mulai, akhir, mode)` menyaring baris
     dengan tanggal inklusif (format `dd-MM-yyyy`), mengembalikan sisa dan baris
     terhapus, serta menghitung ulang saldo sisa.
   - Penghapusan lokal disinkronkan ke sheet per tab (`hapus`), lalu `setSaldo`
     untuk memperbarui total terakhir bila masih ada baris.
6. Versi naik ke **43.0** (`versionCode 43`), rilis GitHub v43.0. Script berubah
   sehingga pengguna perlu deploy ulang Apps Script.
