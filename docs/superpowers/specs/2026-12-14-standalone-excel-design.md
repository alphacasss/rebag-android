# Desain: Mode standalone + ekspor Excel lengkap

## Maksud
Aplikasi tetap bisa dipakai di kemudian hari tanpa bergantung pada Web App Apps
Script yang di-deploy. Data lokal tetap lengkap dan bisa diekspor ke file Excel
dengan tata letak menyerupai Google Sheet.

## Tujuan
- Tombol/mode `Standalone` mematikan semua pemanggilan jaringan: `tarik`, `post`,
  Worker notifikasi, dan cek update.
- Ekspor `.xlsx` berisi dua sheet (`REBAG SPHP`, `PENGELUARAN`) lengkap dengan
  header, data, `RINGKASAN`, rekap per tanggal, dan tumpukan.
- Font 10 dan warna mengikuti template sheet.

## Non-tujuan
- Menghapus sinkronisasi Google Sheet bagi pengguna yang masih memakainya.
- Mengubah Apps Script atau sheet yang sudah ada.
- Mengimpor XLSX kembali ke aplikasi.

## Kendala
- Tidak ada library XLSX di proyek; file `.xlsx` adalah arsip ZIP berisi XML.
- Data lokal `rows` memakai 9 kolom; tab `PENGELUARAN` memakai 5 kolom.
- Sheet asli: data mulai baris 5, `RINGKASAN` baris 104, rekap pemasukan K:N,
  tumpukan P:S, rekap pengeluaran G:J.
- `minSdk = 24`, `java.util.zip.ZipOutputStream` tersedia.

## Pendekatan
1. **XLSX ditulis manual + mode standalone via prefs** (dipilih): tanpa dependency
   baru, tetap dapat membuka di Excel/Sheets.
2. Apache POI: lengkap tapi besar dan berisiko pada DEX Android.
3. CSV multi-file: bukan Excel sungguhan dan tanpa template. Ditolak.

## Desain terpilih

### `ExcelExporter.kt` (baru)
- `fun buatXlsx(masukan: JSONArray, keluar: JSONArray, pengaliSphp: Int,
  pengaliBanpang: Int): ByteArray`
- Menulis bagian XLSX: `[Content_Types].xml`, `_rels/.rels`, `xl/workbook.xml`,
  `xl/_rels/workbook.xml.rels`, `xl/styles.xml`, `xl/worksheets/sheet1.xml`,
  `xl/worksheets/sheet2.xml`, `docProps/core.xml`, `docProps/app.xml`.
- Sel memakai `inlineStr` untuk teks dan `<v>` untuk angka; gaya memakai font 10,
  biru `#1F3A5F`, latar `#DCE6F1`/`#FFF2CC`, border `#8FAADC`, format `#,##0`.
- Ringkasan dan rekap dihitung dari data lokal (bukan rumus) supaya langsung
  terbaca di Excel tanpa rekalkulasi.

### Mode standalone
- Prefs `standalone` (default `false`) dengan checkbox di Pengaturan.
- `post()`, `tarik()`, `UpdateManager.cek()`, dan penjadwalan Worker kembali
  lebih awal bila aktif, dengan pesan Indonesia yang jelas.
- Ekspor CSV dan XLSX tetap bekerja penuh dari data lokal.

### `MainActivity`
- Tombol `Ekspor Excel` di kartu HAPUS DATA, memakai `ExcelExporter`, disimpan
  ke cache dan dibagikan lewat FileProvider seperti CSV.

### Apps Script
- Tidak ada perubahan.

## Urutan kerja
1. Tes XLSX (zip entries, dua sheet, label/angka kunci, font 10) RED→GREEN.
2. Implementasi `ExcelExporter` dan tombol ekspor.
3. Tes mode standalone (helper murni) RED→GREEN; integrasi post/tarik/worker.
4. Tes + build, self-review, push + rilis.

## Estimasi
Sekitar 2–3 jam.
