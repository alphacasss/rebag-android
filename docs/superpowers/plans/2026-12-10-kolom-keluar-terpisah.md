# Kolom Keluar Terpisah Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Sheet REBAG SPHP memakai 8 kolom dengan `Beras Keluar` positif di kolom H; data lama negatif di E dimigrasi; aplikasi menulis E/H terpisah dan dirilis v22.0.

**Architecture:** Apps Script diperluas ke 8 kolom dan mendapat aksi `migrasiKeluar` via `doPost`. Android mengubah baris JSON jadi 8 elemen, helper murni memakai pasangan E/H, dan daftar/ringkasan membaca H. Urutan: deploy script → migrasi → rilis APK.

**Tech Stack:** Google Apps Script, Kotlin/JUnit 4, Gradle, GitHub Releases.

**Spec:** `docs/superpowers/specs/2026-12-10-kolom-keluar-terpisah-design.md`

## Global Constraints

- 8 kolom A:H; `JUMLAH_KOLOM = HEADER.length`.
- Saldo berjalan `saldo += E − H`; C = saldo, D = saldo×pengali, F = E×pengali.
- Baris keluar: E=0, H=keluar, G=`KELUAR`. Baris masuk: E=koli, H=0, G=lokasi.
- Kuantum SPHP ×5, Banpang ×10; Banpang mengirim H=0.
- Versi aplikasi 22.0; konstanta OTA script v22.0.
- Tiga salinan script identik kecuali `TOKEN`; regenerate dengan UTF-8-safe write.
- Tab `REKAPAN SPHP` dan `REBAG SPHP` tidak boleh dihapus.

## Review Focus

- Baris keluar lama E=−500 harus bermigrasi jadi E=0, H=500, G=`KELUAR` — verifikasi Task 4.
- Baris masuk lama E=2058 tetap E=2058, H=0 — verifikasi Task 4.
- C terakhir setelah migrasi = 1558, D = 7790 — verifikasi Task 4.
- Aplikasi menulis H positif, bukan E negatif — `MainActivityTest.deltasSimpanSphpMemisahKolom`.
- Data 7 elemen lama tidak crash saat `tarik()`/`refresh()` — `normalisasiBaris` di Task 3.

---

### Task 1: Script 8 kolom

**Files:** `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`, `TanpaToken-LENGKAP.gs`, `docs/apps-script/TanpaToken.gs`

**Interfaces:**
- Produces: `HEADER` 8 label, `_barisNormal(r)` 8 nilai, aksi `tambah`/`edit` memakai `E − H`.

- [ ] **Step 1: Mock baseline** jalankan `node C:/Users/zoldy/AppData/Local/Temp/opencode/mock-debug.js`. Expected: semua `OK`.

- [ ] **Step 2: HEADER & format** — tambah `'Beras Keluar'` sebagai elemen ke-8; `setColumnWidth(8, 130)`; loop format angka `k <= 7`; konstanta OTA v22.0.

- [ ] **Step 3: `_barisNormal`** — kembalikan 8 nilai dengan elemen ke-8 `_angka(x[7])`.

- [ ] **Step 4: `tambah` & `edit`** — ganti `saldo += x[4]` menjadi `saldo += _angka(x[4]) - _angka(x[7])`; `x[5] = _angka(x[4]) * pengali`.

- [ ] **Step 5: rekap & ringkasan** — `_tulisRekapTanggal` K=`SUMIFS(E,B,tanggal)`, L=`SUMIFS(H,B,tanggal)`, M=`(K-L)*pengali`; `_tulisRingkasan` tambah label `Total Koli Masuk`=SUM(E), `Total Beras Keluar`=SUM(H), ubah koli harian=`SUM(E)-SUM(H)` dan kuantum=`(SUM(E)-SUM(H))*pengali`.

- [ ] **Step 6: aksi lama** — `rapikanKuantum` dan `rapikanD` keduanya menulis `D = C * pengali`.

- [ ] **Step 7: regenerate salinan** — UTF-8-safe; LENGKAP beda hanya di `var TOKEN`.

- [ ] **Step 8: mock** jalankan Step 1. Expected: semua `OK`, header 8 kolom, rumus H terpakai.

- [ ] **Step 9: Commit** `feat: extend sheet schema to 8 columns with keluar column`

### Task 2: Aksi migrasi

**Files:** sama dengan Task 1

**Interfaces:**
- Consumes: `_barisNormal`, `_refreshRingkasan`.
- Produces: `doPost` action `migrasiKeluar` dengan body `spreadsheetId`, `sheet`, `pengali`.

- [ ] **Step 1: whitelist** tambah `&& aksi !== 'migrasiKeluar'` pada syarat `body.rows` wajib.

- [ ] **Step 2: handler** — sebelum `_pastikanTab`, ambil sheet dari `body.sheet || NAMA_TAB`; jika tidak ada return error. Baca A5:H100; untuk tiap baris dengan E<0: H=ABS(E), E=0, G=`KELUAR` bila kosong. Hitung ulang C/D/F berurutan untuk semua baris yang B tidak kosong. Tulis 8 kolom kembali; `_refreshRingkasan`; return `{ok:true, action:'migrasiKeluar', diubah:N}`. Idempoten.

- [ ] **Step 3: mock** — tambah cek: baris dengan E=−3 setelah aksi menjadi E=0, H=3, G=`KELUAR`. Jalankan harness, expected semua `OK`.

- [ ] **Step 4: regenerate salinan + Commit** `feat: add migrasiKeluar action`

### Task 3: Android 8 kolom

**Files:** `app/src/main/java/id/cctv/rebag/MainActivity.kt`, `app/src/test/java/id/cctv/rebag/MainActivityTest.kt`, `app/build.gradle.kts`, `PANDUAN.txt`

**Interfaces:**
- Consumes: Task 1 schema.
- Produces: `normalisasiBaris(b: JSONArray): JSONArray`, `deltasSimpan(mode,koli,keluar): List<Pair<Double,Double>>`, `ringkasKeluar(data: List<Triple<String,Double,Double>>)`.

- [ ] **Step 1: TDD helper** — tulis test gagal:
  `deltasSimpanSphpMemisahKolom`: `assertEquals(listOf(10.0 to 0.0, 0.0 to 3.0), MainActivity.deltasSimpan("sphp",10.0,3.0))`, Banpang `listOf(10.0 to 0.0)`.
  `ringkasKeluarMasukDanKeluar`: `Triple("09-12-2026",10.0,3.0)` → `masuk=10, keluar=3`.
  Jalankan `:app:testDebugUnitTest --tests id.cctv.rebag.MainActivityTest`. Expected FAIL.

- [ ] **Step 2: implement helper** — ubah signature sesuai Interfaces; `normalisasiBaris` mengisi indeks 7 dengan `"0"`.

- [ ] **Step 3: wiring** — `simpanJenis` menulis `(E,H)` dari `deltasSimpan`, G=`KELUAR` untuk keluar; C/D dari saldo, F=E×pengali. `tarik()` memakai `normalisasiBaris` dan `sama()` membandingkan 8 indeks. `refresh()`/`barisView`/`editBaris`/`rehitungTotal` memakai H (fallback E<0). `ringkasKeluar` menerima Triple.

- [ ] **Step 4: verifikasi** `.\\gradlew.bat test assembleDebug`. Expected BUILD SUCCESSFUL.

- [ ] **Step 5: versi 22.0** — `versionCode=22`, `versionName="22.0"`, PANDUAN.

- [ ] **Step 6: Commit** `feat: write keluar to column H (v22.0)`

### Task 4: Deploy, migrasi, rilis

- [ ] **Step 1: user deploy** `TanpaToken-LENGKAP.gs` → New Version; tunggu "sudah".
- [ ] **Step 2: uji tab sementara** `buat UJI_H`, `tambah` baris E=−3 → jalankan `migrasiKeluar` → `baca` harus E=0, H=3, G=`KELUAR`; hapus tab.
- [ ] **Step 3: migrasi sheet utama** — jalankan `migrasiKeluar` pada `REBAG SPHP`; verifikasi baris akhir C=1558, D=7790, E=0, H=500, G=`KELUAR`; ringkasan 104–110 utuh.
- [ ] **Step 4: build & rilis** `.\\gradlew.bat clean test assembleRelease`; Release v22.0 + APK.
- [ ] **Step 5: uji HP** — keluar 3 → H=3 positif, E=0; rekap Keluar 3; Banpang H=0.
