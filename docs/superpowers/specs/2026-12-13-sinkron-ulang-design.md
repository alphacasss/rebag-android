# Desain: Penanda belum tersinkron dan tombol Retry

## Maksud
Saat sinyal putus, data tetap tersimpan lokal. Pengguna perlu tahu ada operasi
yang belum sampai ke sheet dan bisa mengirim ulang tanpa kehilangan data.

## Tujuan
- Status menampilkan jumlah operasi yang belum tersinkron.
- Tombol `Retry` mengirim ulang operasi yang gagal.
- Retry tidak menggandakan baris di sheet.

## Non-tujuan
- Sinkronisasi otomatis saat sinyal kembali (tetap ditekan pengguna).
- Mengubah data lokal saat retry gagal.
- Mengubah Apps Script atau format sheet.

## Kendala
- `post()` saat ini hanya menampilkan error sementara di `statusText`.
- Script sudah menduplikasi pengecekan `tambah` (`unikRows`/`unikK`), `hapus`,
  dan `edit` memakai `_sama`, sehingga retry aman.
- Operasi disimpan per mode agar tidak tertukar Banpang/SPHP.

## Pendekatan
1. **Antrean operasi di prefs** (dipilih): setiap kegagalan jaringan disimpan
   sebagai JSON; Retry mengirim ulang satu per satu.
2. WorkManager sync periodik: otomatis tapi bisa menulis ulang tanpa konteks
   pengguna dan butuh retry policy tambahan.
3. Hanya indikator tanpa Retry: pengguna harus menyimpan ulang manual. Ditolak.

## Desain terpilih

### Helper murni (`MainActivity.Companion`)
- `fun tambahAntrean(antrean: JSONArray, item: JSONObject): JSONArray`
- `fun hapusAntrean(antrean: JSONArray, id: String): JSONArray`
- `fun jumlahAntrean(antrean: JSONArray): Int`
- `fun kunciAntrean(mode: String): String = "pending_" + RebagMode.key(mode)`

Data item: `id`, `action`, `rows`, `extra`, `sheet`, `sid`, `url`, `pengali`, `waktu`.

### `MainActivity`
- `post()` tetap dipakai UI; kegagalan jaringan menambah item ke antrean mode
  terkait dan status berubah menjadi `"Gagal ... — N operasi menunggu Retry."`
- Sukses menghapus item berdasarkan `id`; read (`baca`, `bacaPengeluaran`,
  `cekbaru`) tidak diantre.
- Status card menambah `TextView` jumlah dan tombol `Retry`, muncul bila
  antrean mode aktif tidak kosong.
- `retryAntrean()` mengirim ulang item memakai URL/sheet/sid/pengali yang
  tersimpan; tiap sukses menghapus item; akhirnya perbarui indikator.
- `perbaruiIndikatorAntrean()` dipanggil saat `onCreate`, setelah `post`,
  setelah `tarik()`, dan setelah Retry.

### Apps Script
- Tidak ada perubahan.

## Urutan kerja
1. Tes helper antrean (RED), lalu implementasi.
2. Integrasi `post()` + indikator + `retryAntrean()`.
3. Tes + build, review, push + rilis.

## Estimasi
Sekitar 1 jam.
