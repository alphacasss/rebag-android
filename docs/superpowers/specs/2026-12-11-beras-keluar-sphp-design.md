# Desain: Beras Keluar per Hari di mode SPHP

## Intent
Di menu **Rebag SPHP** saja, pengguna bisa mencatat beras yang keluar per hari. Akumulasi hasil rebag harian berkurang dengan jumlah keluar itu, dan aplikasi menampilkan ringkasan **keluar per tanggal**.

## Goals
- Input "Beras Keluar per Hari" hanya muncul di mode SPHP.
- Akumulasi `Total Hasil Rebag` = total sebelumnya + koli masuk − beras keluar.
- Ringkasan per tanggal menampilkan total beras keluar (positif) untuk tiap tanggal yang ada di data.
- Banpang tidak berubah sama sekali.

## Non-goals / anti-goals
- Tidak menambah kolom ke-8 di Google Sheet.
- Tidak mengubah Apps Script / template sheet — tidak perlu deploy ulang.
- Tidak mengubah kuantum: SPHP tetap ×5, Banpang ×10.

## Constraints
- Format sheet tetap 7 kolom. **Satu transaksi per baris**: koli masuk ditulis sebagai E positif, beras keluar sebagai E negatif. bila keduanya diisi bersamaan, `simpan()` menulis dua baris bertanggal sama. Ini menjaga ringkasan keluar tidak hilang (rilis v18.0 pernah menulis E netto satu baris dan merusak informasi keluar).
- `hitung()` memakai `koli − keluar` hanya untuk pratinjau total; `simpan()` menulis tiap delta sebagai baris terpisah; `rehitungTotal()` tetap menjumlahkan E.
- Data lama dengan E positif tetap terbaca sebagai koli masuk; baris E negatif dibaca sebagai keluar.

## Approaches
1. **Baris negatif (dipilih).** Input keluar disimpan sebagai baris tersendiri dengan E negatif di kolom yang sudah ada; ringkasan per tanggal dihitung di aplikasi dari baris E<0. Trade-off: dua transaksi pada tanggal sama memakai dua baris, tetapi ringkasan tetap benar dan tidak ada perubahan script/template.
2. Kolom ke-8 "Beras Keluar". Lebih jelas di sheet, tapi mengubah format, script, kedua mode, dan butuh deploy ulang. Tidak dipilih karena risiko regresi.

## Desain implementasi
- `MainActivity`: field `keluarEdit` (EditText, `InputType.TYPE_CLASS_NUMBER`) ditambahkan di form, `visibility` hanya `VISIBLE` saat `mode == SPHP`. `hitung()` memakai `delta = koli - keluar` untuk pratinjau total dan kuantum. `simpan()` memakai `deltasSimpan()` yang menghasilkan `[koli, -keluar]` di SPHP, lalu menulis tiap nilai sebagai satu baris E/F.
- `editBaris()`: baris E negatif menampilkan hanya input keluar, baris E positif hanya input koli; simpan menulis satu delta sesuai jenis baris. `rehitungTotal()` tetap menjumlahkan E.
- Ringkasan: kartu baru `KELUAR PER TANGGAL` hanya di SPHP, berisi satu baris per tanggal unik: tanggal | total keluar (positif) | total masuk. Di-update dari `refresh()`.
- `gantiMode()` mengisi/menyembunyikan field dan kartu sesuai mode.
- Versi dirilis v18.0, lalu diperbaiki di v19.0 karena v18.0 menulis E netto satu baris sehingga keluar hilang dari ringkasan. Apps Script tidak berubah di kedua rilis.

## Yang tersisa untuk builder
- Uji: input koli 10 + keluar 3 → total naik 7; dua baris tanggal sama (E=10 dan E=−3); ringkasan tanggal menunjukkan keluar 3 dan masuk 10; mode Banpang tidak punya input keluar.
- Build, install via OTA, rilis v19.0 (v18.0 sudah live dan perlu ditimpa oleh versi lebih tinggi).
