# Desain: Tabel total per tumpukan

Tanggal: 2026-12-07
Status: menunggu persetujuan

## Maksud

Di sheet "REBAG HARIAN" ditambahkan tabel 16 lokasi tumpukan (A01.1.1 … D04.1.1)
yang menampilkan total harian dan total akumulasi per lokasi.

## Keputusan

- Penempatan: **Google Sheet**, di bawah ringkasan existing (baris 46 ke bawah).
- "Harian" = **tanggal terakhir yang ada di data** (bukan tanggal kalender HP).
- Satu baris per lokasi, semua 16 lokasi ditampilkan walaupun belum ada datanya.

## Layout

- Baris 46: judul "TOTAL PER TUMPUKAN (harian & akumulasi)", merge A46:E46.
- Baris 47: header `Lokasi | Koli Harian | Kuantum Harian | Koli Akumulasi | Kuantum Akumulasi`.
- Baris 48–63: 16 lokasi.

## Rumus (akhirData = baris data terakhir)

- Tanggal harian diambil dari `INDEX(B5:B<akhir>, COUNTA(B5:B<akhir>))`.
- Koli harian: `SUMIFS(E5:E<akhir>, G5:G<akhir>, $A48, B5:B<akhir>, <tanggal harian>)`.
- Kuantum harian: `B48*10`.
- Koli akumulasi: `SUMIF(G5:G<akhir>, $A48, E5:E<akhir>)`.
- Kuantum akumulasi: `D48*10`.

## Implementasi

- Fungsi baru `_tulisTabelTumpukan(sh, akhirData)` di `TanpaToken.gs`.
- Dipanggil dari `_formatTab()` dan `_refreshRingkasan()`, dengan `clear()`
  pada A46:E63 sebelum menulis supaya tidak menumpuk saat format diulang.
- Gaya: warna biru `#1F3A5F`, latar `#DCE6F1` untuk header dan ribuan `#FFF2CC`,
  border solid `#8FAADC`, number format `#,##0`.

## Non-goal

- Aplikasi Android tidak diubah; tidak ada versi APK baru.
- Data baris 5–34 dan ringkasan 38–44 tidak diubah.

## Verifikasi

- `node test-tanggal.node.js` tetap lulus.
- Setelah deploy + `action: format`, tabel muncul di baris 46–63 dan angkanya
  sesuai data (cek beberapa lokasi dengan `baca`).
