# Kuantum Kali Koli Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Kolom D dan F di sheet REBAG HARIAN berisi koli × 10 untuk semua baris, lama dan baru.

**Architecture:** Perhitungan diubah di dua lapisan — `MainActivity` (nilai yang dikirim) dan `TanpaToken.gs` (nilai yang ditulis ulang saat tambah/edit). Aksi one-time `rapikanKuantum` mengoreksi data lama. Versi naik ke 14.0 dengan rilis GitHub baru.

**Tech Stack:** Kotlin, Google Apps Script, GitHub Releases API.

**Spec:** `docs/superpowers/specs/2026-12-05-kuantum-kali-koli-design.md`

## Global Constraints

- Sheet: `REBAG HARIAN`, spreadsheet ID `17GjcoLD8i5gmUa0G2fnJaD17naeiT24RPM5obgB0mQI`.
- Indeks baris: D = indeks 3, E = indeks 4, F = indeks 5; format angka `#,##0`.
- Data awal baris 5, ringkasan mulai baris 38.
- Versi 14.0 (`versionCode 14`); setiap rilis GitHub menaikkan versi.
- Tanda tangan: private keystore (`keystore.properties`), jangan ubah.
- Script perlu deploy ulang karena logika berubah.

## Review Focus

- Baris lama D masih total × 10 → `rapikanKuantum` menulis D = E × 10 untuk semua baris 5..sebelum ringkasan. **Test:** `baca` setelah aksi.
- Baris baru dari HP D/F = koli × 10. **Test:** tambah data uji dari HP.
- Edit baris tidak mengembalikan D ke total × 10. **Test:** edit no-op dari HP.
- F tetap koli × 10 (tidak berubah). **Test:** baca setelah tambah/edit.
- Ringkasan & UI tidak ikut berubah. **Test:** manual.

---

### Task 1: Ubah perhitungan di aplikasi & script

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt` (`simpan`, `editBaris`, `rehitungTotal`)
- Modify: `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs` (`tambah`, `edit`, aksi `rapikanKuantum`)
- Modify: `app/build.gradle.kts` (versi 14.0), `PANDUAN.txt`, `README.md`

- [ ] **Step 1: Ubah `MainActivity`**
  Di `simpan()` dan `editBaris()`, field ke-3 jadi `rapih(koli * 10)`. Di `rehitungTotal()`, `b.put(3, rapih(koli * 10))`. Field ke-5 tidak diubah.

- [ ] **Step 2: Ubah `TanpaToken.gs`**
  Di `tambah`: `x[3] = x[4] * 10` (menggantikan `saldo * 10`). Di `edit`: kolom ke-3 di `bersihEdit` jadi `koliEdit * 10`. Tambah aksi `rapikanKuantum` yang untuk baris 5..`ringData-1` menulis `E × 10` ke D (abaikan baris kosong).

- [ ] **Step 3: Naikkan versi ke 14.0**
  `versionCode = 14`, `versionName = "14.0"`, `PANDUAN.txt`, README. Script `APP_VERSION = 14`, `APK_URL` v14.0, catatan update.

- [ ] **Step 4: Verifikasi**
  Run: `node test-tanggal.node.js` lalu `gradlew testDebugUnitTest assembleRelease --console=plain`. Expected: lulus, APK `RebagHarian-v14.0.apk` dengan sertifikat `5777108f…`.

- [ ] **Step 5: Commit & push**
  `git commit -m "feat: kuantum = koli x 10"`, `git push origin main`.

### Task 2: Rilis & koreksi data

- [ ] **Step 1: Buat Release GitHub v14.0** dan upload APK.
- [ ] **Step 2: Deploy ulang Apps Script** (user), lalu panggil `action: rapikanKuantum`.
- [ ] **Step 3: Verifikasi `baca`** — D = E × 10 untuk semua baris; tambah data uji dari HP; cek D/F.
- [ ] **Step 4: Pasang v14 di HP** (OTA atau adb) dan Tarik Data.
