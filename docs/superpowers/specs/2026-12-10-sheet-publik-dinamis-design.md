# Desain: sheet publik via link + tabel dinamis

## Intent
Aplikasi bisa dipakai untuk sheet Google mana pun: pemakai menempel link sheet, admin meng-ACC akses (share sheet ke email pemilik script), lalu template dan tabel ringkasan otomatis menyesuaikan isi sheet itu.

## Goals
- Input di aplikasi menerima **link Google Sheet lengkap** atau ID; ID diekstrak otomatis.
- Tab dibuat & diformat otomatis di sheet tujuan jika belum ada.
- **Total Tumpukan** hanya menampilkan lokasi yang benar-benar diinput.
- Rekap per tanggal dan RINGKASAN terisi otomatis setelah `tambah`/`edit`/`hapus`.
- Banpang tetap memakai file lama; SPHP bisa diganti ke sheet lain.
- Link bersifat **per user**: tiap pemakai menempel link/ID sheetnya sendiri, dan ID itu dikirim per request. Tidak ada ID global yang dipakai semua user kecuali nilai awal Banpang/SPHP.

## Non-goals / anti-goals
- Tidak menambah OAuth/login Google untuk pemakai umum.
- Tidak mengubah format 7 kolom dan pengali (Banpang 10, SPHP 5).
- Tidak menghapus data lama saat template dibuat ulang.

## Constraints
- Web App berjalan sebagai pemilik script. Sheet harus di-share ke email itu sebagai **Editor**; kalau tidak, Apps Script error 403.
- Sheet yang sudah di-share **tidak perlu di-ACC ulang** — izin Google bersifat persisten. Hanya sheet baru yang perlu di-share sekali oleh pemiliknya. Tidak ada whitelist/login tambahan di aplikasi.
- Aplikasi Android mengirim `spreadsheetId` + `sheet` + `pengali` di body.
- Script external: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`.

## Approaches
1. **Link sheet di applications + auto-template di script (dipilih).** Satu Web App, ID diambil dari link, script membuat/format tab. Akses via share admin. Trade-off: tiap sheet baru perlu di-ACC admin sekali.
2. **OAuth tiap pemakai.** Tidak perlu share, tapi alur login Google besar dan berat. Tidak cocok.
3. **Sembunyikan baris kosong tabel 16 lokasi.** Cepat, tapi tetap 16 baris dan tidak fleksibel. Tidak memenuhi.

## Desain implementasi
- `RebagMode.sheetIdDariLink(teks: String): String` — ekstrak `/spreadsheets/d/<id>`; jika input bukan link, pakai teks itu sendiri setelah trim. Test: link lengkap, URL dengan query, ID mentah, teks kosong.
- `SettingsActivity`: kolom **ID Spreadsheet SPHP** diubah menjadi **Link/ID Sheet SPHP** (bisa diedit lagi), nilai awal ID bawaan. Tombol **Simpan** menyimpan hasil ekstraksi. Banpang tetap read-only.
- `MainActivity.post()` mengirim ID hasil ekstraksi; error 403 ditampilkan sebagai "Minta akses admin dulu (share sheet ke email pemilik script)."
- Apps Script:
  - `_pastikanTab` tetap buat + format tab baru bila belum ada; `_formatTab` tidak menghapus data.
  - `_tulisTumpukan`: kumpulkan lokasi unik dari kolom G baris data; tulis hanya lokasi itu di N4:Q<...>; total baris mengikuti jumlah lokasi. Hapus sisa baris lama yang tidak dipakai.
  - `_tulisRekapTanggal`: kumpulkan tanggal unik dari kolom B; tabel mengikuti jumlah tanggal.
  - `_refreshRingkasan` dipanggil setelah `tambah`, `edit`, `hapus`, `clear`, `format`; `baca` tetap read-only.
- Maintenance sekali: di sheet SPHP pengguna hapus tab `REKAPAN` dan `REBAG SPHP HARIAN`; tab `REKAPAN SPHP` dan `REBAG SPHP` tidak disentuh. Script perlu menyediakan aksi `hapusTab` untuk ini.
- Rilis: versi aplikasi naik ke 17.0; script perlu deploy ulang; GitHub Release v17.0 dengan APK.

## Yang tersisa untuk builder
- Deploy script terbaru.
- ACC admin: share sheet ke email pemilik script sebagai Editor.
- Uji: sheet baru belum ber-tab → tab otomatis dibuat; tabel hanya lokasi input; rekap/rangkuman muncul tanpa klik manual.
