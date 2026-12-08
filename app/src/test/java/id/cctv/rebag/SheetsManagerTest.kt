package id.cctv.rebag

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetsManagerTest {

    @Test fun duplikatDicekDariApiBukanPrefs() {
        val dariApi = listOf("Januari", "Februari")
        val prefsBasi = listOf("Maret")
        assertTrue(SheetsManager.adaDiApi("januari", dariApi, prefsBasi))
    }

    @Test fun idSphpKosongTidakMemakaiIdBanpang() {
        assertEquals("", SheetsManager.idSheet("sphp", "  ", "ID_LAMA"))
        assertEquals("ID_BARU", SheetsManager.idSheet("sphp", " ID_BARU ", "ID_LAMA"))
    }
}
