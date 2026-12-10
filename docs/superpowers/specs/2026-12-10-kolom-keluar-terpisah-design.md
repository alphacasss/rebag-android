# Desain: Kolom Beras Keluar terpisah di sheet REBAG SPHP

## Intent
Pengguna tidak ingin lagi melihat angka negatif di kolom koli. Beras keluar mendapat kolomnya sendiri di area data sheet, berisi angka **positif**. Data lama yang masih negatif di kolom E dimigrasi sekali jalan ke kolom baru.

## Goals
- Area data sheet jadi **8 kolom**: A No, B Tanggal, C Total Hasil Rebag, D Kuantum, E **Koli Masuk**, F Kuantum Masuk, G Lokasi Tumpukan, H **Beras Keluar**.
- Baris masuk: E = koli, H = 0, G = lokasi tumpukan. Baris keluar: E = 0, H = beras keluar, **G = `KELUAR`** (bukan lokasi, supaya tidak mendebet tumpukan mana pun). Tidak ada lagi angka negatif di E/H.
- Akumulasi C = saldo berjalan dengan `saldo += E − H`; D = C × pengali; F = E × pengali.
- Rekap per tanggal I:M tetap `Tanggal | Jumlah Tumpukan | Koli Masuk | Keluar | Kuantum`, dengan `Keluar` diambil dari kolom H.
- Data lama E<0 dimigrasi: nilai absolutnya dipindah ke H, E dijadikan 0, C/D/F dihitung ulang.
- Banpang tetap satu form tanpa input keluar; baris Banpang mengirim H=0.

## Non-goals / anti-goals
- Tidak mengubah kuantum (SPHP ×5, Banpang ×10).
- Tidak mengubah daftar tab (`REKAPAN SPHP`, `REBAG SPHP` tidak boleh dihapus).
- Tidak memindah tabel Tumpukan dari N:T (kolom M tetap rekap, R tetap kosong).

## Constraints
- Apps Script dan aplikasi harus konsisten: script di-deploy dulu, baru migrasi, baru APK v22.0.
- `JUMLAH_KOLOM` diturunkan dari `HEADER.length` → otomatis 8; semua fungsi yang mengira 7 kolom harus diperbarui (`_barisNormal`, `_sama`, `tambah`, `edit`, `hapus`, `_formatTab`, rekap, ringkasan, tumpukan).
- App menyimpan draft/rows per mode; rows lama 7 elemen harus dinormalisasi ke 8 dengan `optString(7, "0")`.
- OTA membaca angka pertama tag → versi harus **22.0**.

## Approaches
1. **8 kolom dengan kolom H positif (dipilih).** Sesuai permintaan; butuh deploy script + migrasi + APK baru.
2. Tetap 7 kolom, baris keluar ditandai "K" di kolom No. Tidak menambah kolom, tapi mengubah arti kolom No dan dedup — ditolak sebelumnya.
3. Biarkan negatif di E, cukup tampilkan positif di rekap. Sudah ada, tapi tidak menjawab keluhan "bingung dengan minus".

## Desain implementasi

### Apps Script (`TanpaToken.gs`, `TanpaToken-LENGKAP.gs`, `docs/apps-script/TanpaToken.gs`)
- `HEADER` 8 label, `JUMLAH_KOLOM = 8`; setColumnWidth(8, 130); loop format angka `k <= 7`.
- `_barisNormal(r)` menghasilkan 8 nilai: `..., _teks(x[6]), _angka(x[7])`.
- `tambah`: saldo awal dari baris terakhir; untuk tiap baris `saldo += _angka(x[4]) - _angka(x[7])`; `x[2]=saldo`, `x[3]=saldo*pengali`, `x[5]=_angka(x[4])*pengali`.
- `edit`: lama/baru 8 kolom; logika saldo sama.
- Aksi baru `migrasiKeluar` lewat **`doPost`** (bukan dijalankan dari editor), dengan `spreadsheetId` + `sheet` di body seperti `bersihRingkasan`, dan masuk daftar whitelist aksi tanpa rows. Eksekutor memanggilnya via HTTP ke sheet SPHP — tidak akan salah menyentuh sheet Banpang default.
  Isi: baca semua baris 5..103; untuk tiap baris dengan E<0 → H=ABS(E), E=0, G=`KELUAR` bila G kosong; lalu hitung ulang C/D/F untuk semua baris secara berurutan; tulis kembali 8 kolom; `_refreshRingkasan`. Idempoten (jika tidak ada E<0, return info "tidak ada").
- `_tulisRingkasan`: tambah label `Total Koli Masuk` = SUM(E), `Total Beras Keluar` = SUM(H); ubah `Total Koli per Hari` jadi `SUM(E)-SUM(H)`; kuantum harian = `(SUM(E)-SUM(H))*pengali`.
- `_tulisRekapTanggal`: K = `SUMIFS(E,B,tanggal)`; L = `SUMIFS(H,B,tanggal)`; M = `(K-L)*pengali`.
- `_tulisTumpukan`: **tidak diubah** — baris keluar memakai G=`KELUAR`, sehingga tidak pernah cocok dengan lokasi A01.1.1…D04.1.1; tabel tumpukan otomatis tidak mendebet keluar. Rumus `SUMIFS(E,...)` tetap.
- `APP_VERSION/APK_URL/CATATAN_UPDATE` → v22.0.

### Android (`MainActivity.kt`, `RebagMode.kt` tidak berubah)
- `JSONArray` baris jadi 8 elemen; tambah helper `normalisasiBaris(b)` yang mengisi indeks 7 dengan "0" untuk data 7-elemen lama. Dipakai di `tarik()`, `muatDraft` tidak perlu (draft menyimpan teks input).
- `simpanJenis(false)`: E=koli, H=0. `simpanJenis(true)`: E=0, H=keluar. C/D dari saldo, F=E×pengali.
- `refresh()`: daftar rebag = H==0, daftar pengeluaran = H>0 (plus fallback E<0 untuk baris lama yang belum dimigrasi); `statSphp`, `ringkasKeluar`, `barisView`, `editBaris` memakai H.
- `ringkasKeluar` berubah menerima `List<Triple<tanggal, masuk, keluar>>`: `masuk` dari E, `keluar` dari H. Kartu "KELUAR PER TANGGAL" tetap menampilkan dua angka. Test lama yang memakai `Pair` ditulis ulang.
- Aksi lama `rapikanKuantum` dan `rapikanD` tetap ada, tapi keduanya diubah menghitung `D = C × pengali` supaya tidak merusak kuantum dengan semantika baru.
- Versi `versionCode=22`, `versionName="22.0"`, PANDUAN mengikuti.

## Urutan eksekusi ( penting )
1. Deploy script baru (user, ±2 menit).
2. Jalankan `migrasiKeluar` pada `REBAG SPHP` + verifikasi `baca`.
3. Build & rilis APK v22.0; user update OTA.
4. Uji HP: input keluar 3 → baris H=3 (positif), E=0; rekap Keluar 3; Banpang H=0.

## Yang tersisa untuk builder
- Uji mock script sebelum deploy.
- Uji tab sementara: migrasi E=−3 → H=3, E=0, C berkurang 3; rekap L=3.
- Verifikasi sheet utama: 2 baris lama (E=2058, E=−500) jadi (E=2058,H=0) dan (E=0,H=500), C terakhir 1558.
- Build `clean test assembleRelease`, rilis GitHub v22.0.
