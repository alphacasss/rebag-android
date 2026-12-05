# Desain: Kolom Kuantum = koli × 10

Tanggal: 2026-12-05
Status: menunggu persetujuan

## Maksud

Di sheet "REBAG HARIAN", kolom **D (Kuantum)** dan **F (Kuantum)** harus berisi
`Jumlah Koli per Hari (E) × 10`. Saat ini D berisi total akumulatif × 10, F sudah
berisi koli × 10. Semua baris lama juga dikoreksi.

## Cakupan

- **Aplikasi** (`MainActivity.kt`): `simpan()`, `editBaris()`, `rehitungTotal()`
  menulis field ke-3 (D) sebagai `koli × 10` (field ke-5/F sudah benar).
- **Apps Script** (`TanpaToken.gs`): `tambah` dan `edit` menghitung kolom D dari
  `x[4] × 10`. Tambah aksi one-time `rapikanKuantum` yang menulis ulang D = E × 10
  untuk semua baris data (5 sampai sebelum ringkasan).
- **Data lama**: dikoreksi lewat aksi `rapikanKuantum` setelah script di-deploy.
- **Versi**: naik ke **14.0** (`versionCode 14`), Release GitHub v14.0.
  Script perlu di-deploy ulang karena logika berubah — ini pengecualian dari
  aturan "APK naik versi tanpa deploy script".

## Non-goal

- Kartu ringkasan aplikasi dan baris "Kuantum total rebag" di form tidak diubah.
- Rumus ringkasan di sheet (baris 38–44) tidak diubah.
- Kolom A/B/C/E/G dan F tidak diubah nilainya (F sudah koli × 10).

## Pendekatan

Satu-satunya cara yang konsisten: ubah perhitungan di **dua lapisan** (aplikasi
dan script) karena script menghitung ulang total saat `tambah`/`edit`, lalu
koreksi data lama sekali lewat aksi one-time. Alternatif "controller hanya
mengubah tampilan sheet" ditolak karena nilai yang tersimpan tetap salah.

## Verifikasi

- Node test `test-tanggal.node.js` tetap lulus.
- `gradlew testDebugUnitTest assembleRelease`.
- Setelah `rapikanKuantum`: `baca` menunjukkan D = E × 10 untuk semua baris.
- Baris baru dari aplikasi menghasilkan D = F = E × 10.
