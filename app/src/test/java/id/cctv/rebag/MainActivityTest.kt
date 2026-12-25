package id.cctv.rebag

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val AKSES = "Minta akses admin: share sheet ke email pemilik script."

class MainActivityTest {
    @Test fun pesanAksesDariTeks() {
        assertEquals(AKSES, MainActivity.pesanGagal("Permission denied"))
        assertEquals(AKSES, MainActivity.pesanGagal("error 403"))
    }

    @Test fun pesanAksesDariStatusHttp() {
        assertEquals(AKSES, MainActivity.pesanGagal("x", 403))
    }

    @Test fun pesanGagalBiasa() {
        assertEquals("Gagal: oops", MainActivity.pesanGagal("oops"))
        assertEquals("Gagal: oops", MainActivity.pesanGagal("oops", 500))
    }

    @Test fun nettoKoliSphpMengurangiKeluar() {
        assertEquals(7.0, MainActivity.nettoKoli("sphp", 10.0, 3.0), 0.0)
        assertEquals(-3.0, MainActivity.nettoKoli("sphp", 0.0, 3.0), 0.0)
    }

    @Test fun nettoKoliBanpangAbaikanKeluar() {
        assertEquals(10.0, MainActivity.nettoKoli("banpang", 10.0, 3.0), 0.0)
    }

    @Test fun ringkasKeluarMasukDanKeluar() {
        val hasil = MainActivity.ringkasKeluar(listOf(
            Triple("09-12-2026", 0.0, 3.0),
            Triple("09-12-2026", 5.0, 0.0),
            Triple("10-12-2026", 0.0, 2.0)
        ))
        assertEquals(2, hasil.size)
        assertEquals("09-12-2026", hasil[0].tanggal)
        assertEquals(3.0, hasil[0].keluar, 0.0)
        assertEquals(5.0, hasil[0].masuk, 0.0)
        assertEquals("10-12-2026", hasil[1].tanggal)
        assertEquals(2.0, hasil[1].keluar, 0.0)
    }

    @Test fun ringkasKeluarMenormalkanTanggal() {
        val hasil = MainActivity.ringkasKeluar(listOf(Triple("2026-12-01", 0.0, 1.0)))
        assertEquals("01-12-2026", hasil[0].tanggal)
        assertEquals(1.0, hasil[0].keluar, 0.0)
    }

    @Test fun rekapPerTanggalMenggabungkanDanMenghitungKuantum() {
        val rows = JSONArray().apply {
            put(JSONArray().put("1").put("09-12-2026").put("0").put("0")
                .put("10").put("50").put("A01.1.1").put("0").put(""))
            put(JSONArray().put("2").put("09-12-2026").put("0").put("0")
                .put("5").put("25").put("A01.1.2").put("0").put(""))
            put(JSONArray().put("3").put("09-12-2026").put("0").put("0")
                .put("0").put("0").put("KELUAR").put("3").put("ket"))
            put(JSONArray().put("4").put("10-12-2026").put("0").put("0")
                .put("2").put("10").put("A02.1.1").put("0").put(""))
        }
        val hasil = MainActivity.rekapPerTanggal(rows, "sphp")
        assertEquals(2, hasil.size)
        assertEquals("09-12-2026", hasil[0].tanggal)
        assertEquals(15.0, hasil[0].masuk, 0.0)
        assertEquals(3.0, hasil[0].keluar, 0.0)
        assertEquals(60.0, hasil[0].kuantum, 0.0)
        assertEquals("10-12-2026", hasil[1].tanggal)
        assertEquals(10.0, hasil[1].kuantum, 0.0)
    }

    @Test fun rekapPerTanggalBanpangPengaliSepuluh() {
        val rows = JSONArray().put(JSONArray().put("1").put("09-12-2026")
            .put("0").put("0").put("2").put("20").put("A01.1.1").put("0").put(""))
        val hasil = MainActivity.rekapPerTanggal(rows, "banpang")
        assertEquals(0.0, hasil[0].keluar, 0.0)
        assertEquals(20.0, hasil[0].kuantum, 0.0)
    }

    @Test fun rekapPerTanggalBarisLamaNegatif() {
        val rows = JSONArray().put(JSONArray().put("1").put("09-12-2026")
            .put("0").put("0").put("-3").put("0").put("").put("0").put(""))
        val hasil = MainActivity.rekapPerTanggal(rows, "sphp")
        assertEquals(0.0, hasil[0].masuk, 0.0)
        assertEquals(3.0, hasil[0].keluar, 0.0)
        assertEquals(-15.0, hasil[0].kuantum, 0.0)
    }

    @Test fun rekapPerTanggalLewatiTanggalKosong() {
        val rows = JSONArray().put(JSONArray().put("1").put("  ")
            .put("0").put("0").put("2").put("0").put("A01.1.1").put("0").put(""))
        assertTrue(MainActivity.rekapPerTanggal(rows, "sphp").isEmpty())
    }

    @Test fun rekapPerTanggalUrutanPertama() {
        val rows = JSONArray().apply {
            put(JSONArray().put("1").put("11-12-2026").put("0").put("0")
                .put("1").put("0").put("A01.1.1").put("0").put(""))
            put(JSONArray().put("2").put("09-12-2026").put("0").put("0")
                .put("1").put("0").put("A01.1.1").put("0").put(""))
            put(JSONArray().put("3").put("11-12-2026").put("0").put("0")
                .put("1").put("0").put("A01.1.1").put("0").put(""))
        }
        val hasil = MainActivity.rekapPerTanggal(rows, "sphp")
        assertEquals("11-12-2026", hasil[0].tanggal)
        assertEquals("09-12-2026", hasil[1].tanggal)
        assertEquals(2.0, hasil[0].masuk, 0.0)
    }

    @Test fun labelKolomRekapPerMode() {
        assertEquals(listOf("Tanggal", "Koli Masuk", "Kuantum"),
            MainActivity.labelKolomRekap("banpang"))
        assertEquals(listOf("Tanggal", "Koli Masuk", "Keluar", "Kuantum"),
            MainActivity.labelKolomRekap("sphp"))
    }

    @Test fun konflikJumlahBaris() {
        assertTrue(MainActivity.adaKonflik(4, 2, 5, 2))
        assertTrue(MainActivity.adaKonflik(4, 2, 4, 3))
        assertFalse(MainActivity.adaKonflik(4, 2, 4, 2))
        assertFalse(MainActivity.adaKonflik(4, 2, 3, 1))
    }

    @Test fun ringkasAntreanKosong() {
        assertTrue(MainActivity.ringkasAntrean(JSONArray()).isEmpty())
    }

    @Test fun ringkasAntreanItemMentah() {
        val a = JSONArray().put(JSONObject()
            .put("action", "tambah").put("waktu", "09-12-2026")
            .put("rows", JSONArray().put("1").put("2")))
        val hasil = MainActivity.ringkasAntrean(a)
        assertEquals(1, hasil.size)
        assertEquals("tambah", hasil[0].aksi)
        assertEquals("09-12-2026", hasil[0].tanggal)
        assertEquals(2, hasil[0].jumlah)
    }

    @Test fun hapusSemuaAntrean() {
        val a = JSONArray().put(JSONObject().put("id", "x"))
        assertEquals(0, MainActivity.hapusSemuaAntrean(a).length())
    }

    @Test fun kunciImporCsvHanyaModeAktif() {
        assertEquals(listOf("rows_banpang"),
            MainActivity.kunciImpor("banpang", false))
        assertEquals(listOf("rows_sphp"), MainActivity.kunciImpor("sphp", false))
    }

    @Test fun kunciImporXlsxMenimpaDuaMode() {
        assertEquals(listOf("rows_sphp", "rows_banpang"),
            MainActivity.kunciImpor("banpang", true))
    }

    @Test fun tokenDefaultBebas() {
        assertEquals("bebas", MainActivity.tokenDariPrefs(null))
        assertEquals("bebas", MainActivity.tokenDariPrefs(""))
        assertEquals("rahasia", MainActivity.tokenDariPrefs("rahasia"))
    }

    @Test fun filterRowsMencariTeksBeberapaKolom() {
        val rows = JSONArray().apply {
            put(JSONArray().put("1").put("09-12-2026").put("0").put("0").put("1")
                .put("0").put("A01.1.1").put("0").put("beras merah"))
            put(JSONArray().put("2").put("10-12-2026").put("0").put("0").put("2")
                .put("0").put("B02.1.1").put("0").put("beras putih"))
        }
        assertEquals(1, MainActivity.filterRows(rows, "A01").length())
        assertEquals(1, MainActivity.filterRows(rows, "merah").length())
        assertEquals(2, MainActivity.filterRows(rows, "beras").length())
        assertEquals(1, MainActivity.filterRows(rows, "beras putih").length())
        assertEquals(0, MainActivity.filterRows(rows, "tidak ada").length())
        assertEquals(2, MainActivity.filterRows(rows, "").length())
    }

    @Test fun adaAntreanKosongDanIsi() {
        assertFalse(MainActivity.adaAntrean(JSONArray()))
        assertTrue(MainActivity.adaAntrean(
            JSONArray().put(JSONObject().put("id", "x"))))
    }

    @Test fun standaloneDefaultNonaktif() {
        assertFalse(MainActivity.standaloneAktif(null))
        assertFalse(MainActivity.standaloneAktif(false))
        assertTrue(MainActivity.standaloneAktif(true))
    }

    @Test fun tarikOtomatisTidakAktifTanpaExtra() {
        assertFalse(MainActivity.harusTarikOtomatis(null, true))
        assertFalse(MainActivity.harusTarikOtomatis(false, true))
    }

    @Test fun tarikOtomatisHanyaSekali() {
        assertTrue(MainActivity.harusTarikOtomatis(true, true))
        assertFalse(MainActivity.harusTarikOtomatis(true, false))
    }

    @Test fun antreanKosong() {
        assertEquals(0, MainActivity.jumlahAntrean(JSONArray()))
    }

    @Test fun antreanIdUnik() {
        val a = MainActivity.tambahAntrean(JSONArray(), JSONObject().put("id", "x"))
        val b = MainActivity.tambahAntrean(a, JSONObject().put("id", "x"))
        assertEquals(1, MainActivity.jumlahAntrean(b))
    }

    @Test fun hapusAntreanById() {
        val a = MainActivity.tambahAntrean(JSONArray(), JSONObject().put("id", "x"))
        val b = MainActivity.tambahAntrean(a, JSONObject().put("id", "y"))
        val sisa = MainActivity.hapusAntrean(b, "x")
        assertEquals(1, MainActivity.jumlahAntrean(sisa))
        assertEquals("y", sisa.getJSONObject(0).getString("id"))
    }

    @Test fun kunciAntreanPerMode() {
        assertEquals("pending_banpang", MainActivity.kunciAntrean("banpang"))
        assertEquals("pending_sphp", MainActivity.kunciAntrean("sphp"))
    }

    @Test fun csvTeksKoma() {
        assertEquals("\"a,b\"", MainActivity.csvTeks("a,b"))
        assertEquals("polos", MainActivity.csvTeks("polos"))
    }

    @Test fun csvTeksKutip() {
        assertEquals("\"a \"\"b\"\" c\"", MainActivity.csvTeks("a \"b\" c"))
        assertEquals("\"baris\nbaru\"", MainActivity.csvTeks("baris\nbaru"))
    }

    @Test fun csvBarisNormalisasiBarisPendek() {
        val rows = JSONArray().put(JSONArray().put("1").put("09-12-2026").put("2"))
        val csv = MainActivity.csvBaris(rows)
        val baris = csv.trim().lines()[1]
        assertEquals(9, baris.split(',').size)
        assertEquals("0", baris.split(',')[3])
    }

    @Test fun csvBarisKosongHanyaHeader() {
        val csv = MainActivity.csvBaris(JSONArray())
        assertEquals(1, csv.trim().lines().size)
        assertTrue(csv.startsWith("No,Tanggal,"))
    }

    @Test fun deltasSimpanSphpMemisahKolom() {
        assertEquals(listOf(10.0 to 0.0, 0.0 to 3.0),
            MainActivity.deltasSimpan("sphp", 10.0, 3.0))
        assertEquals(listOf(0.0 to 3.0), MainActivity.deltasSimpan("sphp", 0.0, 3.0))
        assertEquals(listOf(10.0 to 0.0), MainActivity.deltasSimpan("sphp", 10.0, 0.0))
    }

    @Test fun simpanBanpangTidakMembuatBarisKeluar() {
        assertEquals(listOf(10.0 to 0.0), MainActivity.deltasSimpan("banpang", 10.0, 3.0))
    }

    @Test fun acceptanceKoliSepuluhKeluarTiga() {
        val deltas = MainActivity.deltasSimpan("sphp", 10.0, 3.0)
        val hasil = MainActivity.ringkasKeluar(
            deltas.map { Triple("09-12-2026", it.first, it.second) })
        assertEquals(1, hasil.size)
        assertEquals(10.0, hasil[0].masuk, 0.0)
        assertEquals(3.0, hasil[0].keluar, 0.0)
    }

    @Test fun statSphpMenghitungMasukKeluarSisa() {
        val s = MainActivity.statSphp(listOf(10.0, -3.0))
        assertEquals(10.0, s.first, 0.0)
        assertEquals(3.0, s.second, 0.0)
        assertEquals(7.0, s.third, 0.0)
    }

    @Test fun statSphpTanpaKeluar() {
        val s = MainActivity.statSphp(listOf(10.0))
        assertEquals(10.0, s.first, 0.0)
        assertEquals(0.0, s.second, 0.0)
        assertEquals(10.0, s.third, 0.0)
    }

    @Test fun pratinjauTotalAdalahAkumulasiPemasukan() {
        assertEquals(2068.0, MainActivity.pratinjauTotal(2058.0, 10.0, 3.0), 0.0)
        assertEquals(2058.0, MainActivity.pratinjauTotal(2058.0, 0.0, 3.0), 0.0)
    }

    @Test fun labelSimpanSphpDanBanpang() {
        assertEquals("Simpan Rebag", MainActivity.labelSimpan("sphp"))
        assertEquals("Simpan & Kirim", MainActivity.labelSimpan("banpang"))
    }

    @Test fun keteranganDibersihkanDanDibatasi() {
        assertEquals("Dibeli pak RT", MainActivity.bersihkanKeterangan("  Dibeli pak RT  "))
        assertEquals("", MainActivity.bersihkanKeterangan(null))
        assertEquals(60, MainActivity.bersihkanKeterangan("x".repeat(100)).length)
    }

    @Test fun baselineTidakTurunSaatSinkron() {
        assertEquals(6, MainActivity.baselineAman(6, 4))
        assertEquals(7, MainActivity.baselineAman(6, 7))
        assertEquals(0, MainActivity.baselineAman(0, 0))
    }

    @Test fun hitungJumlahPerTabUntukBaseline() {
        val masuk = JSONArray().put(1).put("09-12-2026").put(10).put(50).put(10).put(50).put("A01.1.1").put(0).put("")
        val keluar = JSONArray().put(2).put("09-12-2026").put(7).put(35).put(0).put(0).put("KELUAR").put(3).put("x")
        val semua = JSONArray().put(masuk).put(keluar)
        val (m, k) = MainActivity.hitungJumlahPerTab(semua, "sphp")
        assertEquals(1, m)
        assertEquals(1, k)
        val (m2, k2) = MainActivity.hitungJumlahPerTab(semua, "banpang")
        assertEquals(2, m2)
        assertEquals(0, k2)
    }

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

    @Test fun tarikDataTidakMenyimpanBarisBasi() {
        val lama = JSONArray()
        for (n in listOf(1, 2, 3, 7)) lama.put(JSONArray().put(n).put("09-12-2026")
            .put(1000).put(5000).put(1000).put(5000).put("C03.1.1").put(0).put(""))
        val dataSheet = JSONArray()
        for (n in 1..4) dataSheet.put(JSONArray().put(n).put("09-12-2026")
            .put(1000).put(5000).put(1000).put(5000).put("C03.1.1").put(0).put(""))
        val target = JSONArray()
        val baru = MainActivity.terapkanBarisBacaan(dataSheet, target)
        assertEquals(4, baru)
        assertEquals(4, target.length())
    }

    @Test fun noBerikutnyaDihitungPerTab() {
        val masuk1 = JSONArray().put(1).put("09-12-2026").put(10).put(50).put(10).put(50).put("A01.1.1").put(0).put("")
        val masuk2 = JSONArray().put(2).put("10-12-2026").put(5).put(25).put(5).put(25).put("B01.1.1").put(0).put("")
        val keluar = JSONArray().put(1).put("09-12-2026").put(7).put(35).put(0).put(0).put("KELUAR").put(3).put("x")
        val semua = JSONArray().put(masuk1).put(masuk2).put(keluar)
        assertEquals(3, MainActivity.noBerikutnya(semua, "sphp", "REBAG SPHP", false))
        assertEquals(2, MainActivity.noBerikutnya(semua, "sphp", "REBAG SPHP", true))
    }

    @Test fun kunciBarisMembedakanPemasukanDanPengeluaran() {
        val masuk = JSONArray().put(1).put("09-12-2026").put(10).put(50).put(10).put(50).put("A01.1.1").put(0).put("")
        val keluar = JSONArray().put(1).put("09-12-2026").put(7).put(35).put(0).put(0).put("KELUAR").put(3).put("x")
        assertNotEquals(MainActivity.kunciBaris(masuk, "sphp"), MainActivity.kunciBaris(keluar, "sphp"))
    }

    @Test fun rehitungSaldoSetelahGabungBaris() {
        val masuk = JSONArray().put(1).put("09-12-2026").put(10).put(50).put(10).put(50).put("A01.1.1").put(0).put("")
        val keluar = JSONArray().put(2).put("09-12-2026").put(0).put(0).put(0).put(0).put("KELUAR").put(3).put("x")
        val gabung = MainActivity.gabungBaris(
            JSONArray().put(keluar), JSONArray().put(masuk)
        )
        MainActivity.rehitungSaldo(gabung, "sphp")
        assertEquals("10", gabung.getJSONArray(0).optString(2))
        assertEquals("10", gabung.getJSONArray(1).optString(2))
    }

    @Test fun pisahBarisBanpangSemuaKeTabPertama() {
        val keluar = JSONArray().put(1).put("09-12-2026").put(0).put(0).put(0).put(0).put("KELUAR").put(3).put("x")
        val semua = JSONArray().put(keluar)
        val (masuk, keluarTab) = MainActivity.pisahBarisPerTab(semua, "banpang", "REBAG HARIAN")
        assertEquals(1, masuk.length())
        assertEquals(0, keluarTab.length())
    }

    @Test fun ekstraSetSaldoMengirimSaldoRapiDanPengali() {
        val e = MainActivity.ekstraSetSaldo("REBAG SPHP", 1234.0, 5)
        assertEquals("REBAG SPHP", e.getString("sheet"))
        assertEquals("1.234", e.getString("saldo"))
        assertEquals(5, e.getInt("pengali"))
    }

    @Test fun tabUntukBarisSphp() {
        val keluar = JSONArray().put(1).put("09-12-2026").put(7).put(35).put(0).put(0).put("KELUAR").put(3).put("pak RT")
        val masuk = JSONArray().put(2).put("09-12-2026").put(10).put(50).put(10).put(50).put("A01.1.1").put(0).put("")
        assertEquals("PENGELUARAN", MainActivity.tabUntukBaris(keluar, "sphp", "REBAG SPHP"))
        assertEquals("REBAG SPHP", MainActivity.tabUntukBaris(masuk, "sphp", "REBAG SPHP"))
    }

    @Test fun tabUntukBarisBanpangTetapSatuTab() {
        val keluar = JSONArray().put(1).put("09-12-2026").put(0).put(0).put(0).put(0).put("KELUAR").put(3).put("")
        assertEquals("REBAG HARIAN", MainActivity.tabUntukBaris(keluar, "banpang", "REBAG HARIAN"))
    }

    @Test fun pisahDanGabungBaris() {
        val masuk = JSONArray().put(1).put("09-12-2026").put(10).put(50).put(10).put(50).put("A01.1.1").put(0).put("")
        val keluar = JSONArray().put(2).put("09-12-2026").put(7).put(35).put(0).put(0).put("KELUAR").put(3).put("x")
        val semua = JSONArray().put(masuk).put(keluar)
        val (a, b) = MainActivity.pisahBarisPerTab(semua, "sphp", "REBAG SPHP")
        assertEquals(1, a.length())
        assertEquals(1, b.length())
        val gabung = MainActivity.gabungBaris(a, b)
        assertEquals(1, gabung.getJSONArray(0).getInt(0))
        assertEquals(2, gabung.getJSONArray(1).getInt(0))
    }

    @Test fun urlLamaDigantiUrlWebAppBaru() {
        val lama = "https://script.google.com/macros/s/AKfycbxjOFDff84XTZWwwjoLyYuA-2aqQruuxdf8AdlVd4OhMgCYRlIrBGKsvzigCQ2k44lk/exec"
        val hasil = MainActivity.urlWebApp(lama)
        assertEquals(true, hasil.contains("AKfycbyzIpsMy5"))
        assertEquals(true, MainActivity.urlWebApp(null).contains("AKfycbyzIpsMy5"))
        assertEquals("https://adat/exec", MainActivity.urlWebApp(" https://adat/exec "))
    }

    @Test fun sheetBerubahTerdeteksi() {
        assertTrue(MainActivity.sheetBerubah("REBAG SPHP", "REBAG SPHP 2"))
        assertTrue(MainActivity.sheetBerubah(null, "REBAG SPHP"))
        assertFalse(MainActivity.sheetBerubah("A", "A"))
    }

    @Test fun ekstraTabMengirimSheetKeluar() {
        val e = MainActivity.ekstraTab("REBAG SPHP 2 - PENGELUARAN", "X")
        assertEquals("REBAG SPHP 2 - PENGELUARAN", e.getString("sheet"))
        assertEquals("X", e.getString("sheetKeluar"))
        assertFalse(MainActivity.ekstraTab("PENGELUARAN").has("sheetKeluar"))
    }

    @Test fun tabUntukBarisPakaiTabKeluarArgumen() {
        val keluar = JSONArray().put(1).put("09-12-2026").put(0).put(0)
            .put(0).put(0).put("KELUAR").put(3).put("x")
        assertEquals("B - PENGELUARAN",
            MainActivity.tabUntukBaris(keluar, "sphp", "B", "B - PENGELUARAN"))
    }

    @Test fun noBerikutnyaDihitungPerTabKeluar() {
        val masuk = JSONArray().put(1).put("09-12-2026").put(10).put(50)
            .put(10).put(50).put("A01.1.1").put(0).put("")
        val keluar = JSONArray().put(1).put("09-12-2026").put(10).put(50)
            .put(0).put(0).put("KELUAR").put(3).put("x")
        val semua = JSONArray().put(masuk).put(keluar)
        assertEquals(2, MainActivity.noBerikutnya(
            semua, "sphp", "B", true, "B - PENGELUARAN"))
    }

    @Test fun pisahBarisPerTabPakaiTabKeluar() {
        val masuk = JSONArray().put(1).put("09-12-2026").put(10).put(50)
            .put(10).put(50).put("A01.1.1").put(0).put("")
        val keluar = JSONArray().put(1).put("09-12-2026").put(10).put(50)
            .put(0).put(0).put("KELUAR").put(3).put("x")
        val semua = JSONArray().put(masuk).put(keluar)
        val (a, b) = MainActivity.pisahBarisPerTab(
            semua, "sphp", "B", "B - PENGELUARAN")
        assertEquals(1, a.length())
        assertEquals(1, b.length())
    }

    @Test fun kunciImporCsvPerSheet() {
        assertEquals(listOf("rows_sphp::BARU"),
            MainActivity.kunciImpor("sphp", false, "BARU"))
        assertEquals(listOf("rows_banpang"),
            MainActivity.kunciImpor("banpang", false, "BARU"))
    }

    @Test fun kunciImporXlsxSheetAktif() {
        assertEquals(listOf("rows_sphp::BARU", "rows_banpang"),
            MainActivity.kunciImpor("sphp", true, "BARU"))
    }

    @Test fun pasanganImporCsvBanpangMemakaiBarisBanpang() {
        assertEquals(listOf("rows_banpang" to "[banpang]"),
            MainActivity.pasanganImpor("banpang", false, "BARU", "[sphp]", "[banpang]"))
        assertEquals(listOf("rows_sphp::BARU" to "[sphp]"),
            MainActivity.pasanganImpor("sphp", false, "BARU", "[sphp]", "[]"))
        assertEquals(
            listOf("rows_sphp::BARU" to "[sphp]", "rows_banpang" to "[banpang]"),
            MainActivity.pasanganImpor("sphp", true, "BARU", "[sphp]", "[banpang]"))
    }

    @Test fun hapusRentangTanggalMenghapusInklusifDanMenghitungUlangSaldo() {
        val rows = JSONArray()
            .put(JSONArray().put(1).put("09-12-2026").put(10).put(50)
                .put(10).put(50).put("A01.1.1").put(0).put(""))
            .put(JSONArray().put(2).put("10-12-2026").put(15).put(75)
                .put(5).put(25).put("A01.1.1").put(0).put(""))
            .put(JSONArray().put(3).put("11-12-2026").put(20).put(100)
                .put(5).put(25).put("A01.1.1").put(0).put(""))
        val (sisa, terhapus) = MainActivity.hapusRentangTanggal(
            rows, "10-12-2026", "11-12-2026", "sphp")
        assertEquals(1, sisa.length())
        assertEquals(2, terhapus.length())
        assertEquals("09-12-2026", sisa.getJSONArray(0).getString(1))
        assertEquals("10", sisa.getJSONArray(0).getString(2))
        // Rentang terbalik tetap inklusif
        val (sisa2, terhapus2) = MainActivity.hapusRentangTanggal(
            rows, "11-12-2026", "10-12-2026", "sphp")
        assertEquals(1, sisa2.length())
        assertEquals(2, terhapus2.length())
    }

    @Test fun hapusRentangTanggalMengabaikanTanggalKosongAtauInvalid() {
        val rows = JSONArray()
            .put(JSONArray().put(1).put("").put(5).put(50)
                .put(5).put(50).put("A01.1.1").put(0).put(""))
            .put(JSONArray().put(2).put("09-12-2026").put(10).put(100)
                .put(5).put(50).put("A01.1.1").put(0).put(""))
        val (sisa, terhapus) = MainActivity.hapusRentangTanggal(
            rows, "09-12-2026", "09-12-2026", "banpang")
        assertEquals(1, sisa.length())
        assertEquals(1, terhapus.length())
        assertEquals("", sisa.getJSONArray(0).getString(1))
        val (sisaInvalid, terhapusInvalid) = MainActivity.hapusRentangTanggal(
            rows, "x", "09-12-2026", "banpang")
        assertEquals(2, sisaInvalid.length())
        assertEquals(0, terhapusInvalid.length())
    }

    @Test fun totalTanggalTerpilihMenjumlahKoliDanKuantum() {
        val rekap = listOf(
            MainActivity.RekapTanggal("09-12-2026", 15.0, 3.0, 60.0),
            MainActivity.RekapTanggal("10-12-2026", 2.0, 0.0, 10.0)
        )
        val semua = MainActivity.totalTanggalTerpilih(
            rekap, setOf("09-12-2026", "10-12-2026"))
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
}
