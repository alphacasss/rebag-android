package id.cctv.rebag

object SheetNameValidator {

    private val KARAKTER_TERLARANG = charArrayOf('[', ']', '*', '?', '/', '\\', ',')

    fun validasi(nama: String): String? {
        val bersih = nama.trim()
        if (bersih.isEmpty()) return "Nama sheet belum diisi."
        if (bersih.length > 100) return "Nama sheet maksimal 100 karakter."
        if (bersih.any { it in KARAKTER_TERLARANG }) {
            return "Nama sheet tidak boleh mengandung koma (,) atau [ ] * ? / \\."
        }
        if (bersih.startsWith('\'') || bersih.endsWith('\'')) {
            return "Nama sheet tidak boleh diawali atau diakhiri tanda kutip tunggal (')."
        }
        return null
    }

    fun sudahAda(nama: String, daftar: Collection<String>): Boolean =
        daftar.any { it.equals(nama, ignoreCase = true) }
}
