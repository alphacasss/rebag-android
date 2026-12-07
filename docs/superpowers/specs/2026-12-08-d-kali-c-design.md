# Desain: Kuantum kolom D = C × 10

Tanggal: 2026-12-08
Status: menunggu persetujuan

## Maksud

Kolom **D (Kuantum)** di sheet REBAG HARIAN harus kembali menjadi **kolom C (Total Hasil Rebag) × 10**. Kolom **F (Kuantum)** tetap **koli × 10**.

## Perubahan

- Aplikasi (`MainActivity`): `simpan`, `editBaris`, `rehitungTotal` menulis field ke-3 = `total × 10` (bukan koli × 10).
- Apps Script (`TanpaToken.gs`): `tambah` → `x[3] = saldo * 10`; `edit` → kolom ke-3 `saldoEdit * 10`.
- Data lama: D dikoreksi jadi C × 10 lewat aksi `rapikanD` (one-time).
- Rumus A2 "Total Kuantum" → `INDEX(D5:D<akhir>,COUNTA(...))` (D terakhir).
- Ringkasan baris 42 `=C41*10` sudah sesuai, tidak diubah.
- Salinan `docs/apps-script/TanpaToken.gs` ikut disamakan.

## Non-goal

- Kolom F tidak diubah.
- Data B/C/E/G tidak diubah.
- Tidak ada APK/versi baru (perubahan hanya Android + script? lihat catatan).

Catatan: karena kode Android ikut berubah, versi tetap mengikuti aturan "setiap rilis GitHub naik versi" → v15.0 dengan APK baru.

## Verifikasi

- `node test-tanggal.node.js` lulus.
- `gradlew testDebugUnitTest assembleRelease`.
- Setelah deploy + `action: format` + `rapikanD`: D = C × 10, F = E × 10 untuk semua baris.
