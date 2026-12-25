# Desain: Kalkulator tanggal dan kuantum per data harian

## Intent dan alasan

Pengguna ingin:
1. **Kalkulator tanggal** — memilih beberapa tanggal yang sudah punya data lalu
   melihat koli dan kuantum tiap tanggal beserta total gabungannya
   (mis. tanggal 1 + tanggal 2 + tanggal 3), sekaligus bisa mengisi koli
   tambahan untuk beberapa tanggal yang dipilih bebas lalu menyimpannya.
2. **Kuantum tampil di setiap data harian** — tiap baris di DATA REBAG HARIAN
   dan DATA PENGELUARAN menampilkan kuantum inputnya (koli × pengali), bukan
   hanya total saldo.

## Goals

- Kartu **KALKULATOR TANGGAL** di layar utama (kedua mode, sheet aktif):
  - Daftar tanggal berisi data sheet aktif; ketuk untuk memilih/membatalkan.
  - Tiap tanggal menampilkan koli dan kuantumnya; di bawahnya total koli dan
    total kuantum tanggal terpilih.
  - Bagian **Tambah koli per tanggal**: baris tanggal (date picker) + koli,
    tiap baris menampilkan kuantum, bisa tambah/hapus baris, punya total
    tambahan, dan tombol **Simpan Koli**.
  - Simpan menambah baris pemasukan ke sheet aktif dengan format 9 kolom yang
    sama seperti simpan harian (saldo berjalan, no urut per tab, kuantum
    `koli × pengali`), lalu mengirim ke Google Sheet lewat `tambah` beserta
    antrean bila gagal.
- Setiap baris data harian menampilkan `Kuantum X kg`:
  - baris masuk: `Koli N • Kuantum N×pengali kg • Total T`
  - baris keluar SPHP: `Keluar N • Kuantum -N×pengali kg • Total T`
- Kuantum mengikuti mode: SPHP ×5, Banpang ×10; perhitungan tanggal memakai
  `rekapPerTanggal` yang sudah ada (SPHP memperhitungkan beras keluar).

## Non-goals

- Tidak mengubah Apps Script (tidak perlu deploy ulang).
- Tidak mengubah format kolom sheet, pengali, aturan validasi nama sheet,
  maupun alur pengeluaran per sheet.
- Kalkulator tidak menyimpan pilihannya sebagai draft; data baru tersimpan
  setelah **Simpan Koli**.

## Approaches

- **A. Kartu di layar utama (dipilih)** — menumpang pola kartu yang sudah ada,
  memakai `rekapPerTanggal`, tanpa navigasi baru.
- **B. Activity terpisah** — lebih lapang, tapi menambah navigasi dan state
  lintas activity tanpa manfaat nyata.
- **C. Digabung ke kartu REKAP PER TANGGAL** — menghindari kartu baru, tapi
  kartu rekap jadi padat dan mencampur tampilan dengan input.

## Keputusan

- Semua helper murni dan pembuatan baris baru ada di `MainActivity.Companion`
  agar bisa diuji JVM:
  - `data class TambahKoli(val tanggal: String, val koli: Double)`
  - `totalTanggalTerpilih(rekap, dipilih): Pair<Double, Double>` → (koli netto, kuantum)
  - `totalTambahanKoli(entri, mode): Pair<Double, Double>` → (koli, kuantum)
  - `kuantumBaris(mode, koli, keluar): Double`
  - `teksNilaiBaris(mode, koli, keluar, total): String`
  - `totalSebelumnya(rows: JSONArray): Double`
  - `tambahBarisKalkulator(rows, mode, entri, lokasi, tabPemasukan, tabKeluar): JSONArray`
- Lokasi tumpukan baris kalkulator mengikuti pilihan `lokasiSpinner` di form
  Input Harian.
- Entri koli ≤ 0 atau tanggal kosong dilewati saat menyimpan; tombol Simpan
  menolak bila tidak ada koli > 0.
- Simpan kalkulator memakai cek konflik `cekbaru` yang sama dengan simpan
  harian, lalu `post("tambah", baru)` (otomatis masuk antrean lewat `post`
  bila gagal).
- Tanggal terpilih yang sudah tidak ada di data dibuang saat render ulang.
- Daftar tanggal dan entri dirender ulang lewat `refresh()`, sehingga ikut
  berubah saat ganti mode, ganti sheet, tarik data, atau simpan/hapus baris.
- Versi naik ke **42.0** (`versionCode 42`), rilis GitHub v42.0.
