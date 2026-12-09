# Desain: kuantum SPHP dikali 5

## Intent
Mode **Rebag SPHP** menghitung kuantum dengan pengali **5**. Mode **Banpang** tetap **10**. Berlaku untuk dua angka kuantum (total rebag dan koli harian), nilai yang dikirim ke sheet, dan rumus di sheet.

## Goals
- Tampilan aplikasi, baris yang disimpan, dan sheet SPHP konsisten memakai 5.
- Banpang tidak berubah.
- Aplikasi Windows/request tanpa `pengali` tetap memakai 10.

## Non-goals / anti-goals
- Tidak mengubah format 7 kolom atau struktur tabel.
- Tidak membuat deployment Apps Script kedua.

## Constraints
- Angka 10 tertanam di `MainActivity.kt` (9 tempat), `TanpaToken.gs` (~20 tempat), dan `SheetTemplate.kt` (rumus).
- Script dipakai bareng Windows; default harus tetap 10.
- Tab SPHP sudah ada dengan rumus lama `*10` — perlu di-refresh sekali setelah deploy.

## Approaches
1. **Kirim `pengali` per request (dipilih).** Aplikasi mengirim `pengali` = 10/5 sesuai mode. Script memakainya untuk hitungan dan rumus; tanpa field, pakai 10. Satu script, deploy ulang sekali. Trade-off: perlu deploy + refresh rumus tab SPHP.
2. **Dua script terpisah.** SPHP hardcode 5. Trade-off: dua deployment dan dua URL yang dirawat; lebih rawan beda versi.
3. **Deteksi dari nama tab.** Trade-off: nama tab bisa diubah pengguna, jadi tidak handal.

## Desain implementasi
- `RebagMode.pengali(mode): Int` → 10 untuk Banpang, 5 untuk SPHP. Test: nilai persis per mode.
- `MainActivity`: semua perkalian kuantum pakai `RebagMode.pengali(mode)` — `hitung()`, `simpan()`, `refresh()`, `rehitungTotal()`, `editBaris()`. `post()` mengirim field `pengali`.
- `TanpaToken.gs`: `var pengali = Number(body.pengali || 10)` di `doPost`, `e.parameter.pengali` di `doGet`. Teruskan ke `_pastikanTab(ss, nama, pengali)` → `_formatTab(sh, pengali)`, ke `_refreshRingkasan`, koreksi `rapikanD`/`rapikanKuantum`, edit, dan rumus tabel (`*pengali`). Default 10 kalau field kosong/angka tak valid.
- `SheetTemplate.requestFormat(sheetId, pengali)` dan `SheetsManager.buatSheet(..., pengali, ...)`: tab baru dibuat dengan rumus sesuai mode.
- Refresh sekali: setelah deploy, jalankan aksi `rapikanD` atau `format` dengan `pengali: 5` pada tab SPHP agar rumus lama `*10` terganti.

## Yang tersisa untuk builder
- Deploy ulang Apps Script setelah `.gs` diubah.
- Verifikasi: Banpang tetap 10, SPHP 5 di aplikasi dan di sheet, Windows tanpa `pengali` tetap 10.
