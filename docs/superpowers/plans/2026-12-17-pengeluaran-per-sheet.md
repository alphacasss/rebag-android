# Pengeluaran per Sheet SPHP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Setiap sheet di mode Rebag SPHP punya tab pengeluaran pasangan sendiri, dibuat otomatis saat sheet dibuat, dan data lokalnya terpisah per sheet.

**Architecture:** Konvensi nama `X` → `X - PENGELUARAN` (kecuali `REBAG SPHP` → `PENGELUARAN` legacy). Aplikasi menyimpan pemetaan di prefs dan mengirim `sheetKeluar` di setiap body request; Apps Script memakai nama itu untuk semua aksi pengeluaran dan rumus SISA. Pembuatan/penghapusan pasangan lewat aksi script `buat`/`hapusTab`, bukan Google Sheets API, untuk SPHP saja.

**Tech Stack:** Kotlin (Android), JUnit4 JVM unit tests, Google Apps Script (`TanpaToken.gs`), Gradle 8 / JDK 17.

**Spec:** `docs/superpowers/specs/2026-12-17-pengeluaran-per-sheet-design.md`

## Global Constraints

- Kedua salinan script harus identik byte-for-byte: `docs/apps-script/TanpaToken.gs` dan `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`.
- `REBAG SPHP` → `PENGELUARAN` (legacy, data lama tidak dipindah). `X` → `X - PENGELUARAN`.
- Request tanpa `sheetKeluar` dengan `sheet === "PENGELUARAN"` tetap dianggap pengeluaran `PENGELUARAN` (APK lama/antrean).
- Nama pemasukan: maksimal 86 karakter, tanpa apostrof, bukan `PENGELUARAN`, tidak berakhir ` - PENGELUARAN`.
- SPHP pengali 5; Banpang 10 dan tidak berubah (tidak pernah menerima `sheetKeluar`).
- Hapus pasangan hanya bila masih ada minimal satu pasangan lain.
- Versi rilis `40.0` / `versionCode 40`.
- Perintah tes: `.\gradlew testReleaseUnitTest` dengan `JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot` (lihat `PANDUAN.txt`).

## Review Focus

- **Nama sheet ber-apostrof di tengah** (`Beras' 26`) → formula `'<nama>'!C5:C100` rusak. Dicegah oleh `validasiNamaPemasukan` (Task 2) dan kontrak rumus (Task 3).
- **Nama sheet 87 karakter** → tab pasangan melebihi batas 100 karakter Sheets dan gagal dibuat. Dicegah batas 86 (Task 2).
- **Request lama tanpa `sheetKeluar`** (`sheet: "PENGELUARAN"`) → pengeluaran ditulis ke `PENGELUARAN - PENGELUARAN`. Dicegah legacy alias (Task 3).
- **Hapus sheet terakhir** → kedua tab terhapus sehingga spreadsheet tidak punya tab. Dicegah guard minimum pasangan (Task 4).
- **Ganti sheet tanpa Tarik Data** → daftar sheet lama tampil dan ikut tersinkron ke sheet baru. Dicegah kunci per-sheet + deteksi pergantian di `onResume` (Task 5).

---

### Task 1: RebagMode — konvensi, kunci per-sheet, dan pemetaan pasangan

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/RebagMode.kt`
- Test: `app/src/test/java/id/cctv/rebag/RebagModeTest.kt`

**Interfaces:**
- Produces: `RebagMode.TAB_KELUAR`, `sheetKeluarMapKey(mode)`, `rowsSheetKey(mode, sheet)`, `draftSheetKey(mode, sheet)`, `notifMasukSheetKey(mode, sheet)`, `notifKeluarSheetKey(mode, sheet)`, `namaTabKeluar(namaMasuk)`, `bacaPetaKeluar(json)`, `tabKeluarEfektif(mode, sheet, peta)`, `petaKeluarDengan(peta, sheet, keluar)`.

- [ ] **Step 1: Tulis tes yang gagal** di `RebagModeTest.kt`:
  - `namaTabKeluar("REBAG SPHP") == "PENGELUARAN"`
  - `namaTabKeluar("REBAG SPHP 2") == "REBAG SPHP 2 - PENGELUARAN"`
  - `rowsSheetKey("sphp","REBAG SPHP 2") == "rows_sphp::REBAG SPHP 2"`, pola sama untuk `draftSheetKey`, `notifMasukSheetKey`, `notifKeluarSheetKey`
  - `sheetKeluarMapKey("sphp") == "sheetKeluarMap_sphp"`
  - `tabKeluarEfektif("sphp","REBAG SPHP", emptyMap()) == "PENGELUARAN"`
  - `tabKeluarEfektif("sphp","BARU", emptyMap()) == "BARU - PENGELUARAN"`
  - `tabKeluarEfektif("sphp","BARU", mapOf("BARU" to "KASIR - PENGELUARAN")) == "KASIR - PENGELUARAN"`
  - `tabKeluarEfektif("banpang","REBAG HARIAN", emptyMap()) == ""`
  - `bacaPetaKeluar("{\"A\":\"B\"}")["A"] == "B"` dan `bacaPetaKeluar(null).isEmpty()`
  - `JSONObject(petaKeluarDengan(emptyMap(), "A", "A - PENGELUARAN")).getString("A") == "A - PENGELUARAN"`

- [ ] **Step 2: Jalankan tes, pastikan gagal** — `.\gradlew testReleaseUnitTest --tests id.cctv.rebag.RebagModeTest`. Expected: unresolved reference.

- [ ] **Step 3: Implementasi di `RebagMode.kt`** — fungsi di atas. `bacaPetaKeluar` memakai `org.json.JSONObject`, mengembalikan `emptyMap()` untuk null/rusak. `tabKeluarEfektif` mengembalikan `""` bila `key(mode) != SPHP`; mencari peta dulu, lalu jatuh ke `namaTabKeluar(sheet)`. Biarkan `rowsKey(mode)` dll. apa adanya agar tes lama tetap lolos.

- [ ] **Step 4: Jalankan tes, pastikan lolos** — perintah sama. Expected: PASS.

- [ ] **Step 5: Commit** — `git add ... && git commit -m "feat: pairing helper dan kunci prefs per sheet"`

---

### Task 2: Validasi nama pemasukan

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/SheetNameValidator.kt`
- Test: `app/src/test/java/id/cctv/rebag/SheetNameValidatorTest.kt`

**Interfaces:**
- Consumes: `SheetNameValidator.validasi(nama)`
- Produces: `SheetNameValidator.validasiNamaPemasukan(nama: String): String?`

- [ ] **Step 1: Tulis tes yang gagal** — `namaDenganApostrofDiTengahDitolak()` (`"Beras' 26"`), `namaPemasukanTerlaluPanjangDitolak()` (87 karakter), `namaPemasukanKeluarDitolak()` (`"PENGELUARAN"`), `namaBerakhirSufiksDitolak()` (`"Jan - PENGELUARAN"`), `nama86KarakterDiterima()`.

- [ ] **Step 2: Jalankan tes, pastikan gagal** — `.\gradlew testReleaseUnitTest --tests id.cctv.rebag.SheetNameValidatorTest`.

- [ ] **Step 3: Implementasi** — `validasi` menolak `'` di posisi mana pun; `validasiNamaPemasukan` memanggil `validasi`, lalu menolak panjang > 86, nama yang sama dengan `RebagMode.TAB_KELUAR` atau berakhir `" - PENGELUARAN"` (abaikan huruf besar/kecil).

- [ ] **Step 4: Jalankan tes, pastikan lolos** — perintah sama. Expected: PASS (termasuk tes lama).

- [ ] **Step 5: Commit** — `git commit -m "feat: validasi nama sheet pemasukan SPHP"`

---

### Task 3: Apps Script — routing `sheetKeluar` dan alias legacy

**Files:**
- Modify: `docs/apps-script/TanpaToken.gs`, `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`
- Test: `app/src/test/java/id/cctv/rebag/ScriptContractTest.kt`

**Interfaces:**
- Consumes: `NAMA_TAB_KELUAR`, `NAMA_TAB_SPHP`, `_formatPengeluaran(sh, pengali)`
- Produces: `_namaTabKeluar(namaMasuk)`, `_namaKeluarDariBody(body)`, `_tabKeluar(ss, body, pengali)`; `namaKeluar` sebagai parameter opsional pada `_tulisRingkasan`, `_refreshRingkasanRingan`, `_formatTab`, `_buatTab`, `_pastikanTab`.

- [ ] **Step 1: Tulis tes kontrak yang gagal** di `ScriptContractTest.kt` (helper `skrip` sudah ada):
  - `routingKeluarMendukungNamaPasangan()`: kedua file mengandung `function _namaTabKeluar(`, `function _namaKeluarDariBody(`, `function _tabKeluar(`, dan `body.sheetKeluar`.
  - `aliasLegacyKeluarTetapKeTabLama()`: kedua file mengandung `body.sheet === NAMA_TAB_KELUAR) return NAMA_TAB_KELUAR;` dan **tidak** mengandung `body.sheet === NAMA_TAB_KELUAR ? null : _pastikanTab`.
  - `namaKeluarMencapaiRingkasan()`: kedua file mengandung `namaKeluar` dan `"'!C5:C100"` serta `!isi.contains("PENGELUARAN!C5:C100")` tidak dipakai (rumus dinamis; `NAMA_TAB_KELUAR` hanya sebagai default).
  - `duaSalinanScriptIdentik()`: isi kedua file sama persis.

- [ ] **Step 2: Jalankan tes, pastikan gagal** — `.\gradlew testReleaseUnitTest --tests id.cctv.rebag.ScriptContractTest`.

- [ ] **Step 3: Implementasi di kedua file identik**:
  - Tambah `_namaTabKeluar(namaMasuk)`: `namaMasuk === NAMA_TAB_SPHP ? NAMA_TAB_KELUAR : namaMasuk + ' - PENGELUARAN'`.
  - Tambah `_namaKeluarDariBody(body)`: bila `body.sheetKeluar` tidak kosong pakai itu; bila `body.sheet === NAMA_TAB_KELUAR` kembalikan `NAMA_TAB_KELUAR`; selainnya `_namaTabKeluar(body.sheet || NAMA_TAB_SPHP)`.
  - Tambah `_tabKeluar(ss, body, pengali)`: ambil tab sesuai `_namaKeluarDariBody`, buat + `_formatPengeluaran(sh, pengali)` bila belum ada.
  - Ganti semua pemakaian tetap `NAMA_TAB_KELUAR` di `doPost` guard, `cekbaru`, `bacaPengeluaran`, cabang `tambah`, `hapus`, `edit`, `clear`, `migrasiPemisahan` dengan nama hasil resolusi.
  - Teruskan `namaKeluar` ke `_formatTab`/`_tulisRingkasan`/`_refreshRingkasanRingan` agar rumus `Total Beras Keluar` dan `SISA` memakai `'<nama>'!C5:C100`; default tetap `NAMA_TAB_KELUAR`.

- [ ] **Step 4: Jalankan tes, pastikan lolos** — perintah sama. Expected: PASS.

- [ ] **Step 5: Commit** — `git commit -m "feat: script arahkan pengeluaran ke tab pasangan"`

---

### Task 4: Apps Script — buat dan hapus pasangan tab

**Files:**
- Modify: kedua `TanpaToken.gs` (sama seperti Task 3), `ScriptContractTest.kt`

**Interfaces:**
- Consumes: `_buatTab(ss, nama, pengali)`, `_tabKeluar(ss, body, pengali)` (Task 3)
- Produces: aksi `buat` mengembalikan `{ok:true, sheet, sheetKeluar}`; aksi `hapusTab` menerima `sheetKeluar`.

- [ ] **Step 1: Tulis tes kontrak yang gagal** — `buatMembuatPasangan()`: kedua file mengandung `body.sheetKeluar` di dalam cabang `aksi === 'buat'` dan kata `sheetKeluar: ` pada `_out`; `hapusTabMenghapusPasangan()`: ada pemeriksaan `getSheets().length` sebelum menghapus dua tab dan `_out` mengembalikan kedua nama; `guardPasanganTerakhir()`: ada konstanta/cek `>= 4` atau `< 4` di dekat `hapusTab`.

- [ ] **Step 2: Jalankan tes, pastikan gagal** — `.\gradlew testReleaseUnitTest --tests id.cctv.rebag.ScriptContractTest`.

- [ ] **Step 3: Implementasi di kedua file identik** — `aksi === 'buat'`: bila `body.sheetKeluar` diisi, buat tab pemasukan dan tab pengeluaran, kembalikan keduanya; bila kosong, pertahankan perilaku lama (satu tab, untuk Banpang). `aksi === 'hapusTab'`: bila `sheetKeluar` diisi, verifikasi kedua tab ada dan jumlah tab ≥ 4 sebelum menghapus keduanya; kalau tidak, kembalikan `ok:false` dengan pesan.

- [ ] **Step 4: Jalankan tes, pastikan lolos** — perintah sama. Expected: PASS.

- [ ] **Step 5: Commit** — `git commit -m "feat: buat/hapus pasangan tab lewat script"`

---

### Task 5: MainActivity — routing dan state lokal per sheet

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt`
- Test: `app/src/test/java/id/cctv/rebag/MainActivityTest.kt`

**Interfaces:**
- Consumes: semua Produce Task 1.
- Produces: companion `sheetBerubah(lama, baru)`, `ekstraTab(tab, sheetKeluar)`, `tabUntukBaris(baris, mode, tabPemasukan, tabKeluar)`, `noBerikutnya(rows, mode, tabPemasukan, keluarSaja, tabKeluar)`, `pisahBarisPerTab(rows, mode, tabPemasukan, tabKeluar)`, `simpanBaseline(context, mode, masuk, keluar, sheet)`, `kunciImpor(mode, xlsx, sheet)`; instance `tabKeluarAktif()`.

- [ ] **Step 1: Tulis tes yang gagal** di `MainActivityTest.kt`:
  - `sheetBerubahTerdeteksi()`: `sheetBerubah("REBAG SPHP","REBAG SPHP 2")` true; `sheetBerubah(null,"REBAG SPHP")` true; `sheetBerubah("A","A")` false.
  - `ekstraTabMengirimSheetKeluar()`: `ekstraTab("REBAG SPHP 2 - PENGELUARAN","X").getString("sheetKeluar") == "X"`; versi satu argumen tidak punya kunci itu.
  - `tabUntukBarisPakaiTabKeluarArgumen()`: baris keluar dengan `tabKeluar="B - PENGELUARAN"` menghasilkan nama itu.
  - `noBerikutnyaDihitungPerTabKeluar()`: argumen `tabKeluar` dipakai untuk baris keluar.
  - `pisahBarisPerTabPakaiTabKeluar()`: cabang keluar berisi baris keluar.
  - `kunciImporCsvPerSheet()` dan `kunciImporXlsxSheetAktif()`: `kunciImpor("sphp", false, "BARU") == listOf("rows_sphp::BARU")`; `kunciImpor("sphp", true, "BARU") == listOf("rows_sphp::BARU","rows_banpang")`.

- [ ] **Step 2: Jalankan tes, pastikan gagal** — `.\gradlew testReleaseUnitTest --tests id.cctv.rebag.MainActivityTest`.

- [ ] **Step 3: Implementasi**:
  - `tabKeluarAktif()` membaca map dari `RebagMode.sheetKeluarMapKey(mode)`, memakai `RebagMode.tabKeluarEfektif`, menyimpan kembali hasilnya ke map.
  - Semua `ekstraTab(TAB_KELUAR)` diganti `ekstraTab(tabKeluarAktif(), tabKeluarAktif())`; `tabUntukBaris`, `noBerikutnya`, `pisahBarisPerTab` diberi argumen `tabKeluar` dengan default `RebagMode.TAB_KELUAR` agar tes lama tetap lolos.
  - `post()` menyertakan `sheetKeluar = tabKeluarAktif()` di body (kosong untuk Banpang).
  - `simpanBaseline` memakai `RebagMode.notifMasukSheetKey`/`notifKeluarSheetKey` untuk SPHP; Banpang tetap kunci lama.
  - `gantiMode()` menyimpan rows/draft ke `rowsSheetKey`/`draftSheetKey` sheet aktif dan memuat kunci sheet aktif di mode tujuan.
  - `onCreate()` memuat `rowsSheetKey(mode, tabPemasukanAktif())`, `draftSheetKey(...)`; `onResume()` membandingkan sheet aktif dengan yang tersimpan saat resume sebelumnya dan, bila `sheetBerubah`, memuat ulang rows+draft+`refresh()`+`hitung()`+baseline.

- [ ] **Step 4: Jalankan tes, pastikan lolos** — perintah sama. Expected: PASS (semua tes lama tetap lolos).

- [ ] **Step 5: Commit** — `git commit -m "feat: routing dan state per sheet di MainActivity"`

---

### Task 6: SettingsActivity — UI pasangan, override, dan filter

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/SettingsActivity.kt`
- Test: `app/src/test/java/id/cctv/rebag/SettingsActivityTest.kt`

**Interfaces:**
- Consumes: Task 1, Task 2, Task 4.
- Produces: companion `filterTabPemasukan(daftar: List<String>): List<String>`, `validasiOverride(nama, daftarPemasukan, daftarKeluar): String?`.

- [ ] **Step 1: Tulis tes yang gagal**:
  - `filterMenyembunyikanTabKeluar()`: `filterTabPemasukan(listOf("REBAG SPHP","PENGELUARAN","REBAG SPHP 2","REBAG SPHP 2 - PENGELUARAN")) == listOf("REBAG SPHP","REBAG SPHP 2")`.
  - `overrideDitolakBilaBentrok()`: `validasiOverride("PENGELUARAN", listOf("REBAG SPHP"), emptyList())` tidak null; `validasiOverride("B - PENGELUARAN", listOf("B"), listOf("B - PENGELUARAN"))` tidak null untuk sheet lain.
  - `overrideDiterima()`: `validasiOverride("B - PENGELUARAN", listOf("B"), emptyList())` null.

- [ ] **Step 2: Jalankan tes, pastikan gagal** — `.\gradlew testReleaseUnitTest --tests id.cctv.rebag.SettingsActivityTest`.

- [ ] **Step 3: Implementasi**:
  - `filterTabPemasukan` dipakai spinner "Sheet aktif" dan `syncSheetList`.
  - Kolom "Nama tab pengeluaran" (hanya SPHP) menampilkan hasil
    `RebagMode.tabKeluarEfektif(mode, tabAktif(), RebagMode.bacaPetaKeluar(prefs.getString(RebagMode.sheetKeluarMapKey(mode), null)))`;
    mengubahnya memanggil `validasiOverride` lalu `petaKeluarDengan` ke prefs.
  - Semua pintu masuk nama (`etSheetBaru` via `simpan()`, `tabSphpEdit` via `simpan()`, `simpanSheetAktif()`, `buatSheetBaru()`) memakai `validasiNamaPemasukan`.
  - "Buat Sheet Baru" SPHP: post aksi `buat` dengan `sheet` + `sheetKeluar` (konvensi), tanpa login Google; Banpang tetap `SheetsManager.buatSheet` + login. Teks hint akun diubah menjadi "login hanya untuk manajemen sheet Banpang".
  - "Hapus Sheet" SPHP: post aksi `hapusTab` dengan `sheet` + `sheetKeluar`; dialog menyebut kedua nama; entri map dihapus. Banpang tetap `SheetsManager.hapusSheet`.
  - Rename `tabSphpEdit` memindah entri map lama ke nama baru dengan nilai tetap `PENGELUARAN`.

- [ ] **Step 4: Jalankan tes, pastikan lolos** — perintah sama. Expected: PASS.

- [ ] **Step 5: Commit** — `git commit -m "feat: pengaturan sheet dan override tab pengeluaran"`

---

### Task 7: DataBaruWorker — notifikasi per sheet

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/DataBaruWorker.kt`
- Test: `app/src/test/java/id/cctv/rebag/DataBaruWorkerTest.kt`

**Interfaces:**
- Consumes: Task 1, Task 5.

- [ ] **Step 1: Tulis tes kontrak yang gagal** — `cekbaruMengirimSheetKeluar()`: sumber `DataBaruWorker.kt` mengandung `put("sheetKeluar"` dan `RebagMode.tabKeluarEfektif(`; `baselinePerSheet()`: sumber mengandung `RebagMode.notifMasukSheetKey(` dan `RebagMode.notifKeluarSheetKey(`.

- [ ] **Step 2: Jalankan tes, pastikan gagal** — `.\gradlew testReleaseUnitTest --tests id.cctv.rebag.DataBaruWorkerTest`.

- [ ] **Step 3: Implementasi** — body `cekbaru` menambah `sheetKeluar` (hasil `RebagMode.tabKeluarEfektif(mode, sheet, peta)` dari prefs, kosong untuk Banpang). `masukLokal`/`keluarLokal` dan `simpanBaseline` memakai kunci per-sheet SPHP (`sheet`), kunci lama untuk Banpang.

- [ ] **Step 4: Jalankan tes, pastikan lolos** — perintah sama. Expected: PASS.

- [ ] **Step 5: Commit** — `git commit -m "feat: notifikasi data baru per sheet"`

---

### Task 8: Versi, verifikasi penuh, dan rilis

**Files:**
- Modify: `app/build.gradle.kts`, `PANDUAN.txt`
- Test: seluruh suite

- [ ] **Step 1: Naikkan versi** — `versionCode = 40`, `versionName = "40.0"`; perbarui baris "Versi sekarang" di `PANDUAN.txt` menjadi 40.0.

- [ ] **Step 2: Jalankan seluruh tes** — `.\gradlew testReleaseUnitTest`. Expected: PASS semua.

- [ ] **Step 3: Build APK** — `.\gradlew clean assembleDebug assemblyRelease` (dengan JAVA_HOME sesuai `PANDUAN.txt`). Expected: APK di `app/build/outputs/apk/...`.

- [ ] **Step 4: Self-review** — cek ulang spec: dua tab tercipta, sheet lama memakai `PENGELUARAN`, state per sheet, Banpang tidak berubah, dua salinan script identik, kontrak Review Focus teruji.

- [ ] **Step 5: Commit dan serahkan** — `git commit -m "chore: rilis v40.0 pasangan pengeluaran per sheet"`. User: deploy ulang Web App Apps Script, uji di HP (buat sheet → 2 tab; ganti sheet → data berubah; hapus sheet → 2 tab hilang; sheet lama tetap), lalu buat GitHub Release v40.0 dengan APK.
