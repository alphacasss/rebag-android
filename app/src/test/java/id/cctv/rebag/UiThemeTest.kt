package id.cctv.rebag

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiThemeTest {

    @After
    fun resetTema() {
        Ui.terapkanTema(false)
    }

    @Test
    fun paletGelapMenggantiWarnaDanKembaliKeTerang() {
        Ui.terapkanTema(true)
        assertTrue("BG gelap harus gelap", (Ui.BG and 0xFFFFFF) < 0x808080)
        assertNotEquals("SURFACE gelap harus berbeda dari terang",
            0xFFFFFFFF.toInt(), Ui.SURFACE)
        assertTrue("TEXT gelap harus terang", (Ui.TEXT and 0xFFFFFF) > 0x808080)
        assertTrue("ON_ACCENT gelap harus gelap",
            (Ui.ON_ACCENT and 0xFFFFFF) < 0x808080)

        Ui.terapkanTema(false)
        assertEquals(0xFFF5F7FB.toInt(), Ui.BG)
        assertEquals(0xFFFFFFFF.toInt(), Ui.SURFACE)
        assertEquals(0xFF0F172A.toInt(), Ui.TEXT)
        assertEquals("ON_ACCENT terang harus putih",
            0xFFFFFFFF.toInt(), Ui.ON_ACCENT)
    }
}
