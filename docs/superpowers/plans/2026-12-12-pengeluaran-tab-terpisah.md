# Pemisahan Tab PENGELUARAN & Font Seragam Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Memindahkan data pengeluaran mode SPHP ke tab `PENGELUARAN` tersendiri, menyamakan ukuran font area data, dan menyediakan migrasi sekali klik untuk data lama.

**Architecture:** Apps Script `TanpaToken.gs` adalah satu-satunya penulis Google Sheet; ia diperluas dengan tab kedua dan aksi baru. Android tetap memakai satu array `rows` lokal (global No), tetapi setiap post/hapus/edit diarahkan ke tab sesuai jenis baris; `Tarik Data` menggabungkan hasil dua tab. Dua salinan skrip dipertahankan identik.

**Tech Stack:** Kotlin (Android), Apps Script JavaScript (`.gs`), JUnit 4, Gradle.

**Spec:** `docs/superpowers/specs/2026-12-12-pengeluaran-tab-terpisah-design.md`

## Global Constraints

- Pengali: SPHP = 5, Banpang = 10. Mode Banpang tidak berubah.
- Nama tab pengeluaran persis `PENGELUARAN`.
- Ukuran font semua sel area data = 10; judul 16, catatan 9, ringkasan 11 tidak diubah.
- Kedua file skrip harus identik: `C:\Users\zoldy\Documents\rebag-android\docs\apps-script\TanpaToken.gs` dan `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`.
- Setiap perubahan skrip wajib di-deploy ulang Web App sebelum diuji di HP.
- No baris tetap nomor urut global dari aplikasi, bukan nomor per tab.

## Review Focus

- Baris lama bertanda `KELUAR` dengan `Beras Keluar` di kolom H harus pindah ke tab `PENGELUARAN` tanpa mengubah angka SISA → `ScriptContractTest` + tes `migrasiPemisahan` (Task 4).
- Baris baru yang ditulis ke area data tidak boleh mewarisi font 9/11/16 → `ScriptContractTest` mengecek `setFontSize(10)` di tiga lokasi (Task 1).
- `Tarik Data` harus mengembalikan baris pengeluaran yang sudah pindah → tes `gabungBaris` di MainActivityTest (Task 2) + kontrak `bacaPengeluaran` (Task 3).
- Hapus/edit baris pengeluaran harus mengenali baris 4 kolom di tab `PENGELUARAN` → kontrak `_samaKeluar` (Task 4) + tes `tabUntukBaris` (Task 2).
- Mode Banpang tidak boleh terseret ke tab pengeluaran → tes `tabUntukBaris`/`pisahBarisPerTab` untuk `banpang` (Task 2).

---

### Task 1: Skrip — tab PENGELUARAN, format, dan font data seragam

**Files:**
- Modify: `docs/apps-script/TanpaToken.gs`
- Modify: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`
- Create: `app/src/test/java/id/cctv/rebag/ScriptContractTest.kt`

**Interfaces:**
- Consumes: konstanta `JUMLAH_KOLOM`, `BARIS_DATA_AWAL`, `BARIS_DATA_AKHIR`, `RINGKASAN`, fungsi `_formatTab(sh, pengali)`, `_refreshRingkasan(sh, pengali)`, `_tulisRingkasan(sh, ring, pengali)`.
- Produces: `NAMA_TAB_KELUAR = 'PENGELUARAN'`, `_pastikanTabKeluar(ss)`, `_formatPengeluaran(sh, pengali)`, `_tulisRingkasanPengeluaran(sh, akhirData, pengali)`. Aksi `tambah`, `baca`, `hapus`, `edit`, `clear`, `setSaldo`, `bacaPengeluaran`, `migrasiPemisahan` masuk allowlist `doPost`.

- [ ] **Step 1: Tulis tes kontrak yang gagal**

`ScriptContractTest.kt`: baca kedua file `.gs` sebagai string, lalu assert masing-masing mengandung: `NAMA_TAB_KELUAR`, `function _formatPengeluaran`, `function _pastikanTabKeluar`, `'setSaldo'`, `'bacaPengeluaran'`, `'migrasiPemisahan'`, `setFontSize(10)`, dan `function _samaKeluar`.

- [ ] **Step 2: Jalankan tes untuk memastikan gagal**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.ScriptContractTest`
Expected: FAIL (token belum ada).

- [ ] **Step 3: Implementasi di kedua file skrip**

Tambahkan konstanta dan fungsi di atas. `_formatPengeluaran` menulis header `No | Tanggal | Beras Keluar | Keterangan` di baris 4, menggaris/meputihkan area baris 5–100, lebar kolom 55/115/130/200, freeze 4 baris, lalu memanggil `_tulisRingkasanPengeluaran`. `_tulisRingkasanPengeluaran` menulis judul `RINGKASAN PENGELUARAN`, header `KETERANGAN | NILAI`, dan rumus `=SUM(C5:C<akhir>)` untuk `Total Beras Keluar` plus rekap per tanggal sederhana (SUMIFS pada kolom C). Panggil `setFontSize(10)` pada:
  1. area data di `_formatTab` (baris 5–100, 9 kolom),
  2. area data di `_refreshRingkasan` setelah `insertRowsBefore`,
  3. blok "Baris baru" di `doPost` (`barisBaru.setFontSize(10)`).
  Perluas daftar aksi yang diizinkan di `doPost` dengan `setSaldo`, `bacaPengeluaran`, `migrasiPemisahan`.

- [ ] **Step 4: Pastikan kedua salinan identik**

Run: `fc docs\apps-script\TanpaToken.gs C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`
Expected: tidak ada selisih.

- [ ] **Step 5: Jalankan tes sampai lulus**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.ScriptContractTest`
Expected: PASS.

- [ ] **Step 6: Commit**

`git add docs/apps-script/TanpaToken.gs app/src/test/java/id/cctv/rebag/ScriptContractTest.kt && git commit -m "feat: add PENGELUARAN tab format and uniform data font in script"`

---

### Task 2: Android — helper routing tab (pure)

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt` (companion object, dekat `normalisasiBaris`)
- Modify: `app/src/test/java/id/cctv/rebag/MainActivityTest.kt`

**Interfaces:**
- Consumes: `MainActivity.angka(String?)`, `RebagMode.key(mode)`, `RebagMode.SPHP`.
- Produces:
  - `fun tabUntukBaris(baris: JSONArray, mode: String, tabPemasukan: String): String`
  - `fun pisahBarisPerTab(rows: JSONArray, mode: String, tabPemasukan: String): Pair<JSONArray, JSONArray>` — `first` = baris tab pemasukan, `second` = baris `PENGELUARAN`.
  - `fun gabungBaris(utama: JSONArray, tambahan: JSONArray): JSONArray` — gabung lalu urutkan menaik berkolom 0 (No).

- [ ] **Step 1: Tulis tes yang gagal**

Tambahkan di `MainActivityTest.kt`:
```
@Test fun tabUntukBarisSphp() {
  val keluar = JSONArray().put(1).put("09-12-2026").put(7).put(35).put(0).put(0).put("KELUAR").put(3).put("pak RT")
  val masuk  = JSONArray().put(2).put("09-12-2026").put(10).put(50).put(10).put(50).put("A01.1.1").put(0).put("")
  assertEquals("PENGELUARAN", MainActivity.tabUntukBaris(keluar, "sphp", "REBAG SPHP"))
  assertEquals("REBAG SPHP", MainActivity.tabUntukBaris(masuk, "sphp", "REBAG SPHP"))
}
@Test fun tabUntukBarisBanpangTetapSatuTab() {
  val keluar = JSONArray().put(1).put("09-12-2026").put(0).put(0).put(0).put(0).put("KELUAR").put(3).put("")
  assertEquals("REBAG HARIAN", MainActivity.tabUntukBaris(keluar, "banpang", "REBAG HARIAN"))
}
@Test fun pisahDanGabungBaris() {
  val masuk = JSONArray().put(1).put("09-12-2026").put(10).put(50).put(10).put(50).put("A01.1.1").put(0).put("")
  val keluar = JSONArray().put(2).put("09-12-2026").put(7).put(35).put(0).put(0).put("KELUAR").put(3).put("x")
  val semua = JSONArray().put(masuk).put(keluar)
  val (a, b) = MainActivity.pisahBarisPerTab(semua, "sphp", "REBAG SPHP")
  assertEquals(1, a.length()); assertEquals(1, b.length())
  val gabung = MainActivity.gabungBaris(a, b)
  assertEquals(1, gabung.getJSONArray(0).getInt(0))
  assertEquals(2, gabung.getJSONArray(1).getInt(0))
}
```

- [ ] **Step 2: Jalankan tes untuk memastikan gagal**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.MainActivityTest`
Expected: FAIL karena fungsi belum ada.

- [ ] **Step 3: Implementasi tiga helper di companion object**

`tabUntukBaris`: kembalikan `PENGELUARAN` hanya bila `RebagMode.key(mode) == SPHP` dan `angka(baris.optString(7)) > 0`. `pisahBarisPerTab`: iterasi `rows`, panggil `tabUntukBaris`, kumpulkan ke JSONArray masing-masing. `gabungBaris`: salin semua elemen ke list, `sortBy { angka(it.optString(0)) }`, kembalikan JSONArray baru. Gunakan konstanta `RebagMode.SPHP` dan literal `"PENGELUARAN"` (sejajar dengan `NAMA_TAB_KELUAR` di skrip).

- [ ] **Step 4: Jalankan tes sampai lulus**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.MainActivityTest`
Expected: PASS.

- [ ] **Step 5: Commit**

`git add app/src/main/java/id/cctv/rebag/MainActivity.kt app/src/test/java/id/cctv/rebag/MainActivityTest.kt && git commit -m "feat: add tab routing helpers for SPHP expenses"`

---

### Task 3: Skrip — aksi tambah/baca/setSaldo untuk tab pengeluaran

**Files:**
- Modify: kedua `TanpaToken.gs`
- Modify: `app/src/test/java/id/cctv/rebag/ScriptContractTest.kt`

**Interfaces:**
- Consumes: `NAMA_TAB_KELUAR`, `_pastikanTabKeluar`, `_formatPengeluaran` (Task 1).
- Produces: kontrak aksi:
  - `tambah` + `sheet=PENGELUARAN`: tulis `[No, tanggal, berasKeluar, keterangan]` ke A:D baris target; lewati duplikat berdasarkan `(No, tanggal, beras, ket)`.
  - `bacaPengeluaran`: kembalikan 9 kolom `[No, tanggal, 0, 0, 0, 0, "KELUAR", beras, ket]`; hanya baris berisi.
  - `setSaldo`: baca `body.saldo` dan `body.pengali`, tulis C/D baris data terakhir di tab `body.sheet`, panggil `_refreshRingkasanRingan`.

- [ ] **Step 1: Perluas tes kontrak**

Tambahkan assert bahwa kedua skrip memuat `aksi === 'bacaPengeluaran'`, `aksi === 'setSaldo'`, `NAMA_TAB_KELUAR` di cabang `tambah`, dan `"KELUAR"` di `bacaPengeluaran`.

- [ ] **Step 2: Jalankan tes untuk memastikan gagal**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.ScriptContractTest`
Expected: FAIL.

- [ ] **Step 3: Implementasi cabang aksi di kedua skrip**

Di `doPost`, sebelum penguncian (cabang read-only), tangani `bacaPengeluaran` dan `setSaldo`. Di jalur `tambah`, setelah `sh = _pastikanTab(...)`, jika `body.sheet === NAMA_TAB_KELUAR`, alihkan ke `shKeluar = _pastikanTabKeluar(ss)` dan jalankan loop penulisan 4 kolom dengan deteksi duplikat + `setFontSize(10)`; jangan jalankan kalkulasi saldo tab pemasukan. `bacaPengeluaran` memakai rentang baris 5 s/d baris sebelum `RINGKASAN` tab pengeluaran.

- [ ] **Step 4: Samakan kedua file dan jalankan tes**

Run: `fc docs\apps-script\TanpaToken.gs C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`
Expected: identik. Lalu `gradlew testDebugUnitTest --tests id.cctv.rebag.ScriptContractTest` → PASS.

- [ ] **Step 5: Commit**

`git commit -am "feat: script actions for writing and reading PENGELUARAN tab"`

---

### Task 4: Skrip — hapus/edit pada tab pengeluaran + migrasi data lama

**Files:**
- Modify: kedua `TanpaToken.gs`
- Modify: `app/src/test/java/id/cctv/rebag/ScriptContractTest.kt`

**Interfaces:**
- Consumes: `_sama(a,b)`, `_barisNormal(r)`, `_tanggal(x)`, `_teks(x)`, `_angka(x)`, `_refreshRingkasanRingan(sh, pengali)`.
- Produces: `function _samaKeluar(isi, dicari)` — cocokkan `(A,B,C,D)` tab pengeluaran dengan `(0,1,7,8)` baris aplikasi. Aksi `migrasiPemisahan` mengembalikan `{ok:true, action:'migrasiPemisahan', dipindah:n}`.

- [ ] **Step 1: Perluas tes kontrak**

Tambahkan assert: kedua skrip memuat `function _samaKeluar`, `aksi === 'migrasiPemisahan'`, dan token `dipindah:`.

- [ ] **Step 2: Jalankan tes untuk memastikan gagal**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.ScriptContractTest` → FAIL.

- [ ] **Step 3: Implementasi `_samaKeluar` dan cabang hapus/edit**

Di `aksi === 'hapus'` dan `aksi === 'edit'`, bila `body.sheet === NAMA_TAB_KELUAR`, gunakan `shKeluar = _pastikanTabKeluar(ss)` dan `_samaKeluar` untuk pencocokan; pada `edit`, tulis kembali `[No, tanggal, beras, ket]`. Jalur pemasukan tidak berubah.

- [ ] **Step 4: Implementasi `migrasiPemisahan`**

Baca semua baris tab `body.sheet` dari baris 5 sampai sebelum `RINGKASAN`. Untuk tiap baris dengan `_angka(x[7]) > 0` (atau `G === 'KELUAR'`), kumpulkan ke `pindah = [No, tanggal, beras, ket]`; sisanya ke `tinggal`. Hitung ulang `saldo` berurutan sesuai No asli: `saldo += _angka(x[4]) - _angka(x[7])`, tulis ke `x[2] = saldo`, `x[3] = saldo*pengali`, `x[7]=0`, `x[8]=''`. Bersihkan area data tab pemasukan, tulis ulang `tinggal`, pastikan tab pengeluaran berformat, tulis `pindah` ke A:D, segarkan ringkasan kedua tab, kembalikan jumlah yang dipindah. Jika `pindah.length === 0`, kembalikan `{ok:true, dipindah:0}` tanpa menulis.

- [ ] **Step 5: Samakan file, jalankan tes, commit**

Run: `fc ...` identik; `gradlew testDebugUnitTest --tests id.cctv.rebag.ScriptContractTest` → PASS.
`git commit -am "feat: script migration and expense-tab edit/delete"`

---

### Task 5: Android — integrasi alur data MainActivity

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt` (`simpanJenis` ~642–695, `tarik` ~697, hapus per baris ~1039, edit ~1017, `hapusSemua` ~1117)
- Modify: `app/src/test/java/id/cctv/rebag/MainActivityTest.kt` (tes tambahan bila helper baru diperlukan)

**Interfaces:**
- Consumes: `tabUntukBaris`, `pisahBarisPerTab`, `gabungBaris` (Task 2); aksi `setSaldo`, `bacaPengeluaran`, `migrasiPemisahan` (Task 3–4); `post(action, data, extra, cb)` yang sudah ada.
- Produces: perilaku aplikasi: simpan pengeluaran → tab `PENGELUARAN` + `setSaldo`; Tarik Data → gabung dua tab; hapus/edit → tab sesuai baris; Hapus Semua → dua post `clear`.

- [ ] **Step 1: Ubah `simpanJenis`**

Bila `keluarSaja`, kirim `post("tambah", baru, JSONObject().put("sheet", "PENGELUARAN"))` lalu, setelah `ok`, kirim `post("setSaldo", JSONArray(), JSONObject().put("sheet", tabPemasukan).put("saldo", rapih(saldo)).put("pengali", pengali))`. Bila bukan `keluarSaja`, `post` tetap seperti sekarang. Status akhir memakai hasil `tambah`.

- [ ] **Step 2: Ubah `tarik()`**

Lakukan `post("baca", JSONArray())` seperti sekarang, lalu `post("bacaPengeluaran", JSONArray(), JSONObject().put("sheet", "PENGELUARAN"))`; gabung `rows` lokal dari kedua hasil dengan `gabungBaris`, simpan ke prefs, `refresh()`, `hitung()`. Tangani bila salah satu tab belum ada (`rows: []`) tanpa error.

- [ ] **Step 3: Ubah hapus per baris dan edit**

Sertakan `extra` berisi `sheet = tabUntukBaris(baris, mode, tabPemasukan)` pada `post("hapus", ...)` dan `post("edit", ...)`. Setelah edit/hapus baris pengeluaran, kirim `setSaldo` dengan sisa terbaru.

- [ ] **Step 4: Ubah `hapusSemua()`**

Pecah `semua` dengan `pisahBarisPerTab`; kirim `post("clear", bagianPemasukan)` dan `post("clear", bagianPengeluaran, JSONObject().put("sheet", "PENGELUARAN"))`. Status hanya "Data dihapus" bila keduanya `ok`.

- [ ] **Step 5: Verifikasi build & tes**

Run: `gradlew testDebugUnitTest assembleDebug`
Expected: BUILD SUCCESSFUL, APK di `app\build\outputs\apk\debug\`.

- [ ] **Step 6: Commit**

`git commit -am "feat: Android routes SPHP expenses to PENGELUARAN tab"`

---

### Task 6: Settings — tombol migrasi & font eksplisit di SheetTemplate

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/SettingsActivity.kt` (kartu MANAJEMEN SHEET, dekat baris 166)
- Modify: `app/src/main/java/id/cctv/rebag/SheetTemplate.kt` (`requestFormat`, area data ~100)
- Modify: `app/src/test/java/id/cctv/rebag/SheetTemplateTest.kt`
- Modify: `docs/superpowers/specs/2026-12-12-pengeluaran-tab-terpisah-design.md` (tandai selesai bila perlu)

**Interfaces:**
- Consumes: `urlEdit`, `sidAktif()`, `mintaSid()`, `tabAktif()`, `Ui.button`, `Ui.row`.
- Produces: tombol "Pindahkan Pengeluaran Lama" yang mem-post `migrasiPemisahan` dengan `sheet = tabAktif()`; format area data `SheetTemplate.requestFormat` memuat `TextFormat.fontSize = 10`.

- [ ] **Step 1: Tulis tes yang gagal**

Di `SheetTemplateTest.kt`, tambahkan: format data area (`requestFormat(0)`) harus mengandung request dengan `repeatCell.cell.userEnteredFormat.textFormat.fontSize == 10`.

- [ ] **Step 2: Jalankan tes untuk memastikan gagal**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.SheetTemplateTest` → FAIL.

- [ ] **Step 3: Implementasi font eksplisit**

Di `SheetTemplate.requestFormat`, pada `ulang(...)` area data A5:G34, gunakan `CellFormat().setBackgroundColor(putih).setBorders(...).setNumberFormat(angka()).setTextFormat(teks("#000000", 10))`. Pertahankan `fields = "userEnteredFormat"`.

- [ ] **Step 4: Implementasi tombol migrasi**

Tambahkan di kartu MANAJEMEN SHEET setelah tombol "Sync Sheet List":
```
cardSheet.addView(Ui.row(this, Ui.button(this, "Pindahkan Pengeluaran Lama", false) {
    konfirmasiMigrasi()
}))
```
`konfirmasiMigrasi()`: cek `mintaSid()` dan URL https; dialog konfirmasi; saat positif, `Thread`POST body `{token:"bebas", action:"migrasiPemisahan", sheet: tabAktif(), spreadsheetId: sidAktif(), rows: []}`; di UI thread tampilkan toast `Dipindah ${resp.optInt("dipindah")} baris pengeluaran.` atau pesan error.

- [ ] **Step 5: Verifikasi akhir**

Run: `gradlew testDebugUnitTest assembleDebug`
Expected: BUILD SUCCESSFUL; `fc` kedua `.gs` tetap identik.

- [ ] **Step 6: Commit & serahkan**

`git commit -am "feat: migration button and explicit data font size"`
Serahkan catatan ke user: **deploy ulang Apps Script dulu**, lalu buka Pengaturan → "Pindahkan Pengeluaran Lama" sekali, lalu cek tab `PENGELUARAN`.
