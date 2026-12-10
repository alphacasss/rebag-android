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
- Format sheet tetap 7 kolom. Baris disimpan dengan kolom E = `koli masuk − beras keluar`. Bila negatif, itu berarti beras keluar.
- `hitung()`, `simpan()`, `rehitungTotal()`, `editBaris()` memakai nilai E yang sudah netto.
- Data lama dengan E positif tetap terbaca sebagai koli masuk.

## Approaches
1. **Koli negatif (dipilih).** Input keluar disimpan sebagai nilai negatif di kolom E yang sudah ada; ringkasan per tanggal dihitung di aplikasi dari baris E<0. Trade-off: di sheet angka keluar tampil negatif, tetapi tidak ada perubahan script/template.
2. Kolom ke-8 "Beras Keluar". Lebih jelas di sheet, tapi mengubah format, script, kedua mode, dan butuh deploy ulang. Tidak dipilih karena risiko regresi.

## Desain implementasi
- `MainActivity`: field `keluarEdit` (EditText, `InputType.TYPE_CLASS_NUMBER`) ditambahkan di form, `visibility` hanya `VISIBLE` saat `mode == SPHP`. `hitung()` memakai `delta = koli - keluar` untuk total dan kuantum. `simpan()` menulis `delta` ke kolom E dan `delta * pengali` ke F.
- `editBaris()`: dialog edit di mode SPHP memisahkan nilai E lama menjadi `masuk = max(E,0)` dan `keluar = max(-E,0)`; dua input muncul; saat simpan ditulis netto kembali. `rehitungTotal()` tetap menjumlahkan E netto.
- Ringkasan: kartu baru `KELUAR PER TANGGAL` hanya di SPHP, berisi satu baris per tanggal unik: tanggal | total keluar (positif) | total masuk. Di-update dari `refresh()`.
- `gantiMode()` mengisi/menyembunyikan field dan kartu sesuai mode.
- Versi aplikasi naik ke 18.0; rilis GitHub v18.0 dengan APK. Apps Script tidak berubah.

## Yang tersisa untuk builder
- Uji: input koli 10 + keluar 3 → total naik 7; baris sheet E=7; ringkasan tanggal menunjukkan keluar 3; mode Banpang tidak punya input keluar.
- Build, install via OTA, rilis v18.0.
