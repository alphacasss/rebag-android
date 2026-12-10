# Desain: Menu SPHP terpisah — Rebag Harian vs Pengeluaran

## Intent
Di dalam menu **Rebag SPHP** saja, input rebag harian dan pengeluaran ditampilkan sebagai dua kartu yang terlihat bersamaan, supaya mudah dibedakan dan tidak tertukar. Pengeluaran **tidak** dipindah ke menu lain.

## Goals
- SPHP menampilkan kartu `REBAG HARIAN` (hijau) dan kartu `PENGELUARAN` (merah) dalam satu layar.
- Masing-masing kartu punya tanggal, input, dan tombol Simpan sendiri.
- Daftar bawah dipisah: `DATA REBAG HARIAN` dan `DATA PENGELUARAN`.
- Ringkasan menampilkan `MASUK | KELUAR | SISA` plus rincian per tanggal.
- Banpang tidak berubah sama sekali.

## Non-goals / anti-goals
- Tidak menambah mode/menu baru di luar SPHP.
- Tidak mengubah Apps Script, template, atau format 7 kolom sheet.
- Tidak mengubah kuantum (SPHP ×5, Banpang ×10).

## Constraints
- Satu transaksi tetap satu baris: E positif = rebag masuk, E negatif = pengeluaran.
- `hitung()` pratinjau total = total sebelumnya + koli − keluar.
- Draft per mode menyimpan `tanggal`, `tanggalKeluar`, `koli`, `keluar`, `lokasi`.

## Approaches
1. **Dua kartu sekaligus (dipilih).** Keduanya terlihat bersamaan; pengguna memilih kartu yang sesuai. Trade-off: layar lebih panjang, tapi tidak perlu mengingat mode toggle.
2. Toggle `Rebag Harian | Pengeluaran` di dalam SPHP. Lebih pendek, tapi salah satu form tersembunyi.
3. Daftar bawah saja yang dipisah. Paling ringan, tapi input masih bisa tertukar.

## Desain implementasi
- `MainActivity`: `tanggalKeluar` + `tanggalKeluarButton` untuk kartu pengeluaran; `keluarEdit` dipindah dari form rebag ke kartu pengeluaran; tombol `Simpan Rebag` dan `Simpan Pengeluaran` memanggil `simpanJenis(BANPANG/SPHP masuk)` / `simpanJenis(KELUAR)`.
- `simpanJenis()` memakai `deltasSimpan()` yang sudah ada: rebag → `[koli]`, pengeluaran → `[-keluar]`; menulis satu baris per delta; `post("tambah", ...)` tidak berubah.
- `refresh()` memfilter `rows` menjadi dua `LinearLayout` terpisah berdasarkan tanda E; kartu ringkasan menampilkan tiga stat (Masuk, Keluar, Sisa) dan rincian per tanggal dari `ringkasKeluar()`.
- `simpanDraft()`/`muatDraft()` menyimpan kedua tanggal dan kedua input; `gantiMode()` tetap mengisolasi draft per mode.
- Versi naik ke **20.0** (OTA membaca angka pertama tag, jadi harus lebih tinggi dari 19).

## Yang tersisa untuk builder
- Uji: SPHP menampilkan dua kartu; simpan rebag 10 → baris E=10; simpan keluar 3 → baris E=−3; ringkasan Masuk 10, Keluar 3, Sisa 7; Banpang tetap satu form tanpa pengeluaran.
- Build `clean test assembleRelease`, rilis GitHub v20.0 dengan APK. Apps Script tidak di-deploy ulang.
