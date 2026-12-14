# Simpan ke Download Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Tombol `Simpan Excel` dan `Simpan CSV` menulis file langsung ke penyimpanan perangkat, selain tombol Bagikan yang sudah ada.

**Spec:** perilaku yang diminta pengguna — file harus bisa disimpan di memori, bukan hanya dibagikan.

## Global Constraints
- minSdk 24, targetSdk 34.
- API 29+ memakai `MediaStore.Downloads` (tanpa izin).
- API 24-28 memakai `getExternalFilesDir(DIRECTORY_DOWNLOADS)` (tanpa izin), status menampilkan path.
- Autopilot: push + rilis APK.

## Task 1: Tombol simpan
**Files:** `MainActivity.kt`; Test `ScriptContractTest.kt`
- [ ] RED: kontrak `simpanExcelKeDownload`, `simpanCsvKeDownload`, `MediaStore.Downloads`.
- [ ] GREEN: helper `simpanKeDownload(nama, mime, data)` + dua tombol di kartu HAPUS DATA.
- [ ] Jalankan `gradlew testDebugUnitTest assembleDebug`.
- [ ] Commit.

## Task 2: Rilis
- Bump versi, push, GitHub Release + APK.
