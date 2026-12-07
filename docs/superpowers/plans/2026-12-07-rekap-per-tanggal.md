# Rekap Per Tanggal Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tabel rekap per tanggal di H:K dan tabel lokasi dipindah ke M:P dengan dropdown di N2.

**Architecture:** `_tulisRekapTanggal` baru menulis satu baris per tanggal unik dengan COUNTIF/SUMIF. `_tulisTumpukan` disesuaikan ke kolom 13–16, sumber dropdown R2:R20 (disembunyikan). Keduanya dipanggil dari `_formatTab()` dan `_refreshRingkasan()`.

**Tech Stack:** Google Apps Script.

**Spec:** `docs/superpowers/specs/2026-12-07-rekap-per-tanggal-design.md`

## Global Constraints

- Sheet `REBAG HARIAN`; data baris 5–34; kolom B tanggal, E koli, G lokasi.
- Kolom H:K rekap tanggal; M:P tabel lokasi; R sumber dropdown (hidden).
- Tidak ada APK/versi baru.

## Review Focus

- Format diulang → tidak ada tabel dobel (clear H/M/R/A46).
- Tanggal baru → daftar rekap & dropdown ikut bertambah.
- Tabel lokasi tidak tabrakan dengan rekap tanggal.
- Kolom R tersembunyi tapi dropdown tetap jalan.
- Data lama & ringkasan tidak berubah.

---

### Task 1: Implementasi

- [ ] **Step 1:** Tambah `_tulisRekapTanggal(sh, akhirData)` sesuai spec.
- [ ] **Step 2:** Ubah `_tulisTumpukan` ke M:P, dropdown N2, sumber R2:R20, `hideColumns(18)`, clear area baru.
- [ ] **Step 3:** Panggil kedua fungsi dari `_formatTab()` dan `_refreshRingkasan()`.
- [ ] **Step 4:** `node test-tanggal.node.js` lulus; commit & push.
- [ ] **Step 5:** User deploy ulang, `action: format`, cek H:K dan M:P di sheet.
