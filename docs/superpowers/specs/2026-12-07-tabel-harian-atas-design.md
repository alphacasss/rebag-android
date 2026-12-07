# Desain: Tabel harian per tumpukan di kanan atas

Tanggal: 2026-12-07
Status: menunggu persetujuan

## Maksud

Tabel total harian dipindah dari baris 46–63 ke **kanan atas (kolom I–L)**, berisi
tanggal terakhir di data, 16 lokasi tumpukan, dan **jumlah tumpukan** (banyak baris
data) untuk tiap lokasi pada tanggal itu. Tabel bawah dihapus.

## Layout

- I1:L1 — judul "TOTAL TUMPUKAN HARI INI" (merge).
- I2 — label "Tanggal"; J2 — rumus tanggal terakhir:
  `INDEX(B5:B<akhir>,COUNTA(B5:B<akhir>))`.
- I3:J3 — header `Lokasi | Jumlah Tumpukan`.
- I4:J19 — 16 lokasi A01.1.1 … D04.1.1.
- J4: `COUNTIFS(G5:G<akhir>,$I4,B5:B<akhir>,$J$2)`.

## Perubahan implementasi

- `_tulisTumpukan(sh, akhirData)` ditulis ulang: clear I1:L20 **dan** A46:E63,
  lalu hanya menulis tabel kanan atas.
- Gaya tetap: biru `#1F3A5F`, latar `#DCE6F1`, selang `#FFF2CC`,
  border `#8FAADC`, number format `#,##0`.
- Dipanggil dari `_formatTab()` dan `_refreshRingkasan()` seperti sebelumnya.

## Non-goal

- Data baris 5–34, ringkasan 38–44, dan A2 tidak diubah.
- Tidak ada APK/versi baru; hanya Apps Script yang di-deploy ulang.

## Verifikasi

- `node test-tanggal.node.js` tetap lulus.
- Setelah deploy + `action: format`: I1:L19 terisi, A46:E63 kosong,
  J4 = jumlah baris untuk lokasi itu pada tanggal J2.
