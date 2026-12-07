# Dropdown Harian Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dropdown tanggal di J2 mengubah tabel harian I4:L19 (jumlah tumpukan, total koli, kuantum) sesuai tanggal yang dipilih.

**Architecture:** `_tulisTumpukan` mengumpulkan tanggal unik dari kolom B ke N2:N20, memasang data validation dropdown di J2, dan menulis rumus COUNTIFS/SUMIFS yang merujuk `$J$2`. Dipanggil dari `_formatTab()` dan `_refreshRingkasan()`.

**Tech Stack:** Google Apps Script.

**Spec:** `docs/superpowers/specs/2026-12-07-dropdown-harian-design.md`

## Global Constraints

- Sheet `REBAG HARIAN`; data baris 5–34; kolom B tanggal, E koli, G lokasi.
- 16 lokasi A01.1.1 … D04.1.1; tabel I1:L19; sumber dropdown N2:N20.
- Tidak ada APK/versi baru; hanya script yang di-deploy ulang.

## Review Focus

- Format diulang → dropdown & tabel tidak dobel (clear I1:L20, N1:N20, A46:E63).
- Tanggal baru masuk → daftar dropdown ikut bertambah.
- Tanggal dipilih → angka berubah sesuai hari itu.
- Lokasi tanpa data → 0.
- Data & ringkasan lama tidak berubah.

---

### Task 1: Implementasi & verifikasi

- [ ] **Step 1:** Ubah `_tulisTumpukan` sesuai spec (clear tiga area, tanggal unik ke N2:N20, data validation J2, header 4 kolom, rumus I4:L19).
- [ ] **Step 2:** `node test-tanggal.node.js` lulus.
- [ ] **Step 3:** Commit & push (termasuk spec & plan).
- [ ] **Step 4:** User deploy ulang, jalankan `action: format`.
- [ ] **Step 5:** Cek dropdown J2 berisi semua tanggal; ganti tanggal → angka I4:L19 berubah sesuai data.
