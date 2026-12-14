# Standalone + Excel Export Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Aplikasi bisa dipakai tanpa Apps Script (mode standalone) dan mengekspor XLSX dua sheet bergaya template sheet.

**Architecture:** `ExcelExporter` menulis OOXML ZIP dari data lokal; prefs `standalone` memotong semua jalur jaringan; tombol Ekspor Excel membagikan file lewat FileProvider.

**Tech Stack:** Kotlin, `java.util.zip.ZipOutputStream`, org.json, JUnit 4, programmatic UI.

**Spec:** `docs/superpowers/specs/2026-12-14-standalone-excel-design.md`

## Global Constraints
- Apps Script tidak diubah.
- Font XLSX 10; warna `#1F3A5F`, `#DCE6F1`, `#FFF2CC`, border `#8FAADC`.
- Autopilot: push + rilis APK tiap update.

## Review Focus
- XLSX bukan arsip valid → gagal dibuka. Tes: `xlsxPunyaBagianWajib`.
- Dua sheet dan judul rekap benar. Tes: `xlsxPunyaDuaSheetDanRekap`.
- Angka ringkasan/rekap sesuai data lokal. Tes: `xlsxAngkaSesuaiData`.
- Mode standalone memotong jaringan. Tes: `standaloneMemotongJaringan`.
- Data kosong tetap menghasilkan file terbuka. Tes: `xlsxDataKosongValid`.

---

### Task 1: ExcelExporter

**Files:** Create `app/src/main/java/id/cctv/rebag/ExcelExporter.kt`; Test: `app/src/test/java/id/cctv/rebag/ExcelExporterTest.kt`

**Interfaces:**
- Produces: `fun buatXlsx(sphp: JSONArray, banpang: JSONArray, pengaliSphp: Int, pengaliBanpang: Int): ByteArray`

**Steps:**
1. Tulis tes RED: buka ZIP, cek entri wajib, dua sheet, judul rekap, `sz val="10"`, angka ringkasan, data kosong tetap valid.
2. Implementasi ZIP + XML: content types, rels, workbook, styles, dua worksheet, docProps. Sel `inlineStr` untuk teks, `<v>` untuk angka; escape XML; kolom A..Z; gaya header/normal/angka.
3. Sheet1 `REBAG SPHP`: A2 headline, header A4:I4, data dari baris 5, RINGKASAN baris 104 A:C, rekap K:N, tumpukan P:S.
4. Sheet2 `PENGELUARAN`: header A4:E4, data dari 5, RINGKASAN A:C baris 104, rekap G:J.
5. GREEN, commit `feat: add XLSX exporter with sheet-like template`.

### Task 2: Tombol Ekspor Excel

**Files:** `MainActivity.kt`; Test `ScriptContractTest.kt` — tes kontrak `tombolEksporExcel`.
1. RED: kontrak tombol + `ExcelExporter.buatXlsx` + `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`.
2. Tambah tombol `Ekspor Excel` di kartu HAPUS DATA; baca `rows_<mode>` untuk mode lain; tulis ke cache `rebag-<tanggal>.xlsx`; share via FileProvider.
3. GREEN + `assembleDebug`, commit `feat: share Excel export from app`.

### Task 3: Mode standalone

**Files:** `SettingsActivity.kt`, `MainActivity.kt`, `DataBaruWorker.kt`; Test `SettingsActivityTest.kt`, `ScriptContractTest.kt` — helper `MainActivity.standaloneAktif(Boolean?)`.
1. RED: helper default false/true; kontrak `post`/`tarik`/Worker memotong saat standalone.
2. Implementasi prefs `standalone`, checkbox Pengaturan, early return di `post`, `tarik`, Worker, UpdateManager; jadwalkan/batalkan Worker.
3. GREEN + `assembleDebug`, commit `feat: add standalone local-only mode`.

### Task 4: Review, push, rilis
Self-review if reviewer unavailable; bump versi; push; GitHub Release + APK.
