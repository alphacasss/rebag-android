package id.cctv.rebag

import com.google.api.services.sheets.v4.model.AddSheetRequest
import com.google.api.services.sheets.v4.model.Border
import com.google.api.services.sheets.v4.model.Borders
import com.google.api.services.sheets.v4.model.CellData
import com.google.api.services.sheets.v4.model.CellFormat
import com.google.api.services.sheets.v4.model.Color
import com.google.api.services.sheets.v4.model.DimensionProperties
import com.google.api.services.sheets.v4.model.DimensionRange
import com.google.api.services.sheets.v4.model.ExtendedValue
import com.google.api.services.sheets.v4.model.GridProperties
import com.google.api.services.sheets.v4.model.GridRange
import com.google.api.services.sheets.v4.model.MergeCellsRequest
import com.google.api.services.sheets.v4.model.NumberFormat
import com.google.api.services.sheets.v4.model.RepeatCellRequest
import com.google.api.services.sheets.v4.model.Request
import com.google.api.services.sheets.v4.model.RowData
import com.google.api.services.sheets.v4.model.SheetProperties
import com.google.api.services.sheets.v4.model.TextFormat
import com.google.api.services.sheets.v4.model.UpdateCellsRequest
import com.google.api.services.sheets.v4.model.UpdateDimensionPropertiesRequest
import com.google.api.services.sheets.v4.model.UpdateSheetPropertiesRequest

object SheetTemplate {

    const val SPREADSHEET_ID = "17GjcoLD8i5gmUa0G2fnJaD17naeiT24RPM5obgB0mQI"
    const val SPREADSHEET_ID_SPHP = "1PfFkOneS_AjAKvyaK8Ep_-85kxZwkhdAQPnaSEChbjE"
    const val SCOPE = "https://www.googleapis.com/auth/spreadsheets"

    val HEADER = listOf(
        "No", "Tanggal", "Total Hasil Rebag", "Kuantum",
        "Jumlah Koli per Hari", "Kuantum", "Lokasi Tumpukan"
    )

    private const val AKHIR_DATA = 5
    private const val RINGKASAN = 38
    private val LEBAR_KOLOM = listOf(55, 115, 165, 120, 165, 120, 165)
    private val LABEL_RINGKASAN = listOf(
        "Jumlah Baris",
        "Total Hasil Rebag (Koli)",
        "Total Kuantum Hasil Rebag (KG)",
        "Total Koli per Hari",
        "Total Kuantum per Hari (KG)"
    )

    private fun rumusRingkasan(pengali: Int) = listOf(
        "=COUNTA(B$AKHIR_DATA:B$AKHIR_DATA)",
        "=IFERROR(INDEX(C$AKHIR_DATA:C$AKHIR_DATA,COUNTA(C$AKHIR_DATA:C$AKHIR_DATA)),0)",
        "=C${RINGKASAN + 3}*$pengali",
        "=SUM(E$AKHIR_DATA:E$AKHIR_DATA)",
        "=SUM(F$AKHIR_DATA:F$AKHIR_DATA)"
    )

    private val RUMUS_A2 =
        "=\"Total Hasil Rebag: \"&TEXT(IFERROR(INDEX(C$AKHIR_DATA:C$AKHIR_DATA," +
            "COUNTA(C$AKHIR_DATA:C$AKHIR_DATA)),0),\"#,##0\")&\" KOLI | Total Kuantum: \"&" +
            "TEXT(IFERROR(INDEX(D$AKHIR_DATA:D$AKHIR_DATA," +
            "COUNTA(D$AKHIR_DATA:D$AKHIR_DATA)),0),\"#,##0\")&\" KG\""

    fun requestTambahSheet(nama: String): List<Request> = listOf(
        Request().setAddSheet(
            AddSheetRequest().setProperties(SheetProperties().setTitle(nama))
        )
    )

    fun requestFormat(sheetId: Int, pengali: Int = 10): List<Request> {
        val out = mutableListOf<Request>()

        // Baris 1–3
        out += merge(sheetId, 0, 0, 7)
        out += tulis(sheetId, 0, 0, listOf(
            sel("REKAP HASIL REBAG HARIAN", CellFormat()
                .setBackgroundColor(warna("#DCE6F1"))
                .setTextFormat(teks("#1F3A5F", 16, true))
                .setHorizontalAlignment("CENTER"))
        ))
        out += merge(sheetId, 1, 0, 7)
        out += ulang(sheetId, 1, 2, 0, 7, CellFormat()
            .setBackgroundColor(warna("#DCE6F1"))
            .setTextFormat(teks("#1F3A5F", bold = true))
            .setHorizontalAlignment("CENTER"), "userEnteredFormat")
        out += rumus(sheetId, 1, 0, RUMUS_A2)
        out += merge(sheetId, 2, 0, 7)
        out += tulis(sheetId, 2, 0, listOf(
            sel("Baris 4 = judul kolom. Baris 5 s/d 34 = kotak data.", CellFormat()
                .setTextFormat(teks("#666666", 9)))
        ))

        // Baris 4: header 7 kolom
        out += tulis(sheetId, 3, 0, HEADER.map {
            sel(it, CellFormat()
                .setBackgroundColor(warna("#DCE6F1"))
                .setTextFormat(teks("#1F3A5F", bold = true))
                .setHorizontalAlignment("CENTER")
                .setBorders(borders("#8FAADC")))
        })

        // Area data A5:G34
        out += ulang(sheetId, 4, 34, 0, 7, CellFormat()
            .setBackgroundColor(warna("#FFFFFF"))
            .setBorders(borders("#B7C9E2"))
            .setNumberFormat(angka())
            .setTextFormat(teks("#000000", 10)), "userEnteredFormat")

        // Lebar kolom dan freeze 4 baris
        LEBAR_KOLOM.forEachIndexed { i, lebar ->
            out += Request().setUpdateDimensionProperties(
                UpdateDimensionPropertiesRequest()
                    .setRange(DimensionRange()
                        .setSheetId(sheetId)
                        .setDimension("COLUMNS")
                        .setStartIndex(i)
                        .setEndIndex(i + 1))
                    .setProperties(DimensionProperties().setPixelSize(lebar))
                    .setFields("pixelSize")
            )
        }
        out += Request().setUpdateSheetProperties(
            UpdateSheetPropertiesRequest()
                .setProperties(SheetProperties()
                    .setSheetId(sheetId)
                    .setGridProperties(GridProperties().setFrozenRowCount(4)))
                .setFields("gridProperties.frozenRowCount")
        )

        // Ringkasan baris 38–44
        out += merge(sheetId, 37, 0, 3)
        out += tulis(sheetId, 37, 0, listOf(
            sel("RINGKASAN (otomatis)", CellFormat()
                .setBackgroundColor(warna("#FFFFFF"))
                .setTextFormat(teks("#1F3A5F", 11, true))
                .setHorizontalAlignment("CENTER"))
        ))
        out += merge(sheetId, 38, 0, 2)
        val formatHeaderRingkasan = CellFormat()
            .setBackgroundColor(warna("#FFFFFF"))
            .setTextFormat(teks("#1F3A5F", bold = true))
            .setHorizontalAlignment("CENTER")
        out += tulis(sheetId, 38, 0, listOf(sel("KETERANGAN", formatHeaderRingkasan)))
        out += tulis(sheetId, 38, 2, listOf(sel("NILAI", formatHeaderRingkasan)))

        LABEL_RINGKASAN.forEachIndexed { i, label ->
            val baris = 39 + i
            val latar = if (i % 2 == 1) "#FFF2CC" else "#FFFFFF"
            out += merge(sheetId, baris, 0, 2)
            out += tulis(sheetId, baris, 0, listOf(
                sel(label, CellFormat()
                    .setBackgroundColor(warna(latar))
                    .setTextFormat(teks("#1F3A5F", bold = true))
                    .setHorizontalAlignment("LEFT")
                    .setVerticalAlignment("MIDDLE")
                    .setWrapStrategy("WRAP"))
            ))
            val formatNilai = CellFormat()
                .setBackgroundColor(warna(latar))
                .setTextFormat(teks("#1F3A5F"))
                .setHorizontalAlignment("RIGHT")
                .setNumberFormat(angka())
            out += rumus(sheetId, baris, 2, rumusRingkasan(pengali)[i], formatNilai)
            out += Request().setUpdateDimensionProperties(
                UpdateDimensionPropertiesRequest()
                    .setRange(DimensionRange()
                        .setSheetId(sheetId)
                        .setDimension("ROWS")
                        .setStartIndex(baris)
                        .setEndIndex(baris + 1))
                    .setProperties(DimensionProperties().setPixelSize(32))
                    .setFields("pixelSize"))
        }
        out += ulang(sheetId, 37, 44, 0, 3,
            CellFormat().setBorders(borders("#D6B656")), "userEnteredFormat.borders")

        return out
    }

    private fun warna(hex: String): Color = Color()
        .setRed(hex.substring(1, 3).toInt(16) / 255f)
        .setGreen(hex.substring(3, 5).toInt(16) / 255f)
        .setBlue(hex.substring(5, 7).toInt(16) / 255f)

    private fun teks(hex: String, ukuran: Int? = null, bold: Boolean = false): TextFormat {
        val t = TextFormat().setForegroundColor(warna(hex)).setBold(bold)
        if (ukuran != null) t.fontSize = ukuran
        return t
    }

    private fun borders(hex: String): Borders {
        val sisi = Border().setStyle("SOLID").setColor(warna(hex))
        return Borders().setTop(sisi).setBottom(sisi).setLeft(sisi).setRight(sisi)
    }

    private fun angka(): NumberFormat = NumberFormat().setType("NUMBER").setPattern("#,##0")

    private fun grid(sheetId: Int, awalBaris: Int, akhirBaris: Int, awalKolom: Int, akhirKolom: Int) =
        GridRange()
            .setSheetId(sheetId)
            .setStartRowIndex(awalBaris)
            .setEndRowIndex(akhirBaris)
            .setStartColumnIndex(awalKolom)
            .setEndColumnIndex(akhirKolom)

    private fun sel(nilai: String, format: CellFormat? = null): CellData {
        val c = CellData().setUserEnteredValue(ExtendedValue().setStringValue(nilai))
        if (format != null) c.userEnteredFormat = format
        return c
    }

    private fun tulis(sheetId: Int, baris: Int, kolomAwal: Int, cells: List<CellData>) =
        Request().setUpdateCells(UpdateCellsRequest()
            .setRange(grid(sheetId, baris, baris + 1, kolomAwal, kolomAwal + cells.size))
            .setRows(listOf(RowData().setValues(cells)))
            .setFields("userEnteredValue,userEnteredFormat"))

    private fun rumus(
        sheetId: Int, baris: Int, kolom: Int, formula: String, format: CellFormat? = null
    ): Request {
        val selFormula = CellData().setUserEnteredValue(ExtendedValue().setFormulaValue(formula))
        if (format != null) selFormula.userEnteredFormat = format
        return Request().setUpdateCells(UpdateCellsRequest()
            .setRange(grid(sheetId, baris, baris + 1, kolom, kolom + 1))
            .setRows(listOf(RowData().setValues(listOf(selFormula))))
            .setFields(if (format == null) "userEnteredValue" else "userEnteredValue,userEnteredFormat"))
    }

    private fun ulang(
        sheetId: Int, awalBaris: Int, akhirBaris: Int,
        awalKolom: Int, akhirKolom: Int, format: CellFormat, fields: String
    ) = Request().setRepeatCell(RepeatCellRequest()
        .setRange(grid(sheetId, awalBaris, akhirBaris, awalKolom, akhirKolom))
        .setCell(CellData().setUserEnteredFormat(format))
        .setFields(fields))

    private fun merge(sheetId: Int, baris: Int, awalKolom: Int, akhirKolom: Int) =
        Request().setMergeCells(MergeCellsRequest()
            .setRange(grid(sheetId, baris, baris + 1, awalKolom, akhirKolom))
            .setMergeType("MERGE_ALL"))
}
