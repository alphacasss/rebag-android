# Spasi Kolom I dan N Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Kolom I dan N kosong sebagai spasi; rekap pindah ke J:M (4 kolom), tumpukan ke O:R.

**Architecture:** Perubahan hanya di Apps Script. `_tulisRekapTanggal` menulis J:M setelah menghapus I:M; `_tulisTumpukan` menulis O:R setelah menghapus N:T. Data A:H, `baca`, `migrasiKeluar`, dan APK tidak berubah.

**Tech Stack:** Google Apps Script, mock harness, GitHub repo copy.

**Spec:** `docs/superpowers/specs/2026-12-10-spasi-kolom-i-n-design.md`

## Global Constraints

- Data tetap A:H (8 kolom, H = Beras Keluar positif).
- Kolom I dan N harus kosong setelah `format`.
- Rekap J:M = Tanggal | Koli Masuk | Keluar | Kuantum; Tumpukan O:R = Lokasi | Jumlah Tumpukan | Total Koli | Kuantum.
- S:T tetap pembantu tersembunyi.
- Tiga salinan script identik kecuali `TOKEN`; regenerate UTF-8-safe.
- Tidak ada APK baru; user deploy New Version.

## Review Focus

- Kolom I kosong setelah format — verifikasi Task 2 CSV.
- Kolom N kosong setelah format — verifikasi Task 2 CSV.
- Rekap J3:M3 berisi tanggal, masuk, keluar, kuantum — verifikasi Task 2 CSV.
- Tabel O:R masih berisi lokasi dan angka — verifikasi Task 2 CSV.
- Data A:H dan ringkasan 104–112 utuh — verifikasi Task 2 `baca`.

---

### Task 1: Geser tabel di script

**Files:** `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`, `TanpaToken-LENGKAP.gs`, `docs/apps-script/TanpaToken.gs`

- [ ] **Step 1: mock baseline** jalankan `node C:/Users/zoldy/AppData/Local/Temp/opencode/mock-debug.js`. Expected semua `OK`.

- [ ] **Step 2: `_tulisRekapTanggal`** — clear I:M (`getRange(1,9,20,5)`); width kolom 9 = 30, 10–13 lebar tabel; judul merge J1:M1; header J2:M2 = 4 label; baris J3:M20 dengan K=SUMIFS(E,B,J), L=SUMIFS(H,B,J), M=(K−L)×pengali; format angka K:M.

- [ ] **Step 3: `_tulisTumpukan`** — clear N:T (`getRange(1,14,200,7)`); semua kolom 14–17 → 15–18; `N2` → `O2`; `O2` (tanggal) → `P2`; `$N<r>` → `$O<r>`; `=P<r>*pengali` → `=Q<r>*pengali`; `SUM(O4:O…)` → `SUM(P4:P…)`; `SUM(P4:P…)` → `SUM(Q4:Q…)`; judul O1:R1, header O3:R3, tabel O4:R…; S:T tetap tersembunyi.

- [ ] **Step 4: mock** jalankan Step 1. Expected semua `OK`, tidak ada error.

- [ ] **Step 5: regenerate salinan + commit** `feat: move recap to J:M and tumpukan to O:R`

### Task 2: Deploy & verifikasi

- [ ] **Step 1: user deploy** `TanpaToken-LENGKAP.gs` → New Version; tunggu "sudah".
- [ ] **Step 2: format sheet utama** `REBAG SPHP`; cek CSV: I dan N kosong, J:M terisi, O:R terisi, ringkasan 104–112 utuh.
- [ ] **Step 3: cek data** `baca` tetap 2 baris dengan H=500.
- [ ] **Step 4: commit catatan verifikasi ke ledger**.
