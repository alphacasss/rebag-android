package id.cctv.rebag

import org.junit.Assert.assertEquals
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

    @Test fun ringkasKeluarMengelompokPerTanggal() {
        val hasil = MainActivity.ringkasKeluar(listOf(
            "09-12-2026" to -3.0,
            "09-12-2026" to 5.0,
            "10-12-2026" to -2.0
        ))
        assertEquals(2, hasil.size)
        assertEquals("09-12-2026", hasil[0].tanggal)
        assertEquals(3.0, hasil[0].keluar, 0.0)
        assertEquals(5.0, hasil[0].masuk, 0.0)
        assertEquals("10-12-2026", hasil[1].tanggal)
        assertEquals(2.0, hasil[1].keluar, 0.0)
    }

    @Test fun ringkasKeluarMenormalkanTanggal() {
        val hasil = MainActivity.ringkasKeluar(listOf("2026-12-01" to -1.0))
        assertEquals("01-12-2026", hasil[0].tanggal)
        assertEquals(1.0, hasil[0].keluar, 0.0)
    }

    @Test fun simpanSphpMemisahKoliDanKeluarJadiDuaBaris() {
        assertEquals(listOf(10.0, -3.0), MainActivity.deltasSimpan("sphp", 10.0, 3.0))
        assertEquals(listOf(-3.0), MainActivity.deltasSimpan("sphp", 0.0, 3.0))
        assertEquals(listOf(10.0), MainActivity.deltasSimpan("sphp", 10.0, 0.0))
    }

    @Test fun simpanBanpangTidakMembuatBarisKeluar() {
        assertEquals(listOf(10.0), MainActivity.deltasSimpan("banpang", 10.0, 3.0))
    }

    @Test fun acceptanceKoliSepuluhKeluarTiga() {
        val deltas = MainActivity.deltasSimpan("sphp", 10.0, 3.0)
        val hasil = MainActivity.ringkasKeluar(deltas.map { "09-12-2026" to it })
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

    @Test fun pratinjauTotalMengurangiKeluar() {
        assertEquals(2065.0, MainActivity.pratinjauTotal(2058.0, 10.0, 3.0), 0.0)
        assertEquals(2055.0, MainActivity.pratinjauTotal(2058.0, 0.0, 3.0), 0.0)
    }

    @Test fun labelSimpanSphpDanBanpang() {
        assertEquals("Simpan Rebag", MainActivity.labelSimpan("sphp"))
        assertEquals("Simpan & Kirim", MainActivity.labelSimpan("banpang"))
    }
}
