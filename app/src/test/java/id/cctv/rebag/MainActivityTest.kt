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
}
