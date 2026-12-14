# Lima Penambahan Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Tambah import XLSX/CSV, auto-backup sebelum Hapus Semua, sinkron ulang otomatis saat jaringan balik, cari/filter data, dan token akses Web App.

**Spec:** permintaan pengguna "KERJAKAN SEMUA" atas lima opsi yang ditawarkan.

## Global Constraints
- Apps Script dua salinan harus identik; perubahan token butuh deploy ulang oleh pengguna.
- Mode standalone memotong semua jaringan, termasuk sinkron otomatis.
- Autopilot: push + rilis APK tanpa bertanya.

## Task 1: Lengkapi Excel exporter dengan sheet Banpang
- [ ] RED: workbook punya 3 sheet `REBAG SPHP`, `PENGELUARAN`, `REBAG HARIAN`; sheet3 berisi data Banpang.
- [ ] GREEN: tulis `sheet3.xml`, content types, rels; `lembarBanpang()` dengan header + data + ringkasan + rekap.
- [ ] Commit.

## Task 2: Import XLSX/CSV
- [ ] RED: helper `DataImporter.csv()` dan `.xlsx()` menghasilkan baris 9 kolom per mode.
- [ ] GREEN: parser ZIP+XML untuk XLSX hasil eksport sendiri; tombol `Impor File` (ACTION_OPEN_DOCUMENT), konfirmasi, timpa data lokal per mode.
- [ ] Commit.

## Task 3: Auto-backup sebelum Hapus Semua
- [ ] RED: kontrak `hapusSemua()` memanggil `simpanKeDownload` sebelum `rows` dikosongkan.
- [ ] GREEN: tulis file Excel ke Downloads dulu, lalu lanjut hapus.
- [ ] Commit.

## Task 4: Sinkron otomatis saat jaringan balik
- [ ] RED: `SinkronWorker` menguras antrean; diqueue saat `post()` gagal dengan constraint CONNECTED.
- [ ] GREEN: worker + enqueue; helper murni `MainActivity.adaAntrean(JSONArray)` diuji.
- [ ] Commit.

## Task 5: Cari/filter data
- [ ] RED: `MainActivity.filterRows(rows, query)` menyaring berdasar tanggal/lokasi/keterangan.
- [ ] GREEN: EditText pencarian di kartu daftar; `refresh()` memakai hasil filter untuk tampilan.
- [ ] Commit.

## Task 6: Token akses Web App
- [ ] RED: kontrak script memakai `TOKEN` bila bukan placeholder; aplikasi mengirim `token` dari prefs.
- [ ] GREEN: Settings field token, `post()`/`Worker`/`UpdateManager` memakai token tersimpan; dua salinan script identik.
- [ ] Commit.

## Task 7: Review, push, rilis
- Self-review; bump versi; push; GitHub Release + APK; catat perlu deploy ulang Apps Script.
