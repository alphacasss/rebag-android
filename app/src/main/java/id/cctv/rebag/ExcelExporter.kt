package id.cctv.rebag

import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Menulis file .xlsx sederhana (OOXML ZIP) dari data lokal aplikasi. */
object ExcelExporter {

    private data class Sel(
        val baris: Int, val kolom: Int, val nilai: String,
        val teks: Boolean, val gaya: Int
    )

    private class Lembar {
        private val sel = ArrayList<Sel>()
        private val gabung = ArrayList<String>()
        private val lebar = LinkedHashMap<Int, Int>()

        fun teks(baris: Int, kolom: Int, nilai: String, gaya: Int = 0) {
            sel.add(Sel(baris, kolom, nilai, true, gaya))
        }

        fun angka(baris: Int, kolom: Int, nilai: Double, gaya: Int = 3) {
            val teks = if (nilai % 1.0 == 0.0) nilai.toLong().toString()
            else nilai.toString()
            sel.add(Sel(baris, kolom, teks, false, gaya))
        }

        fun merge(rentang: String) {
            gabung.add(rentang)
        }

        fun lebarKolom(kolom: Int, lebar: Int) {
            this.lebar[kolom] = lebar
        }

        fun xml(): String {
            val out = StringBuilder()
            out.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            out.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            if (lebar.isNotEmpty()) {
                out.append("<cols>")
                lebar.toSortedMap().forEach { (k, w) ->
                    out.append("<col min=\"$k\" max=\"$k\" width=\"$w\" customWidth=\"1\"/>")
                }
                out.append("</cols>")
            }
            out.append("<sheetData>")
            sel.sortedWith(compareBy<Sel> { it.baris }.thenBy { it.kolom })
                .groupBy { it.baris }
                .toSortedMap()
                .forEach { (baris, daftar) ->
                    out.append("<row r=\"$baris\">")
                    daftar.forEach { s ->
                        val ref = "${kolom(s.kolom)}$baris"
                        if (s.teks) {
                            out.append("<c r=\"$ref\" s=\"${s.gaya}\" t=\"inlineStr\">")
                            out.append("<is><t xml:space=\"preserve\">${xml(s.nilai)}</t></is></c>")
                        } else {
                            out.append("<c r=\"$ref\" s=\"${s.gaya}\"><v>${s.nilai}</v></c>")
                        }
                    }
                    out.append("</row>")
                }
            out.append("</sheetData>")
            if (gabung.isNotEmpty()) {
                out.append("<mergeCells count=\"${gabung.size}\">")
                gabung.forEach { out.append("<mergeCell ref=\"$it\"/>") }
                out.append("</mergeCells>")
            }
            out.append("</worksheet>")
            return out.toString()
        }
    }

    fun buatXlsx(
        sphp: JSONArray, banpang: JSONArray,
        pengaliSphp: Int, pengaliBanpang: Int
    ): ByteArray {
        val masuk = JSONArray()
        val keluar = JSONArray()
        for (i in 0 until sphp.length()) {
            val b = MainActivity.normalisasiBaris(sphp.optJSONArray(i) ?: continue)
            val adalahKeluar = b.optString(6) == "KELUAR" ||
                MainActivity.angka(b.optString(7)) > 0
            (if (adalahKeluar) keluar else masuk).put(b)
        }

        val masukSheet = lembarMasuk(masuk, sphp, keluar, pengaliSphp)
        val keluarSheet = lembarKeluar(keluar, banpang, pengaliSphp, pengaliBanpang)
        val banpangSheet = lembarBanpang(banpang, pengaliBanpang)

        val hasil = ByteArrayOutputStream()
        ZipOutputStream(hasil).use { zip ->
            tulis(zip, "[Content_Types].xml", contentTypes())
            tulis(zip, "_rels/.rels", relsUtama())
            tulis(zip, "xl/workbook.xml", workbook())
            tulis(zip, "xl/_rels/workbook.xml.rels", relsWorkbook())
            tulis(zip, "xl/styles.xml", styles())
            tulis(zip, "xl/worksheets/sheet1.xml", masukSheet.xml())
            tulis(zip, "xl/worksheets/sheet2.xml", keluarSheet.xml())
            tulis(zip, "xl/worksheets/sheet3.xml", banpangSheet.xml())
            tulis(zip, "docProps/core.xml", core())
            tulis(zip, "docProps/app.xml", app())
        }
        return hasil.toByteArray()
    }

    private fun lembarMasuk(
        masuk: JSONArray, semuaSphp: JSONArray, keluar: JSONArray, pengali: Int
    ): Lembar {
        val l = Lembar()
        val saldo = if (masuk.length() > 0)
            MainActivity.angka(masuk.optJSONArray(masuk.length() - 1)?.optString(2)) else 0.0
        val totalMasuk = (0 until masuk.length()).sumOf { i ->
            MainActivity.angka(masuk.optJSONArray(i)?.optString(4))
        }
        val totalKeluar = (0 until keluar.length()).sumOf { i ->
            MainActivity.angka(keluar.optJSONArray(i)?.optString(7))
        }
        val sisa = saldo - totalKeluar

        l.teks(1, 1, "REKAP HASIL REBAG HARIAN", 1)
        l.merge("A1:I1")
        l.teks(2, 1,
            "Total Hasil Rebag: ${MainActivity.rapih(saldo)} KOLI | " +
                "Total Kuantum: ${MainActivity.rapih(saldo * pengali)} KG", 1)
        l.merge("A2:I2")
        l.teks(3, 1, "Baris 4 = judul kolom. Baris 5 = data.", 0)
        listOf("No", "Tanggal", "Total Hasil Rebag", "Kuantum", "Koli Masuk",
            "Kuantum Masuk", "Lokasi Tumpukan", "Beras Keluar", "Keterangan")
            .forEachIndexed { i, s -> l.teks(4, i + 1, s, 1) }

        if (masuk.length() == 0) {
            l.teks(5, 1, "Belum ada data.")
        } else {
            for (i in 0 until masuk.length()) {
                val b = masuk.optJSONArray(i) ?: continue
                val r = 5 + i
                l.angka(r, 1, MainActivity.angka(b.optString(0)))
                l.teks(r, 2, b.optString(1))
                l.angka(r, 3, MainActivity.angka(b.optString(2)))
                l.angka(r, 4, MainActivity.angka(b.optString(3)))
                l.angka(r, 5, MainActivity.angka(b.optString(4)))
                l.angka(r, 6, MainActivity.angka(b.optString(5)))
                l.teks(r, 7, b.optString(6))
                l.angka(r, 8, MainActivity.angka(b.optString(7)))
                l.teks(r, 9, b.optString(8))
            }
        }

        val ringkasan = listOf(
            "Jumlah Baris" to masuk.length().toDouble(),
            "Total Hasil Rebag (Koli)" to saldo,
            "Total Kuantum Hasil Rebag (KG)" to saldo * pengali,
            "Total Koli Masuk" to totalMasuk,
            "Total Beras Keluar" to totalKeluar,
            "SISA (Masuk - Keluar)" to sisa,
            "SISA Kuantum (KG)" to sisa * pengali
        )
        ringkasan(104, l, "RINGKASAN (otomatis)", ringkasan)

        l.teks(1, 11, "   REKAP HASIL REBAG PER TANGGAL", 1)
        l.merge("K1:N1")
        listOf("Tanggal", "Koli Masuk", "Keluar", "Kuantum")
            .forEachIndexed { i, s -> l.teks(2, 11 + i, s, 1) }
        val rekap = MainActivity.rekapPerTanggal(semuaSphp, RebagMode.SPHP)
        if (rekap.isEmpty()) {
            l.teks(3, 11, "Belum ada data.")
        } else {
            rekap.take(18).forEachIndexed { i, r ->
                val baris = 3 + i
                val gaya = if (i % 2 == 0) 0 else 2
                l.teks(baris, 11, r.tanggal, gaya)
                l.angka(baris, 12, r.masuk, if (i % 2 == 0) 3 else 4)
                l.angka(baris, 13, r.keluar, if (i % 2 == 0) 3 else 4)
                l.angka(baris, 14, r.kuantum, if (i % 2 == 0) 3 else 4)
            }
        }

        l.teks(1, 16, "TOTAL TUMPUKAN HARI INI", 1)
        l.merge("P1:S1")
        listOf("Tanggal", "Lokasi", "Banyak", "Kuantum")
            .forEachIndexed { i, s -> l.teks(2, 16 + i, s, 1) }
        val tumpukan = LinkedHashMap<Pair<String, String>, Pair<Int, Double>>()
        for (i in 0 until masuk.length()) {
            val b = masuk.optJSONArray(i) ?: continue
            val kunci = b.optString(1) to b.optString(6)
            val lama = tumpukan[kunci] ?: (0 to 0.0)
            tumpukan[kunci] = (lama.first + 1) to
                (lama.second + MainActivity.angka(b.optString(5)))
        }
        if (tumpukan.isEmpty()) {
            l.teks(3, 16, "Belum ada data.")
        } else {
            tumpukan.entries.take(19).forEachIndexed { i, e ->
                val baris = 3 + i
                val gaya = if (i % 2 == 0) 0 else 2
                l.teks(baris, 16, e.key.first, gaya)
                l.teks(baris, 17, e.key.second, gaya)
                l.angka(baris, 18, e.value.first.toDouble(), if (i % 2 == 0) 3 else 4)
                l.angka(baris, 19, e.value.second, if (i % 2 == 0) 3 else 4)
            }
        }

        listOf(1 to 12, 2 to 16, 3 to 24, 4 to 14, 5 to 16, 6 to 16, 7 to 22,
            8 to 16, 9 to 24, 11 to 16, 12 to 14, 13 to 12, 14 to 14,
            16 to 14, 17 to 18, 18 to 10, 19 to 14).forEach { (k, w) ->
            l.lebarKolom(k, w)
        }
        return l
    }

    private fun lembarKeluar(
        keluar: JSONArray, banpang: JSONArray, pengaliSphp: Int, pengaliBanpang: Int
    ): Lembar {
        val l = Lembar()
        val total = (0 until keluar.length()).sumOf { i ->
            MainActivity.angka(keluar.optJSONArray(i)?.optString(7))
        }
        l.teks(1, 1, "REKAP PENGELUARAN", 1)
        l.merge("A1:E1")
        listOf("No", "Tanggal", "Beras Keluar", "Kuantum Keluar", "Keterangan")
            .forEachIndexed { i, s -> l.teks(4, i + 1, s, 1) }
        if (keluar.length() == 0) {
            l.teks(5, 1, "Belum ada data.")
        } else {
            for (i in 0 until keluar.length()) {
                val b = keluar.optJSONArray(i) ?: continue
                val r = 5 + i
                val beras = MainActivity.angka(b.optString(7))
                l.angka(r, 1, MainActivity.angka(b.optString(0)))
                l.teks(r, 2, b.optString(1))
                l.angka(r, 3, beras)
                l.angka(r, 4, beras * pengaliSphp)
                l.teks(r, 5, b.optString(8))
            }
        }
        ringkasan(104, l, "RINGKASAN PENGELUARAN", listOf(
            "Jumlah Baris" to keluar.length().toDouble(),
            "Total Beras Keluar" to total,
            "Total Kuantum Keluar (KG)" to total * pengaliSphp
        ))

        l.teks(1, 7, "REKAP PENGELUARAN PER TANGGAL", 1)
        l.merge("G1:J1")
        listOf("Tanggal", "Beras Keluar", "Jumlah Baris", "Keterangan")
            .forEachIndexed { i, s -> l.teks(2, 7 + i, s, 1) }
        val perTanggal = LinkedHashMap<String, Triple<Double, Int, MutableSet<String>>>()
        for (i in 0 until keluar.length()) {
            val b = keluar.optJSONArray(i) ?: continue
            val lama = perTanggal[b.optString(1)] ?: Triple(0.0, 0, LinkedHashSet())
            val ket = b.optString(8).trim()
            if (ket.isNotEmpty()) lama.third.add(ket)
            perTanggal[b.optString(1)] = Triple(
                lama.first + MainActivity.angka(b.optString(7)),
                lama.second + 1, lama.third
            )
        }
        if (perTanggal.isEmpty()) {
            l.teks(3, 7, "Belum ada data.")
        } else {
            perTanggal.entries.take(18).forEachIndexed { i, e ->
                val baris = 3 + i
                val gaya = if (i % 2 == 0) 0 else 2
                l.teks(baris, 7, e.key, gaya)
                l.angka(baris, 8, e.value.first, if (i % 2 == 0) 3 else 4)
                l.angka(baris, 9, e.value.second.toDouble(), if (i % 2 == 0) 3 else 4)
                l.teks(baris, 10, e.value.third.joinToString(", "), gaya)
            }
        }
        listOf(1 to 12, 2 to 16, 3 to 16, 4 to 18, 5 to 26,
            7 to 16, 8 to 16, 9 to 14, 10 to 28).forEach { (k, w) ->
            l.lebarKolom(k, w)
        }
        return l
    }

    private fun lembarBanpang(rows: JSONArray, pengali: Int): Lembar {
        val l = Lembar()
        val saldo = if (rows.length() > 0)
            MainActivity.angka(rows.optJSONArray(rows.length() - 1)?.optString(2)) else 0.0
        val totalMasuk = (0 until rows.length()).sumOf { i ->
            MainActivity.angka(rows.optJSONArray(i)?.optString(4))
        }
        l.teks(1, 1, "REKAP HASIL REBAG HARIAN", 1)
        l.merge("A1:I1")
        l.teks(2, 1,
            "Total Hasil Rebag: ${MainActivity.rapih(saldo)} KOLI | " +
                "Total Kuantum: ${MainActivity.rapih(saldo * pengali)} KG", 1)
        l.merge("A2:I2")
        listOf("No", "Tanggal", "Total Hasil Rebag", "Kuantum", "Koli Masuk",
            "Kuantum Masuk", "Lokasi Tumpukan", "Beras Keluar", "Keterangan")
            .forEachIndexed { i, s -> l.teks(4, i + 1, s, 1) }
        if (rows.length() == 0) {
            l.teks(5, 1, "Belum ada data.")
        } else {
            for (i in 0 until rows.length()) {
                val b = rows.optJSONArray(i) ?: continue
                val r = 5 + i
                l.angka(r, 1, MainActivity.angka(b.optString(0)))
                l.teks(r, 2, b.optString(1))
                l.angka(r, 3, MainActivity.angka(b.optString(2)))
                l.angka(r, 4, MainActivity.angka(b.optString(3)))
                l.angka(r, 5, MainActivity.angka(b.optString(4)))
                l.angka(r, 6, MainActivity.angka(b.optString(5)))
                l.teks(r, 7, b.optString(6))
                l.angka(r, 8, MainActivity.angka(b.optString(7)))
                l.teks(r, 9, b.optString(8))
            }
        }
        ringkasan(104, l, "RINGKASAN (otomatis)", listOf(
            "Jumlah Baris" to rows.length().toDouble(),
            "Total Hasil Rebag (Koli)" to saldo,
            "Total Kuantum Hasil Rebag (KG)" to saldo * pengali,
            "Total Koli per Hari" to totalMasuk,
            "Total Kuantum per Hari (KG)" to totalMasuk * pengali
        ))
        l.teks(1, 11, "   REKAP HASIL REBAG PER TANGGAL", 1)
        l.merge("K1:N1")
        listOf("Tanggal", "Koli Masuk", "Keluar", "Kuantum")
            .forEachIndexed { i, s -> l.teks(2, 11 + i, s, 1) }
        val rekap = MainActivity.rekapPerTanggal(rows, RebagMode.BANPANG)
        if (rekap.isEmpty()) {
            l.teks(3, 11, "Belum ada data.")
        } else {
            rekap.take(18).forEachIndexed { i, r ->
                val baris = 3 + i
                l.teks(baris, 11, r.tanggal, if (i % 2 == 0) 0 else 2)
                l.angka(baris, 12, r.masuk, if (i % 2 == 0) 3 else 4)
                l.angka(baris, 13, r.keluar, if (i % 2 == 0) 3 else 4)
                l.angka(baris, 14, r.kuantum, if (i % 2 == 0) 3 else 4)
            }
        }
        listOf(1 to 12, 2 to 16, 3 to 24, 4 to 14, 5 to 16, 6 to 16, 7 to 22,
            8 to 16, 9 to 24, 11 to 16, 12 to 14, 13 to 12, 14 to 14)
            .forEach { (k, w) -> l.lebarKolom(k, w) }
        return l
    }

    private fun ringkasan(
        awal: Int, l: Lembar, judul: String, isi: List<Pair<String, Double>>
    ) {
        l.teks(awal, 1, judul, 1)
        l.merge("A${awal}:C${awal}")
        l.teks(awal + 1, 1, "KETERANGAN", 1)
        l.teks(awal + 1, 3, "NILAI", 1)
        isi.forEachIndexed { i, (label, nilai) ->
            val baris = awal + 2 + i
            val gaya = if (i % 2 == 0) 0 else 2
            l.teks(baris, 1, label, gaya)
            l.angka(baris, 3, nilai, if (i % 2 == 0) 3 else 4)
        }
    }

    private fun kolom(n: Int): String {
        var s = ""
        var x = n
        while (x > 0) {
            val m = (x - 1) % 26
            s = ('A'.code + m).toChar() + s
            x = (x - 1) / 26
        }
        return s
    }

    private fun xml(teks: String): String = teks
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun tulis(zip: ZipOutputStream, nama: String, isi: String) {
        zip.putNextEntry(ZipEntry(nama))
        zip.write(isi.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypes() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
<Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
<Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
<Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>
<Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>
</Types>"""

    private fun relsUtama() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/>
</Relationships>"""

    private fun workbook() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets><sheet name="REBAG SPHP" sheetId="1" r:id="rId1"/><sheet name="PENGELUARAN" sheetId="2" r:id="rId2"/><sheet name="REBAG HARIAN" sheetId="3" r:id="rId3"/></sheets>
</workbook>"""

    private fun relsWorkbook() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
<Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun styles() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<fonts count="2">
<font><sz val="10"/><color rgb="FF000000"/><name val="Calibri"/><family val="2"/></font>
<font><b/><sz val="10"/><color rgb="FF1F3A5F"/><name val="Calibri"/><family val="2"/></font>
</fonts>
<fills count="4">
<fill><patternFill patternType="none"/></fill>
<fill><patternFill patternType="gray125"/></fill>
<fill><patternFill patternType="solid"><fgColor rgb="FFDCE6F1"/><bgColor indexed="64"/></patternFill></fill>
<fill><patternFill patternType="solid"><fgColor rgb="FFFFF2CC"/><bgColor indexed="64"/></patternFill></fill>
</fills>
<borders count="2">
<border><left/><right/><top/><bottom/><diagonal/></border>
<border><left style="thin"><color rgb="FF8FAADC"/></left><right style="thin"><color rgb="FF8FAADC"/></right><top style="thin"><color rgb="FF8FAADC"/></top><bottom style="thin"><color rgb="FF8FAADC"/></bottom><diagonal/></border>
</borders>
<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
<cellXfs count="5">
<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
<xf numFmtId="0" fontId="1" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
<xf numFmtId="3" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>
<xf numFmtId="3" fontId="1" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
</cellXfs>
<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
</styleSheet>"""

    private fun core() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
<dc:title>Rebag Harian</dc:title><dc:creator>Rebag Harian</dc:creator><cp:lastModifiedBy>Rebag Harian</cp:lastModifiedBy>
</cp:coreProperties>"""

    private fun app() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties" xmlns:vt="http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes">
<Application>Rebag Harian</Application>
</Properties>"""
}
