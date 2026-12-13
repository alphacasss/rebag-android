# Notifikasi Settings Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Pengguna bisa mematikan notifikasi dan memilih interval 15/30/60 menit dari Pengaturan.

**Architecture:** Dua prefs (`notif_aktif`, `notif_interval`) dibaca Worker dan MainActivity; Pengaturan menulis prefs lalu mengganti atau membatalkan `PeriodicWorkRequest`.

**Tech Stack:** Kotlin, Android SharedPreferences, WorkManager 2.9.1, JUnit 4, programmatic UI via `Ui.kt`.

**Spec:** `docs/superpowers/specs/2026-12-13-notifikasi-settings-design.md`

## Global Constraints
- Teks UI berbahasa Indonesia.
- Apps Script tidak berubah; dua salinan identik.
- `REKAPAN SPHP` tidak disentuh.
- Autopilot: push + rilis APK setiap ada update, tanpa bertanya.

## Review Focus
- Prefs belum ada → aktif, interval 15. Tes: `defaultAktifDan15Menit`.
- Interval tersimpan 30/60 → dipakai; nilai asing → 15. Tes: `intervalDariPrefs`.
- Notifikasi dimatikan → Worker kembali awal tanpa request/notify. Tes kontrak: `workerHentikanSaatDimatikan`.
- Mengganti interval harus `REPLACE`, bukan `KEEP`. Tes kontrak: `jadwalkanUlangPakaiReplace`.
- Pengaturan menyimpan kedua kunci dan memanggil jadwalkanUlang/batalkan. Tes kontrak: `pengaturanNotifikasi`.

---

### Task 1: Helper dan Worker

**Files:** `app/src/main/java/id/cctv/rebag/DataBaruWorker.kt`; Test: `app/src/test/java/id/cctv/rebag/DataBaruWorkerTest.kt`

**Interfaces:**
- Consumes: prefs `rebag`, `ExistingPeriodicWorkPolicy`, `PeriodicWorkRequestBuilder`.
- Produces: `notifikasiAktifDariNilai(Boolean?): Boolean`, `notifikasiAktif(prefs): Boolean`, `intervalMenit(Int): Long`, `jadwalkan(context, ganti: Boolean = false)`, `jadwalkanUlang(context)`, `batalkan(context)`.

- [ ] **Step 1: Tulis tes gagal**

```kotlin
@Test fun defaultAktifDan15Menit() {
    assertTrue(DataBaruWorker.notifikasiAktifDariNilai(null))
    assertTrue(DataBaruWorker.notifikasiAktifDariNilai(true))
    assertFalse(DataBaruWorker.notifikasiAktifDariNilai(false))
    assertEquals(15L, DataBaruWorker.intervalMenit(15))
}

@Test fun intervalDariPrefs() {
    assertEquals(15L, DataBaruWorker.intervalMenit(15))
    assertEquals(30L, DataBaruWorker.intervalMenit(30))
    assertEquals(60L, DataBaruWorker.intervalMenit(60))
    assertEquals(15L, DataBaruWorker.intervalMenit(7))
}
```

- [ ] **Step 2: Jalankan, pastikan RED**
Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.DataBaruWorkerTest --console=plain`
Expected: FAIL — helper belum ada.

- [ ] **Step 3: Implementasi**
Tambah helper di companion `DataBaruWorker`. `jadwalkan` membaca interval dari prefs dan memakai `REPLACE` bila `ganti`. `doWork()` cek `notifikasiAktif` lebih awal dan kembali `Result.success()` bila mati.

- [ ] **Step 4: Jalankan, pastikan GREEN**
Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.DataBaruWorkerTest --console=plain`
Expected: PASS.

- [ ] **Step 5: Commit** — `feat: notification toggle helpers and reschedule`

### Task 2: UI Pengaturan + MainActivity

**Files:** `SettingsActivity.kt`, `MainActivity.kt`; Test: `ScriptContractTest.kt`

- [ ] **Step 1: Tes kontrak gagal**

```kotlin
@Test fun pengaturanNotifikasi() {
    val s = File(root, "app/src/main/java/id/cctv/rebag/SettingsActivity.kt").readText()
    assertTrue(s.contains("\"NOTIFIKASI DATA BARU\""))
    assertTrue(s.contains("notif_aktif"))
    assertTrue(s.contains("notif_interval"))
    assertTrue(s.contains("DataBaruWorker.jadwalkanUlang(this)"))
    assertTrue(s.contains("DataBaruWorker.batalkan(this)"))
}
@Test fun workerHentikanSaatDimatikan() {
    val w = File(root, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt").readText()
    assertTrue(w.contains("notifikasiAktif(prefs)"))
}
@Test fun jadwalkanUlangPakaiReplace() {
    val w = File(root, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt").readText()
    assertTrue(w.contains("ExistingPeriodicWorkPolicy.REPLACE"))
}
```

- [ ] **Step 2: Jalankan, pastikan RED**
Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.ScriptContractTest --console=plain`

- [ ] **Step 3: Implementasi**
`SettingsActivity`: kartu baru dengan CheckBox `notifAktif` (dari `notif_aktif`, default true) dan Spinner `15/30/60 menit` (dari `notif_interval`); `simpan()` menulis keduanya lalu `jadwalkanUlang` atau `batalkan`. `MainActivity`: izin dan penjadwalan hanya bila aktif, selain itu `batalkan`.

- [ ] **Step 4: Jalankan seluruh tes + build**
Run: `gradlew testDebugUnitTest assembleDebug --console=plain`
Expected: PASS.

- [ ] **Step 5: Commit** — `feat: notification toggle and interval settings`

### Task 3: Review, push, rilis
Review package + reviewer; perbaikan Important RED→GREEN; bump versi, push, GitHub Release + APK.
