# Sinkron Ulang Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Operasi yang gagal dikirim ke sheet disimpan sebagai antrean dan bisa dikirim ulang lewat tombol Retry.

**Architecture:** Helper murni mengelola JSONArray antrean di `SharedPreferences`; `post()` mencatat kegagalan jaringan; UI menampilkan jumlah dan tombol Retry yang mem-post ulang item tersimpan.

**Tech Stack:** Kotlin, org.json, JUnit 4, SharedPreferences, programmatic UI via `Ui.kt`.

**Spec:** `docs/superpowers/specs/2026-12-13-sinkron-ulang-design.md`

## Global Constraints
- Teks UI berbahasa Indonesia.
- Apps Script tidak berubah; dua salinan identik.
- `REKAPAN SPHP` tidak disentuh.
- Autopilot: push + rilis APK tiap update, tanpa bertanya.

## Review Focus
- Antrean kosong → jumlah 0, Retry disembunyikan. Tes: `antreanKosong`.
- Item dengan id sama tidak ditambah dua kali. Tes: `antreanIdUnik`.
- Hapus berdasarkan id hanya menghapus item itu. Tes: `hapusAntreanById`.
- Kunci antrean berbeda per mode. Tes: `kunciAntreanPerMode`.
- Retry tidak mengubah data lokal dan memakai sheet/sid/url tersimpan. Tes kontrak: `retryAntrean`.

---

### Task 1: Helper antrean

**Files:** `MainActivity.kt` (Companion), `app/src/test/java/id/cctv/rebag/MainActivityTest.kt`

**Interfaces:**
- Consumes: `RebagMode.key`, `RebagMode.BANPANG`, `RebagMode.SPHP`.
- Produces: `tambahAntrean(JSONArray, JSONObject): JSONArray`, `hapusAntrean(JSONArray, String): JSONArray`, `jumlahAntrean(JSONArray): Int`, `kunciAntrean(String): String`.

- [ ] **Step 1: Tulis tes gagal**

```kotlin
@Test fun antreanKosong() {
    assertEquals(0, MainActivity.jumlahAntrean(JSONArray()))
}

@Test fun antreanIdUnik() {
    val a = MainActivity.tambahAntrean(JSONArray(), JSONObject().put("id", "x"))
    val b = MainActivity.tambahAntrean(a, JSONObject().put("id", "x"))
    assertEquals(1, MainActivity.jumlahAntrean(b))
}

@Test fun hapusAntreanById() {
    val a = MainActivity.tambahAntrean(JSONArray(), JSONObject().put("id", "x"))
    val b = MainActivity.tambahAntrean(a, JSONObject().put("id", "y"))
    assertEquals(1, MainActivity.jumlahAntrean(MainActivity.hapusAntrean(b, "x")))
    assertEquals("y", MainActivity.hapusAntrean(b, "x").getJSONObject(0).getString("id"))
}

@Test fun kunciAntreanPerMode() {
    assertEquals("pending_banpang", MainActivity.kunciAntrean("banpang"))
    assertEquals("pending_sphp", MainActivity.kunciAntrean("sphp"))
}
```

- [ ] **Step 2: Jalankan, pastikan RED**
Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.MainActivityTest --console=plain`

- [ ] **Step 3: Implementasi**
`tambahAntrean`: ganti item lama dengan `id` sama atau tambahkan. `hapusAntrean`: kembalikan JSONArray baru tanpa `id` itu. `jumlahAntrean`: `length()`. `kunciAntrean`: `"pending_" + RebagMode.key(mode)`.

- [ ] **Step 4: Jalankan, pastikan GREEN**
Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.MainActivityTest --console=plain`

- [ ] **Step 5: Commit** — `feat: pending-operation queue helpers`

### Task 2: Integrasi post, indikator, Retry

**Files:** `MainActivity.kt`; Test: `ScriptContractTest.kt`

- [ ] **Step 1: Tes kontrak gagal**

```kotlin
@Test fun retryAntrean() {
    val isi = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
    assertTrue(isi.contains("private fun retryAntrean()"))
    assertTrue(isi.contains("\"Retry\""))
    assertTrue(isi.contains("kunciAntrean(requestMode)"))
    assertTrue(isi.contains("\"menunggu Retry\""))
}
```

- [ ] **Step 2: Jalankan, pastikan RED**

- [ ] **Step 3: Implementasi**
`post()` menghasilkan `id`, menyimpan item saat exception (kecuali aksi baca),
menghapus item saat sukses, lalu memperbarui indikator. Tambah `TextView` jumlah
dan tombol `Retry` di status card; `perbaruiIndikatorAntrean()` mengatur
visibility. `retryAntrean()` mengirim ulang item dengan URL/sheet/sid/pengali
tersimpan dan menghapus item yang sukses. Panggil indikator dari `onCreate`,
`tarik()`, dan setelah `post`.

- [ ] **Step 4: Jalankan seluruh tes + build**
Run: `gradlew testDebugUnitTest assembleDebug --console=plain`

- [ ] **Step 5: Commit** — `feat: show unsynced operations and retry`

### Task 3: Review, push, rilis
Review package + reviewer; perbaikan Important RED→GREEN; bump versi, push, GitHub Release + APK.
