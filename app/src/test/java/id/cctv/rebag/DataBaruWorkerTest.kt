package id.cctv.rebag

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DataBaruWorkerTest {

    private val sumber: String by lazy {
        val root = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .first { File(it, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt").exists() }
        File(root, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt").readText()
    }
    @Test fun defaultAktifDan15Menit() {
        assertTrue(DataBaruWorker.notifikasiAktifDariNilai(null))
        assertTrue(DataBaruWorker.notifikasiAktifDariNilai(true))
        assertFalse(DataBaruWorker.notifikasiAktifDariNilai(false))
        assertEquals(15L, DataBaruWorker.intervalMenit(15))
    }

    @Test fun intervalDariPrefs() {
        assertEquals(15L, DataBaruWorker.intervalMenit(15))
        assertEquals(30L, DataBaruWorker.intervalMenit(30))
        assertEquals(60L, DataBaruWorker.intervalMenit(60))
        assertEquals(15L, DataBaruWorker.intervalMenit(7))
    }

    @Test fun cekbaruMengirimSheetKeluar() {
        assertTrue(sumber.contains("put(\"sheetKeluar\""))
        assertTrue(sumber.contains("RebagMode.tabKeluarEfektif("))
    }

    @Test fun baselinePerSheet() {
        assertTrue(sumber.contains("RebagMode.notifMasukSheetKey("))
        assertTrue(sumber.contains("RebagMode.notifKeluarSheetKey("))
    }
}
