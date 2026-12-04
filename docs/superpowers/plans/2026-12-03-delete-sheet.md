# Hapus Sheet Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tombol "Hapus Sheet" di Pengaturan menghapus sheet yang dipilih di spinner lewat Sheets API, dengan popup peringatan.

**Architecture:** `SheetsManager` diperluas dengan `hapusSheet`: `spreadsheets.get` memetakan nama ke `sheetId`, lalu `batchUpdate` dengan `DeleteSheetRequest`. Fungsi murni untuk memilih id dan sheet pengganti diuji di JVM. `SettingsActivity` menambah tombol dan dialog konfirmasi, lalu membersihkan prefs.

**Tech Stack:** Kotlin 2.1.21, Sheets API client (`com.google.apis:google-api-services-sheets:v4-rev20250603-2.0.0`), Google Sign-In, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-03-delete-sheet-design.md`

## Global Constraints

- Spreadsheet ID: `17GjcoLD8i5gmUa0G2fnJaD17naeiT24RPM5obgB0mQI`; scope `https://www.googleapis.com/auth/spreadsheets`.
- Package `id.cctv.rebag`; versionCode tetap 10; tanda tangan tetap `~/.android/debug.keystore`.
- `Ui.button` harus dibungkus `Ui.row(...)` agar terlihat di card vertikal.
- Login Google hanya untuk aksi sheet (buat/hapus); sinkron data tetap Web App.
- `prefs["sheetNames"]` tetap string dipisah koma; `prefs["sheetName"]` = sheet aktif.
- Satu akun Google; tidak ada account picker/verifikasi email.
- Tidak mengubah `code.js`, `MainActivity`, atau aplikasi Windows.

## Review Focus

- Satu-satunya sheet tersisa → hapus ditolak dengan "Tidak bisa menghapus satu-satunya sheet." **Test:** `SheetRemovalHelperTest.satuSheetDitolak` (Task 1).
- Sheet aktif dihapus → ganti ke "REBAG HARIAN" bila masih ada, else sheet pertama. **Test:** `SheetRemovalHelperTest.penggantiSheetAktif` (Task 1).
- Nama di spinner basi / sheet dihapus di luar aplikasi → "Sheet tidak ditemukan di spreadsheet.", bukan crash. **Test:** `SheetRemovalHelperTest.namaTidakDitemukan` (Task 1).
- 403 karena sheet belum di-share → "Share spreadsheet ke akun Google Anda sebagai Editor." **Test:** manual di HP (Task 2).
- Tanpa menekan **HAPUS** tidak ada penghapusan; dialog **BATAL** membatalkan. **Test:** manual di HP (Task 2).

---

### Task 1: Logika hapus di `SheetsManager`

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/SheetsManager.kt`
- Test: `app/src/test/java/id/cctv/rebag/SheetRemovalHelperTest.kt`

**Interfaces:**
- Consumes: `SheetTemplate.SPREADSHEET_ID`, `SheetTemplate.SCOPE`, `SheetsManager.akunMasuk()` yang sudah ada.
- Produces: di companion `SheetsManager`:
  - `fun sheetIdUntuk(nama: String, sheets: List<Pair<Int, String>>): Int?` (pair = sheetId, title; cocok persis, case-sensitive)
  - `fun sheetPengganti(nama: String, daftar: List<String>): String?` ("REBAG HARIAN" bila ada & bukan `nama`, else first yang bukan `nama`, else null)
  - `fun hapusSheet(nama: String, selesai: (Boolean, String) -> Unit)` (callback di UI thread)

- [ ] **Step 1: Tulis test yang gagal**

`SheetRemovalHelperTest.kt`, JUnit 4:
```kotlin
@Test fun satuSheetDitolak() {
    assertEquals(null, SheetsManager.sheetPengganti("REBAG HARIAN", listOf("REBAG HARIAN")))
}
@Test fun penggantiSheetAktif() {
    assertEquals("REBAG HARIAN", SheetsManager.sheetPengganti("UJI", listOf("UJI", "REBAG HARIAN")))
    assertEquals("B", SheetsManager.sheetPengganti("A", listOf("A", "B")))
}
@Test fun namaTidakDitemukan() {
    assertEquals(null, SheetsManager.sheetIdUntuk("X", listOf(1 to "A", 2 to "B")))
    assertEquals(2, SheetsManager.sheetIdUntuk("B", listOf(1 to "A", 2 to "B")))
}
```

- [ ] **Step 2: Jalankan test, pastikan gagal**

Run: `$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot"; .\gradlew testDebugUnitTest --tests "*SheetRemovalHelperTest" --console=plain`
Expected: FAIL — fungsi belum ada.

- [ ] **Step 3: Implementasi di `SheetsManager`**

Tambah tiga fungsi di companion. Implementasi `hapusSheet`: cek `akunMasuk()` (null → `selesai(false, "Login Google dulu untuk menghapus sheet.")`); di `Thread`, buat kredensial & `Sheets` persis seperti `buatSheet`; `spreadsheets().get(...).setFields("sheets.properties(sheetId,title)")` → list `Pair(sheetId, title)`; `sheetIdUntuk` null → `selesai(false, "Sheet tidak ditemukan di spreadsheet.")`; `batchUpdate` dengan `DeleteSheetRequest(sheetId)`; `selesai(true, "")`. Mapping error 403 → "Share spreadsheet ke akun Google Anda sebagai Editor.", selainnya → `e.message ?: "Gagal menghapus sheet."`. Semua callback via `activity.runOnUiThread`.

- [ ] **Step 4: Jalankan test, pastikan lulus**

Run: perintah Step 2. Expected: PASS (3 test). Lalu `.\gradlew assembleDebug --console=plain` → BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/id/cctv/rebag/SheetsManager.kt app/src/test/java/id/cctv/rebag/SheetRemovalHelperTest.kt
git commit -m "feat: delete sheet via Sheets API"
```

---

### Task 2: Tombol, konfirmasi, dan pembaruan prefs

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/SettingsActivity.kt`

**Interfaces:**
- Consumes: `SheetsManager.sheetPengganti`, `SheetsManager.hapusSheet`, `SheetsManager.akunMasuk`, `SheetsManager.intentLogin`, `pilihSheetList(daftar)` yang sudah ada.
- Produces: tombol "Hapus Sheet" berfungsi; tidak ada API baru untuk dipakai task lain.

- [ ] **Step 1: Tambah tombol dan dialog konfirmasi**

Tambah field `private var hapusTertunda = false` dan fungsi `private fun daftarSheetPrefs(): List<String> = (prefs.getString("sheetNames", "REBAG HARIAN") ?: "REBAG HARIAN").split(",").map { it.trim() }.filter { it.isNotEmpty() }`.

Di card "MANAJEMEN SHEET", setelah tombol "Buat Sheet Baru", tambahkan `Ui.row(this, Ui.button(this, "Hapus Sheet", false) { konfirmasiHapusSheet() })`. Fungsi `konfirmasiHapusSheet()`: ambil `val nama = sheetSpn.selectedItem.toString()`; hitung `sisa = daftarSheetPrefs().filter { it != nama }`; jika `sisa.isEmpty()` → Toast "Tidak bisa menghapus satu-satunya sheet." dan return; else `AlertDialog.Builder(this).setTitle("Hapus sheet").setMessage("Hapus sheet '$nama'? Semua data di sheet ini akan hilang permanen.").setPositiveButton("HAPUS") { _, _ -> ... }.setNegativeButton("BATAL", null).show()`. Di positive: jika belum login → `namaTertunda = nama; hapusTertunda = true; startActivityForResult(sheetsManager.intentLogin(), reqLogin)`; else `jalankanHapusSheet(nama, sisa)`.

- [ ] **Step 2: Jalankan hapus & perbarui prefs**

`jalankanHapusSheet(nama, sisa)` memanggil `sheetsManager.hapusSheet(nama) { berhasil, pesan -> ... }`. Saat berhasil: `prefs.edit().putString("sheetNames", sisa.joinToString(",")).putString("sheetName", SheetsManager.sheetPengganti(nama, daftarSheetPrefs()) ?: sisa.firstOrNull() ?: "REBAG HARIAN").apply()`, panggil `pilihSheetList(sisa)`, Toast "Sheet '$nama' dihapus.". Saat gagal: Toast `pesan`. Di `onActivityResult` cabang `RESULT_OK`, jika `hapusTertunda` true: ambil `nama = namaTertunda`, reset `hapusTertunda` dan `namaTertunda`, hitung `sisa = daftarSheetPrefs().filter { it != nama }`, lalu `jalankanHapusSheet(nama, sisa)` (konfirmasi sudah didapat sebelum login, jadi tidak perlu dialog kedua). Jika `hapusTertunda` false, jalankan alur buat sheet yang sudah ada.

- [ ] **Step 3: Verifikasi build & unit test**

Run: `$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot"; .\gradlew testDebugUnitTest assembleDebug --console=plain`
Expected: BUILD SUCCESSFUL, semua test lulus.

- [ ] **Step 4: Verifikasi di HP lewat WiFi ADB**

Build release, `adb install -r app\build\outputs\apk\release\RebagHarian-v10.0.apk`, buka Pengaturan. Expected: tombol "Hapus Sheet" terlihat; menekan → dialog peringatan; BATAL tidak menghapus; pilih `UJI 2026` → HAPUS → Toast "Sheet 'UJI 2026' dihapus.", spinner kembali ke sheet lain; sheet `UJI 2026` hilang dari spreadsheet; jika hanya satu sheet → Toast penolakan.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/id/cctv/rebag/SettingsActivity.kt
git commit -m "feat: confirm and wire delete sheet button"
```
