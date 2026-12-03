package id.cctv.rebag

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApkDownloadHelperTest {

    // APK minimal: local file header + payload + EOCD 22 byte dengan komentar 0.
    private val apk = byteArrayOf(
        0x50, 0x4B, 0x03, 0x04,       // local file header
        1, 2, 3, 4,                   // payload
        0x50, 0x4B, 0x05, 0x06,       // EOCD signature
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, // disk, cd disk, entries, total entries
        0, 0, 0, 0, 0, 0, 0, 0        // cd size, cd offset, panjang komentar
    )

    @Test
    fun apkBersihDibiarkanApaAdanya() {
        assertArrayEquals(apk, ApkDownloadHelper.bersihkan(apk))
    }

    @Test
    fun multipartDibersihkanMenjadiApkMurni() {
        val depan = "------Boundary99\r\nContent-Disposition: form-data; name=\"file\"\r\n\r\n"
            .toByteArray()
        val belakang = "\r\n------Boundary99--\r\n".toByteArray()
        val dibungkus = depan + apk + belakang

        assertArrayEquals(apk, ApkDownloadHelper.bersihkan(dibungkus))
    }

    @Test
    fun responsBukanApkDitolak() {
        assertNull(ApkDownloadHelper.bersihkan("<html>error</html>".toByteArray()))
        assertNull(ApkDownloadHelper.bersihkan(byteArrayOf()))
    }
}
