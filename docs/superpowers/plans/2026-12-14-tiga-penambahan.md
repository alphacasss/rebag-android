# Tiga Penambahan Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Tambah deteksi konflik multi-perangkat, mode gelap, dan laporan rekap PNG.

**Global Constraints:** Apps Script tidak berubah; autopilot push + rilis APK; kerja di `main`.

## Review Focus
- Sheet punya lebih banyak baris dari lokal → konflik. Tes: `konflikJumlahBaris`.
- Jumlah sama → tidak ada konflik terdeteksi. Tes: `konflikJumlahSama`.
- Mode gelap mengganti paletUi. Tes kontrak: `temaGelapUi`.
- Rekap PNG berisi judul dan baris tanggal. Tes: `barisLaporanRekap`.

---

### Task 1: Deteksi konflik multi-perangkat
**Files:** `MainActivity.kt`, `MainActivityTest.kt`
- [ ] RED: helper `adaKonflik(masukLokal, keluarLokal, masukSheet, keluarSheet)`.
- [ ] GREEN: `simpanJenis(keluarSaja)` dicek dulu lewat `cekbaru`; bila sheet lebih banyak, dialog `Tarik Data` / `Tetap kirim`; kalau standalone atau cek gagal, lanjut langsung.
- [ ] Commit.

### Task 2: Mode gelap
**Files:** `Ui.kt`, `MainActivity.kt`, `SettingsActivity.kt`; Test `ScriptContractTest.kt`
- [ ] RED: kontrak `terapkanTema(` dan checkbox `Mode gelap`.
- [ ] GREEN: palet Ui jadi `var` + `terapkanTema(gelap)`, `setTheme` di dua Activity, checkbox Pengaturan dengan `recreate()`.
- [ ] Commit.

### Task 3: Laporan rekap PNG
**Files:** `LaporanRekap.kt` (baru), `MainActivity.kt`; Test `LaporanRekapTest.kt`, `ScriptContractTest.kt`
- [ ] RED: `barisLaporan(rekap)` menghasilkan teks judul + tanggal + angka.
- [ ] GREEN: render PNG via Canvas, tombol `Simpan Rekap` dan `Bagikan Rekap` di kartu REKAP PER TANGGAL.
- [ ] Commit.

### Task 4: Rilis
- Self-review, bump versi, push, GitHub Release + APK.
