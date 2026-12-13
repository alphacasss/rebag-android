# Ekspor CSV Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tombol `Ekspor CSV` membagikan salinan semua baris mode aktif sebagai file CSV.

**Architecture:** Helper murni mengubah `rows` menjadi CSV 9 kolom; UI menulisnya ke cache dan membagikan lewat `FileProvider` + `ACTION_SEND`.

**Tech Stack:** Kotlin, org.json, JUnit 4, Android FileProvider, programmatic UI via `Ui.kt`.

**Spec:** `docs/superpowers/specs/2026-12-13-ekspor-csv-design.md`

## Global Constraints
- Teks UI berbahasa Indonesia.
- Tidak ada perubahan Apps Script; dua salinan `TanpaToken.gs` identik.
- `REKAPAN SPHP` tidak disentuh.
- Rilis: bump versi, push `origin/main`, GitHub Release + APK binary, tanpa bertanya (autopilot).

## Review Focus
- Keterangan mengandung koma → tetap satu kolom. Tes: `csvTeksKoma`.
- Keterangan mengandung tanda kutip → diduakan. Tes: `csvTeksKutip`.
- Baris pendek → dinormalisasi jadi 9 kolom. Tes: `csvBarisNormalisasiBarisPendek`.
- `rows` kosong → hanya header. Tes: `csvBarisKosongHanyaHeader`.
- Tombol `Batal` diganti dan chooser memakai `text/csv`. Tes kontrak sumber: `tombolEksporCsv`.

---

### Task 1: Helper CSV

**Files:** `app/src/main/java/id/cctv/rebag/MainActivity.kt` (Companion), `app/src/test/java/id/cctv/rebag/MainActivityTest.kt`

**Interfaces:**
- Consumes: `normalisasiBaris(JSONArray)`.
- Produces: `fun csvTeks(teks: String): String`, `fun csvBaris(rows: JSONArray): String`.

- [ ] **Step 1: Tulis tes gagal**

```kotlin
@Test fun csvTeksKoma() {
    assertEquals("\"a,b\"", MainActivity.csvTeks("a,b"))
    assertEquals("polos", MainActivity.csvTeks("polos"))
}

@Test fun csvTeksKutip() {
    assertEquals("\"a \"\"b\"\" c\"", MainActivity.csvTeks("a \"b\" c"))
    assertEquals("\"baris\nbaru\"", MainActivity.csvTeks("baris\nbaru"))
}

@Test fun csvBarisNormalisasiBarisPendek() {
    val rows = JSONArray().put(JSONArray().put("1").put("09-12-2026").put("2"))
    val csv = MainActivity.csvBaris(rows)
    val baris = csv.trim().lines()[1]
    assertEquals(9, baris.split(',').size)
    assertEquals("0", baris.split(',')[3])
}

@Test fun csvBarisKosongHanyaHeader() {
    assertEquals(1, MainActivity.csvBaris(JSONArray()).trim().lines().size)
    assertTrue(MainActivity.csvBaris(JSONArray()).startsWith("No,Tanggal,"))
}
```

- [ ] **Step 2: Jalankan, pastikan RED**
Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.MainActivityTest --console=plain`
Expected: FAIL — `csvTeks`/`csvBaris` belum ada.

- [ ] **Step 3: Implementasi helper**
`csvTeks`: ganti `"` dengan `""`, bungkus tanda kutip bila ada `,`, `"`, `\n`, atau `\r`. `csvBaris`: header 9 kolom persis seperti spec, lalu untuk tiap baris `normalisasiBaris(...)` gabungkan 9 kolom dengan koma lewat `csvTeks`, akhiri `\n`.

- [ ] **Step 4: Jalankan, pastikan GREEN**
Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.MainActivityTest --console=plain`
Expected: PASS.

- [ ] **Step 5: Commit** — `feat: add CSV export helpers`

### Task 2: Tombol dan pembagian file

**Files:** `app/src/main/java/id/cctv/rebag/MainActivity.kt` (kartu HAPUS DATA dekat baris 601-612), `app/src/test/java/id/cctv/rebag/ScriptContractTest.kt`

**Interfaces:** Consumes `csvBaris(rows)`; produces `private fun eksporCsv()`.

- [ ] **Step 1: Tes kontrak gagal**

```kotlin
@Test fun tombolEksporCsv() {
    val isi = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
    assertTrue("Tombol Ekspor CSV belum ada", isi.contains("\"Ekspor CSV\""))
    assertTrue("Chooser CSV belum ada", isi.contains("Intent.ACTION_SEND"))
    assertTrue("Tipe CSV salah", isi.contains("\"text/csv\""))
}
```

- [ ] **Step 2: Jalankan, pastikan RED**
Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.ScriptContractTest --console=plain`
Expected: FAIL.

- [ ] **Step 3: Implementasi**
Ganti tombol `Batal` dengan `Ekspor CSV` yang memanggil `eksporCsv()`. Fungsi: tulis CSV ke `File(cacheDir, "rebag-${RebagMode.key(mode)}-${hariIni().replace("-", "")}.csv")`, URI via `FileProvider.getUriForFile(this, "$packageName.fileprovider", file)`, `Intent.ACTION_SEND` + `EXTRA_STREAM` + `FLAG_GRANT_READ_URI_PERMISSION`, `Intent.createChooser`, `statusText.text = "CSV siap dibagikan."`.

- [ ] **Step 4: Jalankan seluruh tes + build**
Run: `gradlew testDebugUnitTest assembleDebug --console=plain`
Expected: PASS.

- [ ] **Step 5: Commit** — `feat: share CSV backup from app`

### Task 3: Review, push, rilis
- Review package + reviewer final; perbaikan Important dengan tes RED→GREEN.
- Bump versi, `assembleRelease`, push `origin/main`, GitHub Release + upload APK.
