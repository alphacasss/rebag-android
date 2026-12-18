# Desain: Tiap sheet SPHP punya tab pengeluaran sendiri

## Intent & why
Saat ini di mode **Rebag SPHP**, tombol "Buat Sheet Baru" hanya membuat satu tab
pemasukan (format 7 kolom). Semua pengeluaran — dari sheet mana pun — masuk ke
**satu** tab bernama `PENGELUARAN`, dan tab itu baru dibuat saat pengeluaran
pertama dikirim. Pengguna memakai beberapa sheet untuk memisahkan periode, jadi
pengeluaran sheet A tidak boleh tercampur dengan sheet B. Setiap sheet harus
mendapat tab pengeluaran pasangannya, dibuat otomatis saat sheet dibuat.

## Goals
- "Buat Sheet Baru" di SPHP membuat dua tab sekaligus: tab pemasukan `X` dan tab
  pengeluaran pasangannya.
- Sheet aktif menentukan tab pengeluaran aktif; tambah/baca/edit/hapus/clear
  pengeluaran mengarah ke tab pasangan itu.
- Rumus `Total Beras Keluar` dan `SISA` di tab pemasukan mengacu ke tab
  pengeluaran pasangannya, bukan ke nama tetap `PENGELUARAN`.
- Sheet default `REBAG SPHP` tetap berpasangan dengan tab `PENGELUARAN` lama,
  supaya data lama tidak hilang atau dipindah diam-diam.
- **State lokal ikut per sheet (diminta pengguna):** ganti sheet langsung
  memuat data dan draft sheet itu; data sheet A tidak boleh ikut tersinkron ke
  sheet B.
- Mode Banpang tidak berubah sama sekali.

## Non-goals / anti-goals
- Tidak memindah, menggabungkan, atau menghapus data lama di tab `PENGELUARAN`.
- Tidak menambah file spreadsheet atau mengubah model dua file (Banpang/SPHP).
- Tidak mengubah kuantum (SPHP ×5, Banpang ×10) dan format 7 / 5 kolom.
- Tidak mengubah perilaku input dua kartu di layar utama.

## Constraints
- Dua salinan `TanpaToken.gs` (`docs/apps-script/` dan
  `C:\Users\zoldy\Documents\rebag-simple\google\`) harus identik; perubahan wajib
  di-deploy ulang Web App (lihat `PANDUAN.txt`).
- Satu transaksi tetap satu baris: kolom E positif = rebag masuk, kolom H > 0 =
  pengeluaran.
- `SheetNameValidator` melarang `, [ ] * ? / \`, panjang > 100, dan apostrof;
  nama tab hasil turunan juga harus lolos validasi ini.
- Nama tab pemasukan SPHP maksimal **86 karakter** (100 dikurangi 14 karakter
  sufiks `" - PENGELUARAN"`), supaya tab pasangan selalu valid.
- Apostrof dilarang di posisi mana pun (bukan hanya ujung) agar rumus
  `'<nama>'!C5:C100` tidak perlu escape khusus di Apps Script.
- `body.sheet` dipakai script untuk memilih tab. Sekarang ada `body.sheetKeluar`;
  keduanya harus dikirim aplikasi.
- Versi saat ini `versionCode 39` / `versionName 39.0` (`app/build.gradle.kts`).

## Approaches
1. **Pasangan otomatis + override nama (dipilih).** Nama tab pengeluaran
   diturunkan dari nama tab pemasukan; aplikasi menyimpan pemetaan di prefs dan
   mengirim `sheetKeluar` ke script. Script memakai format 5 kolom yang sudah ada
   (`_formatPengeluaran`), jadi template tidak ditulis ulang di Kotlin. Trade-off:
   script + APK berubah dan wajib deploy ulang script sekali.
2. Nama tab pengeluaran diisi manual per sheet. Fleksibel, tapi tiap sheet harus
   diisi sendiri dan rawan lupa.
3. Satu file spreadsheet per sheet. Dibuang: bertentangan dengan desain dua file
   yang sudah ada dan butuh ID file baru.

## Desain terpilih

### Konvensi penamaan (my call)
```
REBAG SPHP  -> PENGELUARAN                    (legacy, data lama)
X           -> "<X> - PENGELUARAN"            (sheet baru)
```
Contoh: `REBAG SPHP 2` → `REBAG SPHP 2 - PENGELUARAN`.
Nama tab pemasukan tidak boleh `PENGELUARAN` dan tidak boleh berakhir
` - PENGELUARAN` (ditolak di Pengaturan sebelum `SheetNameValidator.validasi`).
Aturan ini dipakai di **semua** pintu masuk nama: "Buat Sheet Baru", kolom
`etSheetBaru` lewat `simpan()`, `tabSphpEdit` lewat `simpan()`,
`simpanSheetAktif()`, dan `syncSheetList()`.

**Legacy alias (my call):** request lama / APK terpasang / antrean yang mengirim
`sheet: "PENGELUARAN"` tanpa `sheetKeluar` tetap dianggap pengeluaran tab
`PENGELUARAN`. Jadi `_namaKeluarDariBody`: bila `body.sheetKeluar` kosong dan
`body.sheet === NAMA_TAB_KELUAR`, kembalikan `NAMA_TAB_KELUAR` — jangan
diturunkan menjadi `PENGELUARAN - PENGELUARAN`. Tidak perlu migrasi antrean.

### Prefs & helper (Android)
- `RebagMode.sheetKeluarMapKey(mode)` = `sheetKeluarMap_<mode>`, berisi objek JSON
  `{"REBAG SPHP":"PENGELUARAN","REBAG SPHP 2":"REBAG SPHP 2 - PENGELUARAN"}`.
- `RebagMode.namaTabKeluar(namaMasuk)`: kasus `REBAG SPHP` → `PENGELUARAN`,
  selainnya → `"$namaMasuk - PENGELUARAN"`.
- `RebagMode.tabKeluarEfektif(mode, namaMasuk, prefs)`: baca map; kalau belum ada,
  turunkan dengan konvensi lalu simpan kembali ke map. Override pengguna di
  Pengaturan menimpa entri map untuk sheet itu dan bertahan sampai sheet
  diganti/ dihapus.
- **Rename sheet (my call):** bila pengguna mengganti nama tab SPHP lewat
  `tabSphpEdit`, entri map lama dipindah ke nama baru (nilainya tetap
  `PENGELUARAN`), supaya data lama tidak kehilangan pasangannya.
- **Override (my call):** nama tab pengeluaran bebas asal lolos `validasi`, tidak
  sama dengan tab pemasukan mana pun, belum dipakai sheet lain, dan — kecuali
  `PENGELUARAN` — berakhir ` - PENGELUARAN`. Pelanggaran ditolak dengan pesan.
- `MainActivity.tabKeluarAktif()` memakai helper di atas untuk `tabPemasukanAktif()`.

### State lokal per sheet (diminta pengguna)
Kunci lama per mode dipakai sebagai nilai awal sheet default `REBAG SPHP`
(migrasi tanpa kehilangan data):
- `rows_sphp` → `rows_sphp::<namaTab>` — daftar baris per sheet.
- `draft_sphp` → `draft_sphp::<namaTab>` — draft per sheet.
- `notif_masuk_sphp` / `notif_keluar_sphp` → `notif_masuk_sphp::<namaTab>` /
  `notif_keluar_sphp::<namaTab>` — baseline notifikasi per sheet.
- Banpang tetap memakai `rows_banpang`, `draft_banpang`, dan baseline lama.
- Antrean `pending_sphp` tetap satu per mode, tetapi setiap item sudah menyimpan
  `sheet` + `sheetKeluar`; pastikan bidang itu selalu ada sebelum antrean dibuat.
- `gantiMode()` menyimpan rows/draft ke kunci sheet aktif sebelum pindah, lalu
  memuat kunci sheet aktif di mode tujuan.
- `MainActivity.onResume()` mendeteksi perubahan sheet aktif (dibandingkan
  dengan sheet saat `onCreate`/`onResume` sebelumnya), lalu memuat ulang
  `rows`, `muatDraft()`, `refresh()`, `hitung()`, dan menjadwalkan ulang
  baseline notifikasi. Ini diperlukan karena Settings menutup halaman dengan
  `finish()`.
- Ekspor/ekspor CSV & XLSX (my call): untuk SPHP memakai **sheet aktif saja**
  (plus Banpang seperti sekarang); impor menimpa sheet aktif. Ini menghindari
  duplikasi No antar sheet.
- `DataBaruWorker`/`simpanBaseline` menerima nama sheet, bukan hanya mode,
  supaya baseline tidak saling menimpa antar sheet.

### Apps Script (`TanpaToken.gs`, dua salinan identik)
- `function _namaTabKeluar(namaMasuk)` — konvensi di atas; `NAMA_TAB_SPHP` →
  `NAMA_TAB_KELUAR`.
- `function _namaKeluarDariBody(body)` — `body.sheetKeluar` kalau diisi,
  selainnya `_namaTabKeluar(body.sheet || NAMA_TAB_SPHP)`.
- `function _tabKeluar(ss, body, pengali)` — ambil/buat tab dengan nama itu;
  kalau baru, pasang `_formatPengeluaran(sh, pengali)`.
- Semua tempat yang sekarang memakai `NAMA_TAB_KELUAR` secara tetap dialihkan ke
  nama hasil `_namaKeluarDariBody(body)`: guard awal `doPost`, `cekbaru`,
  `bacaPengeluaran`, cabang `tambah`, `hapus`, `edit`, `clear`, dan
  `migrasiPemisahan`. `NAMA_TAB_KELUAR` tetap dipakai hanya sebagai nama default.
  Baris `body.sheet === NAMA_TAB_KELUAR ? null : _pastikanTab(...)` harus
  membandingkan dengan nama pengeluaran yang sudah resolusi.
- `_tulisRingkasan`, `_refreshRingkasanRingan`, `_formatTab`, `_buatTab`, dan
  `_pastikanTab` menerima parameter opsional `namaKeluar` (default
  `NAMA_TAB_KELUAR`) dan menulis rumus dengan nama tab berkutip:
  `'<nama>'!C5:C100`. Sheet lama tetap menghasilkan `PENGELUARAN!C5:C100`,
  sheet baru menghasilkan nama pasangannya.
- Aksi `buat`: terima `sheet` + `sheetKeluar`, buat kedua tab, kembalikan
  `{ok:true, sheet, sheetKeluar}`. **Hanya** membuat tab pengeluaran bila
  `sheetKeluar` dikirim — panggilan Banpang yang tidak mengirimnya tetap
  menghasilkan satu tab seperti sekarang.
- Aksi `hapusTab`: bila `sheetKeluar` dikirim, hapus kedua tab. **Guard (my call):**
  pasangan hanya boleh dihapus bila masih ada minimal satu pasangan lain
  (minimal 4 tab sebelum penghapusan); kalau tidak, tolak dengan pesan. Cek
  keberadaan kedua tab dulu, lalu hapus; bila salah satu gagal, kembalikan
  `ok:false` supaya pengguna bisa mengulang. Data lama `REBAG SPHP` tidak bisa
  ikut terhapus lewat jalur ini (lihat non-goals).

### Android (`MainActivity.kt`)
- Konstanta `TAB_KELUAR = "PENGELUARAN"` diganti `tabKeluarAktif()`. Semua
  pemanggil `ekstraTab(TAB_KELUAR)` (simpan pengeluaran, `tarik`, edit/hapus,
  `clear`) memakai nama hasil resolusi. `tabUntukBaris()` ikut memakainya.
- `post()` selalu menyertakan `sheetKeluar` = `tabKeluarAktif()` di body, agar
  script bisa memakainya juga untuk aksi `baca`/`cekbaru`/`tambah` pemasukan.
- **Semua pengirim request (my call):** `DataBaruWorker` (`cekbaru`),
  `SinkronWorker` (replay antrean), dan request Settings (`buat`, `hapusTab`,
  `migrasiPemisahan`, `sync`) ikut mengirim `sheetKeluar` bila mode SPHP.
  Antrean lama yang belum punya field ini ditangani oleh legacy alias di script.

### Android (`SettingsActivity.kt`, `SheetNameValidator.kt`)
- **Mode-gated (my call):** perubahan buat/hapus sheet lewat script dan tanpa
  login Google **hanya untuk SPHP**. Banpang tetap memakai
  `SheetsManager.buatSheet`/`hapusSheet` + alur login seperti sekarang; UI
  Pengaturan untuk tombol dan kolom baru ditampilkan hanya di mode SPHP.
- "Buat Sheet Baru" di SPHP tidak lagi lewat Google Sheets API/login, melainkan
  post aksi `buat` dengan `sheet` = nama dan `sheetKeluar` = konvensi. Setelah
  berhasil, simpan entri map dan jadikan sheet itu aktif. Perbarui teks hint
  akun Google ("login hanya untuk membuat sheet") menjadi keterangan bahwa
  login diperlukan hanya untuk manajemen sheet Banpang.
- Spinner "Sheet aktif" dan "Sync Sheet List" menyaring tab pengeluaran
  (`PENGELUARAN` dan yang berakhir ` - PENGELUARAN`) supaya tidak bisa dipilih
  sebagai tab pemasukan.
- Tambah kolom "Nama tab pengeluaran" (terisi otomatis dari map, bisa
  di-override). Mengubahnya menimpa entri map sheet aktif.
- "Hapus Sheet" mengirim aksi `hapusTab` untuk tab pemasukan **dan** tab
  pengeluaran pasangannya, dengan dialog konfirmasi yang menyebut kedua nama;
  entri map ikut dihapus.
- `SheetNameValidator` ditambah helper `validasiNamaPemasukan(nama)` untuk
  aturan penamaan di atas.

## Keputusan yang saya ambil (bisa dikoreksi saat review)
- Pasangan dibuat lewat Apps Script, bukan ditulis ulang di `SheetTemplate.kt`.
  Konsekuensi: tombol buat/hapus sheet SPHP tidak lagi butuh login Google;
  Banpang tetap seperti sekarang.
- Data lama tidak dimigrasi; `REBAG SPHP` tetap memakai `PENGELUARAN`, termasuk
  saat tab pemasukan diganti nama.
- Override nama disimpan per sheet di map, bukan variabel global, dan wajib
  memakai sufiks ` - PENGELUARAN`.
- Request lama tanpa `sheetKeluar` tetap dianggap pengeluaran `PENGELUARAN`.
- Nama pemasukan maksimal 86 karakter dan apostrof dilarang di semua posisi.
- Hapus pasangan hanya bila masih ada minimal satu pasangan lain.
- Ekspor/impor SPHP hanya untuk sheet aktif.
- Versi naik ke **40.0** (`versionCode 40`).

## Yang tersisa untuk builder
- Jalankan tes unit Gradle (`clean test`), build APK debug/release.
- Pastikan `ScriptContractTest` diperbarui untuk kontrak baru dan kedua salinan
  script tetap identik (hash sama).
- Setelah deploy ulang Web App, uji di HP: buat sheet baru → dua tab muncul;
  simpan pengeluaran ke sheet kedua → tidak muncul di sheet pertama; SISA di
  kedua tab pemasukan memakai tab pengeluaran masing-masing; hapus sheet → dua
  tab hilang; sheet lama `REBAG SPHP` masih memakai data `PENGELUARAN` lama.
- Rilis GitHub v40.0 dengan APK; Apps Script di-deploy ulang sekali.

## Urutan kerja
1. Ubah kedua salinan `TanpaToken.gs` identik.
2. Ubah `RebagMode.kt`, `MainActivity.kt`, `SettingsActivity.kt`,
   `SheetNameValidator.kt`, dan tes terkait.
3. `clean test assembleDebug`, lalu `assembleRelease`.
4. User deploy ulang Apps Script, uji di HP, lalu rilis v40.0.
