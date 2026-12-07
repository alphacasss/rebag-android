# Total Tumpukan Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tabel M:P mendapat baris TOTAL HARI INI dan TOTAL SAMPAI TANGGAL INI, plus perapian tampilan.

**Architecture:** `_tulisTumpukan` menambah dua baris total dengan rumus; kolom S (hidden) menyimpan angka `yyyymmdd` untuk perbandingan akumulatif. Lebarkan M:P dan ratakan angka.

**Tech Stack:** Google Apps Script.

**Spec:** `docs/superpowers/specs/2026-12-07-total-tumpukan-design.md`

## Global Constraints

- Sheet `REBAG HARIAN`; data baris 5–34; kolom B tanggal, E koli, G lokasi.
- Tabel lokasi M4:P19; dropdown N2; sumber R2:R20 (hidden).
- Kolom S pembantu (hidden).
- Tidak ada APK/versi baru.

## Review Focus

- Ganti dropdown → TOTAL HARI INI & akumulatif ikut berubah.
- Akumulatif dihitung dari tanggal awal sampai tanggal terpilih.
- Format diulang → tidak ada baris total dobel.
- Angka tidak terpotong.
- Data lama tidak berubah.

---

### Task 1: Implementasi

- [ ] **Step 1:** Ubah `_tulisTumpukan`: clear M1:P22 & S1:S22; tulis S5:S<akhir> angka yyyymmdd dan S2 lookup; tambah baris 20–21 dengan rumus sesuai spec; rapikan lebar/rata kanan.
- [ ] **Step 2:** `node test-tanggal.node.js` lulus; commit & push.
- [ ] **Step 3:** User deploy ulang, `action: format`.
- [ ] **Step 4:** Cek sheet: dua baris total benar, kolom S tersembunyi, angka terbaca.
