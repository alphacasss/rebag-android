package id.cctv.rebag

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test

class DataImporterTest {
    @Test fun csvMembacaBarisDanKomaDalamKutip() {
        val csv = "No,Tanggal,Total Hasil Rebag,Kuantum,Koli Masuk,Kuantum Masuk," +
            "Lokasi Tumpukan,Beras Keluar,Keterangan\n" +
            "1,09-12-2026,10,50,10,50,A01.1.1,0,\"drat, kutip \"\"x\"\"\"\n"
        val rows = DataImporter.csv(csv, "sphp")
        assertEquals(1, rows.length())
        assertEquals("A01.1.1", rows.getJSONArray(0).optString(6))
        assertEquals("drat, kutip \"x\"", rows.getJSONArray(0).optString(8))
    }

    @Test fun csvBanpangMasukKeHasilBanpang() {
        val csv = "No,Tanggal,Total Hasil Rebag,Kuantum,Koli Masuk,Kuantum Masuk," +
            "Lokasi Tumpukan,Beras Keluar,Keterangan\n" +
            "1,09-12-2026,7,70,7,70,B01.1.1,0,\n"
        val sphp = DataImporter.csvHasil(csv, "sphp")
        assertEquals(1, sphp.sphp.length())
        assertEquals(0, sphp.banpang.length())
        val banpang = DataImporter.csvHasil(csv, "banpang")
        assertEquals(0, banpang.sphp.length())
        assertEquals(1, banpang.banpang.length())
        assertEquals("B01.1.1", banpang.banpang.getJSONArray(0).optString(6))
    }

    @Test fun xlsxMembacaKetigaSheet() {
        val sphp = JSONArray().apply {
            put(JSONArray().put("1").put("09-12-2026").put("10").put("50")
                .put("10").put("50").put("A01.1.1").put("0").put(""))
            put(JSONArray().put("1").put("09-12-2026").put("0").put("0")
                .put("0").put("0").put("KELUAR").put("3").put("ket"))
        }
        val bp = JSONArray().put(JSONArray().put("1").put("09-12-2026")
            .put("7").put("70").put("7").put("70").put("B01.1.1").put("0").put(""))
        val hasil = DataImporter.xlsx(ExcelExporter.buatXlsx(sphp, bp, 5, 10))
        assertEquals(2, hasil.sphp.length())
        assertEquals(1, hasil.banpang.length())
        assertEquals("KELUAR", hasil.sphp.getJSONArray(1).optString(6))
        assertEquals("3", hasil.sphp.getJSONArray(1).optString(7))
        assertEquals("B01.1.1", hasil.banpang.getJSONArray(0).optString(6))
    }
}
