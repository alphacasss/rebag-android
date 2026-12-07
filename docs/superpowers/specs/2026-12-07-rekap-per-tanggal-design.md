# Desain: Rekap per tanggal + penataan tabel kanan

Tanggal: 2026-12-07
Status: menunggu persetujuan

## Maksud

Di sheet REBAG HARIAN ditambahkan tabel rekap **per tanggal** di kolom H:K, dan
tabel lokasi yang sudah ada dipindah ke M:P supaya tidak tabrakan.

## Layout baru

**Tabel per tanggal (H:K):**
- H1:K1 — judul "REKAP HASIL REBAG PER TANGGAL" (merge).
- H2:K2 — header `Tanggal | Jumlah Tumpukan | Total Koli | Kuantum`.
- H3:K(2+n) — satu baris per tanggal unik dari data (urutan kemunculan).
  - I: `COUNTIF(B5:B<akhir>,$H3)`
  - J: `SUMIF(B5:B<akhir>,$H3,E5:E<akhir>)`
  - K: `=J3*10`

**Tabel lokasi + dropdown (M:P):**
- M1:P1 judul; N2 dropdown tanggal; M3:P3 header
  `Lokasi | Jumlah Tumpukan | Total Koli | Kuantum`; M4:P19 16 lokasi.
- Sumber dropdown dipindah ke **R2:R20** (kolom R disembunyikan).

## Implementasi

- Fungsi baru `_tulisRekapTanggal(sh, akhirData)` dipanggil dari `_formatTab()`
  dan `_refreshRingkasan()`.
- `_tulisTumpukan` disesuaikan: kolom 13–16 (M:P) untuk tabel, dropdown N2,
  sumber R2:R20, `hideColumns(18)`.
- Clear area: H1:K20, M1:P20, R1:R20, dan A46:E63 (tabel lama).

## Non-goal

- Data baris 5–34, ringkasan 38–44, dan A2 tidak diubah.
- Tidak ada APK/versi baru; hanya Apps Script.

## Verifikasi

- `node test-tanggal.node.js` lulus.
- Setelah deploy + `action: format`: H:K berisi satu baris per tanggal,
  M:P berisi 16 lokasi dengan dropdown N2, kolom R tidak terlihat.
