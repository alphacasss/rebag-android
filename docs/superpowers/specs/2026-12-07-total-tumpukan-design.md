# Desain: Baris total & kerapian tabel

Tanggal: 2026-12-07
Status: menunggu persetujuan

## Maksud

Tabel tumpukan (M:P) ditambah dua baris total: total hari ini (sesuai dropdown)
dan total akumulatif sampai tanggal terpilih. Tampilan dirapikan.

## Layout

- Baris 20: `TOTAL HARI INI | =SUM(N4:N19) | =SUM(O4:O19) | =O20*10`
- Baris 21: `TOTAL SAMPAI TANGGAL INI | rumus akumulatif | ... | ...`

Kedua baris memakai latar `#DCE6F1`, teks biru tebal, border `#8FAADC`, angka kanan.

## Akumulasi

Kolom B berisi tanggal teks `dd-MM-yyyy`, jadi perbandingan langsung tidak aman.
Ditambah kolom pembantu **S** (disembunyikan):
- S5:S<akhir> = angka `yyyymmdd` dari tiap tanggal data.
- S2 = `INDEX(S5:S<akhir>,MATCH($N$2,$B$5:$B$<akhir>,0))`.
- N21 = `COUNTIF($S$5:$S$<akhir},"<="&$S$2)`
- O21 = `SUMIF($S$5:$S$<akhir},"<="&$S$2,$E$5:$E$<akhir})`
- P21 = `=O21*10`

## Kerapian

- Lebarkan kolom M–P supaya angka tidak terpotong.
- Ratakan angka ke kanan, teks lokasi ke kiri.
- Header & baris total ditebalkan; selang warna tetap.

## Non-goal

- Data baris 5–34, ringkasan 38–44, rekap H:K tidak diubah.
- Tidak ada APK/versi baru.

## Verifikasi

- `node test-tanggal.node.js` lulus.
- Setelah deploy + format: N20/O20 = jumlah hari ini; N21/O21 = akumulasi
  dari tanggal awal sampai dropdown; kolom S tidak terlihat.
