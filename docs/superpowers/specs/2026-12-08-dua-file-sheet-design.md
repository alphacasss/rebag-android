# Desain: dua file Google Sheet terpisah (Rebag Banpang / Rebag SPHP)

## Intent
Aplikasi punya pemilih mode: **Rebag Banpang** dan **Rebag SPHP**. Tiap mode
menulis ke file Google Sheet yang berbeda, supaya data tidak numpuk di satu file.

## Goals
- Ganti mode dari layar utama; data, tab, dan file tujuan ikut berganti.
- Banpang tetap memakai file lama — data lama tidak hilang.
- SPHP memakai file lain, diisi lewat Pengaturan.
- Aplikasi Windows tetap jalan tanpa diubah.

## Non-goals / anti-goals
- Tidak menggabungkan data dua mode.
- Tidak membuat dua deployment Apps Script.
- Tidak mengubah format 7 kolom dan rumus ringkasan.

## Constraints
- `SheetTemplate.SPREADSHEET_ID` dan `TanpaToken.gs:7` hardcoded ke satu file.
- `MainActivity` menyimpan `rows` dan `sheetName` di satu kunci prefs bersama.
- `SheetsManager` membuat/menghapus tab di spreadsheet hardcoded itu.
- Script perlu deploy ulang sekali setelah diubah.

## Approaches
1. **Satu Web App, ID sheet dikirim dari aplikasi (dipilih).** Tambah field
   opsional `spreadsheetId` di body request. Kosong → ID lama dipakai, jadi
   Windows tidak berubah. Trade-off: deploy script ulang sekali.
2. **Dua Web App.** Deploy script kedua dengan ID SPHP, app simpan dua URL.
   Trade-off: dua URL dan dua script yang harus dirawat; lebih banyak kerja
   manual di Google.

Pilihan: approach 1. Satu sumber logika script, perubahan kecil, file tetap
terpisah.

## Desain implementasi
- Prefs baru: `mode` (`banpang` | `sphp`), `sid_banpang`, `sid_sphp`,
  `sheet_banpang`, `sheet_sphp`, `rows_banpang`, `rows_sphp`,
  `sheetNames_banpang`, `sheetNames_sphp`.
  Kunci lama `rows`, `sheetName`, `sheetNames` dipakai sebagai nilai awal
  Banpang (migrasi tanpa data loss).
- Isolasi penuh: daftar tab, tab aktif, baris lokal, dan ID spreadsheet
  semuanya per mode. Buat/hapus/sync tab di Banpang hanya menulis
  `sheetNames_banpang` dan file Banpang. Mode SPHP tidak berubah.
- `MainActivity`: pemilih mode dua tombol di header. `rows` dibaca/tulis lewat
  `rowsKey()` sesuai mode. `post()` kirim `sheet` dan `spreadsheetId` mode
  aktif. Ringkasan, daftar, edit, hapus, tarik data mengikuti mode aktif.
- `SettingsActivity`: dua kolom ID spreadsheet (Banpang, SPHP) + dua nama tab.
  Manajemen sheet (buat/hapus/sync) memakai ID mode aktif dan daftar
  `sheetNames_<mode>` aktif. Daftar dropdown tidak lintas mode.
- `SheetsManager.buatSheet` / `hapusSheet`: terima parameter `spreadsheetId`.
- `TanpaToken.gs`: helper `_bukaSheet(id)`; `doGet` baca `e.parameter.spreadsheetId`,
  `doPost` baca `body.spreadsheetId`, fallback ke `SPREADSHEET_ID` lama.
  Aksi `buat` dan `daftar` juga memakai ID tersebut.
- Default SPHP: tab `REBAG SPHP`, ID diisi pengguna di Pengaturan.

## Yang tersisa untuk builder
- ID spreadsheet SPHP dan hak akses script ke file itu.
- Deploy ulang Apps Script setelah `.gs` diubah.
- Uji: pindah mode, input di tiap mode, cek di dua file Google Sheet.
