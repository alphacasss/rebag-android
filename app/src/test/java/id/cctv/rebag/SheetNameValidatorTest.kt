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

    @Test fun namaDenganApostrofDiTengahDitolak() {
        assertTrue(SheetNameValidator.validasi("Beras' 26")!!.isNotBlank())
    }

    @Test fun namaPemasukanTerlaluPanjangDitolak() {
        assertNotNull(SheetNameValidator.validasiNamaPemasukan("a".repeat(87)))
    }

    @Test fun namaPemasukanKeluarDitolak() {
        assertNotNull(SheetNameValidator.validasiNamaPemasukan("PENGELUARAN"))
    }

    @Test fun namaBerakhirSufiksDitolak() {
        assertNotNull(SheetNameValidator.validasiNamaPemasukan("Jan - PENGELUARAN"))
    }

    @Test fun nama86KarakterDiterima() {
        assertNull(SheetNameValidator.validasiNamaPemasukan("a".repeat(86)))
    }
}
