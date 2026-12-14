package id.cctv.rebag

import org.json.JSONArray
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class ExcelExporterTest {
    private fun isiXlsx(data: ByteArray): Map<String, String> {
        val hasil = LinkedHashMap<String, String>()
        ZipInputStream(ByteArrayInputStream(data)).use { zip ->
            var entri = zip.nextEntry
            while (entri != null) {
                hasil[entri.name] = zip.bufferedReader().readText()
                entri = zip.nextEntry
            }
        }
        return hasil
    }

    @Test fun xlsxPunyaBagianWajib() {
        val isi = isiXlsx(ExcelExporter.buatXlsx(JSONArray(), JSONArray(), 5, 10))
        listOf(
            "[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels", "xl/styles.xml",
            "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml"
        ).forEach { assertTrue("Bagian hilang: $it", isi.containsKey(it)) }
        assertTrue("Font bukan 10", isi.getValue("xl/styles.xml").contains("sz val=\"10\""))
    }

    @Test fun xlsxPunyaDuaSheetDanRekap() {
        val isi = isiXlsx(ExcelExporter.buatXlsx(JSONArray(), JSONArray(), 5, 10))
        assertTrue(isi.getValue("xl/workbook.xml").contains("REBAG SPHP"))
        assertTrue(isi.getValue("xl/workbook.xml").contains("PENGELUARAN"))
        val s1 = isi.getValue("xl/worksheets/sheet1.xml")
        assertTrue(s1.contains("RINGKASAN (otomatis)"))
        assertTrue(s1.contains("REKAP HASIL REBAG PER TANGGAL"))
        assertTrue(s1.contains("TOTAL TUMPUKAN HARI INI"))
        val s2 = isi.getValue("xl/worksheets/sheet2.xml")
        assertTrue(s2.contains("REKAP PENGELUARAN PER TANGGAL"))
    }

    @Test fun xlsxPunyaSheetBanpang() {
        val bp = JSONArray().put(JSONArray().put("1").put("09-12-2026")
            .put("7").put("70").put("7").put("70").put("B01.1.1").put("0").put(""))
        val isi = isiXlsx(ExcelExporter.buatXlsx(JSONArray(), bp, 5, 10))
        assertTrue(isi.getValue("xl/workbook.xml").contains("REBAG HARIAN"))
        assertTrue(isi.getValue("xl/worksheets/sheet3.xml").contains("B01.1.1"))
    }

    @Test fun xlsxAngkaSesuaiData() {
        val sphp = JSONArray().apply {
            put(JSONArray().put("1").put("09-12-2026").put("10").put("50")
                .put("10").put("50").put("A01.1.1").put("0").put(""))
            put(JSONArray().put("2").put("09-12-2026").put("20").put("100")
                .put("5").put("25").put("A01.1.2").put("0").put(""))
            put(JSONArray().put("1").put("09-12-2026").put("0").put("0")
                .put("0").put("0").put("KELUAR").put("3").put("ket"))
        }
        val isi = isiXlsx(ExcelExporter.buatXlsx(sphp, JSONArray(), 5, 10))
        val s1 = isi.getValue("xl/worksheets/sheet1.xml")
        assertTrue(s1.contains("A01.1.1"))
        assertTrue(s1.contains("SISA (Masuk - Keluar)"))
        assertTrue(s1.contains("<v>20</v>"))
        assertTrue(s1.contains("<v>15</v>"))
        val s2 = isi.getValue("xl/worksheets/sheet2.xml")
        assertTrue(s2.contains("ket"))
    }

    @Test fun xlsxDataKosongValid() {
        val data = ExcelExporter.buatXlsx(JSONArray(), JSONArray(), 5, 10)
        assertTrue("XLSX terlalu kecil", data.size > 200)
        assertTrue(isiXlsx(data).getValue("xl/worksheets/sheet1.xml").contains("Belum ada data"))
    }
}
