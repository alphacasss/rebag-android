# Dua File Sheet (Rebag Banpang / Rebag SPHP) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Aplikasi punya dua mode (Rebag Banpang, Rebag SPHP) yang menyimpan data ke dua file Google Sheet terpisah, dengan data lokal dan daftar tab yang tidak saling berbagi.

**Architecture:** Satu Web App Apps Script dipakai bersama; aplikasi mengirim `spreadsheetId` opsional di body. Kosong → ID lama dipakai (Windows tidak berubah). Semua state per mode (baris, tab aktif, daftar tab, ID sheet) disimpan di kunci prefs berbeda lewat `RebagMode`.

**Tech Stack:** Kotlin, Android SDK (minSdk 24), Google Sheets API, Apps Script (JavaScript), JUnit 4, Gradle.

**Spec:** `docs/superpowers/specs/2026-12-08-dua-file-sheet-design.md`

## Global Constraints

- ID spreadsheet lama Banpang: `17GjcoLD8i5gmUa0G2fnJaD17naeiT24RPM5obgB0mQI`
- Tab awal Banpang: nilai prefs lama `sheetName` (default `REBAG HARIAN`). Tab awal SPHP: `REBAG SPHP`.
- `rows`, `sheetName`, `sheetNames` adalah kunci lama. Hanya dipakai sebagai nilai awal Banpang.
- Format 7 kolom dan rumus ringkasan tidak diubah.
- Jalankan perintah Gradle dari `C:\Users\zoldy\Documents\rebag-android` dengan `JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot`.
- Script ada di luar repo: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`. Perlu deploy ulang sekali.

## Review Focus

- SPHP tanpa ID terisi tidak boleh menulis ke file Banpang → test `RebagMode.spreadsheetId` (Task 1).
- Pindah mode tidak boleh mencampur baris → test `rowsKey` + `rowsAwal` (Task 1).
- Nama tab mengikuti mode → test `sheetAwal` (Task 1).
- Request tanpa `spreadsheetId` tetap memakai ID lama (app Windows) → grep Task 2.
- Tambah/hapus tab di satu mode tidak mengubah daftar tab mode lain → test `sheetNamesKey` (Task 1) + pemakaian kunci per mode di Task 5.

---

### Task 1: RebagMode (konfigurasi per mode)

**Files:**
- Create: `app/src/main/java/id/cctv/rebag/RebagMode.kt`
- Test: `app/src/test/java/id/cctv/rebag/RebagModeTest.kt`

**Interfaces:**
- Produces: `object RebagMode` dengan `BANPANG = "banpang"`, `SPHP = "sphp"`, `SPHP_TAB = "REBAG SPHP"`, dan fungsi `key(mode: String?): String`, `label(mode: String): String`, `rowsKey(mode: String): String`, `sheetKey(mode: String): String`, `sidKey(mode: String): String`, `sheetNamesKey(mode: String): String`, `rowsAwal(mode: String, lama: String?): String`, `sheetAwal(mode: String, lama: String?): String`, `spreadsheetId(mode: String, tersimpan: String?, lama: String): String`.

- [ ] **Step 1: Tulis test yang gagal** di `app/src/test/java/id/cctv/rebag/RebagModeTest.kt`:

```kotlin
package id.cctv.rebag

import org.junit.Assert.assertEquals
import org.junit.Test

class RebagModeTest {
    @Test fun kunciModeDefaultBanpang() {
        assertEquals("banpang", RebagMode.key(null))
        assertEquals("banpang", RebagMode.key("aneh"))
        assertEquals("sphp", RebagMode.key("SPHP"))
    }

    @Test fun kunciPrefsBerbedaTiapMode() {
        assertEquals("rows_banpang", RebagMode.rowsKey("banpang"))
        assertEquals("rows_sphp", RebagMode.rowsKey("sphp"))
        assertEquals("sheet_sphp", RebagMode.sheetKey("sphp"))
        assertEquals("sid_sphp", RebagMode.sidKey("sphp"))
        assertEquals("sheetNames_banpang", RebagMode.sheetNamesKey("banpang"))
        assertEquals("sheetNames_sphp", RebagMode.sheetNamesKey("sphp"))
    }

    @Test fun barisLamaHanyaUntukBanpang() {
        assertEquals("[]", RebagMode.rowsAwal("sphp", "[1]"))
        assertEquals("[1]", RebagMode.rowsAwal("banpang", "[1]"))
        assertEquals("[]", RebagMode.rowsAwal("banpang", null))
    }

    @Test fun tabAwalSphp() {
        assertEquals("REBAG SPHP", RebagMode.sheetAwal("sphp", "REBAG HARIAN"))
        assertEquals("REBAG HARIAN", RebagMode.sheetAwal("banpang", "REBAG HARIAN"))
    }

    @Test fun idSphpKosongTidakJatuhKeFileBanpang() {
        assertEquals("", RebagMode.spreadsheetId("sphp", "  ", "ID_LAMA"))
        assertEquals("ID_BARU", RebagMode.spreadsheetId("sphp", " ID_BARU ", "ID_LAMA"))
        assertEquals("ID_LAMA", RebagMode.spreadsheetId("banpang", "ID_BARU", "ID_LAMA"))
    }

    @Test fun labelMenu() {
        assertEquals("Rebag Banpang", RebagMode.label("banpang"))
        assertEquals("Rebag SPHP", RebagMode.label("sphp"))
    }
}
```

- [ ] **Step 2: Jalankan test, pastikan gagal** — `.\gradlew.bat test --tests "id.cctv.rebag.RebagModeTest"`
  Expected: FAIL, `RebagMode` belum ada.

- [ ] **Step 3: Implementasi `RebagMode`** di `app/src/main/java/id/cctv/rebag/RebagMode.kt`. Semua fungsi murni: `key` memetakan `"sphp"` (abaikan huruf/spasi) ke `SPHP`, selain itu `BANPANG`. `spreadsheetId` mengembalikan `lama` untuk Banpang; untuk SPHP mengembalikan `tersimpan.trim()` atau `""` bila kosong. Fungsi lain sesuai nama pola `<kunci>_<mode>`; `rowsAwal`/`sheetAwal` memakai nilai lama hanya untuk Banpang.

- [ ] **Step 4: Jalankan test, pastikan lolos** — `.\gradlew.bat test --tests "id.cctv.rebag.RebagModeTest"`
  Expected: PASS, 6 test.

- [ ] **Step 5: Commit** — `git add app/src/main/java/id/cctv/rebag/RebagMode.kt app/src/test/java/id/cctv/rebag/RebagModeTest.kt && git commit -m "feat: mode config with isolated prefs keys"`

### Task 2: Apps Script terima spreadsheetId

**Files:**
- Modify: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`

**Interfaces:**
- Consumes: `SPREADSHEET_ID` global yang sudah ada.
- Produces: `function _bukaSS(id)` → `SpreadsheetApp.openById(id || SPREADSHEET_ID)`; `doGet` membaca `e.parameter.spreadsheetId`; `doPost` membaca `body.spreadsheetId`.

- [ ] **Step 1: Tambah helper** `_bukaSS(id)` dekat deklarasi global. Body: `return SpreadsheetApp.openById(id || SPREADSHEET_ID);`

- [ ] **Step 2: Ganti pemanggilan** di `doGet` (baris ~35) menjadi `var ss = _bukaSS(e && e.parameter ? e.parameter.spreadsheetId : '');` dan di `doPost` (baris ~67) menjadi `var ss = _bukaSS(body.spreadsheetId);`. Biarkan `NAMA_TAB` sebagai fallback tab.

- [ ] **Step 3: Verifikasi statis** — `Select-String -Path "C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs" -Pattern "_bukaSS|body\.spreadsheetId|e\.parameter\.spreadsheetId"`
  Expected: helper + 2 pemanggilan muncul; tidak ada `openById(SPREADSHEET_ID)` langsung di `doGet`/`doPost`.

- [ ] **Step 4: Deploy ulang Web App** (manual, di Apps Script editor). Tidak ada commit Git untuk file ini.

### Task 3: SheetsManager terima ID spreadsheet

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/SheetsManager.kt:49-99`, `:102-160`
- Test: `app/src/test/java/id/cctv/rebag/SheetsManagerTest.kt`

**Interfaces:**
- Consumes: `RebagMode.spreadsheetId` (Task 1).
- Produces: `fun idSheet(mode: String, tersimpan: String?, lama: String): String` di companion, `fun buatSheet(spreadsheetId: String, nama: String, selesai: (Boolean, String) -> Unit)`, `fun hapusSheet(spreadsheetId: String, nama: String, selesai: (Boolean, String) -> Unit)`.

- [ ] **Step 1: Tulis test** di `SheetsManagerTest.kt` (tambah `import org.junit.Assert.assertEquals`):

```kotlin
@Test fun idSphpKosongTidakMemakaiIdBanpang() {
    assertEquals("", SheetsManager.idSheet("sphp", "  ", "ID_LAMA"))
    assertEquals("ID_BARU", SheetsManager.idSheet("sphp", " ID_BARU ", "ID_LAMA"))
}
```

- [ ] **Step 2: Jalankan test, pastikan gagal** — `.\gradlew.bat test --tests "id.cctv.rebag.SheetsManagerTest"`
  Expected: FAIL, `idSheet` belum ada.

- [ ] **Step 3: Tambah** `fun idSheet(mode: String, tersimpan: String?, lama: String): String = RebagMode.spreadsheetId(mode, tersimpan, lama)` di companion. Ubah tanda tangan kedua fungsi menerima `spreadsheetId: String` sebagai parameter pertama, dan ganti semua `SheetTemplate.SPREADSHEET_ID` di dalamnya dengan parameter itu. Pesan error 403 tetap sama.

- [ ] **Step 4: Jalankan seluruh unit test** — `.\gradlew.bat test`
  Expected: PASS.

- [ ] **Step 5: Commit** — `git add app/src/main/java/id/cctv/rebag/SheetsManager.kt app/src/test/java/id/cctv/rebag/SheetsManagerTest.kt && git commit -m "feat: sheets manager targets given spreadsheet"`

### Task 4: MainActivity pemilih mode + kirim ID

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt:32-49`, `:120-176`, `:285-292`, `:652-687`

**Interfaces:**
- Consumes: `RebagMode` (Task 1), `SheetsManager.idSheet` (Task 3), `SheetTemplate.SPREADSHEET_ID`, `post()` yang sudah ada.
- Produces: `private var mode: String`, `private fun gantiMode(baru: String)`, `private fun updateModeUi()`. `post()` mengirim field `sheet` dan `spreadsheetId`.

- [ ] **Step 1: Tambah state** `private var mode = RebagMode.BANPANG` dan `lateinit var btnBanpang: Button`, `btnSphp: Button`. Di `onCreate` setelah `super.onCreate`, set `mode = RebagMode.key(prefs.getString("mode", RebagMode.BANPANG))`.

- [ ] **Step 2: Tambah UI** dua tombol di bawah header (`Ui.row` dengan `Ui.button`), teks `Rebag Banpang` / `Rebag SPHP`, klik memanggil `gantiMode(...)`. `updateModeUi()` mengubah background tombol aktif ke `Ui.pressable(Ui.ACCENT, 10f)` dan non-aktif ke `Ui.pressable(Ui.SURFACE, 10f, Ui.ACCENT)`. Panggil sekali setelah tombol dibuat.

- [ ] **Step 3: Isolasi baris** ganti pembacaan `prefs.getString("rows", ...)` di `onCreate` dengan kunci `RebagMode.rowsKey(mode)` dan fallback `RebagMode.rowsAwal(mode, prefs.getString("rows", null))`. Di `simpan`, `editBaris`, `konfirmasiHapus`, `tarik`, `hapusSemua`, ganti `putString("rows", ...)` dengan `putString(RebagMode.rowsKey(mode), ...)`. `gantiMode(baru)` menyimpan baris lama ke kunci lama, mengubah `mode`, menyimpan `prefs.putString("mode", baru)`, memuat baris mode baru, lalu `refresh()`, `hitung()`, `updateModeUi()`.

- [ ] **Step 4: Kirim sheet + ID** di `post()`: hitung `val sid = SheetsManager.idSheet(mode, prefs.getString(RebagMode.sidKey(mode), ""), SheetTemplate.SPREADSHEET_ID)`; bila `sid.isBlank()` set `statusText` "Isi ID spreadsheet SPHP di Pengaturan." dan return tanpa request. Else `put("spreadsheetId", sid)`. Ganti `put("sheet", prefs.getString("sheetName", "REBAG HARIAN"))` dengan `RebagMode.sheetKey(mode)` + fallback `RebagMode.sheetAwal(mode, prefs.getString("sheetName", "REBAG HARIAN"))`.

- [ ] **Step 5: Verifikasi** — `.\gradlew.bat assembleDebug`
  Expected: BUILD SUCCESSFUL, `app/build/outputs/apk/debug/RebagHarian-v15.0.apk` ada.

- [ ] **Step 6: Commit** — `git add app/src/main/java/id/cctv/rebag/MainActivity.kt && git commit -m "feat: mode switch with isolated local rows"`

### Task 5: Settings dua konfigurasi + manajemen tab per mode

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/SettingsActivity.kt:52-83`, `:85-122`, `:149-174`, `:176-215`, `:217-266`, `:339-393`

**Interfaces:**
- Consumes: `RebagMode` (Task 1), `SheetsManager` signature baru (Task 3).
- Produces: prefs `sid_banpang`, `sid_sphp`, `sheet_banpang`, `sheet_sphp`, `sheetNames_banpang`, `sheetNames_sphp`.

- [ ] **Step 1: Tambah field** `lateinit var sidBanpangEdit: EditText`, `sidSphpEdit: EditText`, `tabBanpangEdit: EditText`, `tabSphpEdit: EditText`. Di kartu koneksi tambah dua input ID spreadsheet (hint: ID spreadsheet Google) dengan nilai awal `prefs.getString(RebagMode.sidKey(BANPANG), "")` dan `SheetTemplate.SPREADSHEET_ID` untuk Banpang, kosong untuk SPHP. Di kartu sheet tambah dua input nama tab dengan fallback `RebagMode.sheetAwal(...)`.

- [ ] **Step 2: Simpan** di `simpan()`: tulis keempat kunci `RebagMode.sidKey`, `RebagMode.sheetKey` untuk kedua mode; hapus penulisan kunci lama `sheetName`. Pertahankan validasi URL `https://`.

- [ ] **Step 3: Mode aktif** di `onCreate`: `val mode = RebagMode.key(prefs.getString("mode", RebagMode.BANPANG))`; ganti semua `prefs.getString("sheetName", ...)`, `sheetNames`, dan `sheetName` di blok manajemen sheet dengan kunci `RebagMode.sheetKey(mode)` / `RebagMode.sheetNamesKey(mode)` + fallback `RebagMode.sheetAwal(mode, ...)`. Tambah label "Mode aktif: ${RebagMode.label(mode)}".

- [ ] **Step 4: Teruskan ID** ke `sheetsManager.buatSheet(sid, nama) {...}` dan `sheetsManager.hapusSheet(sid, nama) {...}`; `sid` dihitung dari `SheetsManager.idSheet(mode, prefs.getString(RebagMode.sidKey(mode), ""), SheetTemplate.SPREADSHEET_ID)`. Bila kosong, tampilkan Toast "Isi ID spreadsheet mode ini dulu." dan return. Tambah `put("spreadsheetId", sid)` pada body `buatSheet()` dan `syncSheetList()`.

- [ ] **Step 5: Verifikasi** — `.\gradlew.bat test` lalu `.\gradlew.bat assembleDebug`
  Expected: PASS + BUILD SUCCESSFUL.

- [ ] **Step 6: Commit** — `git add app/src/main/java/id/cctv/rebag/SettingsActivity.kt && git commit -m "feat: per-mode sheet config in settings"`

### Task 6: Verifikasi akhir

**Files:** tidak ada perubahan kode.

- [ ] **Step 1: Jalankan** `.\gradlew.bat clean test assembleDebug`
  Expected: BUILD SUCCESSFUL, semua unit test lolos.

- [ ] **Step 2: Uji manual di HP** — pasang APK, isi ID spreadsheet SPHP, pindah mode, input 1 baris di tiap mode, tekan "Tarik Data" di tiap mode.
  Expected: kedua file Google Sheet berisi baris sesuai mode, tidak ada baris Banpang di file SPHP.

- [ ] **Step 3: Catat** hasil uji manual di `docs/superpowers/specs/2026-12-08-dua-file-sheet-design.md` bagian baru "Hasil uji". Commit bila perlu.
