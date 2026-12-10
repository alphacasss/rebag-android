package id.cctv.rebag

import org.junit.Assert.assertEquals
import org.junit.Test

class RebagModeTest {
    @Test fun kunciModeDefaultBanpang() {
        assertEquals("banpang", RebagMode.key(null))
        assertEquals("banpang", RebagMode.key("aneh"))
        assertEquals("sphp", RebagMode.key("SPHP"))
    }

    @Test fun kunciPrefsBerbedaTiapMode() {
        assertEquals("rows_banpang", RebagMode.rowsKey("banpang"))
        assertEquals("rows_sphp", RebagMode.rowsKey("sphp"))
        assertEquals("sheet_sphp", RebagMode.sheetKey("sphp"))
        assertEquals("sid_sphp", RebagMode.sidKey("sphp"))
        assertEquals("sheetNames_banpang", RebagMode.sheetNamesKey("banpang"))
        assertEquals("sheetNames_sphp", RebagMode.sheetNamesKey("sphp"))
    }

    @Test fun barisLamaHanyaUntukBanpang() {
        assertEquals("[]", RebagMode.rowsAwal("sphp", "[1]"))
        assertEquals("[1]", RebagMode.rowsAwal("banpang", "[1]"))
        assertEquals("[]", RebagMode.rowsAwal("banpang", null))
    }

    @Test fun tabAwalSphp() {
        assertEquals("REBAG SPHP", RebagMode.sheetAwal("sphp", "REBAG HARIAN"))
        assertEquals("REBAG HARIAN", RebagMode.sheetAwal("banpang", "REBAG HARIAN"))
    }

    @Test fun idSphpKosongTidakJatuhKeFileBanpang() {
        assertEquals("", RebagMode.spreadsheetId("sphp", "  ", "ID_LAMA"))
        assertEquals("ID_BARU", RebagMode.spreadsheetId("sphp", " ID_BARU ", "ID_LAMA"))
        assertEquals("ID_LAMA", RebagMode.spreadsheetId("banpang", "ID_BARU", "ID_LAMA"))
    }

    @Test fun labelMenu() {
        assertEquals("Rebag Banpang", RebagMode.label("banpang"))
        assertEquals("Rebag SPHP", RebagMode.label("sphp"))
    }

    @Test fun sheetAwalTolakNamaKosong() {
        assertEquals("REBAG SPHP", RebagMode.sheetAwal("sphp", "  "))
        assertEquals("REBAG HARIAN", RebagMode.sheetAwal("banpang", "  "))
    }

    @Test fun sheetTersimpanMemakaiDefaultBilaKosong() {
        assertEquals("REBAG SPHP",
            RebagMode.sheetTersimpan("sphp", "  ", "REBAG HARIAN"))
        assertEquals("ADAT",
            RebagMode.sheetTersimpan("sphp", " ADAT ", null))
    }

    @Test fun kunciDraftBerbedaTiapMode() {
        assertEquals("draft_banpang", RebagMode.draftKey("banpang"))
        assertEquals("draft_sphp", RebagMode.draftKey("sphp"))
    }

    @Test fun pengaliBanpangSepuluh() {
        assertEquals(10, RebagMode.pengali("banpang"))
    }

    @Test fun pengaliSphpLima() {
        assertEquals(5, RebagMode.pengali("sphp"))
    }

    @Test fun sheetIdDariLinkMengambilId() {
        assertEquals("ID_SAYA", RebagMode.sheetIdDariLink(
            "https://docs.google.com/spreadsheets/d/ID_SAYA/edit?gid=1#gid=1"))
    }

    @Test fun sheetIdDariLinkMentahDanQuery() {
        assertEquals("ID_SAYA", RebagMode.sheetIdDariLink("  ID_SAYA  "))
        assertEquals("ID_SAYA", RebagMode.sheetIdDariLink(
            "https://docs.google.com/spreadsheets/d/ID_SAYA/edit?usp=sharing"))
        assertEquals("", RebagMode.sheetIdDariLink("  "))
    }

    @Test fun masukKeluarDariNilaiNegatif() {
        assertEquals(0.0 to 3.0, RebagMode.masukKeluar(-3.0))
    }

    @Test fun masukKeluarDariNilaiPositif() {
        assertEquals(7.0 to 0.0, RebagMode.masukKeluar(7.0))
        assertEquals(0.0 to 0.0, RebagMode.masukKeluar(0.0))
    }
}
