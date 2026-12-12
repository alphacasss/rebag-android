package id.cctv.rebag

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Menjaga kedua salinan Apps Script tetap sinkron dan memuat kontrak tab pengeluaran. */
class ScriptContractTest {

    private val root: File by lazy {
        generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .first { File(it, "docs/apps-script/TanpaToken.gs").exists() }
    }

    private val skrip: List<File> by lazy {
        listOf(
            File(root, "docs/apps-script/TanpaToken.gs"),
            File("C:/Users/zoldy/Documents/rebag-simple/google/TanpaToken.gs")
        )
    }

    @Test
    fun keduaSkripMendukungMigrasiDanHapusEdit() {
        val token = listOf(
            "function _samaKeluar",
            "aksi === 'migrasiPemisahan'",
            "dipindah:",
            "var shClearK"
        )
        skrip.forEach { file ->
            assertTrue("File skrip tidak ada: $file", file.exists())
            val isi = file.readText()
            token.forEach { t ->
                assertTrue("$file tidak mengandung '$t'", isi.contains(t))
            }
        }
    }

    @Test
    fun keduaSkripMendukungAksiPengeluaran() {
        val token = listOf(
            "aksi === 'bacaPengeluaran'",
            "aksi === 'setSaldo'",
            "body.sheet === NAMA_TAB_KELUAR",
            "\"KELUAR\""
        )
        skrip.forEach { file ->
            assertTrue("File skrip tidak ada: $file", file.exists())
            val isi = file.readText()
            token.forEach { t ->
                assertTrue("$file tidak mengandung '$t'", isi.contains(t))
            }
        }
    }

    @Test
    fun keduaSkripMemilikiKontrakTabPengeluaran() {
        val token = listOf(
            "NAMA_TAB_KELUAR",
            "function _formatPengeluaran",
            "function _pastikanTabKeluar",
            "'setSaldo'",
            "'bacaPengeluaran'",
            "'migrasiPemisahan'",
            "setFontSize(10)"
        )
        skrip.forEach { file ->
            assertTrue("File skrip tidak ada: $file", file.exists())
            val isi = file.readText()
            token.forEach { t ->
                assertTrue("$file tidak mengandung '$t'", isi.contains(t))
            }
        }
    }
}
