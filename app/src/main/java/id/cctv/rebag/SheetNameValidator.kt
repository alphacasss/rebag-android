package id.cctv.rebag

object SheetNameValidator {

    private val KARAKTER_TERLARANG = charArrayOf('[', ']', '*', '?', '/', '\\', ',', '\'')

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

    fun validasiNamaPemasukan(nama: String): String? {
        val galat = validasi(nama)
        if (galat != null) return galat
        val bersih = nama.trim()
        if (bersih.length > 86) return "Nama sheet maksimal 86 karakter agar tab pengeluaran tetap valid."
        if (bersih.equals(RebagMode.TAB_KELUAR, ignoreCase = true)) {
            return "Nama sheet tidak boleh '${RebagMode.TAB_KELUAR}'."
        }
        val sufiks = " - ${RebagMode.TAB_KELUAR}"
        if (bersih.endsWith(sufiks, ignoreCase = true)) {
            return "Nama sheet tidak boleh diakhiri '$sufiks'."
        }
        return null
    }

    fun sudahAda(nama: String, daftar: Collection<String>): Boolean =
        daftar.any { it.equals(nama, ignoreCase = true) }
}
