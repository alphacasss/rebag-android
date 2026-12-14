package id.cctv.rebag

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LaporanRekapTest {
    @Test fun barisLaporanRekap() {
        val rows = org.json.JSONArray().apply {
            put(org.json.JSONArray().put("1").put("09-12-2026").put("0").put("0")
                .put("10").put("50").put("A01.1.1").put("0").put(""))
        }
        val rekap = MainActivity.rekapPerTanggal(rows, "sphp")
        val baris = LaporanRekap.barisLaporan(rekap, "sphp")
        assertEquals("REKAP HASIL REBAG", baris[0])
        assertTrue(baris[1].contains("Tanggal"))
        assertTrue(baris[2].contains("09-12-2026"))
        assertTrue(baris[2].contains("50"))
    }
}
