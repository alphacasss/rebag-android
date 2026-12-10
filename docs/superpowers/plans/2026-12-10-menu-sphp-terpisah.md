# Menu SPHP Terpisah Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Di menu SPHP, rebag harian dan pengeluaran tampil sebagai dua kartu terpisah dengan daftar dan ringkasan yang jelas; Banpang tidak berubah.

**Architecture:** Satu `MainActivity` dengan dua kartu form di SPHP. Keduanya memakai `simpanJenis()` yang memanggil `deltasSimpan()` yang sudah ada, sehingga sheet tetap 7 kolom dan Apps Script tidak berubah. `refresh()` memfilter baris berdasarkan tanda kolom E ke dua daftar, dan memakai helper murni untuk statistik Masuk/Keluar/Sisa.

**Tech Stack:** Kotlin, JUnit 4, Android UI programmatis, Gradle, GitHub Releases.

**Spec:** `docs/superpowers/specs/2026-12-10-menu-sphp-terpisah-design.md`

## Global Constraints

- Pengeluaran tetap di dalam menu SPHP, bukan mode/menu baru.
- Satu transaksi = satu baris: E positif = rebag, E negatif = pengeluaran.
- Format sheet 7 kolom; Apps Script tidak diubah dan tidak di-deploy ulang.
- Kuantum: SPHP ×5, Banpang ×10.
- Versi aplikasi naik ke 20.0 (OTA membaca angka pertama tag, harus > 19).

## Review Focus

- Kartu pengeluaran harus GONE di Banpang — verifikasi Task 2.
- Simpan rebag 10 hanya menulis E=10; simpan keluar 3 hanya menulis E=−3 — verifikasi Task 2.
- Ringkasan Masuk 10, Keluar 3, Sisa 7 dari `[10.0, -3.0]` — `MainActivityTest.statSphpMenghitungMasukKeluarSisa`.
- Tanggal pengeluaran berbeda dari tanggal rebag tidak tertukar — verifikasi Task 2 lewat draft.
- Baris lama hasil tarik (tanpa field tambahan) tetap tampil di daftar yang benar — verifikasi Task 2.

---

### Task 1: Helper statistik SPHP

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt`
- Test: `app/src/test/java/id/cctv/rebag/MainActivityTest.kt`

**Interfaces:**
- Produces: `fun statSphp(data: List<Double>): Triple<Double, Double, Double>` → `(masuk, keluar, sisa)`.

- [ ] **Step 1: Tulis test gagal**

```kotlin
@Test fun statSphpMenghitungMasukKeluarSisa() {
    val s = MainActivity.statSphp(listOf(10.0, -3.0))
    assertEquals(10.0, s.first, 0.0)
    assertEquals(3.0, s.second, 0.0)
    assertEquals(7.0, s.third, 0.0)
}

@Test fun statSphpTanpaKeluar() {
    val s = MainActivity.statSphp(listOf(10.0))
    assertEquals(10.0, s.first, 0.0)
    assertEquals(0.0, s.second, 0.0)
    assertEquals(10.0, s.third, 0.0)
}
```

- [ ] **Step 2: Jalankan** `.\\gradlew.bat :app:testDebugUnitTest --tests "id.cctv.rebag.MainActivityTest"`
  Expected: FAIL, `statSphp` belum ada.

- [ ] **Step 3: Implementasi** — `masuk = data.filter{it>0}.sum()`, `keluar = data.filter{it<0}.sumOf{-it}`, `sisa = masuk - keluar`. Taruh di `companion object`.

- [ ] **Step 4: Jalankan ulang** Step 2. Expected: PASS.

- [ ] **Step 5: Commit** — `git commit -m "feat: SPHP masuk/keluar/sisa stats helper"`

### Task 2: Dua kartu, dua daftar, ringkasan

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt`

**Interfaces:**
- Consumes: `RebagMode.masukKeluar`, `RebagMode.pengali`, `MainActivity.deltasSimpan`, `MainActivity.ringkasKeluar`, `MainActivity.statSphp`.

- [ ] **Step 1: Field & state** — tambah `tanggalKeluar = hariIni()`, `tanggalKeluarButton`, `keluarEdit` (dipindah dari form rebag), `pengeluaranCard`, `daftarKeluarLayout`, `statMasuk`, `statKeluar`, `statSisa`. Simpan `tanggalKeluar` di `simpanDraft()`/`muatDraft()` dengan `optString("tanggalKeluar", hariIni())`.

- [ ] **Step 2: Kartu** — form rebag tetap berisi tanggal, total, koli, kuantum, lokasi, tombol `Simpan Rebag` dan `Tarik Data`. Tambah kartu `PENGELUARAN` setelahnya berisi tanggal pengeluaran (date picker sendiri), input `BERAS KELUAR`, hint "Mengurangi total akumulasi.", tombol `Simpan Pengeluaran`.

- [ ] **Step 3: `simpanJenis(keluarSaja: Boolean)`** — rebag: validasi koli kosong, `deltas = deltasSimpan(SPHP, koli, 0.0)`, tanggal = `tanggal`; pengeluaran: validasi keluar kosong, `deltas = deltasSimpan(SPHP, 0.0, keluar)`, tanggal = `tanggalKeluar`. Tulis `deltas` sebagai baris baru seperti `simpan()` sekarang, kosongkan field yang dipakai, `post("tambah", baru)`. Hapus `simpan()` lama atau jadikan wrapper `simpanJenis(false)`.

- [ ] **Step 4: Daftar & ringkasan** — `refresh()` memisah baris E≥0 ke `daftarLayout`, E<0 ke `daftarKeluarLayout`; jika kosong tampilkan hint. Kartu ringkasan menampilkan `statMasuk/statKeluar/statSisa` dari `statSphp(...)` + rincian `ringkasKeluar()` yang sudah ada.

- [ ] **Step 5: Visibilitas** — di `updateModeUi()`, `pengeluaranCard`, daftar pengeluaran, dan ringkasan hanya `VISIBLE` saat `mode == SPHP`; pakai guard `::field.isInitialized` karena dipanggil sebelum form dibuat.

- [ ] **Step 6: Verifikasi** `.\\gradlew.bat test assembleDebug`. Expected: BUILD SUCCESSFUL.

- [ ] **Step 7: Commit** — `git commit -m "feat: split SPHP rebag and pengeluaran cards"`

### Task 3: Rilis v20.0

**Files:**
- Modify: `app/build.gradle.kts`, `PANDUAN.txt`

- [ ] **Step 1: Bump versi** `versionCode=20`, `versionName="20.0"`, PANDUAN mengikuti. Apps Script tidak berubah.

- [ ] **Step 2: Build** `.\\gradlew.bat clean test assembleRelease`. Expected: BUILD SUCCESSFUL, `RebagHarian-v20.0.apk`.

- [ ] **Step 3: Rilis GitHub** Release v20.0 + upload APK binary (token di `.gh_token`).

- [ ] **Step 4: Uji HP** — SPHP: dua kartu tampil; simpan rebag 10 → E=10; simpan keluar 3 → E=−3; ringkasan Masuk 10 / Keluar 3 / Sisa 7; Banpang tanpa kartu pengeluaran.
