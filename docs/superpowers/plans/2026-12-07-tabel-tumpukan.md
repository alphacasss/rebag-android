# Tabel Tumpukan Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tabel total harian & akumulasi per 16 lokasi tumpukan di sheet REBAG HARIAN, baris 46–63.

**Architecture:** Fungsi baru `_tulisTumpukan(sh, akhirData)` di `TanpaToken.gs` dipanggil dari `_formatTab()` dan `_refreshRingkasan()`. Area A46:E63 di-clear dulu supaya format ulang tidak menumpuk. Rumus SUMIFS/SUMIF memakai tanggal terakhir di kolom B.

**Tech Stack:** Google Apps Script.

**Spec:** `docs/superpowers/specs/2026-12-07-tabel-tumpukan-design.md`

## Global Constraints

- Sheet `REBAG HARIAN`; data baris 5–34; ringkasan baris 38–44.
- 16 lokasi: A01.1.1 … D04.1.1.
- Kolom: A No, B Tanggal, C Total, D Kuantum, E Koli, F Kuantum, G Lokasi.
- Tidak ada perubahan APK / versi; hanya script yang di-deploy ulang.

## Review Focus

- Format diulang → tabel tidak dobel (clear A46:E63).
- Tanggal harian = tanggal terakhir di data (`INDEX`/`COUNTA` kolom B).
- Lokasi tanpa data tetap tampil dengan angka 0.
- Kuantum harian/akumulasi = koli × 10.
- Data & ringkasan lama tidak berubah.

---

### Task 1: Tabel di Apps Script

- [ ] **Step 1:** Tambah `_tulisTumpukan(sh, akhirData)` di `TanpaToken.gs`: clear A46:E63, judul merge A46:E46, header baris 47, 16 baris lokasi dengan rumus `SUMIFS`/`SUMIF` dan gaya sesuai spec.
- [ ] **Step 2:** Panggil dari `_formatTab()` setelah `_tulisRingkasan()` dan dari `_refreshRingkasan()`.
- [ ] **Step 3:** Verifikasi `node test-tanggal.node.js` lulus.
- [ ] **Step 4:** Commit & push perubahan (file spec & plan termasuk).

### Task 2: Deploy & verifikasi

- [ ] **Step 1:** User deploy ulang Web App.
- [ ] **Step 2:** Panggil `action: format`.
- [ ] **Step 3:** Cek di sheet: baris 46–63 berisi 16 lokasi, angka harian & akumulasi sesuai data.
