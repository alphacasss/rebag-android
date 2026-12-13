package id.cctv.rebag

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataBaruWorkerTest {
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
}
