# Keterangan Pengeluaran Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Pengeluaran di menu SPHP punya keterangan tersimpan di sheet kolom I; layout geser ke J/O spacer, rekap K:N, tumpukan P:S; rilis v23.0 beserta fix `baca` cepat.

**Architecture:** Apps Script jadi 9 kolom dan tabel digeser; Android menulis/membaca elemen ke-9. `baca` memakai jalur cepat yang sudah ada. Urutan: deploy script → verifikasi → APK v23.0.

**Tech Stack:** Google Apps Script, Kotlin/JUnit 4, Gradle, GitHub Releases.

**Spec:** `docs/superpowers/specs/2026-12-11-keterangan-pengeluaran-design.md`

## Global Constraints

- Data A:I (9 kolom, I = Keterangan); J dan O kosong; rekap K:N; tumpukan P:S; helper T:U tersembunyi.
- Saldo `E − H`; C/D dari saldo, F = E×pengali.
- Keterangan hanya untuk baris keluar; Banpang keterangan kosong.
- Jalur cepat `baca` (tanpa `_formatTab`) tidak boleh diubah.
- Versi aplikasi 23.0; konstanta OTA script v23.0.
- Tiga salinan script identik kecuali `TOKEN`; UTF-8-safe.

## Review Focus

- Baris keluar dengan keterangan harus tersimpan di I dan terbaca lagi lewat `baca` — verifikasi Task 3.
- `baca` tetap < 30 detik — verifikasi Task 3.
- J dan O kosong setelah `format` — verifikasi Task 3.
- Data 8 elemen lama tidak crash — `normalisasiBaris` mengisi indeks 8 dengan `""`, Task 2.
- Banpang tidak menampilkan field keterangan — verifikasi Task 2.

---

### Task 1: Script 9 kolom + layout baru

**Files:** `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`, `TanpaToken-LENGKAP.gs`, `docs/apps-script/TanpaToken.gs`

- [ ] **Step 1: mock baseline** jalankan harness. Expected semua `OK`.
- [ ] **Step 2: skema** — `HEADER` 9 label dengan `'Keterangan'` di indeks 8; loop format `k <= 8`; width kolom 9 = 200; `_barisNormal` elemen ke-9 `_teks(x[8])`; `baca` elemen ke-9 `_teks(r[8])`; `tambah`/`edit` menulis `_teks(x[8])`; OTA v23.0.
- [ ] **Step 3: `_formatTab`** — width J=30, K:N lebar rekap, O=30, P:S lebar tumpukan.
- [ ] **Step 4: `_tulisRekapTanggal`** — clear J:N; judul K1:N1; header K2:N2; baris K3:N20 dengan L=SUMIFS(E,B,K), M=SUMIFS(H,B,K), N=(L−M)×pengali; format L:N.
- [ ] **Step 5: `_tulisTumpukan`** — clear O:U; kolom 15–18 → 16–19; helper 19,20 → 20,21; `$O<r>` → `$P<r>`; `$P$2` → `$Q$2`; `=Q…` → `=R…`; `SUM(P…)` → `SUM(Q…)`; `SUM(Q…)` → `SUM(R…)`; `$T$` → `$U$`.
- [ ] **Step 6: mock** jalankan harness. Expected semua `OK` termasuk `baca H OK` dan `tumpukan kriteria O OK` (harus diperbarui ke P).
- [ ] **Step 7: regenerate + commit** `feat: add keterangan column and shift tables`

### Task 2: Android keterangan

**Files:** `MainActivity.kt`, `MainActivityTest.kt`, `build.gradle.kts`, `PANDUAN.txt`

- [ ] **Step 1: TDD helper** — test `normalisasiKeterangan` tidak bisa di-JVM (JSONArray), jadi uji `labelSimpan`/`deltasSimpan` tetap; tambah test `deltasSimpanKeteranganTidakMengubahE`: `deltasSimpan("sphp",10.0,3.0) == listOf(10.0 to 0.0, 0.0 to 3.0)`. Jalankan, expected PASS (guard regresi).
- [ ] **Step 2: field & draft** — `keluarKetEdit` di kartu PENGELUARAN; draft `.put("keterangan", ...)`; `muatDraft` `optString("keterangan","")`.
- [ ] **Step 3: wiring** — baris JSON 9 elemen; `normalisasiBaris` padding ke 9; `sama()` loop 9; `tarik()` elemen ke-9; `simpanJenis(true)` menulis keterangan; `barisView` menampilkan; `editBaris` input keterangan untuk baris keluar; `rehitungTotal` menjaga indeks 8.
- [ ] **Step 4: verifikasi** `.\gradlew.bat test assembleDebug`. Expected BUILD SUCCESSFUL.
- [ ] **Step 5: versi 23.0** build.gradle + PANDUAN.
- [ ] **Step 6: commit** `feat: save keterangan for pengeluaran (v23.0)`

### Task 3: Deploy, verifikasi, rilis

- [ ] **Step 1: user deploy** New Version; tunggu "sudah".
- [ ] **Step 2: ukur `baca`** < 30 detik, 9 kolom/baris.
- [ ] **Step 3: `format` sheet utama**; cek J/O kosong, K:N rekap, P:S tumpukan, I berisi keterangan, ringkasan utuh.
- [ ] **Step 4: build & rilis** `clean test assembleRelease`; Release v23.0 + APK.
- [ ] **Step 5: uji HP** — Tarik Data berhasil, keterangan tampil, Banpang tidak ada field.
