# Desain: Dropdown tanggal untuk tabel harian

Tanggal: 2026-12-07
Status: menunggu persetujuan

## Maksud

Tabel harian di kanan atas memakai **dropdown tanggal** supaya bisa memilih tanggal
mana pun dari awal data, bukan hanya tanggal terakhir. Untuk tanggal terpilih,
tabel menampilkan per lokasi: jumlah tumpukan, total koli, dan kuantum (= koli × 10).

## Layout

- I1:L1 — judul "TOTAL TUMPUKAN HARI INI" (merge).
- I2 — label "Tanggal"; **J2 — dropdown** berisi tanggal unik dari kolom B.
- I3:L3 — header `Lokasi | Jumlah Tumpukan | Total Koli | Kuantum`.
- I4:L19 — 16 lokasi A01.1.1 … D04.1.1.
- N2:N20 — daftar tanggal unik (sumber dropdown, bisa disembunyikan).

## Rumus (akhirData = baris data terakhir)

- J4: `COUNTIFS(G5:G<akhir>,$I4,B5:B<akhir>,$J$2)`
- K4: `SUMIFS(E5:E<akhir>,G5:G<akhir>,$I4,B5:B<akhir>,$J$2)`
- L4: `=K4*10`

## Perubahan implementasi

- `_tulisTumpukan(sh, akhirData)`:
  - clear I1:L20, N1:N20, dan A46:E63;
  - baca kolom B, kumpulkan tanggal unik berurutan, tulis ke N2:N20;
  - pasang `DataValidation` dropdown pada J2 dengan range N2:N20;
  - default J2 = tanggal terakhir;
  - tulis header & 16 baris rumus di atas.
- Dipanggil dari `_formatTab()` dan `_refreshRingkasan()`; dropdown ikut tersegar
  setiap data ditambah/diedit.

## Non-goal

- Data baris 5–34, ringkasan 38–44, dan A2 tidak diubah.
- Tidak ada APK/versi baru; hanya Apps Script yang di-deploy ulang.

## Verifikasi

- `node test-tanggal.node.js` tetap lulus.
- Setelah deploy + `action: format`: dropdown J2 berisi semua tanggal unik;
  mengganti tanggal mengubah angka J4:L19 sesuai data hari itu.
