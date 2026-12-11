# Desain: Keterangan pengeluaran barang di menu SPHP

## Intent
Setiap transaksi pengeluaran di menu Rebag SPHP bisa diberi keterangan (misalnya tujuan/keperluan), supaya baris keluar tidak hanya berisi angka. Keterangan tersimpan di sheet dan tampil di aplikasi.

## Goals
- Kartu `PENGELUARAN` di aplikasi mendapat field teks `KETERANGAN`.
- Sheet REBAG SPHP jadi **9 kolom**: A No, B Tanggal, C Total Hasil Rebag, D Kuantum, E Koli Masuk, F Kuantum Masuk, G Lokasi Tumpukan, H Beras Keluar, **I Keterangan**.
- Layout baru: **J kosong**, rekap **K:N** (`Tanggal | Koli Masuk | Keluar | Kuantum`), **O kosong**, tumpukan **P:S**, helper **T:U** tersembunyi.
- Keterangan muncul di daftar `DATA PENGELUARAN` dan ikut tersinkron lewat `tambah`, `baca`, `edit`, `hapus`.
- Banpang tidak berubah (keterangan kosong).
- Fix `baca` yang lambat (36,6 detik > timeout aplikasi 30 detik) ikut ter-deploy dalam rilis ini.

## Non-goals / anti-goals
- Tidak mengubah kuantum SPHP ×5 / Banpang ×10.
- Tidak menghapus tab `REKAPAN SPHP` / `REBAG SPHP`.
- Tidak menyimpan keterangan hanya di HP — harus ikut ke sheet.

## Constraints
- `JUMLAH_KOLOM` diturunkan dari `HEADER.length` → 9; semua fungsi 8 kolom harus diperbarui.
- Spasi antar tabel tetap satu kolom: J dan O.
- `baca` harus tetap jalur cepat (tanpa `_formatTab`) agar tidak timeout.
- Versi aplikasi **23.0** (OTA membaca angka pertama tag).
- Sudah diverifikasi dari export XLSX kedua tab: **tidak ada rumus lintas sheet** (`'REBAG SPHP'!…`), jadi pergeseran kolom tidak merusak `REKAPAN SPHP`. Tidak perlu langkah perbaikan tambahan.

## Approaches
1. **Kolom I sebagai keterangan, spasi geser ke J/O (dipilih).** Data bersebelahan, tabel tetap rapi. Trade-off: I tidak lagi kosong seperti permintaan sebelumnya; spasi berpindah.
2. Keterangan di kolom V (kanan jauh). I/N tetap kosong, tapi keterangan jauh dari data.
3. Keterangan lokal di HP saja. Paling cepat, tapi hilang saat `Tarik Data`. Ditolak.

## Desain implementasi

### Apps Script
- `HEADER` 9 label; `JUMLAH_KOLOM = 9`; loop format angka `k <= 8`; width kolom 9 = 200.
- `_barisNormal` → 9 nilai dengan `_teks(x[8])`; `baca` → 9 elemen; `tambah`/`edit` menuliskan `_teks(x[8])`; saldo tetap `E − H`.
- `_formatTab`: width J=30, K:N=lebar rekap, O=30, P:S=lebar tumpukan, T:U helper.
- `_tulisRekapTanggal`: clear J:N; judul K1:N1; header K2:N2; baris K3:N20 dengan L=SUMIFS(E,B,K), M=SUMIFS(H,B,K), N=(L−M)×pengali; format L:N.
- `_tulisTumpukan`: clear O:U; semua kolom 15–18 → 16–19; helper 19,20 → 20,21; `$O<r>` → `$P<r>`; `$P$2` → `$Q$2`; `=Q…` → `=R…`; `SUM(P…)` → `SUM(Q…)`; `SUM(Q…)` → `SUM(R…)`; `$T$` → `$U$`.
- `APP_VERSION/APK_URL/CATATAN_UPDATE` → v23.0.
- Jalur cepat `baca` dari commit `b274fd6` tetap dipertahankan.

### Android
- `keluarKetEdit` (EditText teks) di kartu `PENGELUARAN`; draft menyimpan `keterangan`.
- Baris JSON 9 elemen; `normalisasiBaris` mengisi indeks 8 dengan `""`; `sama()` membandingkan 9 indeks; `tarik()` menulis elemen ke-9.
- `simpanJenis(true)` menulis keterangan di indeks 8; rebag menulis `""`.
- `barisView` menampilkan keterangan pada baris keluar; `editBaris` menyediakan input keterangan untuk baris keluar.
- Versi `versionCode=23`, `versionName="23.0"`, PANDUAN.

## Urutan eksekusi
1. Deploy script baru (user) — sekaligus mengaktifkan fix `baca`.
2. Verifikasi `baca` < 30 detik dan 9 kolom.
3. Build & rilis APK v23.0.
4. Uji HP: pengeluaran 3 + keterangan "Dibeli pak RT" → sheet I="Dibeli pak RT", H=3; Tarik Data tidak timeout.

## Yang tersisa untuk builder
- Mock harness lolos, deploy user, verifikasi live, rilis v23.0.
