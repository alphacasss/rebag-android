# Tabel Harian Atas Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tabel jumlah tumpukan harian per lokasi dipindah dari A46:E63 ke I1:L19 di sheet REBAG HARIAN.

**Architecture:** `_tulisTumpukan(sh, akhirData)` ditulis ulang: menghapus tabel bawah, lalu menulis judul I1:L1, tanggal di J2, header I3:J3, dan 16 lokasi di I4:J19 dengan `COUNTIFS`. Dipanggil dari `_formatTab()` dan `_refreshRingkasan()`.

**Tech Stack:** Google Apps Script.

**Spec:** `docs/superpowers/specs/2026-12-07-tabel-harian-atas-design.md`

## Global Constraints

- Sheet `REBAG HARIAN`; data baris 5–34; kolom B tanggal, E koli, G lokasi.
- Tanggal harian = `INDEX(B5:B<akhir>,COUNTA(B5:B<akhir>))`.
- 16 lokasi A01.1.1 … D04.1.1.
- Tidak ada APK/versi baru; hanya script yang di-deploy ulang.

## Review Focus

- Format diulang → tabel tidak dobel (clear I1:L20 dan A46:E63).
- Tanggal berubah saat data baru masuk → J2 otomatis mengikuti.
- Lokasi tanpa data → 0.
- Data lama & ringkasan tidak berubah.
- Tabel bawah benar-benar hilang.

---

### Task 1: Implementasi & verifikasi

- [ ] **Step 1:** Tulis ulang `_tulisTumpukan` sesuai spec.
- [ ] **Step 2:** `node test-tanggal.node.js` lulus.
- [ ] **Step 3:** Commit & push (termasuk spec & plan).
- [ ] **Step 4:** User deploy ulang, jalankan `action: format`.
- [ ] **Step 5:** Cek sheet: I1:L19 terisi, A46:E63 kosong, angka sesuai data.
