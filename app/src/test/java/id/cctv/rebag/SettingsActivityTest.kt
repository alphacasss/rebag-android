package id.cctv.rebag

import org.junit.Assert.assertFalse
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
}
