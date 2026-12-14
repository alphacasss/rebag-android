# Notifikasi Tarik Otomatis Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Mengetuk notifikasi data baru langsung menjalankan `Tarik Data` sekali.

**Architecture:** PendingIntent mengirim extra `tarik_data`; MainActivity menjalankan `tarik()` hanya saat first create lalu menghapus extra.

**Tech Stack:** Kotlin, Android PendingIntent extra, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-14-notifikasi-tarik-otomatis-design.md`

## Global Constraints
- Teks notifikasi tetap `Ada data baru — tekan Tarik Data`.
- Apps Script tidak berubah.
- Autopilot: push + rilis APK tiap update.

## Review Focus
- Tanpa extra → tidak menarik otomatis. Tes: `tarikOtomatisTidakAktifTanpaExtra`.
- Extra true tapi bukan first create → tidak menarik dua kali. Tes: `tarikOtomatisHanyaSekali`.
- Worker mengirim extra dan MainActivity memakainya. Tes kontrak: `notifikasiMembawaExtraTarik`.

---

### Task 1: Helper dan integrasi

**Files:** `MainActivity.kt`, `DataBaruWorker.kt`; Test: `MainActivityTest.kt`, `ScriptContractTest.kt`

**Interfaces:** Consumes `tarik()`; produces `MainActivity.harusTarikOtomatis(Boolean?, Boolean): Boolean`, `DataBaruWorker.EXTRA_TARIK`.

- [ ] **Step 1: Tulis tes gagal**

```kotlin
@Test fun tarikOtomatisTidakAktifTanpaExtra() {
    assertFalse(MainActivity.harusTarikOtomatis(null, true))
    assertFalse(MainActivity.harusTarikOtomatis(false, true))
}
@Test fun tarikOtomatisHanyaSekali() {
    assertTrue(MainActivity.harusTarikOtomatis(true, true))
    assertFalse(MainActivity.harusTarikOtomatis(true, false))
}
@Test fun notifikasiMembawaExtraTarik() {
    val w = File(root, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt").readText()
    assertTrue(w.contains("EXTRA_TARIK"))
    assertTrue(w.contains("putExtra(DataBaruWorker.EXTRA_TARIK, true)") ||
        w.contains("putExtra(EXTRA_TARIK, true)"))
    val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
    assertTrue(m.contains("harusTarikOtomatis("))
    assertTrue(m.contains("removeExtra(DataBaruWorker.EXTRA_TARIK)"))
}
```

- [ ] **Step 2: Jalankan, pastikan RED**
Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.MainActivityTest --tests id.cctv.rebag.ScriptContractTest --console=plain`

- [ ] **Step 3: Implementasi**
Helper di Companion MainActivity. Worker: tambah konstanta `EXTRA_TARIK`, intent `.putExtra(EXTRA_TARIK, true)`, request code PendingIntent `1`. MainActivity: di akhir `onCreate()`, `firstCreate = savedInstanceState == null`; bila `harusTarikOtomatis(intent.getBooleanExtra(EXTRA_TARIK, false), firstCreate)` panggil `tarik()` lalu `intent.removeExtra(EXTRA_TARIK)`.

- [ ] **Step 4: Jalankan seluruh tes + build**
Run: `gradlew testDebugUnitTest assembleDebug --console=plain`

- [ ] **Step 5: Commit** — `feat: auto pull data when notification tapped`

### Task 2: Review, push, rilis
Self-review (subagent limit), bump versi, push, GitHub Release + APK.
