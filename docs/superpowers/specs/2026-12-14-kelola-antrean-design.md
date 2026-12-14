# Desain: Kelola antrean operasi belum terkirim

## Maksud
Antrean operasi gagal selama ini hanya berupa angka + tombol Retry. Pengguna
perlu melihat isinya dan membuang item basi yang tidak bisa dikirim.

## Tujuan
- Kartu `BELUM TERKIRIM` menampilkan satu baris per operasi: aksi, tanggal, jumlah baris.
- Tombol `Kirim Ulang` mengirim semua item (memakai `retryAntrean()` yang ada).
- Tombol `Hapus Antrean` menghapus seluruh antrean mode aktif setelah konfirmasi.
- Kartu hilang bila antrean kosong.

## Non-tujuan
- Mengubah Apps Script, sheet, atau format data.
- Menghapus data lokal — hanya antrean pengirimannya.
- Mengedit satu per satu item antrean.

## Kendala
- Antrean disimpan per mode di prefs `pending_<mode>`.
- `perbaruiIndikatorAntrean()` sudah dipanggil dari `onCreate`, `refresh`,
  `post`, Retry, dan Worker tidak langsung — cukup untuk memperbarui kartu.
- Tanpa infra UI test, perilaku dijaga tes helper murni + tes kontrak sumber.

## Pendekatan
1. **Kartu daftar di MainActivity** (dipilih): memakai layout programatis yang sudah ada, tanpa dependency.
2. Dialog terpisah: lebih rumit dan menutupi daftar utama.
3. Hanya tombol hapus tanpa daftar: tidak menjawab kebutuhan melihat isi antrean. Ditolak.

## Desain terpilih
- Helper murni: `data class AntreanRingkas(tanggal, aksi, jumlah)`,
  `fun ringkasAntrean(JSONArray): List<AntreanRingkas>`,
  `fun hapusSemuaAntrean(JSONArray): JSONArray`.
- Kartu baru setelah status card dengan `TextView` judul, `LinearLayout` daftar,
  dan tombol `Kirim Ulang` + `Hapus Antrean`.
- `perbaruiIndikatorAntrean()` mengisi daftar dan mengatur visibility.
- `Hapus Antrean` memakai `AlertDialog` konfirmasi, lalu
  `simpanAntreanMode(mode, JSONArray())` + perbarui indikator.

## Urutan kerja
1. Tes helper (RED) lalu implementasi.
2. Tambah kartu + tombol + tes kontrak.
3. Tes + build, self-review, push + rilis.

## Estimasi
Sekitar 45 menit.
