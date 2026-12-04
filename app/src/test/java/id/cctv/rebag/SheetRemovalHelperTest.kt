package id.cctv.rebag

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetRemovalHelperTest {

    @Test fun hapusDitolakKalauSatuSheet() {
        assertFalse(SheetsManager.bisaHapus("A", listOf("A")))
    }

    @Test fun hapusDiizinkanKalauAdaSheetLain() {
        assertTrue(SheetsManager.bisaHapus("A", listOf("A", "B")))
    }

    @Test fun satuSheetDitolak() {
        assertEquals(null, SheetsManager.sheetPengganti("REBAG HARIAN", listOf("REBAG HARIAN")))
    }

    @Test fun penggantiSheetAktif() {
        assertEquals("REBAG HARIAN", SheetsManager.sheetPengganti("UJI", listOf("UJI", "REBAG HARIAN")))
        assertEquals("B", SheetsManager.sheetPengganti("A", listOf("A", "B")))
    }

    @Test fun namaTidakDitemukan() {
        assertEquals(null, SheetsManager.sheetIdUntuk("X", listOf(1 to "A", 2 to "B")))
        assertEquals(2, SheetsManager.sheetIdUntuk("B", listOf(1 to "A", 2 to "B")))
    }
}
