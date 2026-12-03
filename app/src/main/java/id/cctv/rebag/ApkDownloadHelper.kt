package id.cctv.rebag

/**
 * Membersihkan hasil unduhan OTA sebelum diserahkan ke installer Android.
 *
 * Aset rilis kadang tersimpan sebagai body multipart/form-data (misalnya diunggah
 * memakai `curl -F`). File seperti itu diawali boundary/header dan diakhiri
 * boundary, sehingga Android menolaknya dengan "Failed to parse APK file".
 */
object ApkDownloadHelper {

    private val APK_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04) // local file header
    private val EOCD_MAGIC = byteArrayOf(0x50, 0x4B, 0x05, 0x06) // end of central directory
    private const val MAX_HEADER_SEARCH = 16 * 1024

    /**
     * Mengembalikan byte APK yang bersih, atau null jika data bukan APK yang
     * dikenali (misalnya halaman HTML error atau file rusak).
     */
    fun bersihkan(data: ByteArray): ByteArray? {
        val mulai = cariDepan(data, APK_MAGIC, MAX_HEADER_SEARCH) ?: return null

        var akhir = -1
        var i = data.size - EOCD_MAGIC.size
        // EOCD berukuran 22 byte + komentar maksimal 64 KB.
        val batas = maxOf(mulai, data.size - 65_557)
        while (i >= batas) {
            if (i + 22 <= data.size &&
                data[i] == EOCD_MAGIC[0] && data[i + 1] == EOCD_MAGIC[1] &&
                data[i + 2] == EOCD_MAGIC[2] && data[i + 3] == EOCD_MAGIC[3]
            ) {
                val panjangKomentar =
                    (data[i + 20].toInt() and 0xFF) or ((data[i + 21].toInt() and 0xFF) shl 8)
                if (i + 22 + panjangKomentar <= data.size) {
                    akhir = i + 22 + panjangKomentar
                    break
                }
            }
            i--
        }
        if (akhir <= mulai) return null
        return data.copyOfRange(mulai, akhir)
    }

    private fun cariDepan(data: ByteArray, penanda: ByteArray, batas: Int): Int? {
        val akhir = minOf(data.size - penanda.size, batas)
        for (i in 0..akhir) {
            var cocok = true
            for (j in penanda.indices) {
                if (data[i + j] != penanda[j]) {
                    cocok = false
                    break
                }
            }
            if (cocok) return i
        }
        return null
    }
}
