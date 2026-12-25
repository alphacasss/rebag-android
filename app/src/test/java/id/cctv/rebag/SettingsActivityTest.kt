package id.cctv.rebag

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsActivityTest {
    @Test fun izinHanyaDimintaSaatAktifDanBelumDiberikan() {
        assertTrue(SettingsActivity.perluMintaIzin(true, 33, false))
        assertTrue(SettingsActivity.perluMintaIzin(true, 34, false))
        assertFalse(SettingsActivity.perluMintaIzin(true, 32, false))
        assertFalse(SettingsActivity.perluMintaIzin(true, 33, true))
        assertFalse(SettingsActivity.perluMintaIzin(false, 34, false))
    }

    @Test fun jadwalHanyaBerubahSaatKunciNotifikasiBerubah() {
        assertFalse(SettingsActivity.notifikasiBerubah(true, 15, true, 15))
        assertTrue(SettingsActivity.notifikasiBerubah(true, 15, true, 30))
        assertTrue(SettingsActivity.notifikasiBerubah(true, 15, false, 15))
        assertTrue(SettingsActivity.notifikasiBerubah(false, 60, true, 60))
    }

    @Test fun filterMenyembunyikanTabKeluar() {
        assertEquals(
            listOf("REBAG SPHP", "REBAG SPHP 2"),
            SettingsActivity.filterTabPemasukan(listOf(
                "REBAG SPHP", "PENGELUARAN", "REBAG SPHP 2",
                "REBAG SPHP 2 - PENGELUARAN"))
        )
    }

    @Test fun overrideDitolakBilaBentrok() {
        assertTrue(SettingsActivity.validasiOverride(
            "PENGELUARAN", listOf("REBAG SPHP"), emptyList())!!.isNotBlank())
        assertTrue(SettingsActivity.validasiOverride(
            "B - PENGELUARAN", listOf("B"), listOf("B - PENGELUARAN"))!!.isNotBlank())
    }

    @Test fun overrideDiterima() {
        assertNull(SettingsActivity.validasiOverride(
            "B - PENGELUARAN", listOf("B"), emptyList()))
    }

    @Test fun overrideLegacyDiterimaUntukSheetDefault() {
        assertNull(SettingsActivity.validasiOverride(
            "PENGELUARAN", listOf("REBAG SPHP"), emptyList(), legacy = true))
    }

    @Test fun kunciLokalSheetSphpPerSheetDanDefault() {
        assertEquals(
            listOf("rows_sphp::BARU", "draft_sphp::BARU",
                "notif_masuk_sphp::BARU", "notif_keluar_sphp::BARU"),
            SettingsActivity.kunciLokalSheet("sphp", "BARU", true)
        )
        assertEquals(
            listOf("rows_sphp", "draft_sphp",
                "notif_masuk_sphp", "notif_keluar_sphp"),
            SettingsActivity.kunciLokalSheet("sphp", "REBAG SPHP", true)
        )
    }

    @Test fun kunciLokalSheetBanpangHanyaSaatSheetAktif() {
        assertTrue(SettingsActivity.kunciLokalSheet("banpang", "LAIN", false).isEmpty())
        assertEquals(
            listOf("rows_banpang", "draft_banpang",
                "notif_masuk_banpang", "notif_keluar_banpang"),
            SettingsActivity.kunciLokalSheet("banpang", "REBAG HARIAN", true)
        )
    }
}
