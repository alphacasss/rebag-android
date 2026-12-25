package id.cctv.rebag

import org.json.JSONArray
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/** Membaca CSV/XLSX hasil ekspor aplikasi menjadi baris 9 kolom. */
object DataImporter {

    data class HasilImpor(val sphp: JSONArray, val banpang: JSONArray)

    fun csv(teks: String, mode: String): JSONArray {
        val hasil = JSONArray()
        val baris = csvBaris(teks)
        for (i in baris.indices) {
            if (i == 0 && baris[i].firstOrNull()?.trim() == "No") continue
            hasil.put(keSembilan(baris[i]))
        }
        return hasil
    }

    fun csvHasil(teks: String, mode: String): HasilImpor {
        val rows = csv(teks, mode)
        return if (RebagMode.key(mode) == RebagMode.SPHP)
            HasilImpor(rows, JSONArray())
        else HasilImpor(JSONArray(), rows)
    }

    fun xlsx(data: ByteArray): HasilImpor {
        val sheet = LinkedHashMap<String, String>()
        ZipInputStream(ByteArrayInputStream(data)).use { zip ->
            var entri = zip.nextEntry
            while (entri != null) {
                if (entri.name.startsWith("xl/worksheets/sheet")) {
                    sheet[entri.name] = zip.bufferedReader().readText()
                }
                entri = zip.nextEntry
            }
        }
        val masuk = bacaSheet(sheet["xl/worksheets/sheet1.xml"], 9)
        val keluar = bacaSheet(sheet["xl/worksheets/sheet2.xml"], 5)
        val banpang = bacaSheet(sheet["xl/worksheets/sheet3.xml"], 9)
        val sphp = JSONArray()
        for (i in 0 until masuk.length()) sphp.put(masuk.optJSONArray(i))
        for (i in 0 until keluar.length()) {
            val b = keluar.optJSONArray(i) ?: continue
            sphp.put(JSONArray()
                .put(b.optString(0)).put(b.optString(1))
                .put("0").put("0").put("0").put("0")
                .put("KELUAR").put(b.optString(2)).put(b.optString(4)))
        }
        return HasilImpor(sphp, banpang)
    }

    private fun keSembilan(isi: List<String>): JSONArray {
        val hasil = JSONArray()
        for (k in 0 until 9) {
            val nilai = isi.getOrNull(k)?.trim().orEmpty()
            hasil.put(if (k in setOf(0, 2, 3, 4, 5, 7) && nilai.isEmpty()) "0" else nilai)
        }
        return hasil
    }

    private fun csvBaris(teks: String): List<List<String>> {
        val hasil = ArrayList<List<String>>()
        val sel = ArrayList<String>()
        val sb = StringBuilder()
        var kutip = false
        var i = 0
        while (i < teks.length) {
            val c = teks[i]
            if (kutip) {
                when {
                    c == '"' && i + 1 < teks.length && teks[i + 1] == '"' -> {
                        sb.append('"'); i++
                    }
                    c == '"' -> kutip = false
                    else -> sb.append(c)
                }
            } else {
                when (c) {
                    '"' -> kutip = true
                    ',' -> { sel.add(sb.toString()); sb.setLength(0) }
                    '\n' -> {
                        sel.add(sb.toString()); sb.setLength(0)
                        hasil.add(ArrayList(sel)); sel.clear()
                    }
                    '\r' -> {}
                    else -> sb.append(c)
                }
            }
            i++
        }
        if (sb.isNotEmpty() || sel.isNotEmpty()) {
            sel.add(sb.toString())
            hasil.add(ArrayList(sel))
        }
        return hasil
    }

    private fun bacaSheet(xml: String?, jumlahKolom: Int): JSONArray {
        val hasil = JSONArray()
        if (xml == null) return hasil
        val baris = Regex("""<row[^>]*r="(\d+)"[^>]*>(.*?)</row>""", RegexOption.DOT_MATCHES_ALL)
        val sel = Regex("""<c[^>]*r="([A-Z]+)\d+"[^>]*>(.*?)</c>""", RegexOption.DOT_MATCHES_ALL)
        for (b in baris.findAll(xml)) {
            val nomor = b.groupValues[1].toIntOrNull() ?: continue
            if (nomor < 5 || nomor >= 104) continue
            val barisData = JSONArray()
            for (k in 0 until jumlahKolom) barisData.put(if (k == 0 || k == 2 || k == 3 || k == 4 || k == 5 || k == 7) "0" else "")
            for (c in sel.findAll(b.groupValues[2])) {
                val kolom = indeksKolom(c.groupValues[1]) - 1
                if (kolom < 0 || kolom >= jumlahKolom) continue
                val isi = c.groupValues[2]
                val nilai = if (c.value.contains("inlineStr")) {
                    Regex("""<t[^>]*>(.*?)</t>""", RegexOption.DOT_MATCHES_ALL)
                        .find(isi)?.groupValues[1].orEmpty()
                } else {
                    Regex("""<v>(.*?)</v>""", RegexOption.DOT_MATCHES_ALL)
                        .find(isi)?.groupValues[1].orEmpty()
                }
                barisData.put(kolom, lepasXml(nilai))
            }
            hasil.put(barisData)
        }
        return hasil
    }

    private fun indeksKolom(teks: String): Int {
        var n = 0
        teks.forEach { c -> n = n * 26 + (c - 'A' + 1) }
        return n
    }

    private fun lepasXml(teks: String): String = teks
        .replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&apos;", "'")
        .replace("&amp;", "&")
}
