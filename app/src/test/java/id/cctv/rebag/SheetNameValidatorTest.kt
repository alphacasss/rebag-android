package id.cctv.rebag

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetNameValidatorTest {

    @Test fun namaValidDiterima() { assertNull(SheetNameValidator.validasi("Januari 2026")) }

    @Test fun namaKosongDitolak() { assertNotNull(SheetNameValidator.validasi("  ")) }

    @Test fun namaDenganKomaDitolak() {
        assertTrue(SheetNameValidator.validasi("Jan, Feb")!!.contains("koma"))
    }

    @Test fun namaBerkarakterTerlarangDitolak() {
        assertTrue(SheetNameValidator.validasi("A[B")!!.isNotBlank())
    }

    @Test fun namaTerlaluPanjangDitolak() {
        assertTrue(SheetNameValidator.validasi("a".repeat(101))!!.isNotBlank())
    }

    @Test fun namaDiawaliKutipDitolak() {
        assertTrue(SheetNameValidator.validasi("'Jan")!!.isNotBlank())
    }

    @Test fun duplikatIgnoreCaseTerdeteksi() {
        assertTrue(SheetNameValidator.sudahAda("JAN", listOf("Januari", "jan")))
    }
}
