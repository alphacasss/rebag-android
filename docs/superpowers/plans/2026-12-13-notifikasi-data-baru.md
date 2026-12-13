# Notifikasi Data Baru Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Memberi notifikasi status bar saat sheet menerima baris baru, sehingga pengguna tinggal menekan Tarik Data.

**Architecture:** Apps Script menyediakan aksi baca-saja `cekbaru` yang mengembalikan jumlah baris. Worker WorkManager tiap 15 menit membandingkan jumlah itu dengan baseline di prefs; jika bertambah, NotificationCompat menampilkan notifikasi yang membuka MainActivity. Baseline diperbarui setelah sinkron atau simpan agar tidak spam.

**Tech Stack:** Kotlin, Apps Script, WorkManager 2.9.1, NotificationCompat (androidx.core 1.13.1), JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-13-notifikasi-data-baru-design.md`

## Global Constraints

- Apps Script dua salinan harus identik: `docs/apps-script/TanpaToken.gs` dan `C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs`.
- Aksi `cekbaru` **read-only**, tidak boleh menulis/membuat tab.
- Interval WorkManager = 15 menit, constraint `NetworkType.CONNECTED`.
- Izin `POST_NOTIFICATIONS` diminta sekali saat aplikasi pertama dibuka (Android 13+).
- Teks notifikasi persis: `Ada data baru — tekan Tarik Data`.
- Tidak mengubah format sheet, saldo, atau alur simpan.

## Review Focus

- First run: baseline belum ada → simpan baseline tanpa notifikasi → `adaDataBaru` tidak dipanggil atau diuji dengan baseline awal di Task 2.
- Notifikasi berulang: setelah notifikasi, baseline harus diperbarui → tes kontrak Worker di Task 3 memeriksa `putInt(notifMasukKey` setelah `tampilkanNotifikasi`.
- Data dari perangkat sendiri: baseline diperbarui setelah simpan/edit/hapus/Tarik Data → Task 4 memanggil `simpanBaseline` di semua jalur itu.
- Izin ditolak: Worker tetap jalan tanpa notifikasi → Task 3 mengecek `checkSelfPermission` sebelum `nm.notify`.
- Mode Banpang: tidak ada tab pengeluaran → `cekbaru` mengembalikan `keluar: 0` dan Worker memakai kunci baseline per mode → tes `adaDataBaru` untuk mode Banpang di Task 2.

---

### Task 1: Aksi `cekbaru` di Apps Script

**Files:**
- Modify: kedua `TanpaToken.gs`
- Modify: `app/src/test/java/id/cctv/rebag/ScriptContractTest.kt`

**Interfaces:**
- Consumes: `_cariRingkasan(sh)`, `BARIS_DATA_AWAL`, `JUMLAH_KOLOM`, `NAMA_TAB_KELUAR`.
- Produces: `aksi === 'cekbaru'` → `{ok:true, action:'cekbaru', masuk:Int, keluar:Int}`.

- [ ] **Step 1: Tulis tes kontrak yang gagal**

Tambah tes yang mengecek kedua file memuat `aksi === 'cekbaru'`, `masuk: masukCek`, `keluar: keluarCek`.

- [ ] **Step 2: Jalankan tes, pastikan FAIL**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.ScriptContractTest`

- [ ] **Step 3: Implementasi cabang read-only di kedua skrip**

Sebelum `var sh = ...` di `doPost`, tangani `cekbaru`: buka sheet `body.sheet || NAMA_TAB`, hitung baris berisi dari `BARIS_DATA_AWAL` sampai sebelum `RINGKASAN` (9 kolom); buka `NAMA_TAB_KELUAR` bila ada, hitung 5 kolom; kembalikan angka. Masukkan `cekbaru` ke allowlist `doPost`. Tidak ada `setValues`/`insertSheet`.

- [ ] **Step 4: Samakan file, jalankan tes → PASS**

Run: `git diff --no-index --stat docs\apps-script\TanpaToken.gs C:\Users\zoldy\Documents\rebag-simple\google\TanpaToken.gs` (harus identik), lalu tes kontrak.

- [ ] **Step 5: Commit**

`git commit -m "feat: add read-only cekbaru action"`

---

### Task 2: Helper murni perbandingan jumlah

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/RebagMode.kt` (kunci prefs baseline)
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt` (companion)
- Modify: `app/src/test/java/id/cctv/rebag/MainActivityTest.kt`

**Interfaces:**
- Consumes: tidak ada.
- Produces:
  - `RebagMode.notifMasukKey(mode): String`, `RebagMode.notifKeluarKey(mode): String`
  - `MainActivity.adaDataBaru(masukLokal: Int, keluarLokal: Int, masukSheet: Int, keluarSheet: Int): Boolean`
  - `MainActivity.simpanBaseline(context: Context, mode: String, masuk: Int, keluar: Int): Unit`

- [ ] **Step 1: Tulis tes yang gagal**

```
@Test fun adaDataBaruMendeteksiPenambahan() {
  assertFalse(MainActivity.adaDataBaru(4, 24, 4, 24))
  assertTrue(MainActivity.adaDataBaru(4, 24, 5, 24))
  assertTrue(MainActivity.adaDataBaru(4, 24, 4, 25))
  assertFalse(MainActivity.adaDataBaru(28, 0, 28, 0))
}
@Test fun kunciNotifPerMode() {
  assertEquals("notif_masuk_sphp", RebagMode.notifMasukKey("sphp"))
  assertEquals("notif_keluar_banpang", RebagMode.notifKeluarKey("banpang"))
}
```

- [ ] **Step 2: Jalankan tes, pastikan FAIL**

Run: `gradlew testDebugUnitTest --tests id.cctv.rebag.MainActivityTest`

- [ ] **Step 3: Implementasi**

Tambah dua fungsi key di `RebagMode` (`"notif_masuk_${key(mode)}"` / `"notif_keluar_${key(mode)}"`), helper `adaDataBaru` di companion, dan `simpanBaseline` yang menulis `putInt` ke `getSharedPreferences("rebag", MODE_PRIVATE)`.

- [ ] **Step 4: Jalankan tes → PASS**

- [ ] **Step 5: Commit**

---

### Task 3: Worker + notifikasi status bar

**Files:**
- Create: `app/src/main/java/id/cctv/rebag/DataBaruWorker.kt`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/test/java/id/cctv/rebag/ScriptContractTest.kt` (kontrak konstanta Worker)

**Interfaces:**
- Consumes: `MainActivity.urlWebApp(String?)`, `MainActivity.adaDataBaru`, `MainActivity.simpanBaseline`, `RebagMode.notif*Key`.
- Produces: `DataBaruWorker.jadwalkan(context: Context)`, class `DataBaruWorker`.

- [ ] **Step 1: Tulis tes kontrak yang gagal**

Tambah assert skrip mengandung `'cekbaru'` (sudah dari Task 1) dan file Worker mengandung `CHANNEL_ID = "data_baru"` serta teks `Ada data baru — tekan Tarik Data`. Gunakan `File(root, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt")` pada `ScriptContractTest`.

- [ ] **Step 2: Jalankan tes, pastikan FAIL**

- [ ] **Step 3: Implementasi Worker & konfigurasi**

Tambah dependency `androidx.work:work-runtime-ktx:2.9.1`, izin `POST_NOTIFICATIONS`, dan `DataBaruWorker`:
  - `companion object { const val CHANNEL_ID = "data_baru"; fun jadwalkan(context: Context) }`
  - `PeriodicWorkRequestBuilder<DataBaruWorker>(15, MINUTES).setConstraints(Constraints.Builder().setRequiredNetworkType(CONNECTED).build()).build()`, enqueue `ExistingPeriodicWorkPolicy.KEEP` dengan nama `cek_data_baru`.
  - `doWork()`: baca prefs `url`, `sheet_<mode>`, `sid_<mode>`; POST JSON `{token, action:"cekbaru", sheet, spreadsheetId, rows:[]}`; baca baseline; jika `adaDataBaru` true dan `checkSelfPermission(POST_NOTIFICATIONS) == GRANTED`, buat channel `data_baru` (IMPORTANCE_DEFAULT), `NotificationCompat.Builder(context, CHANNEL_ID)` dengan `setContentIntent(PendingIntent.getActivity(... MainActivity))`, `setAutoCancel(true)`, `setContentTitle("Rebag Harian")`, `setContentText("Ada data baru — tekan Tarik Data")`; `NotificationManagerCompat.notify(1, build)`. Terakhir `simpanBaseline` ke angka sheet, kembalikan `Result.success()`; pada exception `Result.retry()`.

- [ ] **Step 4: Jalankan tes → PASS & build**

Run: `gradlew testDebugUnitTest assembleDebug`

- [ ] **Step 5: Commit**

---

### Task 4: Integrasi MainActivity & baseline

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt`

**Interfaces:**
- Consumes: `DataBaruWorker.jadwalkan(context)`, `MainActivity.simpanBaseline`, aksi `cekbaru`.
- Produces: notifikasi aktif setelah izin diberikan; baseline selalu segar setelah mutasi data.

- [ ] **Step 1: Minta izin & jadwalkan Worker di `onCreate`**

Jika `Build.VERSION.SDK_INT >= 33` dan `checkSelfPermission(POST_NOTIFICATIONS) != GRANTED`, panggil `requestPermissions(arrayOf(POST_NOTIFICATIONS), 771)`. Panggil `DataBaruWorker.jadwalkan(this)` di akhir `onCreate`.

- [ ] **Step 2: Perbarui baseline setelah `terapkanBacaan` (Tarik Data)**

Hitung jumlah lokal masuk/keluar dari `rows` (`tabUntukBaris`), lalu `simpanBaseline(this, mode, masuk, keluar)`.

- [ ] **Step 3: Perbarui baseline setelah simpan/edit/hapus/clear**

Panggil helper baseline yang sama di akhir callback sukses `simpanJenis`, `editBaris`, `konfirmasiHapus`, `hapusSemua`.

- [ ] **Step 4: Verifikasi & commit**

Run: `gradlew testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL.
Commit: `git commit -m "feat: schedule new-data notification and keep baseline fresh"`

---

### Task 5: Rilis & serah terima

- [ ] Bump `versionCode`/`versionName`, update `PANDUAN.txt`.
- [ ] `gradlew testDebugUnitTest assembleRelease`; pastikan APK ditandatangani private keystore.
- [ ] Push commit ke `origin/main`; buat GitHub Release dan upload APK sebagai binary mentah.
- [ ] Serahkan catatan: **deploy ulang Apps Script** dulu agar `cekbaru` aktif, lalu pasang APK baru dan beri izin notifikasi saat diminta.
