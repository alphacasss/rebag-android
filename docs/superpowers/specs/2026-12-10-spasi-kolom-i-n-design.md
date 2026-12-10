# Desain: Kolom I dan N jadi spasi di sheet

## Intent
Tabel rekap dan tabel tumpukan saling menempel tanpa jarak. Kolom **I** dan **N** dibuat kosong sebagai spasi pemisah supaya tampilan sheet tidak menumpuk.

## Goals
- Kolom A:H tetap area data (8 kolom, H = Beras Keluar positif).
- Kolom **I kosong**.
- Rekap per tanggal pindah ke **J:M**, 4 kolom: `Tanggal | Koli Masuk | Keluar | Kuantum`. Kolom `Jumlah Tumpukan` (COUNTIF) dihapus karena tumpukan sudah dihitung di tabel tersendiri.
- Kolom **N kosong**.
- Tabel `TOTAL TUMPUKAN HARI INI` pindah ke **O:R** (`Lokasi | Jumlah Tumpukan | Total Koli | Kuantum`).
- Kolom S:T tetap pembantu tersembunyi.
- Tidak ada perubahan APK; hanya Apps Script yang di-deploy ulang.

## Non-goals / anti-goals
- Tidak mengubah skema data A:H, rumus akumulasi, atau aksi `migrasiKeluar`/`baca`.
- Tidak mengubah kuantum SPHP ×5 / Banpang ×10.
- Tidak menghapus tab `REKAPAN SPHP` / `REBAG SPHP`.

## Constraints
- `_tulisRekapTanggal()` harus menghapus I:M lalu menulis J:M; kolom I tidak boleh berisi.
- `_tulisTumpukan()` harus menghapus N:T lalu menulis O:R; kolom N tidak boleh berisi.
- Semua referensi `$N<r>` (lokasi) → `$O<r>`, `$O$2` (tanggal dipilih) → `$P$2`, `=P<r>*pengali` → `=Q<r>*pengali`.
- Tiga salinan script identik kecuali `TOKEN`; regenerate UTF-8-safe.

## Approaches
1. **Geser tabel + hapus satu kolom rekap (dipilih).** I dan N benar-benar kosong. Trade-off: `Jumlah Tumpukan` di rekap hilang, tapi info itu ada di tabel O:R.
2. Geser rekap ke J:N (5 kolom) dan tumpukan ke P:S. N tetap terpakai, jadi tidak memenuhi permintaan.
3. Hapus isi I dan N tanpa menggeser — merusak Tanggal rekap dan Lokasi tumpukan. Ditolak.

## Desain implementasi
- `_tulisRekapTanggal`: clear `getRange(1,9,20,5)` (I:M); width kolom 9 = 30 (spasi), 10–13 = lebar tabel; judul merge J1:M1; header J2:M2 4 label; baris J3:M20 dengan J=tanggal, K=SUMIFS(E,B,J), L=SUMIFS(H,B,J), M=(K−L)×pengali; format angka K:M.
- `_tulisTumpukan`: clear `getRange(1,14,200,7)` (N:T); semua kolom 14–17 → 15–18; validasi lama di O2; label Tanggal O2, pilihan tanggal P2; judul O1:R1; header O3:R3; tabel O4:R…; S:T tetap tersembunyi; formulas disesuaikan.
- `format` dijalankan pada `REBAG SPHP` setelah deploy untuk memindahkan tabel; data A:H tidak berubah.

## Yang tersisa untuk builder
- Mock harness lolos; deploy New Version oleh user.
- `format` sheet utama; verifikasi via CSV: I dan N kosong, rekap J:M berisi 4 nilai, tabel O:R masih ada, ringkasan 104–112 utuh, data A:H utuh (`baca` = 2 baris, H=500).
- Hapus tab uji bila ada.
