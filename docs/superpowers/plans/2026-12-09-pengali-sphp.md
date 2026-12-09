# Pengali Kuantum SPHP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Mode SPHP menghitung kuantum dengan pengali 5 di aplikasi dan di sheet; Banpang dan request lama tetap 10.

**Architecture:** `RebagMode.pengali(mode)` jadi satu sumber nilai. Aplikasi mengirim `pengali` di body request; Apps Script memakainya untuk hitungan dan rumus, dengan fallback 10. Format tab via Sheets API juga menerima pengali.

**Tech Stack:** Kotlin, JUnit 4, Google Sheets API, Apps Script (JavaScript), Gradle.

**Spec:** `docs/superpowers/specs/2026-12-09-pengali-sphp-design.md`

## Global Constraints

- Banpang: pengali `10`. SPHP: pengali `5`.
- Request tanpa `pengali` atau `pengali` bukan angka valid → script pakai `10`.
- Format 7 kolom dan struktur ringkasan tidak berubah.
- Script eksternal: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`.
- Perintah Gradle dari worktree dengan `JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot`.

## Review Focus

- SPHP harus tepat 5 → test `RebagModeTest.pengaliSphpLima`.
- Banpang harus tetap 10 → test `RebagModeTest.pengaliBanpangSepuluh`.
- Rumus baru harus memakai pengali → `SheetTemplateTest.rumusRingkasanMemakaiPengali`.
- Request lama tanpa `pengali` tetap 10 → verifikasi grep Task 4.
- Tab SPHP lama masih berisi rumus `*10` → refresh sekali lewat aksi `rapikanD` dengan `pengali: 5` di Task 5.

---

### Task 1: RebagMode.pengali

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/RebagMode.kt`
- Test: `app/src/test/java/id/cctv/rebag/RebagModeTest.kt`

**Interfaces:**
- Produces: `fun pengali(mode: String): Int` → 10 untuk Banpang, 5 untuk SPHP.

- [ ] **Step 1: Tulis test gagal** di `RebagModeTest.kt`:

```kotlin
@Test fun pengaliBanpangSepuluh() {
    assertEquals(10, RebagMode.pengali("banpang"))
}

@Test fun pengaliSphpLima() {
    assertEquals(5, RebagMode.pengali("sphp"))
}
```

- [ ] **Step 2: Jalankan** `.\gradlew.bat :app:testDebugUnitTest --tests "id.cctv.rebag.RebagModeTest"`
  Expected: FAIL, `pengali` belum ada.

- [ ] **Step 3: Implementasi** `fun pengali(mode: String): Int` di `RebagMode.kt`: `if (key(mode) == SPHP) 5 else 10`.

- [ ] **Step 4: Jalankan ulang** perintah Step 2. Expected: PASS.

- [ ] **Step 5: Commit** — `git add app/src/main/java/id/cctv/rebag/RebagMode.kt app/src/test/java/id/cctv/rebag/RebagModeTest.kt && git commit -m "feat: per-mode kuantum multiplier"`

### Task 2: MainActivity hitung dan kirim pengali

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt` (semua `10` kuantum)
- Test: `app/src/test/java/id/cctv/rebag/RebagModeTest.kt` (sudah mencakup nilai pengali)

**Interfaces:**
- Consumes: `RebagMode.pengali(mode)` (Task 1).
- Produces: `post()` mengirim field `pengali`.

- [ ] **Step 1: Ganti semua perkalian kuantum** `* 10` di `hitung()`, `simpan()`, `refresh()`, `rehitungTotal()`, `editBaris()` menjadi `* RebagMode.pengali(mode)`. Perkalian tanggal/angka lain tidak diubah.

- [ ] **Step 2: Kirim pengali** di `post()`: `put("pengali", RebagMode.pengali(requestMode))` di dalam body, sebelum `put("rows", data)`. `requestMode` sudah di-snapshot di awal `post()`.

- [ ] **Step 3: Verifikasi** `.\gradlew.bat test assembleDebug`
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit** — `git add app/src/main/java/id/cctv/rebag/MainActivity.kt && git commit -m "feat: app uses per-mode kuantum multiplier"`

### Task 3: SheetTemplate dan SheetsManager pengali

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/SheetTemplate.kt:47-53`, `:66`
- Modify: `app/src/main/java/id/cctv/rebag/SheetsManager.kt:52`, `:86`
- Modify: `app/src/main/java/id/cctv/rebag/SettingsActivity.kt` (pemanggilan `buatSheet`)
- Test: `app/src/test/java/id/cctv/rebag/SheetTemplateTest.kt`

**Interfaces:**
- Consumes: `RebagMode.pengali(mode)` (Task 1).
- Produces: `fun requestFormat(sheetId: Int, pengali: Int = 10): List<Request>`, `fun buatSheet(spreadsheetId: String, nama: String, pengali: Int, selesai: (Boolean, String) -> Unit)`.

- [ ] **Step 1: Tulis test gagal** di `SheetTemplateTest.kt`:

```kotlin
@Test fun rumusRingkasanMemakaiPengali() {
    val teks = SheetTemplate.requestFormat(0, 5).joinToString(" ") { it.toString() }
    assertTrue(teks.contains("=C41*5"))
    assertFalse(teks.contains("=C41*10"))
}
```

Tambah `import org.junit.Assert.assertFalse`.

- [ ] **Step 2: Jalankan** `.\gradlew.bat :app:testDebugUnitTest --tests "id.cctv.rebag.SheetTemplateTest"`
  Expected: FAIL, `requestFormat` belum menerima 2 argumen.

- [ ] **Step 3: Ubah tanda tangan** `requestFormat(sheetId: Int, pengali: Int = 10)` dan jadikan `RUMUS_RINGKASAN` fungsi yang menyisipkan `pengali` di rumus `=C${RINGKASAN+3}*<pengali>`. Panggil dari `SheetsManager.buatSheet` dengan parameter `pengali: Int` baru. Update pemanggilan di SettingsActivity dengan `RebagMode.pengali(mode)`.

- [ ] **Step 4: Jalankan ulang** `.\gradlew.bat test`. Expected: PASS (test lama tetap lolos lewat default 10).

- [ ] **Step 5: Commit** — `git add app/src/main/java/id/cctv/rebag/SheetTemplate.kt app/src/main/java/id/cctv/rebag/SheetsManager.kt app/src/main/java/id/cctv/rebag/SettingsActivity.kt app/src/test/java/id/cctv/rebag/SheetTemplateTest.kt && git commit -m "feat: sheet template uses per-mode multiplier"`

### Task 4: Apps Script pengali

**Files:**
- Modify: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`

**Interfaces:**
- Produces: `_pengali(value)` helper, `pengali` diteruskan ke `_pastikanTab`, `_formatTab`, `_refreshRingkasan`, `_tulisTumpukan`.

- [ ] **Step 1: Tambah helper** `_pengali(v)` yang mengembalikan `Number(v) > 0 ? Number(v) : 10`. Di `doPost`, `var pengali = _pengali(body.pengali);`; di `doGet`, `var pengali = _pengali(e && e.parameter ? e.parameter.pengali : 10);`

- [ ] **Step 2: Teruskan ke helper** — ubah tanda tangan `_pastikanTab(ss, nama, pengali)`, `_formatTab(sh, pengali)`, `_refreshRingkasan(sh, pengali)`, `_tulisTumpukan(sh, akhirData, pengali)`. Semua pemanggil di `doGet`/`doPost` mengirim `pengali`; helper internal meneruskannya. Gunakan `pengali || 10` di awal tiap fungsi.

- [ ] **Step 3: Ganti rumus dan hitungan** — semua `*10` kuantum menjadi `*pengali`: baris 160/161/175 (koreksi), 262/264 (edit), 388/389 (tambah), 438/439 (migrasi), 559/630/732/742/748 (rumus). `10000`/`100` pada tanggal tidak diubah.

- [ ] **Step 4: Verifikasi statis** — grep file: tidak ada `*10` tersisa pada konteks kuantum; `_pengali` muncul di `doGet`/`doPost`; helper menerima `pengali`.

- [ ] **Step 5: Deploy ulang manual** Web App. Tidak ada commit Git untuk file eksternal ini.

### Task 5: Refresh tab SPHP + verifikasi akhir

**Files:** tidak ada perubahan kode.

- [ ] **Step 1: Build** `.\gradlew.bat clean test assembleRelease`
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 2: Pasang APK** `adb -s adb-R9RYB03HG7E-oK4LPp._adb-tls-connect._tcp install -r <path APK release>`
  Expected: Success.

- [ ] **Step 3: Refresh rumus SPHP** — POST ke Web App dengan `sheet: "REBAG SPHP"`, `spreadsheetId` SPHP, `pengali: 5`, `action: "rapikanD"`, `rows: [[1]]`.
  Expected: `{"ok":true,...}`.

- [ ] **Step 4: Uji aplikasi** — mode Banpang input koli 1 → kuantum 10; mode SPHP input koli 1 → kuantum 5; `Tarik Data` di dua mode.
  Expected: angka aplikasi dan sheet sama.

- [ ] **Step 5: Commit** dokumentasi hasil uji bila ada perubahan.
