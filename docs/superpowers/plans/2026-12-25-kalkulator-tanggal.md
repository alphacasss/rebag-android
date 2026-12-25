# Kalkulator Tanggal Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tambah kartu Kalkulator Tanggal (jumlah tanggal pilihan + tambah koli beberapa tanggal) dan tampilkan kuantum di setiap baris data harian.

**Architecture:** Helper murni di `MainActivity.Companion` (testable JVM), kartu UI di `MainActivity` yang dirender ulang dari `refresh()`, dan pembuatan baris baru memakai format 9 kolom serta jalur `post("tambah")` yang sudah ada.

**Tech Stack:** Kotlin Android (Activity views), org.json, JUnit4.

**Spec:** `docs/superpowers/specs/2026-12-25-kalkulator-tanggal-design.md`

## Global Constraints

- Tanpa perubahan Apps Script; tanpa deploy ulang.
- Pengali kuantum: SPHP ×5, Banpang ×10 (`RebagMode.pengali`).
- Format baris 9 kolom: No, Tanggal, Total, Kuantum total, Koli masuk, Kuantum masuk, Lokasi, Beras keluar, Keterangan.
- Versi rilis `42.0` / `versionCode 42`.
- Test command: `$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot'; .\gradlew.bat testReleaseUnitTest` dari worktree.

## Review Focus

- Koli/tanggal nol atau negatif di kalkulator: harus dilewati, tidak membuat baris atau saldo berubah.
- Tanggal duplikat dalam satu simpan kalkulator: tiap entri jadi baris sendiri dengan saldo berjalan benar.
- Tanggal terpilih yang hilang setelah Tarik Data/hapus baris/ganti mode: tidak boleh membuat crash atau total basi.
- Baris keluar SPHP: kuantum baris harus negatif dan tidak mengubah total kuantum rekap.
- Teks kuantum baris mengikuti mode aktif (SPHP ×5, Banpang ×10) setelah ganti mode.

---

### Task 1: Helper kalkulator dan teks kuantum baris

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt` (companion, sekitar `RekapTanggal` dan `totalSebelumnya` instance)
- Test: `app/src/test/java/id/cctv/rebag/MainActivityTest.kt`

**Interfaces:**
- Produces:
  - `MainActivity.TambahKoli(tanggal: String, koli: Double)`
  - `MainActivity.totalTanggalTerpilih(rekap: List<RekapTanggal>, dipilih: Set<String>): Pair<Double, Double>`
  - `MainActivity.totalTambahanKoli(entri: List<TambahKoli>, mode: String): Pair<Double, Double>`
  - `MainActivity.kuantumBaris(mode: String, koli: Double, keluar: Double): Double`
  - `MainActivity.teksNilaiBaris(mode: String, koli: Double, keluar: Double, total: Double): String`
  - `MainActivity.totalSebelumnya(rows: JSONArray): Double`
  - `MainActivity.tambahBarisKalkulator(rows: JSONArray, mode: String, entri: List<TambahKoli>, lokasi: String, tabPemasukan: String, tabKeluar: String = RebagMode.TAB_KELUAR): JSONArray`

- [ ] **Step 1: Tulis tes gagal** di `MainActivityTest.kt`:

```kotlin
@Test fun totalTanggalTerpilihMenjumlahKoliDanKuantum() {
    val rekap = listOf(
        MainActivity.RekapTanggal("09-12-2026", 15.0, 3.0, 60.0),
        MainActivity.RekapTanggal("10-12-2026", 2.0, 0.0, 10.0)
    )
    val semua = MainActivity.totalTanggalTerpilih(rekap, setOf("09-12-2026", "10-12-2026"))
    assertEquals(14.0, semua.first, 0.0)
    assertEquals(70.0, semua.second, 0.0)
    val satu = MainActivity.totalTanggalTerpilih(rekap, setOf("10-12-2026"))
    assertEquals(2.0, satu.first, 0.0)
    assertEquals(10.0, satu.second, 0.0)
    assertEquals(0.0, MainActivity.totalTanggalTerpilih(rekap, emptySet()).first, 0.0)
}

@Test fun totalTambahanKoliPerMode() {
    val entri = listOf(
        MainActivity.TambahKoli("09-12-2026", 10.0),
        MainActivity.TambahKoli("10-12-2026", 5.0),
        MainActivity.TambahKoli("09-12-2026", 2.0),
        MainActivity.TambahKoli("11-12-2026", 0.0)
    )
    val sphp = MainActivity.totalTambahanKoli(entri, "sphp")
    assertEquals(17.0, sphp.first, 0.0)
    assertEquals(85.0, sphp.second, 0.0)
    val banpang = MainActivity.totalTambahanKoli(entri, "banpang")
    assertEquals(17.0, banpang.first, 0.0)
    assertEquals(170.0, banpang.second, 0.0)
}

@Test fun kuantumBarisPerModeDanKeluar() {
    assertEquals(50.0, MainActivity.kuantumBaris("sphp", 10.0, 0.0), 0.0)
    assertEquals(-15.0, MainActivity.kuantumBaris("sphp", 0.0, 3.0), 0.0)
    assertEquals(20.0, MainActivity.kuantumBaris("banpang", 2.0, 0.0), 0.0)
}

@Test fun teksNilaiBarisMenampilkanKuantum() {
    assertEquals("Koli 10 • Kuantum 50 kg • Total 10",
        MainActivity.teksNilaiBaris("sphp", 10.0, 0.0, 10.0))
    assertEquals("Keluar 3 • Kuantum -15 kg • Total 7",
        MainActivity.teksNilaiBaris("sphp", 0.0, 3.0, 7.0))
    assertEquals("Koli 2 • Kuantum 20 kg • Total 2",
        MainActivity.teksNilaiBaris("banpang", 2.0, 0.0, 2.0))
}

@Test fun tambahBarisKalkulatorSaldoBerjalanDanLewatiNol() {
    val rows = JSONArray().put(JSONArray().put("1").put("08-12-2026")
        .put("10").put("50").put("10").put("50").put("A01.1.1").put("0").put(""))
    val entri = listOf(
        MainActivity.TambahKoli("09-12-2026", 10.0),
        MainActivity.TambahKoli("09-12-2026", 0.0),
        MainActivity.TambahKoli("10-12-2026", 5.0)
    )
    val baru = MainActivity.tambahBarisKalkulator(
        rows, "sphp", entri, "B02.1.1", "REBAG SPHP", "PENGELUARAN")
    assertEquals(2, baru.length())
    assertEquals(3, rows.length())
    val b1 = baru.getJSONArray(0)
    assertEquals("2", b1.getString(0))
    assertEquals("09-12-2026", b1.getString(1))
    assertEquals("20", b1.getString(2))
    assertEquals("100", b1.getString(3))
    assertEquals("10", b1.getString(4))
    assertEquals("50", b1.getString(5))
    assertEquals("B02.1.1", b1.getString(6))
    assertEquals("0", b1.getString(7))
    val b2 = baru.getJSONArray(1)
    assertEquals("3", b2.getString(0))
    assertEquals("10-12-2026", b2.getString(1))
    assertEquals("25", b2.getString(2))
    assertEquals("125", b2.getString(3))
    assertEquals("5", b2.getString(4))
    assertEquals("25", b2.getString(5))
}
```

- [ ] **Step 2: Jalankan tes — harus gagal** (unresolved symbols).

- [ ] **Step 3: Implementasi di `MainActivity.Companion`**:
  - `data class TambahKoli(val tanggal: String, val koli: Double)` dekat `RekapTanggal`.
  - Fungsi-fungsi di atas; `totalTanggalTerpilih` jumlah `r.masuk - r.keluar` dan `r.kuantum` untuk tanggal di `dipilih`; `totalTambahanKoli` jumlah `koli > 0` lalu kuantum `× RebagMode.pengali(mode)`; `kuantumBaris` = `-keluar×pengali` bila SPHP dan `keluar > 0`, selain itu `koli×pengali`; `teksNilaiBaris` seperti tes; `totalSebelumnya(rows)` = kolom 2 baris terakhir atau 0.0; `tambahBarisKalkulator` lewati entri `koli <= 0 || tanggal.isBlank()`, saldo mulai `totalSebelumnya(rows)`, `noAwal = noBerikutnya(rows, mode, tabPemasukan, false, tabKeluar)`, tiap baris pakai format 9 kolom seperti `simpanJenisLanjut`, tambahkan ke `rows` dan `hasil`.
  - Ganti isi `private fun totalSebelumnya()` menjadi `totalSebelumnya(rows)`.

- [ ] **Step 4: Jalankan tes — harus lulus**, lalu commit:
  `git add app/src/main/java/id/cctv/rebag/MainActivity.kt app/src/test/java/id/cctv/rebag/MainActivityTest.kt && git commit -m "feat: helper kalkulator tanggal dan kuantum baris"`

---

### Task 2: Kuantum di baris data harian

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt` (`barisView`)
- Test: `app/src/test/java/id/cctv/rebag/ScriptContractTest.kt`

- [ ] **Step 1: Tambah tes kontrak**:

```kotlin
@Test
fun barisHarianMenampilkanKuantum() {
    val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
    assertTrue("barisView belum memakai teksNilaiBaris",
        m.contains("teksNilaiBaris(mode, masuk, keluar, angka(b.optString(2)))"))
}
```

- [ ] **Step 2: Jalankan — gagal.** Ganti isi `keteranganNilai` di `barisView` agar `text = teksNilaiBaris(mode, masuk, keluar, angka(b.optString(2)))`.
- [ ] **Step 3: Jalankan `ScriptContractTest` — lulus**, commit `feat: tampilkan kuantum di setiap baris data`.

---

### Task 3: Kartu Kalkulator Tanggal dan simpan

**Files:**
- Modify: `app/src/main/java/id/cctv/rebag/MainActivity.kt`
- Test: `app/src/test/java/id/cctv/rebag/ScriptContractTest.kt`

**Interfaces:**
- Consumes Task 1 helpers dan `rekapPerTanggal`, `post("tambah")`, `post("cekbaru")`, `tabPemasukanAktif`, `tabKeluarAktif`, `lokasiSpinner`.

- [ ] **Step 1: Tes kontrak gagal**:

```kotlin
@Test
fun kartuKalkulatorTanggalAda() {
    val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
    assertTrue(m.contains("Ui.title(this, \"KALKULATOR TANGGAL\")"))
    assertTrue(m.contains("\"Pilih tanggal (ketuk untuk memilih)\""))
    assertTrue(m.contains("\"Tambah koli per tanggal\""))
    assertTrue(m.contains("\"Simpan Koli\""))
    assertTrue(m.contains("private fun renderKalkulator()"))
    assertTrue(m.contains("private fun simpanKalkulatorLanjut()"))
    assertTrue(m.contains("tambahBarisKalkulator("))
    assertTrue(m.contains("totalTanggalTerpilih("))
    assertTrue(m.contains("totalTambahanKoli("))
}
```

- [ ] **Step 2: Implementasi**:
  - Field: `lateinit var kalkulatorPilihLayout: LinearLayout`, `lateinit var kalkulatorTotalText: TextView`, `lateinit var kalkulatorEntriLayout: LinearLayout`, `lateinit var kalkulatorTotalTambahanText: TextView`, `val kalkulatorDipilih = linkedSetOf<String>()`, `val kalkulatorEntri = ArrayList<TambahKoli>()`.
  - Di `onCreate` setelah `root.addView(form)`: kartu `Ui.card(this)` judul `"KALKULATOR TANGGAL"`:
    - `Ui.section(this, "Pilih tanggal (ketuk untuk memilih)")` + `kalkulatorPilihLayout` + `kalkulatorTotalText`.
    - `Ui.section(this, "Tambah koli per tanggal")` + `kalkulatorEntriLayout` + `kalkulatorTotalTambahanText` + tombol `Ui.button(this, "+ Tambah Tanggal", false) { ... }` (entri baru `TambahKoli(hariIni(), 0.0)` lalu `renderKalkulatorEntri()`), tombol primary `"Simpan Koli"` → `simpanKalkulator()`, hint lokasi mengikuti pilihan Input Harian.
  - `renderKalkulator()`: panggil dari akhir `refresh()` dengan guard `::kalkulatorPilihLayout.isInitialized`; ambil `rekap = rekapPerTanggal(rows, mode)`; buang tanggal terpilih yang tidak ada di rekap; isi `kalkulatorPilihLayout` dengan satu tombol per tanggal berteks detail (`"$tanggal → ${rapih(netto)} koli • ${rapih(kuantum)} kg"`; SPHP dengan keluar > 0 tambah `" (masuk X, keluar Y)"`; beri tanda centang saat terpilih dan warna `Ui.ACCENT`/`Ui.SURFACE`); klik toggle `kalkulatorDipilih` lalu `renderKalkulator()`; update `kalkulatorTotalText` dari `totalTanggalTerpilih` (`"TOTAL TERPILIH: X koli • Y kg"` atau `"Belum ada tanggal dipilih."`); panggil `renderKalkulatorEntri()`.
  - `renderKalkulatorEntri()`: bangun ulang `kalkulatorEntriLayout`; tiap entri: baris tombol tanggal (DatePickerDialog) + chip `"Hapus"`; baris input koli angka + label kuantum live (`"Kuantum: X kg"`); TextWatcher memperbarui `kalkulatorEntri[index]` dan total tambahan (jangan re-render). Koli 0 tampil kosong. Update `kalkulatorTotalTambahanText` = `"TOTAL TAMBAHAN: X koli • Y kg"` dari `totalTambahanKoli`.
  - `simpanKalkulator()`: bila tidak ada entri `koli > 0`, status `"Isi koli lebih dari 0 untuk minimal satu tanggal."`; standalone → `simpanKalkulatorLanjut()`; selain itu `post("cekbaru", JSONArray())` dengan dialog konflik sama seperti `simpanJenis`, lalu `simpanKalkulatorLanjut()`.
  - `simpanKalkulatorLanjut()`: `baru = tambahBarisKalkulator(rows, mode, kalkulatorEntri.toList(), lokasiSpinner.selectedItem.toString(), tabPemasukanAktif(), tabKeluarAktif())`; bila kosong set status dan return; `kalkulatorEntri.clear()`; simpan `rowsKeyAktif()`; `refresh()`, `hitung()`, `perbaruiBaseline()`; `post("tambah", baru)` dengan status `"Terkirim ${resp.optInt("count")} baris ke sheet."` atau `pesanGagal`.

- [ ] **Step 3: Jalankan `testReleaseUnitTest` — lulus**, commit `feat: kartu kalkulator tanggal`.

---

### Task 4: Versi 42.0 dan verifikasi penuh

**Files:**
- Modify: `app/build.gradle.kts`, `PANDUAN.txt`

- [ ] **Step 1:** `versionCode = 42`, `versionName = "42.0"`; `PANDUAN.txt`: `Versi sekarang: 42.0 (versionCode 42). Setiap rilis GitHub menaikkan versi.`
- [ ] **Step 2:** Jalankan `$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot'; .\gradlew.bat clean testReleaseUnitTest assembleDebug assembleRelease` — harus BUILD SUCCESSFUL.
- [ ] **Step 3:** Commit `chore: rilis v42.0 kalkulator tanggal`, push branch `pengeluaran-per-sheet`, buat release GitHub `v42.0` dengan `RebagHarian-v42.0.apk`.
