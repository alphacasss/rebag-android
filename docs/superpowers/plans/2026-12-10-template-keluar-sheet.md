# Template Keluar Sheet Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rekap per tanggal di sheet REBAG SPHP menampilkan `Koli Masuk` dan `Keluar` sebagai dua angka positif terpisah tanpa menggeser tabel Tumpukan.

**Architecture:** Perubahan hanya di Apps Script. `_tulisRekapTanggal()` diperluas dari I:L menjadi I:M memakai kolom M yang kosong; `_tulisTumpukan()` hanya mengoreksi rentang clear dari M:T menjadi N:T. `HEADER`, catatan template, dan konstanta OTA ikut diperbarui. Tidak ada perubahan APK.

**Tech Stack:** Google Apps Script (JavaScript), JUnit/mock untuk verifikasi lokal, GitHub repo untuk salinan.

**Spec:** `docs/superpowers/specs/2026-12-10-template-keluar-sheet-design.md`

## Global Constraints

- Area data tetap 7 kolom (A:G); Apps Script tidak mengubah cara aplikasi menulis baris.
- Tabel Tumpukan tetap di N:T; kolom M hanya dipakai rekap.
- Versi OTA di script = v21.0 (tidak ada APK baru).
- User harus deploy **New Version** script sebelum verifikasi live.
- File yang disalin: `TanpaToken.gs` (token `***`), `TanpaToken-LENGKAP.gs` (token asli), `docs/apps-script/TanpaToken.gs`.

## Review Focus

- Baris dengan keluar negatif harus menghasilkan `Keluar` positif di rekap — uji live tab sementara Task 2.
- Baris masuk positif harus menghasilkan `Koli Masuk` positif dan keluar 0 — uji live Task 2.
- Tabel Tumpukan tidak boleh tertimpa kolom M — verifikasi Task 2 lewat CSV.
- Data lama di sheet utama tidak boleh berubah — verifikasi `baca` sebelum/sesudah `format` Task 2.
- Ringkasan bawah tetap satu blok di baris 104–110 — verifikasi CSV Task 2.

---

### Task 1: Ubah script + uji mock

**Files:**
- Modify: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`
- Modify: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken-LENGKAP.gs`
- Modify: `docs/apps-script/TanpaToken.gs`
- Modify: `docs/superpowers/specs/2026-12-10-template-keluar-sheet-design.md` (commit bareng)

- [ ] **Step 1: Jalankan baseline mock** `node C:\Users\zoldy\AppData\Local\Temp\opencode\mock-debug.js`, simpan output. Expected: semua `OK`.

- [ ] **Step 2: Ubah konstanta & teks** — `HEADER[4]` = `Koli Masuk / Keluar (-)` (hyphen ASCII); catatan baris 3 = `Baris 4 = judul kolom. Baris 5 s/d 100 = kotak data.`; `APP_VERSION=21`, `APK_URL` ke `v21.0/RebagHarian-v21.0.apk`, `CATATAN_UPDATE` menyebut v21.0.

- [ ] **Step 3: Ubah `_tulisRekapTanggal()`** — clear `getRange(1, 8, 20, 6)` (H:M); width kolom 9–13; judul merge 5 kolom; header `['Tanggal','Jumlah Tumpukan','Koli Masuk','Keluar','Kuantum']`; rumus J=COUNTIF, K=SUMIFS E>0, L=ABS(SUMIFS E<0), M=`(K<r>-L<r>)*pengali`; format angka K:M; komentar `(I:M)`.

- [ ] **Step 4: Ubah `_tulisTumpukan()`** — baris clear `getRange(1, 13, 200, 8)` menjadi `getRange(1, 14, 200, 7)` dengan komentar `N:T`.

- [ ] **Step 5: Regenerate salinan** — `TanpaToken-LENGKAP.gs` dari `TanpaToken.gs` dengan token asli; salin `TanpaToken.gs` ke `docs/apps-script/TanpaToken.gs`.

- [ ] **Step 6: Uji mock ulang** — jalankan Step 1. Expected: semua `OK`, tidak ada error merge/clear.

- [ ] **Step 7: Commit** — `git commit -m "feat: sheet recap shows masuk and keluar columns"`

### Task 2: Deploy user + verifikasi live

**Files:** sheet `REBAG SPHP` (tidak ada file lokal)

- [ ] **Step 1: User deploy** `TanpaToken-LENGKAP.gs` → **New Version**. Tunggu konfirmasi "sudah".

- [ ] **Step 2: Uji tab sementara** — `buat` tab `UJI_REKAP`, kirim dua baris tanggal sama: koli 10 (E=10) dan keluar 3 (E=−3) lewat `tambah`; `baca` harus 2.

- [ ] **Step 3: Cek CSV tab uji** — rekap I:M harus menampilkan tanggal, jumlah 2, `Koli Masuk 10`, `Keluar 3`, `Kuantum 35` (pengali 5). Tabel Tumpukan di N:T harus tetap ada.

- [ ] **Step 4: Terapkan ke sheet utama** — jalankan `format` pada `REBAG SPHP`; `baca` tetap = jumlah baris sebelum; ringkasan bawah tetap di 104–110.

- [ ] **Step 5: Bersihkan** — `hapusTab` `UJI_REKAP`; `daftar` harus tetap `REKAPAN SPHP,REBAG SPHP`.

- [ ] **Step 6: Commit catatan verifikasi** ke ledger tasks (bukan kode).
