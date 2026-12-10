# Beras Keluar SPHP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Mode SPHP mendapat input beras keluar per hari; akumulasi dikurangi keluar dan ringkasan keluar per tanggal tampil di aplikasi.

**Architecture:** Nilai kolom E menjadi netto (`masuk − keluar`). Nilai negatif ditafsirkan sebagai beras keluar. Helper murni di `RebagMode` memisahkan nilai netto menjadi masuk/keluar untuk edit dan ringkasan. Apps Script tidak berubah.

**Tech Stack:** Kotlin, JUnit 4, Android UI programmatis, Gradle, GitHub Releases.

**Spec:** `docs/superpowers/specs/2026-12-11-beras-keluar-sphp-design.md`

## Global Constraints

- Hanya mode SPHP yang punya input dan kartu keluar.
- Format sheet tetap 7 kolom; Apps Script tidak diubah dan tidak perlu deploy.
- Kuantum: SPHP ×5, Banpang ×10.
- Versi aplikasi naik ke 18.0.

## Review Focus

- Pisahan nilai negatif menjadi keluar positif → `RebagModeTest.masukKeluarDariNilaiNegatif`.
- Nilai positif tetap masuk → `RebagModeTest.masukKeluarDariNilaiPositif`.
- Mode Banpang tidak menampilkan input keluar → verifikasi Task 2.
- Akumulasi berkurang saat keluar diisi → uji Task 4 di HP/live.
- Ringkasan per tanggal hanya muncul di SPHP → verifikasi Task 4.

---

### Task 1: Helper masuk/keluar

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/RebagMode.kt`
- Test: `app/src/test/java/id/cctv/rebag/RebagModeTest.kt`

**Interfaces:**
- Produces: `fun masukKeluar(nilai: Double): Pair<Double, Double>` → `(masuk, keluar)`.

- [ ] **Step 1: Tulis test gagal**:

```kotlin
@Test fun masukKeluarDariNilaiNegatif() {
    assertEquals(0.0 to 3.0, RebagMode.masukKeluar(-3.0))
}

@Test fun masukKeluarDariNilaiPositif() {
    assertEquals(7.0 to 0.0, RebagMode.masukKeluar(7.0))
    assertEquals(0.0 to 0.0, RebagMode.masukKeluar(0.0))
}
```

- [ ] **Step 2: Jalankan** `.\gradlew.bat :app:testDebugUnitTest --tests "id.cctv.rebag.RebagModeTest"`
  Expected: FAIL, `masukKeluar` belum ada.

- [ ] **Step 3: Implementasi** — `if (nilai >= 0) nilai to 0.0 else 0.0 to -nilai`.

- [ ] **Step 4: Jalankan ulang** Step 2. Expected: PASS.

- [ ] **Step 5: Commit** — `git commit -m "feat: split net value into masuk and keluar"`

### Task 2: Input beras keluar di mode SPHP

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt`

**Interfaces:**
- Consumes: `RebagMode.masukKeluar`, `RebagMode.pengali`.

- [ ] **Step 1: Tambah field** `lateinit var keluarEdit: EditText` dan `lateinit var keluarCard: LinearLayout` (atau baris form). Buat input "BERAS KELUAR PER HARI" di form setelah "JUMLAH KOLI PER HARI", memakai `Ui.input(this)` dengan `inputType = TYPE_CLASS_NUMBER` dan hint `0`.

- [ ] **Step 2: Visibilitas** — di `onCreate` setelah field dibuat dan di `updateModeUi()`, set `keluarEdit.visibility` / `keluarCard.visibility` = `VISIBLE` hanya bila `mode == RebagMode.SPHP`, else `GONE`. Tambah `TextWatcher` pada `keluarEdit` yang memanggil `hitung()`.

- [ ] **Step 3: Hitung & simpan** — di `hitung()`, `val keluar = angka(keluarEdit.text.toString())`, `val delta = koli - keluar`; total = `totalSebelumnya() + delta`; kuantum total = `total * pengali`; kuantum hari ini = `delta * pengali`. Di `simpan()`, baris kolom E = `rapih(delta)` dan F = `rapih(delta * pengali)`. Kosongkan `keluarEdit` setelah simpan.

- [ ] **Step 4: Edit baris** — di `editBaris()` mode SPHP, pecah E lama dengan `RebagMode.masukKeluar`, tampilkan dua input (masuk/keluar); saat simpan tulis netto `masuk − keluar` ke E. Mode Banpang tetap satu input koli.

- [ ] **Step 5: Verifikasi** `.\gradlew.bat test assembleDebug`. Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit** — `git commit -m "feat: beras keluar input in SPHP mode"`

### Task 3: Ringkasan keluar per tanggal

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt`

**Interfaces:**
- Consumes: `rows`, `RebagMode.masukKeluar`.

- [ ] **Step 1: Kartu ringkasan** — tambah kartu `KELUAR PER TANGGAL` setelah kartu `DATA TERSIMPAN`, berisi `LinearLayout` `keluarRingkasLayout`. Sembunyikan saat mode Banpang.

- [ ] **Step 2: Isi ringkasan** — dari `rows`, kelompokkan menurut `normalisasiTanggal(b[1])`; untuk tiap tanggal, jumlahkan `keluar` dari `RebagMode.masukKeluar(angka(b[4])).second` dan `masuk` dari `.first`. Tampilkan satu baris per tanggal: `tanggal | keluar | masuk`. Panggil dari `refresh()`.

- [ ] **Step 3: Verifikasi** `.\gradlew.bat test assembleDebug`. Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit** — `git commit -m "feat: per-date keluar summary in SPHP"`

### Task 4: Rilis v18.0

**Files:**
- Modify: `app/build.gradle.kts`, `PANDUAN.txt`

- [ ] **Step 1: Bump versi** `versionCode=18`, `versionName="18.0"`, PANDUAN mengikuti. Apps Script tidak berubah.

- [ ] **Step 2: Build** `.\gradlew.bat clean test assembleRelease`. Expected: BUILD SUCCESSFUL, `RebagHarian-v18.0.apk`.

- [ ] **Step 3: Rilis GitHub** buat Release v18.0 + upload APK binary.

- [ ] **Step 4: Uji HP** — mode SPHP: koli 10 + keluar 3 → total naik 7; dua baris tanggal sama (E=10 dan E=−3); ringkasan tanggal keluar 3 dan masuk 10; Banpang tidak ada input keluar.

## Post-review correction (v19.0)

Reviewer found the one-row netto encoding dropped `keluar` whenever `koli` was filled too, so the acceptance case above could not pass. Ruling: **one transaction per row**. `MainActivity.deltasSimpan()` returns `[koli, -keluar]` in SPHP; `simpan()` writes one sheet row per delta; `editBaris()` shows only the input matching the row's sign. Regression tests added: `simpanSphpMemisahKoliDanKeluarJadiDuaBaris`, `simpanBanpangTidakMembuatBarisKeluar`, `acceptanceKoliSepuluhKeluarTiga`. Fixed in v19.0 because OTA reads only the first numeric segment of the tag (v18.0.1 would still read as 18). Apps Script unchanged.
