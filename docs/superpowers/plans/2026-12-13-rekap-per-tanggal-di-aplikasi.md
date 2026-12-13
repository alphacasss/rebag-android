# Rekap per tanggal di aplikasi Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tampilkan rekap per tanggal (Tanggal | Koli Masuk | Keluar | Kuantum) di aplikasi, di kedua mode, memakai data lokal `rows`.

**Architecture:** Helper murni di `MainActivity.Companion` mengelompokkan `rows` per tanggal dan menghitung kuantum memakai `RebagMode.pengali()`. Kartu `KELUAR PER TANGGAL` yang sudah ada diubah menjadi `REKAP PER TANGGAL` dan dirender ulang dari helper tersebut. Tidak ada perubahan Apps Script.

**Tech Stack:** Kotlin, org.json JSONArray, JUnit 4, programmatic Android UI lewat `Ui.kt`.

**Spec:** `docs/superpowers/specs/2026-12-13-rekap-per-tanggal-di-aplikasi-design.md`

## Global Constraints
- Semua teks UI berbahasa Indonesia.
- Tidak ada file layout XML; UI dibuat di `MainActivity.onCreate()`.
- Dua salinan `TanpaToken.gs` tidak diubah dan tetap identik.
- `REKAPAN SPHP` tidak disentuh.
- Versi aplikasi tidak di-bump sebelum user meminta rilis.
- Jalankan tes dengan `$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot'; .\gradlew testDebugUnitTest --console=plain`.

## Review Focus
- Baris lama SPHP dengan `col4` negatif → dibaca sebagai keluar, bukan masuk negatif. Tes: `rekapPerTanggalBarisLamaNegatif` di Task 1.
- Mode Banpang memakai pengali 10 dan tanpa keluar → kuantum = masuk×10. Tes: `rekapPerTanggalBanpangPengaliSepuluh` di Task 1.
- Tanggal kosong → dilewati, tidak membuat grup berlabel kosong. Tes: `rekapPerTanggalLewatiTanggalKosong` di Task 1.
- Urutan tanggal mengikuti kemunculan pertama, seperti sheet. Tes: `rekapPerTanggalUrutanPertama` di Task 1.
- Kartu tampil di Banpang dengan tiga kolom (tanpa `Keluar`). Tes: `labelKolomRekapPerMode` di Task 1 dan `kartuRekapTidakDibatasiSphp` di Task 2.

---

### Task 1: Helper rekap murni

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt` (Companion, dekat `RingkasKeluar` di baris 273-287)
- Test: `app/src/test/java/id/cctv/rebag/MainActivityTest.kt` (dekat tes `ringkasKeluar`, baris 36-54)

**Interfaces:**
- Consumes: `normalisasiBaris(JSONArray)`, `angka(String)`, `RebagMode.pengali(String)`, `RebagMode.SPHP`.
- Produces:
  - `data class RekapTanggal(val tanggal: String, val masuk: Double, val keluar: Double, val kuantum: Double)`
  - `fun rekapPerTanggal(rows: JSONArray, mode: String): List<RekapTanggal>`
  - `fun labelKolomRekap(mode: String): List<String>` — Banpang: `["Tanggal","Koli Masuk","Kuantum"]`; SPHP: `["Tanggal","Koli Masuk","Keluar","Kuantum"]`.

- [ ] **Step 1: Tulis tes yang gagal**

Tambahkan ke `MainActivityTest.kt`:

```kotlin
@Test fun rekapPerTanggalMenggabungkanDanMenghitungKuantum() {
    val rows = JSONArray().apply {
        put(JSONArray().put("1").put("09-12-2026").put("0").put("0")
            .put("10").put("50").put("A01.1.1").put("0").put(""))
        put(JSONArray().put("2").put("09-12-2026").put("0").put("0")
            .put("5").put("25").put("A01.1.2").put("0").put(""))
        put(JSONArray().put("3").put("09-12-2026").put("0").put("0")
            .put("0").put("0").put("KELUAR").put("3").put("ket"))
        put(JSONArray().put("4").put("10-12-2026").put("0").put("0")
            .put("2").put("10").put("A02.1.1").put("0").put(""))
    }
    val hasil = MainActivity.rekapPerTanggal(rows, "sphp")
    assertEquals(2, hasil.size)
    assertEquals("09-12-2026", hasil[0].tanggal)
    assertEquals(15.0, hasil[0].masuk, 0.0)
    assertEquals(3.0, hasil[0].keluar, 0.0)
    assertEquals(60.0, hasil[0].kuantum, 0.0)
    assertEquals("10-12-2026", hasil[1].tanggal)
    assertEquals(10.0, hasil[1].kuantum, 0.0)
}

@Test fun rekapPerTanggalBanpangPengaliSepuluh() {
    val rows = JSONArray().put(JSONArray().put("1").put("09-12-2026")
        .put("0").put("0").put("2").put("20").put("A01.1.1").put("0").put(""))
    val hasil = MainActivity.rekapPerTanggal(rows, "banpang")
    assertEquals(0.0, hasil[0].keluar, 0.0)
    assertEquals(20.0, hasil[0].kuantum, 0.0)
}

@Test fun rekapPerTanggalBarisLamaNegatif() {
    val rows = JSONArray().put(JSONArray().put("1").put("09-12-2026")
        .put("0").put("0").put("-3").put("0").put("").put("0").put(""))
    val hasil = MainActivity.rekapPerTanggal(rows, "sphp")
    assertEquals(0.0, hasil[0].masuk, 0.0)
    assertEquals(3.0, hasil[0].keluar, 0.0)
    assertEquals(-15.0, hasil[0].kuantum, 0.0)
}

@Test fun rekapPerTanggalLewatiTanggalKosong() {
    val rows = JSONArray().put(JSONArray().put("1").put("  ")
        .put("0").put("0").put("2").put("0").put("A01.1.1").put("0").put(""))
    assertTrue(MainActivity.rekapPerTanggal(rows, "sphp").isEmpty())
}

@Test fun rekapPerTanggalUrutanPertama() {
    val rows = JSONArray().apply {
        put(JSONArray().put("1").put("11-12-2026").put("0").put("0")
            .put("1").put("0").put("A01.1.1").put("0").put(""))
        put(JSONArray().put("2").put("09-12-2026").put("0").put("0")
            .put("1").put("0").put("A01.1.1").put("0").put(""))
        put(JSONArray().put("3").put("11-12-2026").put("0").put("0")
            .put("1").put("0").put("A01.1.1").put("0").put(""))
    }
    val hasil = MainActivity.rekapPerTanggal(rows, "sphp")
    assertEquals("11-12-2026", hasil[0].tanggal)
    assertEquals("09-12-2026", hasil[1].tanggal)
    assertEquals(2.0, hasil[0].masuk, 0.0)
}

@Test fun labelKolomRekapPerMode() {
    assertEquals(listOf("Tanggal", "Koli Masuk", "Kuantum"),
        MainActivity.labelKolomRekap("banpang"))
    assertEquals(listOf("Tanggal", "Koli Masuk", "Keluar", "Kuantum"),
        MainActivity.labelKolomRekap("sphp"))
}
```

- [ ] **Step 2: Jalankan tes, pastikan gagal**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.MainActivityTest --console=plain`
Expected: FAIL — `rekapPerTanggal` dan `labelKolomRekap` belum ada.

- [ ] **Step 3: Implementasi di Companion `MainActivity.kt`**

Tambahkan `data class RekapTanggal` dan dua fungsi di dekat `RingkasKeluar`. `rekapPerTanggal`: lewati tanggal kosong, normalisasi baris dengan `normalisasiBaris`, perlakukan `col4 < 0` sebagai keluar hanya di `RebagMode.SPHP`, akumulasikan ke `LinkedHashMap<String, RekapTanggal>` (urutan sisipan), lalu hitung `kuantum = (masuk - keluar) * RebagMode.pengali(mode)` untuk setiap grup. `labelKolomRekap`: kembalikan daftar label sesuai mode seperti yang dinyatakan tes.

- [ ] **Step 4: Jalankan tes, pastikan hijau**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.MainActivityTest --console=plain`
Expected: PASS — semua tes `MainActivityTest` hijau, termasuk `ringkasKeluar` yang lama.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/id/cctv/rebag/MainActivity.kt app/src/test/java/id/cctv/rebag/MainActivityTest.kt
git commit -m "feat: add pure per-date rekap helper"
```

### Task 2: Kartu REKAP PER TANGGAL

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt` (kartu baris 597-604, `updateModeUi()` baris 686-714, `refresh()` baris 953-1009)
- Test: `app/src/test/java/id/cctv/rebag/ScriptContractTest.kt`

**Interfaces:**
- Consumes: `rekapPerTanggal(rows, mode)`, `labelKolomRekap(mode)`, `rapih(Double)`, `Ui.card`, `Ui.title`, `Ui.hint`, `dp`.
- Produces: kartu `REKAP PER TANGGAL` yang dirender dari helper; `keluarRingkasLayout` berisi header + satu baris per tanggal.

- [ ] **Step 1: Tulis tes kontrak yang gagal**

Tambahkan ke `ScriptContractTest.kt`:

```kotlin
@Test fun kartuRekapTidakDibatasiSphp() {
    val isi = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
    assertTrue("Judul kartu belum diganti",
        isi.contains("Ui.title(this, \"REKAP PER TANGGAL\")"))
    assertTrue("Kartu masih disembunyikan di Banpang",
        !isi.contains("keluarRingkasCard.visibility = if (sphpAktif)"))
    assertTrue("Rendering belum pakai rekapPerTanggal",
        isi.contains("rekapPerTanggal(rows, mode)"))
}
```

- [ ] **Step 2: Jalankan tes, pastikan gagal**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.ScriptContractTest --console=plain`
Expected: FAIL — judul kartu masih `KELUAR PER TANGGAL`.

- [ ] **Step 3: Ubah kartu dan rendering**

Di `onCreate()`: ganti judul `KELUAR PER TANGGAL` menjadi `REKAP PER TANGGAL`, perbarui komentar. Di `updateModeUi()`: hapus pembatasan `keluarRingkasCard` pada `sphpAktif` (kartu selalu `VISIBLE`). Di `refresh()`: ganti blok 993-1008 dengan render `rekapPerTanggal(rows, mode)` — header dari `labelKolomRekap(mode)` memakai `TextView` berbobot sama, satu baris per `RekapTanggal` dengan angka `rapih()`, kolom `Keluar` hanya untuk SPHP; kosong tetap `Ui.hint(this, "Belum ada data.")`. Hapus variabel `data` dan `data.add(...)` yang sudah tidak dipakai; biarkan `ringkasKeluar()` dan tesnya utuh.

- [ ] **Step 4: Jalankan seluruh tes dan build**

Run: `$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot'; .\gradlew testDebugUnitTest assembleDebug --console=plain`
Expected: PASS — seluruh tes hijau, `assembleDebug` sukses.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/id/cctv/rebag/MainActivity.kt app/src/test/java/id/cctv/rebag/ScriptContractTest.kt
git commit -m "feat: show per-date rekap card in both modes"
```
