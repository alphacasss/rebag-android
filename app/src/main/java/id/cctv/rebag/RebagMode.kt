package id.cctv.rebag

import org.json.JSONObject

object RebagMode {
    private val ID_DARI_LINK = Regex("/spreadsheets/d/([A-Za-z0-9_-]+)")

    const val BANPANG = "banpang"
    const val SPHP = "sphp"
    const val SPHP_TAB = "REBAG SPHP"
    const val TAB_KELUAR = "PENGELUARAN"

    fun key(mode: String?): String =
        if (mode?.trim()?.lowercase() == SPHP) SPHP else BANPANG

    fun label(mode: String): String =
        if (key(mode) == SPHP) "Rebag SPHP" else "Rebag Banpang"

    fun rowsKey(mode: String): String = "rows_${key(mode)}"

    fun sheetKey(mode: String): String = "sheet_${key(mode)}"

    fun sidKey(mode: String): String = "sid_${key(mode)}"

    fun sheetNamesKey(mode: String): String = "sheetNames_${key(mode)}"

    fun draftKey(mode: String): String = "draft_${key(mode)}"

    fun notifMasukKey(mode: String): String = "notif_masuk_${key(mode)}"

    fun notifKeluarKey(mode: String): String = "notif_keluar_${key(mode)}"

    fun pengali(mode: String): Int = if (key(mode) == SPHP) 5 else 10

    fun masukKeluar(nilai: Double): Pair<Double, Double> =
        if (nilai >= 0) nilai to 0.0 else 0.0 to -nilai

    fun sheetIdDariLink(teks: String?): String {
        val t = teks?.trim().orEmpty()
        return ID_DARI_LINK.find(t)?.groupValues?.get(1) ?: t
    }

    fun rowsAwal(mode: String, lama: String?): String =
        if (key(mode) == BANPANG) lama ?: "[]" else "[]"

    fun sheetAwal(mode: String, lama: String?): String {
        val bersih = lama?.trim()?.takeIf { it.isNotEmpty() }
        return if (key(mode) == BANPANG) bersih ?: "REBAG HARIAN" else SPHP_TAB
    }

    fun sheetTersimpan(mode: String, tersimpan: String?, lama: String?): String =
        tersimpan?.trim()?.takeIf { it.isNotEmpty() } ?: sheetAwal(mode, lama)

    fun spreadsheetId(mode: String, tersimpan: String?, lama: String): String =
        if (key(mode) == BANPANG) lama
        else tersimpan?.trim()?.takeIf { it.isNotEmpty() } ?: ""

    fun sheetKeluarMapKey(mode: String): String = "sheetKeluarMap_${key(mode)}"

    fun rowsSheetKey(mode: String, sheet: String): String = "${rowsKey(mode)}::$sheet"

    fun draftSheetKey(mode: String, sheet: String): String = "${draftKey(mode)}::$sheet"

    fun notifMasukSheetKey(mode: String, sheet: String): String =
        "${notifMasukKey(mode)}::$sheet"

    fun notifKeluarSheetKey(mode: String, sheet: String): String =
        "${notifKeluarKey(mode)}::$sheet"

    fun namaTabKeluar(namaMasuk: String): String {
        val nama = namaMasuk.trim()
        return if (nama == SPHP_TAB) TAB_KELUAR else "$nama - $TAB_KELUAR"
    }

    fun bacaPetaKeluar(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            val hasil = mutableMapOf<String, String>()
            obj.keys().forEach { k ->
                val v = obj.optString(k, "")
                if (v.isNotBlank()) hasil[k] = v
            }
            hasil
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun tabKeluarEfektif(
        mode: String, sheet: String, peta: Map<String, String>
    ): String {
        if (key(mode) != SPHP) return ""
        val nama = sheet.trim()
        return peta[nama]?.takeIf { it.isNotBlank() }
            ?: if (nama == SPHP_TAB) TAB_KELUAR else "$nama - $TAB_KELUAR"
    }

    fun kunciLegacyKeSheet(mode: String, sheet: String): Map<String, String> {
        val k = key(mode)
        if (k != SPHP || sheet.trim() == SPHP_TAB) return emptyMap()
        return mapOf(
            rowsKey(k) to rowsSheetKey(k, sheet),
            draftKey(k) to draftSheetKey(k, sheet),
            notifMasukKey(k) to notifMasukSheetKey(k, sheet),
            notifKeluarKey(k) to notifKeluarSheetKey(k, sheet)
        )
    }

    fun petaKeluarDengan(
        peta: Map<String, String>, sheet: String, keluar: String
    ): String {
        val obj = JSONObject()
        peta.forEach { (k, v) -> obj.put(k, v) }
        obj.put(sheet.trim(), keluar.trim())
        return obj.toString()
    }
}
