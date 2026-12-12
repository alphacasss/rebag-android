# Desain: Pemisahan tab PENGELUARAN & seragam ukuran font (mode SPHP)

## Maksud
Di spreadsheet mode Rebag SPHP, data pengeluaran selama ini ikut bercampur di tab
pemasukan: baris pengeluaran ditulis dengan koli masuk = 0, beras keluar di kolom H,
dan penanda `KELUAR` di kolom G. Pengguna ingin pengeluaran berada di tab sendiri
(`PENGELUARAN`), dan ukuran font baris data tidak berubah-ubah saat data ditambah.

## Tujuan
- Tab `REBAG SPHP` hanya berisi data pemasukan.
- Tab `PENGELUARAN` berisi data pengeluaran dengan format dan ringkasan sendiri.
- Aplikasi Android tetap punya satu daftar lokal (MASUK | KELUAR | SISA) seperti sekarang.
- Semua sel area data memakai ukuran font yang sama (10), termasuk baris yang baru
  ditambahkan dan baris hasil sisipan saat ringkasan bergeser.

## Non-tujuan
- Mengubah logika kuantum/pengali (SPHP x5, Banpang x10).
- Mengubah perilaku mode Banpang (tetap satu form, satu tab).
- Menghapus data lama secara diam-diam: migrasi hanya jalan lewat tombol eksplisit
  di Pengaturan dengan konfirmasi, dan bisa dijalankan berulang (idempoten).

## Kendala
- Skrip `TanpaToken.gs` dipakai bareng Banpang dan SPHP; perubahan harus aman untuk
  keduanya (pengeluaran hanya dikirim aplikasi saat mode SPHP).
- Setiap perubahan `TanpaToken.gs` wajib di-deploy ulang Web App (lihat PANDUAN.txt).
- Dua salinan skrip harus selalu sinkron: `docs/apps-script/TanpaToken.gs` dan
  `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`.

## Pendekatan yang dipertimbangkan
1. **Tab `PENGELUARAN` terpisah** (dipilih): pemisahan jelas di sheet, aplikasi
   mengirim tiap jenis ke tabnya sendiri. Perubahan menyentuh skrip + Android.
2. Dua blok dalam satu tab: lebih sedikit ubahan, tapi sheet tetap campur dan
   ringkasan per jenis sulit dibaca.
3. Dua file spreadsheet: paling terpisah, tapi butuh ID baru dan sinkron dua file.

## Desain terpilih

### Skrip (`TanpaToken.gs`)
- Konstanta baru `NAMA_TAB_KELUAR = 'PENGELUARAN'`.
- `_formatPengeluaran(sh, pengali)`: header `No | Tanggal | Beras Keluar | Keterangan`,
  area data baris 5 s/d 100, ringkasan `Total Beras Keluar` dan rekap per tanggal.
  Semua sel data di-set `setFontSize(10)` eksplisit.
- Fungsi bantu `_pastikanTabKeluar(ss)` yang membuat tab jika belum ada.
- Aksi `tambah` dengan `sheet = PENGELUARAN` ditulis ke tab pengeluaran
  (kolom A No, B tanggal, C beras keluar, D keterangan).
- Aksi `bacaPengeluaran`: kembalikan baris 9 kolom seperti `baca` agar aplikasi bisa
  menggabungkannya ke daftar lokal (koli masuk = 0, kolom H = beras keluar,
  kolom G = `KELUAR`).
- Aksi `setSaldo`: terima `saldo` dan `pengali`, tulis ke kolom C/D baris data
  terakhir di tab pemasukan, lalu segarkan ringkasan. Dipanggil setelah
  simpan/ubah/hapus pengeluaran supaya sisa di sheet tetap netto.
- Aksi `migrasiPemisahan`: sekali jalan, dipicu tombol "Pindahkan Pengeluaran Lama"
  di Pengaturan. Baca semua baris tab pemasukan, pisahkan baris bertanda `KELUAR`
  ke tab `PENGELUARAN` (No, Tanggal, Beras Keluar, Keterangan), hitung ulang
  saldo baris pemasukan dengan urutan No lama (saldo += koli masuk - beras keluar),
  tulis ulang kedua tab, lalu segarkan ringkasan. Aman dijalankan ulang: kalau
  tidak ada baris `KELUAR`, tidak mengubah apa pun.
- `baca`, `hapus`, `edit`, `clear` diperluas untuk tab pengeluaran:
  - `hapus`/`edit` menentukan tab dari `sheet` yang dikirim aplikasi.
  - `clear` mengosongkan kedua tab bila mode SPHP.
- `_formatTab`, `_refreshRingkasan`, dan blok baris baru di `doPost` diberi
  `setFontSize(10)` pada area data supaya baris baru tidak mewarisi ukuran font
  dari judul (16), catatan (9), atau ringkasan (11).

### Android (`MainActivity.kt`, `RebagMode.kt` bila perlu)
- `simpanJenis(keluarSaja)`: kirim ke `PENGELUARAN` bila `keluarSaja`, ke tab
  pemasukan seperti biasa bila tidak. Setelah pengeluaran tersimpan/berubah,
  panggil `setSaldo` dengan sisa terbaru.
- `tarik()`, hapus per baris, edit, dan hapus semua: arahkan ke tab sesuai jenis
  baris (kolom H > 0 = pengeluaran); `tarik()` menggabungkan hasil kedua tab.
- Daftar lokal `rows` tetap satu array global dengan nomor urut global.

### Android (`SettingsActivity.kt`)
- Tombol "Pindahkan Pengeluaran Lama" di kartu MANAJEMEN SHEET (mode SPHP),
  dengan dialog konfirmasi, mem-post aksi `migrasiPemisahan` memakai `sheet` =
  tab pemasukan aktif. Hasilnya ditampilkan sebagai toast.

### Android (`SheetTemplate.kt`)
- Beri `setTextFormat(teks("#000000", 10))` pada format area data saat membuat
  sheet baru agar ukuran font data eksplisit, bukan warisan.

## Urutan kerja
1. Ubah kedua salinan `TanpaToken.gs` (skrip sumber + salinan docs).
2. Ubah `MainActivity.kt`, `SettingsActivity.kt`, `SheetTemplate.kt` sesuai desain.
3. Jalankan tes unit Gradle; build APK debug.
4. User deploy ulang Web App Apps Script, lalu jalankan tombol migrasi sekali,
   lalu coba di HP.

## Yang masih jadi keputusan implementasi
- Nama tab pengeluaran tetap `PENGELUARAN` (bisa diubah sebelum deploy).
- Ukuran font data diseragamkan ke 10 (ukuran default Sheets).
- Migrasi hanya menyalin baris `KELUAR`, bukan menghapus seluruh sheet; saldo
  dihitung ulang dari No lama supaya angka SISA tidak berubah.
