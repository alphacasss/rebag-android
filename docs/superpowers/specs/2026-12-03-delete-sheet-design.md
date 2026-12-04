# Desain singkat: Tombol Hapus Sheet

Tanggal: 2026-12-03
Status: disetujui 2026-12-03

## Maksud

Melengkapi fitur buat sheet dengan tombol **Hapus Sheet** di card "MANAJEMEN SHEET". Sheet yang dihapus adalah sheet yang sedang dipilih di spinner. Sebelum hapus, muncul popup peringatan yang jelas.

## Pendekatan yang dipertimbangkan

**A. Sheets API `deleteSheet` lewat `SheetsManager`** — *dipilih*
Sama seperti fitur buat sheet: login Google dipakai, `spreadsheets.get` dipanggil untuk memetakan nama sheet di spinner ke `sheetId`, lalu `batchUpdate` dengan `DeleteSheetRequest`. Kelebihan: konsisten dengan fitur buat, tidak perlu `code.js`, tidak menyentuh aplikasi Windows. Kekurangan: butuh satu panggilan API ekstra untuk mencari id.

**B. `action: hapusSheet` di Apps Script** — ditolak
Bertentangan dengan tujuan pengguna (tidak bergantung pada `code.js`) dan butuh deploy ulang script.

## Design

- `SheetsManager.hapusSheet(nama, selesai)` baru. Di thread: `spreadsheets.get(fields="sheets.properties(sheetId,title)")` → cari sheetId yang `title`-nya sama persis dengan nama (case-sensitive, sesuai nama di spinner); jika tidak ada → gagal "Sheet tidak ditemukan di spreadsheet." Lalu `batchUpdate` dengan `DeleteSheetRequest(sheetId)`.
- Error 403 → "Share spreadsheet ke akun Google Anda sebagai Editor."; error lain → pesan exception. Callback di UI thread dengan `(Boolean, String)` seperti `buatSheet`.
- `SettingsActivity`: tombol "Hapus Sheet" dibungkus `Ui.row(this, Ui.button(...))` (penting: `Ui.button` punya lebar 0 dan hanya tampil di dalam `Ui.row`).
- Alur klik: baca `sheetSpn.selectedItem.toString()` → `AlertDialog.Builder` dengan judul "Hapus sheet", pesan "Hapus sheet 'X'? Semua data di sheet ini akan hilang permanen.", tombol **HAPUS** (danger) dan **BATAL**. Jika belum login → alur login seperti fitur buat, lalu lanjut hapus setelah `RESULT_OK`.
- Setelah sukses: buang nama dari `prefs["sheetNames"]`; jika nama itu `prefs["sheetName"]`, ganti ke "REBAG HARIAN" bila masih ada, else ke sheet pertama yang tersisa; refresh spinner lewat `pilihSheetList`; Toast "Sheet 'X' dihapus.".
- Jika hanya satu sheet tersisa → tombol hapus menolak dengan "Tidak bisa menghapus satu-satunya sheet." (cek dari hasil `spreadsheets.get`).

## Non-goal / anti-goal

- Tidak mengubah tombol buat sheet, sinkron data, `code.js`, atau aplikasi Windows.
- Tidak menghapus sheet tanpa konfirmasi.
- Tidak menyimpan `sheetId` di prefs (nama tetap sumber kebenaran untuk spinner).

## Diserahkan ke implementator

- Susunan `batchUpdate` dan test case untuk validasi nama/daftar sheet.
- Verifikasi manual di HP: hapus sheet uji, cek spinner dan sheet di spreadsheet.
