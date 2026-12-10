# Desain: Template sheet REBAG SPHP menampilkan kolom Keluar

## Intent
Tabel rekap per tanggal di sheet REBAG SPHP harus memperlihatkan beras keluar sebagai angka positif tersendiri, supaya pengguna sheet tidak perlu menebak dari angka negatif di kolom E.

## Goals
- Rekap per tanggal berubah dari 4 kolom (I:L) menjadi 5 kolom (I:M).
- Kolom baru `Keluar` menampilkan jumlah beras keluar per tanggal sebagai angka **positif**.
- Kolom `Total Koli` diganti `Koli Masuk` (hanya E positif), sehingga `Masuk − Keluar` jelas.
- Catatan template diperbarui: data sampai baris **100**, bukan 34.
- Konstanta OTA di script diperbarui ke **v21.0**.

## Non-goals / anti-goals
- Tidak menambah kolom ke-8 pada area data A:G; format 7 kolom tetap.
- Tidak mengubah cara aplikasi menulis baris (E positif = rebag, E negatif = keluar).
- Tidak menggeser tabel `TOTAL TUMPUKAN HARI INI` yang mulai di kolom N.

## Constraints
- Kolom M (13) saat ini kosong; tabel Tumpukan memakai N:Q (14–17), S:T (19–20, disembunyikan). R (18) juga kosong.
- `_tulisRekapTanggal()` menghapus H:L dan menulis I:L; `_tulisTumpukan()` menghapus M:T. Keduanya harus disesuaikan agar tidak saling menimpa.
- Perubahan hanya di Apps Script; tidak ada perubahan APK. User harus deploy **New Version** agar Web App memakai script baru.

## Approaches
1. **Perluas rekap ke I:M (dipilih).** Tumpukan tetap di N:T, hanya rentang clear yang dikoreksi. Risiko rendah, perubahan lokal pada dua fungsi.
2. Geser tabel Tumpukan ke O:R untuk memberi ruang 6 kolom rekap (Tanggal, Jumlah, Masuk, Keluar, Sisa, Kuantum). Lebih lengkap tapi banyak referensi kolom yang berubah → risiko regresi lebih besar. Tidak dipilih.
3. Edit manual di sheet saja — tab baru dari `buat` tetap memakai template lama. Tidak dipilih.

## Desain implementasi (approach 1)
- `HEADER` kolom E diubah menjadi `Koli Masuk / Keluar (-)` (hyphen ASCII sengaja dipakai supaya aman saat regenerate file dengan UTF-8); catatan baris 3 menjadi `Baris 4 = judul kolom. Baris 5 s/d 100 = kotak data.`
- `_tulisRekapTanggal()`: clear `H:M` (col 8, 6 kolom), width kolom 9–13, judul merge 5 kolom, header 5 nilai: `Tanggal | Jumlah Tumpukan | Koli Masuk | Keluar | Kuantum`.
- Rumus per baris `r`:
  - J: `=COUNTIF($B$5:$B$akhir,$I<r>)`
  - K (masuk): `=SUMIFS($E$5:$E$akhir,$B$5:$B$akhir,$I<r>,$E$5:$E$akhir,">0")`
  - L (keluar): `=ABS(SUMIFS($E$5:$E$akhir,$B$5:$B$akhir,$I<r>,$E$5:$E$akhir,"<0"))`
  - M (kuantum sisa): `=(K<r>-L<r>)*pengali`
  - Format angka K:M `#,##0`.
- `_tulisTumpukan()`: clear berubah dari `M:T` (1,13,200,8) menjadi `N:T` (1,14,200,7). Seluruh referensi N:T lainnya tidak berubah.
- `APP_VERSION`, `APK_URL`, `CATATAN_UPDATE` → v21.0.
- Salinan: `TanpaToken.gs` (dengan `TOKEN = '***'`), `TanpaToken-LENGKAP.gs` (token asli), dan `docs/apps-script/TanpaToken.gs` di repo.

## Yang tersisa untuk builder
- Uji mock (`mock-debug.js`) lolos, lalu deploy ulang oleh user.
- Uji di tab sementara: input rebag 10 + keluar 3 tanggal sama → rekap menunjukkan `Koli Masuk 10`, `Keluar 3`, `Kuantum 35`; hapus tab uji.
- Jalankan `format` pada tab `REBAG SPHP` agar template baru terpakai; verifikasi data lama utuh dan ringkasan bawah tetap di baris 104–110.
