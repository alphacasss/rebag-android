# Buat Sheet Baru Tanpa code.js Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tombol "Buat Sheet Baru" di `SettingsActivity` membuat tab Google Sheets memakai login Google + Sheets API, tanpa memanggil Apps Script.

**Architecture:** Logika dipecah jadi tiga bagian: `SheetNameValidator` (murni, diuji di JVM), `SheetTemplate` (membangun daftar `Request` batchUpdate sesuai format `_formatTab()` di `.gs`, juga diuji di JVM), dan `SheetsManager` (Google Sign-In + panggilan API, diikat ke UI oleh `SettingsActivity`). "Sync Sheet List", data harian, dan aplikasi Windows tidak berubah.

**Tech Stack:** Kotlin 2.1.21, AGP 8.10.1, Java 17, `com.google.android.gms:play-services-auth:21.6.0`, `com.google.api-client:google-api-client-android:2.8.0`, `com.google.apis:google-api-services-sheets:v4-rev20250603-2.0.0`, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-03-sheet-tanpa-codejs-design.md`

## Global Constraints

- Package `id.cctv.rebag`; `minSdk = 24`, `targetSdk = 34`; jangan ubah `versionCode = 10` / `versionName = "10.0"` pada pekerjaan ini.
- Tanda tangan tetap `~/.android/debug.keystore` (SHA-1 `42:9A:0C:F9:12:2A:8E:AB:40:41:00:26:8F:C5:A9:18:5C:99:F2:74`). Jangan ubah konfigurasi signing.
- Spreadsheet ID: `17GjcoLD8i5gmUa0G2fnJaD17naeiT24RPM5obgB0mQI`.
- Scope Google: `https://www.googleapis.com/auth/spreadsheets` — tidak boleh lebih luas.
- Sumber kebenaran format: `_formatTab()` dan `_tulisRingkasan()` di `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`.
- `HEADER` persis: `No, Tanggal, Total Hasil Rebag, Kuantum, Jumlah Koli per Hari, Kuantum, Lokasi Tumpukan`.
- Warna persis: `#1F3A5F` (teks utama), `#DCE6F1` (header), `#FFF2CC` (selang ringkasan), `#FFFFFF` (putih), `#8FAADC` (border header), `#B7C9E2` (border data), `#D6B656` (border ringkasan), `#666666` (catatan baris 3).
- Baris: data `5..34`, ringkasan `38..44`, freeze 4 baris. Lebar kolom A..G: `55, 115, 165, 120, 165, 120, 165` pixel.
- Pada sheet baru kosong, `akhirData = 5`; rumus ringkasan harus memakai rentang `B5:B5`, `C5:C5`, `D5:D5`, `E5:E5`, `F5:F5`, dan rumus baris 41 `=C41*10`.
- Nama sheet dilarang mengandung `[ ] * ? / \` **dan koma**, maksimal 100 karakter, tidak boleh diawali/diakhiri `'`.
- Satu akun Google saja; tidak ada account picker/verifikasi email.
- "Sync Sheet List" tetap `action: daftar` lewat Web App. Jangan sentuh `MainActivity`, `code.js`, atau aplikasi Windows.

## Review Focus

- Nama sheet `Jan, Feb` → validator menolak; `prefs["sheetNames"]` comma-joined tidak pecah. **Test:** `SheetNameValidatorTest.namaDenganKomaDitolak` (Task 1).
- Nama sheet 101 karakter / berisi `[` / diawali `'` → ditolak sebelum panggilan API. **Test:** `SheetNameValidatorTest.namaTerlaluPanjangDitolak`, `namaBerkarakterTerlarangDitolak`, `namaDiawaliKutipDitolak` (Task 1).
- Tab dibuat di luar aplikasi sehingga prefs basi → duplikat tetap terdeteksi lewat `spreadsheets.get` langsung. **Test:** `SheetsManagerTest.duplikatDicekDariApiBukanPrefs` (Task 3, dengan fake `Sheets` API).
- Akun belum login / sheet belum di-share → alur login muncul dan 403 diterjemahkan jadi "Share spreadsheet ke akun Google Anda sebagai Editor.", bukan exception. **Test:** manual di HP (Task 3, langkah verifikasi).
- Format A2 dan ringkasan: subtitle statis harus kalah oleh rumus dinamis; rumus memakai `B5:B5`, bukan `B5:B34`. **Test:** `SheetTemplateTest.rumusRingkasanMemakaiAkhirDataLima` dan `SheetTemplateTest.adaRumusA2` (Task 2).

---

### Task 1: Dependensi, izin, dan validasi nama sheet

**Files:**
- Modify: `app/build.gradle.kts` (blok `dependencies`)
- Modify: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/id/cctv/rebag/SheetNameValidator.kt`
- Test: `app/src/test/java/id/cctv/rebag/SheetNameValidatorTest.kt`

**Interfaces:**
- Consumes: tidak ada.
- Produces: `object SheetNameValidator` dengan `fun validasi(nama: String): String?` (`null` = valid, selain itu pesan error untuk Toast) dan `fun sudahAda(nama: String, daftar: Collection<String>): Boolean` (perbandingan `ignoreCase = true`).

- [ ] **Step 1: Tambah dependensi**

Di `app/build.gradle.kts`, di dalam `dependencies`, tambahkan tiga baris:
```kotlin
implementation("com.google.android.gms:play-services-auth:21.6.0")
implementation("com.google.api-client:google-api-client-android:2.8.0")
implementation("com.google.apis:google-api-services-sheets:v4-rev20250603-2.0.0")
```
Jika build gagal karena method count, tambahkan `multiDexEnabled = true` di `defaultConfig` (minSdk 24 sudah mendukung native multidex).

- [ ] **Step 2: Tambah izin akun (fallback token)**

Di `AndroidManifest.xml`, tambahkan `<uses-permission android:name="android.permission.GET_ACCOUNTS" />` di sebelah `INTERNET`. Hapus lagi hanya jika Pengujian Task 3 membuktikan token didapat tanpa izin ini.

- [ ] **Step 3: Tulis test yang gagal**

Buat `SheetNameValidatorTest.kt` dengan test JUnit 4:
```kotlin
@Test fun namaValidDiterima() { assertNull(SheetNameValidator.validasi("Januari 2026")) }
@Test fun namaKosongDitolak() { assertNotNull(SheetNameValidator.validasi("  ")) }
@Test fun namaDenganKomaDitolak() { assertTrue(SheetNameValidator.validasi("Jan, Feb")!!.contains("koma")) }
@Test fun namaBerkarakterTerlarangDitolak() { assertTrue(SheetNameValidator.validasi("A[B")!!.isNotBlank()) }
@Test fun namaTerlaluPanjangDitolak() { assertTrue(SheetNameValidator.validasi("a".repeat(101))!!.isNotBlank()) }
@Test fun namaDiawaliKutipDitolak() { assertTrue(SheetNameValidator.validasi("'Jan")!!.isNotBlank()) }
@Test fun duplikatIgnoreCaseTerdeteksi() { assertTrue(SheetNameValidator.sudahAda("JAN", listOf("Januari", "jan"))) }
```

- [ ] **Step 4: Jalankan test, pastikan gagal**

Run: `$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot"; .\gradlew testDebugUnitTest --tests "*SheetNameValidatorTest" --console=plain`
Expected: FAIL — `SheetNameValidator` belum ada.

- [ ] **Step 5: Implementasi validator**

Buat `SheetNameValidator.kt`. `validasi` mengembalikan `null` hanya jika: trim tidak kosong, panjang ≤ 100, tidak mengandung salah satu `[ ] * ? / \ ,`, dan tidak diawali/diakhiri `'`. Pesan error bahasa Indonesia yang singkat; pesan untuk koma harus mengandung kata "koma". `sudahAda` memakai `any { it.equals(nama, ignoreCase = true) }`.

- [ ] **Step 6: Jalankan test, pastikan lulus**

Run: perintah Step 4. Expected: PASS (7 test).

- [ ] **Step 7: Commit**

```bash
git add app/build.gradle.kts app/src/main/AndroidManifest.xml app/src/main/java/id/cctv/rebag/SheetNameValidator.kt app/src/test/java/id/cctv/rebag/SheetNameValidatorTest.kt
git commit -m "feat: add Google deps and sheet name validation"
```

---

### Task 2: Pembangun request format sheet

**Files:**
- Create: `app/src/main/java/id/cctv/rebag/SheetTemplate.kt`
- Test: `app/src/test/java/id/cctv/rebag/SheetTemplateTest.kt`

**Interfaces:**
- Consumes: `SheetNameValidator` tidak dipakai di sini (validasi di Task 3).
- Produces:
```kotlin
object SheetTemplate {
    const val SPREADSHEET_ID = "17GjcoLD8i5gmUa0G2fnJaD17naeiT24RPM5obgB0mQI"
    const val SCOPE = "https://www.googleapis.com/auth/spreadsheets"
    val HEADER: List<String>
    fun requestTambahSheet(nama: String): List<Request>
    fun requestFormat(sheetId: Int): List<Request>
}
```
`Request` = `com.google.api.services.sheets.v4.model.Request`. `requestTambahSheet` menghasilkan tepat satu request `addSheet` dengan `properties.title = nama`. `requestFormat` menghasilkan request-request untuk sheetId yang diberikan.

- [ ] **Step 1: Tulis test yang gagal**

`SheetTemplateTest.kt`, JUnit 4, assertion memakai getter model Sheets API:
```kotlin
@Test fun requestTambahSheetMemakaiNama() {
    val r = SheetTemplate.requestTambahSheet("Januari 2026")
    assertEquals(1, r.size)
    assertEquals("Januari 2026", r[0].addSheet.properties.title)
}
@Test fun headerTujuhKolomPersis() {
    assertEquals(listOf("No","Tanggal","Total Hasil Rebag","Kuantum","Jumlah Koli per Hari","Kuantum","Lokasi Tumpukan"), SheetTemplate.HEADER)
}
@Test fun freezeEmpatBarisDanLebarKolom() {
    val r = SheetTemplate.requestFormat(0)
    assertTrue(r.any { it.updateSheetProperties?.properties?.gridProperties?.frozenRowCount == 4 })
    val lebar = r.filter { it.updateDimensionProperties != null }
        .map { it.updateDimensionProperties.properties.pixelSize.toInt() }
    assertEquals(listOf(55,115,165,120,165,120,165), lebar)
}
@Test fun rumusRingkasanMemakaiAkhirDataLima() {
    val teks = SheetTemplate.requestFormat(0).joinToString(" ") { it.toString() }
    assertTrue(teks.contains("=COUNTA(B5:B5)"))
    assertTrue(teks.contains("=C41*10"))
    assertTrue(teks.contains("=SUM(E5:E5)"))
}
@Test fun adaRumusA2() {
    val teks = SheetTemplate.requestFormat(0).joinToString(" ") { it.toString() }
    assertTrue(teks.contains("TEXT(IFERROR(INDEX(C5:C5"))
}
@Test fun semuaRequestMenujuSheetIdYangDiberikan() {
    assertTrue(SheetTemplate.requestFormat(17).all { req ->
        req.addSheet == null && when {
            req.repeatCell != null -> req.repeatCell.range.sheetId == 17
            req.updateCells != null -> req.updateCells.range.sheetId == 17
            req.mergeCells != null -> req.mergeCells.range.sheetId == 17
            req.updateSheetProperties != null -> true
            req.updateDimensionProperties != null -> req.updateDimensionProperties.range.sheetId == 17
            req.updateRows != null -> req.updateRows.range.sheetId == 17
            else -> false
        }
    })
}
```

- [ ] **Step 2: Jalankan test, pastikan gagal**

Run: `$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot"; .\gradlew testDebugUnitTest --tests "*SheetTemplateTest" --console=plain`
Expected: FAIL — `SheetTemplate` belum ada.

- [ ] **Step 3: Implementasi `SheetTemplate`**

Buat file dengan konstanta dan fungsi di atas. Susun `requestFormat` dari `_formatTab()`/`_tulisRingkasan()` dengan `repeatCell` (nilai + `CellFormat`: warna, font, alignment, border, numberFormat), `mergeCells`, `updateCells` untuk rumus, `updateSheetProperties` (frozenRowCount = 4), `updateDimensionProperties` (lebar kolom), `updateRows` (rowHeight 32). Urutan: baris 1–3 → baris 4 → area A5:G34 → A2 rumus → ringkasan 38–44. Pakai `akhirData = 5` untuk semua rumus; `h = 38` sehingga rumus ketiga `=C41*10`. `A2` harus ditulis sebagai `userEnteredValue.formulaValue`, bukan `stringValue`.

- [ ] **Step 4: Jalankan test, pastikan lulus**

Run: perintah Step 2. Expected: PASS (6 test).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/id/cctv/rebag/SheetTemplate.kt app/src/test/java/id/cctv/rebag/SheetTemplateTest.kt
git commit -m "feat: build Sheets batchUpdate requests for new tab format"
```

---

### Task 3: Login Google, panggil API, dan pasang ke Pengaturan

**Files:**
- Create: `app/src/main/java/id/cctv/rebag/SheetsManager.kt`
- Create: `app/src/test/java/id/cctv/rebag/SheetsManagerTest.kt`
- Modify: `app/src/main/java/id/cctv/rebag/SettingsActivity.kt` (card sheet di baris 78–105, tombol di baris 99–103)

**Interfaces:**
- Consumes: `SheetTemplate.SPREADSHEET_ID`, `SheetTemplate.SCOPE`, `SheetTemplate.requestTambahSheet`, `SheetTemplate.requestFormat`, `SheetNameValidator.validasi`, `SheetNameValidator.sudahAda`.
- Produces:
```kotlin
class SheetsManager(private val activity: Activity) {
    companion object {
        fun adaDiApi(nama: String, dariApi: List<String>, dariPrefs: List<String>): Boolean
    }
    fun akunMasuk(): GoogleSignInAccount?
    fun intentLogin(): Intent
    fun buatSheet(nama: String, selesai: (Boolean, String) -> Unit)
}
```
`selesai` dipanggil di UI thread dengan `(true, "")` sukses atau `(false, pesanError)`.

- [ ] **Step 1: Setup manual oleh pengguna (blocker)**

Minta pengguna melakukan sekali: (a) aktifkan Google Sheets API di Cloud Console; (b) OAuth consent screen External + tambahkan akun Google sebagai *test user*; (c) buat OAuth client Android dengan package `id.cctv.rebag` dan SHA-1 `42:9A:0C:F9:12:2A:8E:AB:40:41:00:26:8F:C5:A9:18:5C:99:F2:74`; (d) share spreadsheet `17GjcoLD8i5gmUa0G2fnJaD17naeiT24RPM5obgB0mQI` ke akun itu sebagai Editor. Tanda selesai sebelum lanjut: pengguna mengonfirmasi keempatnya sudah dilakukan.

- [ ] **Step 2: Tulis test yang gagal untuk deteksi duplikat**

`SheetsManagerTest.kt`, JUnit 4. Uji fungsi murni yang diekspos manager:
```kotlin
@Test fun duplikatDicekDariApiBukanPrefs() {
    val dariApi = listOf("Januari", "Februari")
    val prefsBasi = listOf("Maret")
    assertTrue(SheetsManager.adaDiApi("januari", dariApi, prefsBasi))
}
```
`adaDiApi(nama, daftarDariApi, daftarPrefs)` harus mengabaikan `daftarPrefs` dan memakai `SheetNameValidator.sudahAda(nama, daftarDariApi)`.

- [ ] **Step 3: Jalankan test, pastikan gagal**

Run: `$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot"; .\gradlew testDebugUnitTest --tests "*SheetsManagerTest" --console=plain`
Expected: FAIL — `SheetsManager` belum ada.

- [ ] **Step 4: Implementasi `SheetsManager`**

- `akunMasuk()` → `GoogleSignIn.getLastSignedInAccount(activity)`.
- `intentLogin()` → `GoogleSignIn.getClient(activity, GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestEmail().requestScopes(Scope(SheetTemplate.SCOPE)).build()).signInIntent`.
- `buatSheet`: di `Thread`, dapatkan `GoogleAccountCredential.usingOAuth2(activity, listOf(SheetTemplate.SCOPE))`, set `selectedAccountName` dari akun; bangun `Sheets.Builder(AndroidHttp.newCompatibleTransport(), GsonFactory(), credential).setApplicationName("RebagHarian").build()`.
  1. `spreadsheets().get(SPREADSHEET_ID).setFields("sheets.properties.title").execute()` → kumpulkan judul; jika `adaDiApi(...)` → selesai(false, "Sheet sudah ada.").
  2. `spreadsheets().batchUpdate(... setRequests(SheetTemplate.requestTambahSheet(nama)))` → baca `replies[0].addSheet.properties.sheetId`.
  3. `batchUpdate` kedua dengan `SheetTemplate.requestFormat(sheetId)`.
  4. `selesai(true, "")` di `activity.runOnUiThread`.
- Tangkap `Exception`; petakan `GoogleJsonResponseException` kode 403 → "Share spreadsheet ke akun Google Anda sebagai Editor.", 400 → "Sheet sudah ada.", selainnya → `e.message ?: "Gagal membuat sheet."`. Semua via `runOnUiThread`.
- Jika `akunMasuk() == null`, langsung `selesai(false, "Login Google dulu untuk membuat sheet.")`.

- [ ] **Step 5: Jalankan test, pastikan lulus**

Run: perintah Step 3. Expected: PASS. Lalu jalankan `$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot"; .\gradlew assembleDebug --console=plain` → BUILD SUCCESSFUL.

- [ ] **Step 6: Tambah UI login di `SettingsActivity`**

Field: `private lateinit var sheetsManager: SheetsManager`, `private var namaTertunda: String? = null`, `private val reqLogin = 991`. Di `onCreate`, inisialisasi manager; di card "MANAJEMEN SHEET" tambahkan `Ui.button(this, "Login Google", false) { startActivityForResult(sheetsManager.intentLogin(), reqLogin) }` dan `Ui.hint` yang menampilkan email `sheetsManager.akunMasuk()?.email` jika sudah login. Tombol "Sync Sheet List" tidak diubah.

- [ ] **Step 7: Hubungkan tombol "Buat Sheet Baru" dan `onActivityResult`**

Ubah onClick tombol "Buat Sheet Baru": validasi `etSheetBaru.text.toString().trim()` dengan `SheetNameValidator.validasi`; jika error → Toast pesan itu; jika `akunMasuk() == null` → simpan `namaTertunda`, startActivityForResult login; else → panggil `buatSheet(nama) { ok, pesan -> ... }` yang saat sukses menyimpan `prefs["sheetName"]`, menambahkan nama ke `prefs["sheetNames"]`, memanggil `pilihSheetList(...)`, dan Toast sukses. Di `onActivityResult`, jika `requestCode == reqLogin` dan `RESULT_OK`, ambil `namaTertunda`, clear, panggil `buatSheet` seperti di atas; jika gagal → Toast "Login Google gagal."

- [ ] **Step 8: Verifikasi di HP lewat WiFi ADB**

Minta pengguna membuka kunci layar HP sebelum menjalankan langkah UI di bawah.

Run:
```
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot"; .\gradlew assembleRelease --console=plain
adb install -r app\build\outputs\apk\release\RebagHarian-v10.0.apk
adb shell am start -n id.cctv.rebag/.SettingsActivity
```
Expected:
- Tombol "Login Google" muncul; setelah login, email tampil di hint.
- "Buat Sheet Baru" dengan nama `UJI 2026` membuat tab di spreadsheet, spinner terisi tanpa menekan "Sync Sheet List", Toast sukses.
- Nama `Jan, Feb` ditolak dengan pesan mengandung "koma"; nama `UJI 2026` diulang → "Sheet sudah ada.".
- Jika sheet belum di-share → 403 → Toast "Share spreadsheet ke akun Google Anda sebagai Editor.".
- Logcat tidak menampilkan stack trace dari `SheetsManager`.

- [ ] **Step 9: Commit**

```bash
git add app/src/main/java/id/cctv/rebag/SheetsManager.kt app/src/test/java/id/cctv/rebag/SheetsManagerTest.kt app/src/main/java/id/cctv/rebag/SettingsActivity.kt
git commit -m "feat: create sheet via Google Sign-In and Sheets API"
```
