# Sheet Publik Dinamis Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Pemakai bisa menempel link/ID Google Sheet mana pun; template, rekap per tanggal, RINGKASAN, dan Total Tumpukan otomatis menyesuaikan data yang diinput, dengan akses via share admin.

**Architecture:** Aplikasi mengekstrak ID dari link dan mengirim `spreadsheetId` per request. Apps Script membuat/format tab bila belum ada, lalu menulis ulang tabel turunan dari isi kolom data. Banpang tetap memakai file lama; SPHP bisa diganti.

**Tech Stack:** Kotlin, JUnit 4, Google Sheets API, Apps Script (JavaScript), Gradle, GitHub Releases.

**Spec:** `docs/superpowers/specs/2026-12-10-sheet-publik-dinamis-design.md`

## Global Constraints

- Link per user; ID dikirim per request. Tidak ada ID global selain nilai awal.
- Sheet baru harus di-share ke email pemilik script sebagai Editor; sheet lama tidak perlu di-ACC ulang.
- Format 7 kolom, pengali Banpang 10 / SPHP 5 tidak berubah.
- Tab `REKAPAN SPHP` dan `REBAG SPHP` di sheet contoh tidak boleh dihapus.
- Script sumber: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`; salinan paste: `TanpaToken-LENGKAP.gs`.

## Review Focus

- Link lengkap harus menghasilkan ID yang benar → `RebagModeTest.sheetIdDariLinkMengambilId`.
- ID mentah dan link dengan query tetap diterima → `RebagModeTest.sheetIdDariLinkMentahDanQuery`.
- Tab baru otomatis dibuat + diformat tanpa menghapus data → mock/verifikasi Task 3.
- Total Tumpukan hanya berisi lokasi yang diinput → verifikasi Task 4 lewat `baca`/CSV.
- Sheet lama yang sudah di-share tidak perlu akses ulang → verifikasi Task 4 dengan ID lama.

---

### Task 1: Ekstrak ID dari link

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/RebagMode.kt`
- Test: `app/src/test/java/id/cctv/rebag/RebagModeTest.kt`

**Interfaces:**
- Produces: `fun sheetIdDariLink(teks: String?): String`.

- [ ] **Step 1: Tulis test gagal** di `RebagModeTest.kt`:

```kotlin
@Test fun sheetIdDariLinkMengambilId() {
    assertEquals("ID_SAYA", RebagMode.sheetIdDariLink(
        "https://docs.google.com/spreadsheets/d/ID_SAYA/edit?gid=1#gid=1"))
}

@Test fun sheetIdDariLinkMentahDanQuery() {
    assertEquals("ID_SAYA", RebagMode.sheetIdDariLink("  ID_SAYA  "))
    assertEquals("ID_SAYA", RebagMode.sheetIdDariLink(
        "https://docs.google.com/spreadsheets/d/ID_SAYA/edit?usp=sharing"))
    assertEquals("", RebagMode.sheetIdDariLink("  "))
}
```

- [ ] **Step 2: Jalankan** `.\gradlew.bat :app:testDebugUnitTest --tests "id.cctv.rebag.RebagModeTest"`
  Expected: FAIL, `sheetIdDariLink` belum ada.

- [ ] **Step 3: Implementasi** — regex `/spreadsheets/d/([A-Za-z0-9_-]+)`; tanpa cocok, kembalikan `teks.trim()`; kosong → `""`.

- [ ] **Step 4: Jalankan ulang** Step 2. Expected: PASS.

- [ ] **Step 5: Commit** — `git add ... && git commit -m "feat: extract spreadsheet id from link"`

### Task 2: Input link di Settings

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/SettingsActivity.kt`
- Test: `app/src/test/java/id/cctv/rebag/RebagModeTest.kt` (Task 1)

**Interfaces:**
- Consumes: `RebagMode.sheetIdDariLink`.
- Produces: prefs `sid_sphp` berisi ID hasil ekstraksi.

- [ ] **Step 1: Aktifkan field** `sidSphpEdit` (`isEnabled = true`), label "Link/ID Sheet SPHP", hint `https://docs.google.com/spreadsheets/d/.../edit`, nilai awal tetap ID bawaan.

- [ ] **Step 2: Simpan hasil ekstraksi** di `simpan()`: `putString(RebagMode.sidKey(SPHP), RebagMode.sheetIdDariLink(sidSphpEdit.text.toString()))`. Banpang tetap field read-only.

- [ ] **Step 3: Pesan akses** — bila `post()` menerima error mengandung `permission`/403, tampilkan "Minta akses admin: share sheet ke email pemilik script." di `statusText`.

- [ ] **Step 4: Verifikasi** `.\gradlew.bat test assembleDebug`. Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit** — `git commit -m "feat: accept spreadsheet link in settings"`

### Task 3: Apps Script aksi hapusTab + template baru

**Files:**
- Modify: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`

**Interfaces:**
- Produces: aksi `hapusTab` dengan `body.sheet` / `body.namaTab`.

- [ ] **Step 1: Tambah exemption** `aksi !== 'hapusTab'` pada guard rows kosong.

- [ ] **Step 2: Tambah blok** sebelum `var ss = _bukaSS(...)`? Tidak — setelah `ss` tersedia: cari sheet berdasarkan `body.sheet || body.namaTab`; tolak bila hanya satu tab; `ss.deleteSheet(sh)`; kembalikan `{ok:true, action:'hapusTab', sheet:nama}`.

- [ ] **Step 3: Verifikasi mock** dengan Node: `hapusTab` menghapus sheet yang diminta; mock tetap hijau untuk `tambah`/`edit`/`hapus`/`rapikanD`. Tidak ada commit Git.

- [ ] **Step 4: Deploy ulang manual** Web App.

### Task 4: Tabel dinamis + auto refresh

**Files:**
- Modify: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`

**Interfaces:**
- Consumes: data kolom B (tanggal) dan G (lokasi) baris `BARIS_DATA_AWAL..akhirData`.
- Produces: `_tulisTumpukan` dengan daftar lokasi unik; `_tulisRekapTanggal` dengan daftar tanggal unik.

- [ ] **Step 1: Ubah `_tulisTumpukan`** — kumpulkan `lokasiUnik` dari kolom G; `clear` area N4:Q19 sebelum menulis; tulis header baris 3; satu baris per `lokasiUnik` mulai baris 4 dengan COUNTIFS/SUMIFS dan `=P<r>*pengali`; dua baris total setelah lokasi terakhir. Jangan lagi memakai daftar 16 lokasi tetap.

- [ ] **Step 2: Pastikan `_tulisRekapTanggal`** memakai `tanggalUnik` dari kolom B (sudah ada), tanpa slice kosong; `_refreshRingkasan` tetap dipanggil dari `tambah`, `edit`, `hapus`, `clear`, `format`. `baca` tetap read-only.

- [ ] **Step 3: Verifikasi mock + live** — setelah deploy: POST `format` dengan `sheet=REBAG SPHP`, `spreadsheetId` SPHP, `pengali=5`; lalu `baca`/CSV menunjukkan hanya lokasi yang diinput, rekap tanggal dan RINGKASAN terisi.

- [ ] **Step 4: Hapus dua tab** di sheet contoh lewat aksi `hapusTab`: `REKAPAN`, `REBAG SPHP HARIAN`. Jangan sentuh `REKAPAN SPHP` dan `REBAG SPHP`. Verifikasi `daftar` menyisakan dua tab.

### Task 5: Rilis v17.0

**Files:**
- Modify: `app/build.gradle.kts`, `docs/apps-script/TanpaToken.gs`, `PANDUAN.txt`

- [ ] **Step 1: Bump versi** `versionCode=17`, `versionName="17.0"`; `APP_VERSION=17`, `APK_URL` v17.0, `CATATAN_UPDATE` menyebut link sheet publik + tabel dinamis.

- [ ] **Step 2: Build** `.\gradlew.bat clean test assembleRelease`. Expected: BUILD SUCCESSFUL, `RebagHarian-v17.0.apk`.

- [ ] **Step 3: Rilis GitHub** buat Release v17.0 dan upload APK sebagai aset binary.

- [ ] **Step 4: Uji akhir** — aplikasi dengan link sheet baru: tab otomatis dibuat, tabel hanya lokasi input, rekap/rangkuman muncul, 403 meminta akses admin.
