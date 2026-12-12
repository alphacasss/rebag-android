package id.cctv.rebag

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetTemplateTest {

    @Test fun requestTambahSheetMemakaiNama() {
        val r = SheetTemplate.requestTambahSheet("Januari 2026")
        assertEquals(1, r.size)
        assertEquals("Januari 2026", r[0].addSheet.properties.title)
    }

    @Test fun headerTujuhKolomPersis() {
        assertEquals(
            listOf("No", "Tanggal", "Total Hasil Rebag", "Kuantum",
                "Jumlah Koli per Hari", "Kuantum", "Lokasi Tumpukan"),
            SheetTemplate.HEADER
        )
    }

    @Test fun freezeEmpatBarisDanLebarKolom() {
        val r = SheetTemplate.requestFormat(0)
        assertTrue(r.any { it.updateSheetProperties?.properties?.gridProperties?.frozenRowCount == 4 })
        val lebar = r.filter {
            it.updateDimensionProperties != null &&
                it.updateDimensionProperties.range.dimension == "COLUMNS"
        }.map { it.updateDimensionProperties.properties.pixelSize.toInt() }
        assertEquals(listOf(55, 115, 165, 120, 165, 120, 165), lebar)
    }

    @Test fun areaDataMemakaiUkuranFontSepuluh() {
        val ada = SheetTemplate.requestFormat(0).any { req ->
            req.repeatCell?.cell?.userEnteredFormat?.textFormat?.fontSize == 10
        }
        assertTrue(ada)
    }

    @Test fun rumusRingkasanMemakaiAkhirDataLima() {
        val teks = SheetTemplate.requestFormat(0).joinToString(" ") { it.toString() }
        assertTrue(teks.contains("=COUNTA(B5:B5)"))
        assertTrue(teks.contains("=C41*10"))
        assertTrue(teks.contains("=SUM(E5:E5)"))
    }

    @Test fun adaRumusA2() {
        val teks = SheetTemplate.requestFormat(0).joinToString(" ") { it.toString() }
        assertTrue(teks.contains("TEXT(IFERROR(INDEX(C5:C5"))
    }

    @Test fun rumusRingkasanMemakaiPengali() {
        val teks = SheetTemplate.requestFormat(0, 5).joinToString(" ") { it.toString() }
        assertTrue(teks.contains("=C41*5"))
        assertFalse(teks.contains("=C41*10"))
    }

    @Test fun semuaRequestMenujuSheetIdYangDiberikan() {
        assertTrue(SheetTemplate.requestFormat(17).all { req ->
            req.addSheet == null && when {
                req.repeatCell != null -> req.repeatCell.range.sheetId == 17
                req.updateCells != null -> req.updateCells.range.sheetId == 17
                req.mergeCells != null -> req.mergeCells.range.sheetId == 17
                req.updateSheetProperties != null -> true
                req.updateDimensionProperties != null -> req.updateDimensionProperties.range.sheetId == 17
                else -> false
            }
        })
    }
}
