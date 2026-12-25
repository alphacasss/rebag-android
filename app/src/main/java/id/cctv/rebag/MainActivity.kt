package id.cctv.rebag

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.Manifest
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class MainActivity : Activity() {

    private val prefs by lazy { getSharedPreferences("rebag", Context.MODE_PRIVATE) }
    private var rows = JSONArray()
    private var tanggal = hariIni()
    private var tanggalKeluar = hariIni()
    private var rentangDari = hariIni()
    private var rentangSampai = hariIni()
    private var mode = RebagMode.BANPANG
    private var sheetTerakhir: String? = null
    private var gelapTerakhir: Boolean? = null
    private var standaloneTerakhir: Boolean? = null
    private lateinit var btnBanpang: Button
    private lateinit var btnSphp: Button

    private lateinit var statusText: TextView
    private lateinit var antreanCard: LinearLayout
    private lateinit var antreanDaftarLayout: LinearLayout
    private lateinit var antreanText: TextView
    private lateinit var retryButton: Button
    private lateinit var statTotal: TextView
    private lateinit var statKuantum: TextView
    private lateinit var statKoli: TextView
    private lateinit var statMasuk: TextView
    private lateinit var statKeluar: TextView
    private lateinit var statSisa: TextView
    private lateinit var barisStatSphpLayout: LinearLayout
    private lateinit var tanggalButton: Button
    private lateinit var tanggalKeluarButton: Button
    private lateinit var rentangDariButton: Button
    private lateinit var rentangSampaiButton: Button
    private lateinit var simpanRebagButton: Button
    private lateinit var totalEdit: EditText
    private lateinit var koliEdit: EditText
    private lateinit var keluarEdit: EditText
    private lateinit var keluarKetEdit: EditText
    private lateinit var pengeluaranCard: LinearLayout
    private lateinit var kuantumText: TextView
    private lateinit var kuantumTotalText: TextView
    private lateinit var lokasiSpinner: Spinner
    private lateinit var cariEdit: EditText
    private lateinit var daftarLayout: LinearLayout
    private lateinit var daftarKeluarLayout: LinearLayout
    private lateinit var daftarKeluarCard: LinearLayout
    private lateinit var keluarRingkasLayout: LinearLayout
    private lateinit var keluarRingkasCard: LinearLayout
    private lateinit var kalkulatorPilihLayout: LinearLayout
    private lateinit var kalkulatorTotalText: TextView
    private lateinit var kalkulatorEntriLayout: LinearLayout
    private lateinit var kalkulatorTotalTambahanText: TextView
    private val kalkulatorDipilih = linkedSetOf<String>()
    private val kalkulatorEntri = ArrayList<TambahKoli>()
    private val reqImpor = 880
    private val reqSettings = 881

    data class RekapTanggal(
        val tanggal: String, val masuk: Double, val keluar: Double, val kuantum: Double
    )

    data class TambahKoli(val tanggal: String, val koli: Double)

    companion object {
        private const val URL_WEB_APP =
            "https://script.google.com/macros/s/AKfycbyzIpsMy5SenXlhsk_Fp0ANOuqH2C7lALM-YGCwhqVx6DwxdLKz1cMKXogr8mLWWYdm/exec"
        private val LOKASI = ('A'..'D').flatMap { h -> (1..4).map { n -> "%c%02d.1.1".format(h, n) } }

        fun hariIni(): String = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())

        fun angka(s: String?): Double =
            (s ?: "").trim().replace(".", "").replace(",", ".").toDoubleOrNull() ?: 0.0

        fun rapih(n: Double): String =
            String.format(Locale.US, "%,.0f", n).replace(",", ".")

        fun nettoKoli(mode: String, koli: Double, keluar: Double): Double =
            if (RebagMode.key(mode) == RebagMode.SPHP) koli - keluar else koli

        fun deltasSimpan(mode: String, koli: Double, keluar: Double): List<Pair<Double, Double>> {
            if (RebagMode.key(mode) != RebagMode.SPHP) return listOf(koli to 0.0)
            val hasil = ArrayList<Pair<Double, Double>>()
            if (koli > 0) hasil.add(koli to 0.0)
            if (keluar > 0) hasil.add(0.0 to keluar)
            return hasil
        }

        private const val TAB_KELUAR = RebagMode.TAB_KELUAR

        fun sheetBerubah(lama: String?, baru: String): Boolean =
            lama == null || lama.trim() != baru.trim()

        fun adaDataBaru(
            masukLokal: Int, keluarLokal: Int, masukSheet: Int, keluarSheet: Int
        ): Boolean = masukSheet > masukLokal || keluarSheet > keluarLokal

        fun hitungJumlahPerTab(
            rows: JSONArray, mode: String, tabKeluar: String = RebagMode.TAB_KELUAR
        ): Pair<Int, Int> {
            var masuk = 0
            var keluar = 0
            for (i in 0 until rows.length()) {
                val b = rows.optJSONArray(i) ?: continue
                if (tabUntukBaris(b, mode, "", tabKeluar) == tabKeluar) keluar++ else masuk++
            }
            return masuk to keluar
        }

        data class AntreanRingkas(
            val tanggal: String, val aksi: String, val jumlah: Int
        )

        fun adaKonflik(
            masukLokal: Int, keluarLokal: Int,
            masukSheet: Int, keluarSheet: Int
        ): Boolean = masukSheet > masukLokal || keluarSheet > keluarLokal

        fun ringkasAntrean(antrean: JSONArray): List<AntreanRingkas> {
            val hasil = ArrayList<AntreanRingkas>()
            for (i in 0 until antrean.length()) {
                val item = antrean.optJSONObject(i) ?: continue
                hasil.add(AntreanRingkas(
                    item.optString("waktu"),
                    item.optString("action"),
                    (item.optJSONArray("rows") ?: JSONArray()).length()
                ))
            }
            return hasil
        }

        fun hapusSemuaAntrean(antrean: JSONArray): JSONArray = JSONArray()

        fun kunciImpor(
            mode: String, xlsx: Boolean, sheet: String = RebagMode.SPHP_TAB
        ): List<String> {
            val kunciSphp = if (sheet.trim() == RebagMode.SPHP_TAB)
                RebagMode.rowsKey(RebagMode.SPHP)
            else RebagMode.rowsSheetKey(RebagMode.SPHP, sheet)
            return if (xlsx) listOf(kunciSphp, RebagMode.rowsKey(RebagMode.BANPANG))
            else if (RebagMode.key(mode) == RebagMode.SPHP) listOf(kunciSphp)
            else listOf(RebagMode.rowsKey(RebagMode.BANPANG))
        }

        fun pasanganImpor(
            mode: String, xlsx: Boolean, sheet: String,
            sphp: String, banpang: String
        ): List<Pair<String, String>> {
            val kunci = kunciImpor(mode, xlsx, sheet)
            return if (xlsx) listOf(kunci[0] to sphp, kunci[1] to banpang)
            else listOf(
                kunci[0] to if (RebagMode.key(mode) == RebagMode.SPHP) sphp else banpang
            )
        }

        fun tanggalUrut(teks: String): Int? {
            val t = teks.trim()
            val m = Regex("""^(\d{1,2})-(\d{1,2})-(\d{4})$""").find(t) ?: return null
            val hari = m.groupValues[1].toInt()
            val bulan = m.groupValues[2].toInt()
            val tahun = m.groupValues[3].toInt()
            if (bulan !in 1..12 || hari !in 1..31) return null
            return tahun * 10000 + bulan * 100 + hari
        }

        fun hapusRentangTanggal(
            rows: JSONArray, mulai: String, akhir: String, mode: String
        ): Pair<JSONArray, JSONArray> {
            val sisa = JSONArray()
            val terhapus = JSONArray()
            val a = tanggalUrut(mulai)
            val b = tanggalUrut(akhir)
            if (a == null || b == null) {
                for (i in 0 until rows.length()) rows.optJSONArray(i)?.let { sisa.put(it) }
                return sisa to terhapus
            }
            val lo = minOf(a, b)
            val hi = maxOf(a, b)
            for (i in 0 until rows.length()) {
                val r = rows.optJSONArray(i) ?: continue
                val t = tanggalUrut(r.optString(1))
                if (t != null && t in lo..hi) terhapus.put(r) else sisa.put(r)
            }
            rehitungSaldo(sisa, mode)
            return sisa to terhapus
        }

        fun tokenDariPrefs(tersimpan: String?): String =
            tersimpan?.trim()?.takeIf { it.isNotEmpty() } ?: "bebas"

        fun standaloneAktif(tersimpan: Boolean?): Boolean = tersimpan == true

        fun harusTarikOtomatis(extra: Boolean?, firstCreate: Boolean): Boolean =
            extra == true && firstCreate

        fun baselineAman(lama: Int, baru: Int): Int = maxOf(lama, baru)

        fun simpanBaseline(
            context: Context, mode: String, masuk: Int, keluar: Int,
            sheet: String = RebagMode.SPHP_TAB
        ) {
            val prefs = context.getSharedPreferences("rebag", Context.MODE_PRIVATE)
            val sphp = RebagMode.key(mode) == RebagMode.SPHP &&
                sheet.trim() != RebagMode.SPHP_TAB
            val keyM = if (sphp) RebagMode.notifMasukSheetKey(mode, sheet)
                else RebagMode.notifMasukKey(mode)
            val keyK = if (sphp) RebagMode.notifKeluarSheetKey(mode, sheet)
                else RebagMode.notifKeluarKey(mode)
            prefs.edit()
                .putInt(keyM, baselineAman(prefs.getInt(keyM, -1), masuk))
                .putInt(keyK, baselineAman(prefs.getInt(keyK, -1), keluar))
                .commit()
        }

        fun noBerikutnya(
            rows: JSONArray, mode: String, tabPemasukan: String, keluarSaja: Boolean,
            tabKeluar: String = RebagMode.TAB_KELUAR
        ): Int {
            val target = if (keluarSaja && RebagMode.key(mode) == RebagMode.SPHP)
                tabKeluar else tabPemasukan
            var n = 0
            for (i in 0 until rows.length()) {
                val b = rows.optJSONArray(i) ?: continue
                if (tabUntukBaris(b, mode, tabPemasukan, tabKeluar) == target) n++
            }
            return n + 1
        }

        fun kunciBaris(baris: JSONArray, mode: String): String =
            baris.optString(0).trim() + "|" + tabUntukBaris(baris, mode, "")

        fun ekstraTab(tab: String, sheetKeluar: String? = null): JSONObject =
            JSONObject().put("sheet", tab).apply {
                if (!sheetKeluar.isNullOrBlank()) put("sheetKeluar", sheetKeluar)
            }

        fun ekstraSetSaldo(tab: String, saldo: Double, pengali: Int): JSONObject =
            JSONObject()
                .put("sheet", tab)
                .put("saldo", rapih(saldo))
                .put("pengali", pengali)

        fun normalisasiBaris(b: JSONArray): JSONArray {
            val hasil = JSONArray(b.toString())
            while (hasil.length() < 9) hasil.put(if (hasil.length() == 8) "" else "0")
            return hasil
        }

        fun tabUntukBaris(
            baris: JSONArray, mode: String, tabPemasukan: String,
            tabKeluar: String = RebagMode.TAB_KELUAR
        ): String = if (RebagMode.key(mode) == RebagMode.SPHP &&
            angka(baris.optString(7)) > 0) tabKeluar else tabPemasukan

        fun pisahBarisPerTab(
            rows: JSONArray, mode: String, tabPemasukan: String,
            tabKeluar: String = RebagMode.TAB_KELUAR
        ): Pair<JSONArray, JSONArray> {
            val masuk = JSONArray()
            val keluar = JSONArray()
            for (i in 0 until rows.length()) {
                val b = rows.optJSONArray(i) ?: continue
                (if (tabUntukBaris(b, mode, tabPemasukan, tabKeluar) == tabKeluar)
                    keluar else masuk).put(b)
            }
            return masuk to keluar
        }

        fun gabungBaris(utama: JSONArray, tambahan: JSONArray): JSONArray {
            val semua = ArrayList<JSONArray>()
            for (i in 0 until utama.length()) utama.optJSONArray(i)?.let { semua.add(it) }
            for (i in 0 until tambahan.length()) tambahan.optJSONArray(i)?.let { semua.add(it) }
            semua.sortBy { angka(it.optString(0)) }
            val hasil = JSONArray()
            semua.forEach { hasil.put(it) }
            return hasil
        }

        fun sama(a: JSONArray, b: JSONArray): Boolean {
            val x = normalisasiBaris(a)
            val y = normalisasiBaris(b)
            for (i in 0 until 9) {
                val cocok = if (i == 1 || i == 6 || i == 8)
                    x.optString(i).trim() == y.optString(i).trim()
                else
                    angka(x.optString(i)) == angka(y.optString(i))
                if (!cocok) return false
            }
            return true
        }

        fun jumlahSama(list: JSONArray, b: JSONArray): Int =
            (0 until list.length()).count { i ->
                val a = list.optJSONArray(i)
                a != null && sama(a, b)
            }

        fun jumlahSamaSebelum(list: JSONArray, batas: Int, b: JSONArray): Int =
            (0 until batas).count { i ->
                val a = list.optJSONArray(i)
                a != null && sama(a, b)
            }

        /** Tambahkan baris hasil baca ke target; kembalikan jumlah baris baru. */
        fun terapkanBarisBacaan(data: JSONArray, target: JSONArray): Int {
            var baru = 0
            for (i in 0 until data.length()) {
                val mentah = data.optJSONArray(i) ?: continue
                if (mentah.length() < 7 || angka(mentah.optString(0)) == 0.0 ||
                    mentah.optString(6).trim().isEmpty()
                ) continue
                val b = normalisasiBaris(mentah)
                if (jumlahSama(target, b) <= jumlahSamaSebelum(data, i, b)) {
                    val bNormal = JSONArray().apply {
                        put(b.optString(0))
                        put(normalisasiTanggal(b.optString(1)))
                        put(b.optString(2))
                        put(b.optString(3))
                        put(b.optString(4))
                        put(b.optString(5))
                        put(b.optString(6))
                        put(b.optString(7))
                        put(b.optString(8))
                    }
                    target.put(bNormal)
                    baru++
                }
            }
            return baru
        }

        fun rehitungSaldo(rows: JSONArray, mode: String) {
            var saldo = 0.0
            for (i in 0 until rows.length()) {
                val b = normalisasiBaris(rows.optJSONArray(i) ?: continue)
                var masuk = angka(b.optString(4))
                var keluar = angka(b.optString(7))
                if (RebagMode.key(mode) == RebagMode.SPHP && masuk < 0) {
                    keluar = -masuk
                    masuk = 0.0
                }
                saldo += masuk
                b.put(2, rapih(saldo))
                b.put(3, rapih(saldo * RebagMode.pengali(mode)))
                b.put(4, rapih(masuk))
                b.put(5, rapih(masuk * RebagMode.pengali(mode)))
                b.put(7, rapih(keluar))
                rows.put(i, b)
            }
        }

        fun statSphp(data: List<Double>): Triple<Double, Double, Double> {
            val masuk = data.filter { it > 0 }.sum()
            val keluar = data.filter { it < 0 }.sumOf { -it }
            return Triple(masuk, keluar, masuk - keluar)
        }

        // TOTAL/SISA ditampilkan terpisah: akumulasi koli masuk tidak
        // dikurangi beras keluar di sini (pengeluaran masuk tab sendiri).
        fun pratinjauTotal(sebelumnya: Double, koli: Double, keluar: Double): Double =
            sebelumnya + koli

        fun labelSimpan(mode: String): String =
            if (RebagMode.key(mode) == RebagMode.SPHP) "Simpan Rebag" else "Simpan & Kirim"

        fun bersihkanKeterangan(teks: String?): String =
            (teks ?: "").trim().take(60)

        fun urlWebApp(tersimpan: String?): String {
            val t = tersimpan?.trim().orEmpty()
            return if (t.isBlank() || t.contains("AKfycbxjOFDff84")) URL_WEB_APP else t
        }

        data class RingkasKeluar(
            val tanggal: String, val keluar: Double, val masuk: Double
        )

        fun ringkasKeluar(data: List<Triple<String, Double, Double>>): List<RingkasKeluar> {
            val hasil = LinkedHashMap<String, RingkasKeluar>()
            for ((tgl, masuk, keluar) in data) {
                val tanggal = normalisasiTanggal(tgl)
                val lama = hasil[tanggal] ?: RingkasKeluar(tanggal, 0.0, 0.0)
                hasil[tanggal] = RingkasKeluar(
                    tanggal, lama.keluar + keluar, lama.masuk + masuk
                )
            }
            return hasil.values.toList()
        }

        fun totalTanggalTerpilih(
            rekap: List<RekapTanggal>, dipilih: Set<String>
        ): Pair<Double, Double> {
            var koli = 0.0
            var kuantum = 0.0
            for (r in rekap) {
                if (r.tanggal !in dipilih) continue
                koli += r.masuk - r.keluar
                kuantum += r.kuantum
            }
            return koli to kuantum
        }

        fun totalTambahanKoli(
            entri: List<TambahKoli>, mode: String
        ): Pair<Double, Double> {
            var koli = 0.0
            for (e in entri) if (e.koli > 0) koli += e.koli
            return koli to koli * RebagMode.pengali(mode)
        }

        fun kuantumBaris(mode: String, koli: Double, keluar: Double): Double =
            if (RebagMode.key(mode) == RebagMode.SPHP && keluar > 0)
                -keluar * RebagMode.pengali(mode)
            else koli * RebagMode.pengali(mode)

        fun teksNilaiBaris(
            mode: String, koli: Double, keluar: Double, total: Double
        ): String {
            val kuantum = kuantumBaris(mode, koli, keluar)
            val ket = if (RebagMode.key(mode) == RebagMode.SPHP && keluar > 0)
                "Keluar ${rapih(keluar)}" else "Koli ${rapih(koli)}"
            return "$ket • Kuantum ${rapih(kuantum)} kg • Total ${rapih(total)}"
        }

        fun totalSebelumnya(rows: JSONArray): Double {
            if (rows.length() == 0) return 0.0
            val terakhir = rows.optJSONArray(rows.length() - 1) ?: return 0.0
            return angka(terakhir.optString(2))
        }

        fun tambahBarisKalkulator(
            rows: JSONArray, mode: String, entri: List<TambahKoli>,
            lokasi: String, tabPemasukan: String,
            tabKeluar: String = RebagMode.TAB_KELUAR
        ): JSONArray {
            val hasil = JSONArray()
            var saldo = totalSebelumnya(rows)
            val pengali = RebagMode.pengali(mode)
            val noAwal = noBerikutnya(
                rows, mode, tabPemasukan, false, tabKeluar)
            for (e in entri) {
                if (e.koli <= 0 || e.tanggal.isBlank()) continue
                saldo += e.koli
                val baris = JSONArray()
                    .put((noAwal + hasil.length()).toString())
                    .put(e.tanggal.trim())
                    .put(rapih(saldo))
                    .put(rapih(saldo * pengali))
                    .put(rapih(e.koli))
                    .put(rapih(e.koli * pengali))
                    .put(lokasi)
                    .put("0")
                    .put("")
                rows.put(baris)
                hasil.put(baris)
            }
            return hasil
        }

        fun rekapPerTanggal(rows: JSONArray, mode: String): List<RekapTanggal> {
            val hasil = LinkedHashMap<String, RekapTanggal>()
            for (i in 0 until rows.length()) {
                val b = normalisasiBaris(rows.optJSONArray(i) ?: continue)
                val tanggal = b.optString(1).trim()
                if (tanggal.isEmpty()) continue
                var masuk = angka(b.optString(4))
                var keluar = angka(b.optString(7))
                if (mode == RebagMode.SPHP && masuk < 0) {
                    keluar = -masuk
                    masuk = 0.0
                }
                val lama = hasil[tanggal] ?: RekapTanggal(tanggal, 0.0, 0.0, 0.0)
                hasil[tanggal] = RekapTanggal(
                    tanggal, lama.masuk + masuk, lama.keluar + keluar, 0.0
                )
            }
            val pengali = RebagMode.pengali(mode)
            return hasil.values.map {
                it.copy(kuantum = (it.masuk - it.keluar) * pengali)
            }
        }

        fun labelKolomRekap(mode: String): List<String> =
            if (mode == RebagMode.SPHP)
                listOf("Tanggal", "Koli Masuk", "Keluar", "Kuantum")
            else
                listOf("Tanggal", "Koli Masuk", "Kuantum")

        fun kunciAntrean(mode: String): String = "pending_" + RebagMode.key(mode)

        fun jumlahAntrean(antrean: JSONArray): Int = antrean.length()

        fun adaAntrean(antrean: JSONArray): Boolean = antrean.length() > 0

        fun filterRows(rows: JSONArray, query: String): JSONArray {
            val kata = query.trim().lowercase(Locale.US)
                .split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (kata.isEmpty()) return rows
            val hasil = JSONArray()
            for (i in 0 until rows.length()) {
                val b = rows.optJSONArray(i) ?: continue
                val teks = listOf(b.optString(0), b.optString(1), b.optString(6), b.optString(8))
                    .joinToString(" ").lowercase(Locale.US)
                if (kata.all { teks.contains(it) }) hasil.put(b)
            }
            return hasil
        }

        fun tambahAntrean(antrean: JSONArray, item: JSONObject): JSONArray {
            val hasil = JSONArray()
            val id = item.optString("id")
            var ada = false
            for (i in 0 until antrean.length()) {
                val lama = antrean.optJSONObject(i) ?: continue
                if (id.isNotBlank() && lama.optString("id") == id) {
                    hasil.put(item)
                    ada = true
                } else hasil.put(lama)
            }
            if (!ada) hasil.put(item)
            return hasil
        }

        fun hapusAntrean(antrean: JSONArray, id: String): JSONArray {
            val hasil = JSONArray()
            for (i in 0 until antrean.length()) {
                val lama = antrean.optJSONObject(i) ?: continue
                if (lama.optString("id") != id) hasil.put(lama)
            }
            return hasil
        }

        fun csvTeks(teks: String): String {
            val aman = teks.replace("\"", "\"\"")
            return if (aman.any { it == ',' || it == '"' || it == '\n' || it == '\r' })
                "\"$aman\"" else aman
        }

        fun csvBaris(rows: JSONArray): String {
            val hasil = StringBuilder(
                "No,Tanggal,Total Hasil Rebag,Kuantum,Koli Masuk,Kuantum Masuk," +
                    "Lokasi Tumpukan,Beras Keluar,Keterangan\n"
            )
            for (i in 0 until rows.length()) {
                val b = normalisasiBaris(rows.optJSONArray(i) ?: continue)
                for (k in 0..8) {
                    if (k > 0) hasil.append(',')
                    hasil.append(csvTeks(b.optString(k)))
                }
                hasil.append('\n')
            }
            return hasil.toString()
        }

        fun pesanGagal(teks: String, httpStatus: Int = 0): String =
            if (httpStatus == 403 || teks.contains("permission", true) ||
                teks.contains("403")
            )
                "Minta akses admin: share sheet ke email pemilik script."
            else "Gagal: $teks"

        private fun normalisasiTanggal(teks: String?): String {
            val t = teks?.trim() ?: return ""
            if (t.isEmpty()) return t

            // 1. Format JavaScript Date: "Mon Jan 12 2026 16:00:00 GMT+0800 (Waktu Standar Singapura)"
            //    Ambil nama bulan langsung (jangan pakai SimpleDateFormat+timezone,
            //    karena itu menggeser tanggal Jan 12 menjadi 01-12).
            val bulan = mapOf(
                "Jan" to 1, "Feb" to 2, "Mar" to 3, "Apr" to 4, "Mei" to 5, "Jun" to 6,
                "Jul" to 7, "Agu" to 8, "Sep" to 9, "Okt" to 10, "Nov" to 11, "Des" to 12,
                "January" to 1, "February" to 2, "March" to 3, "April" to 4, "May" to 5,
                "June" to 6, "July" to 7, "August" to 8, "September" to 9,
                "October" to 10, "November" to 11, "December" to 12
            )
            val js = Regex("""^[A-Za-z]{3}\s+([A-Za-z]{3,9})\s+(\d{1,2})\s+(\d{4})""")
            js.find(t)?.let { m ->
                val b = bulan[m.groupValues[1]] ?: 0
                if (b != 0) {
                    return "%02d-%02d-%04d".format(m.groupValues[2].toInt(), b, m.groupValues[3].toInt())
                }
            }

            // 2. ISO: yyyy-MM-dd
            val iso = Regex("""^\d{4}-\d{2}-\d{2}$""")
            if (iso.matches(t)) {
                val p = t.split("-")
                return "%02d-%02d-%04d".format(p[2].toInt(), p[1].toInt(), p[0].toInt())
            }

            // 3. dd/MM/yyyy (format Indonesia: hari/bulan/tahun)
            val slash = Regex("""^(\d{1,2})/(\d{1,2})/(\d{4})$""")
            if (slash.matches(t)) {
                val d = slash.find(t)?.groupValues?.get(1)?.toInt() ?: 0
                val m = slash.find(t)?.groupValues?.get(2)?.toInt() ?: 0
                val y = slash.find(t)?.groupValues?.get(3)?.toInt() ?: 0
                return "%02d-%02d-%04d".format(d, m, y)
            }

            // 4. Teks bahasa Indonesia: "1 Desember 2026", "Desember 2026", "1 Des 2026"
            val indo = Regex("""^(\d{1,2})\s+([A-Za-z]+)\s+(\d{4})$""")
            if (indo.matches(t)) {
                val d = indo.find(t)?.groupValues?.get(1)?.toInt() ?: 0
                val bulan = indo.find(t)?.groupValues?.get(2)?.lowercase(Locale.ROOT) ?: ""
                val y = indo.find(t)?.groupValues?.get(3)?.toInt() ?: 0
                val idx = listOf("januari", "februari", "maret", "april", "mei", "juni",
                    "juli", "agustus", "september", "oktober", "november", "desember").indexOf(bulan)
                if (idx >= 0) {
                    return "%02d-%02d-%04d".format(d, idx + 1, y)
                }
            }

            // 5. Sudah format dd-MM-yyyy, biarkan saja
            if (Regex("""^\d{2}-\d{2}-\d{4}$""").matches(t)) return t

            return t
        }

    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val awalPrefs = getSharedPreferences("rebag", Context.MODE_PRIVATE)
        val gelap = awalPrefs.getBoolean("tema_gelap", false)
        Ui.terapkanTema(gelap)
        gelapTerakhir = gelap
        standaloneTerakhir = awalPrefs.getBoolean("standalone", false)
        setTheme(if (gelap) android.R.style.Theme_Material_NoActionBar
        else android.R.style.Theme_Material_Light_NoActionBar)
        super.onCreate(savedInstanceState)
        title = "Rebag Harian"
        mode = RebagMode.key(prefs.getString("mode", RebagMode.BANPANG))

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Ui.BG)
            setPadding(dp(this@MainActivity, 16f), dp(this@MainActivity, 16f),
                dp(this@MainActivity, 16f), dp(this@MainActivity, 16f))
        }
        setContentView(ScrollView(this).apply {
            addView(root, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        })

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(Ui.PRIMARY, Ui.ACCENT)
            ).apply { cornerRadius = dp(this@MainActivity, 14f).toFloat() }
            setPadding(dp(this@MainActivity, 16f), dp(this@MainActivity, 14f),
                dp(this@MainActivity, 12f), dp(this@MainActivity, 14f))
        }
        val judul = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        judul.addView(TextView(this).apply {
            text = "REBAG HARIAN"
            textSize = 18f
            setTextColor(Ui.ON_ACCENT)
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        judul.addView(TextView(this).apply {
            text = "Input harian • sinkron ke Google Sheet"
            textSize = 10f
            setTextColor(Ui.ON_ACCENT)
            alpha = 0.85f
        })
        header.addView(judul)
        header.addView(Button(this).apply {
            text = "Pengaturan"
            isAllCaps = false
            textSize = 11f
            setTextColor(Ui.ON_ACCENT)
            background = Ui.pressable(
                (if (gelap) 0x33000000 else 0x33FFFFFF).toInt(), 8f,
                (if (gelap) 0x66000000 else 0x88FFFFFF).toInt()
            )
            minimumHeight = dp(this@MainActivity, 40f)
            setOnClickListener {
                startActivityForResult(
                    Intent(this@MainActivity, SettingsActivity::class.java), reqSettings)
            }
        })
        root.addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(this@MainActivity, 12f) })

        // Pemilih mode: dua file Google Sheet yang berbeda
        val modeRow = Ui.row(this,
            Ui.button(this, RebagMode.label(RebagMode.BANPANG), true) {
                gantiMode(RebagMode.BANPANG)
            }.also { btnBanpang = it },
            Ui.button(this, RebagMode.label(RebagMode.SPHP), false) {
                gantiMode(RebagMode.SPHP)
            }.also { btnSphp = it }
        )
        root.addView(modeRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(this@MainActivity, 12f) })
        updateModeUi()

        // Status
        val statusCard = Ui.card(this).apply {
            background = Ui.rounded(Ui.ACCENT_LIGHT, 12f, Ui.ACCENT)
        }
        statusText = TextView(this).apply {
            text = "Siap."
            textSize = 12f
            setTextColor(Ui.ACCENT_DARK)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        statusCard.addView(statusText)
        antreanText = TextView(this).apply {
            textSize = 11f
            setTextColor(Ui.DANGER)
            visibility = View.GONE
        }
        statusCard.addView(antreanText)
        retryButton = Ui.button(this, "Retry", false) { retryAntrean() }.apply {
            visibility = View.GONE
        }
        statusCard.addView(retryButton)
        root.addView(statusCard)

        // Antrean operasi yang belum terkirim
        antreanCard = Ui.card(this).apply { visibility = View.GONE }
        antreanCard.addView(Ui.title(this, "BELUM TERKIRIM"))
        antreanDaftarLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        antreanCard.addView(antreanDaftarLayout)
        antreanCard.addView(Ui.row(this,
            Ui.button(this, "Kirim Ulang", false) { retryAntrean() },
            Ui.button(this, "Hapus Antrean", false) { konfirmasiHapusAntrean() }
        ))
        root.addView(antreanCard)

        // Ringkasan atas
        val ringkas = Ui.card(this)
        ringkas.addView(Ui.title(this, "RINGKASAN"))
        val barisStat = Ui.row(this)
        val sempit = resources.configuration.screenWidthDp < 340
        val s1 = statCard(if (sempit) "TOTAL" else "TOTAL REBAG")
        val s2 = statCard(if (sempit) "KG" else "KUANTUM")
        val s3 = statCard(if (sempit) "KOLI" else "KOLI HARI INI")
        statTotal = s1.second
        statKuantum = s2.second
        statKoli = s3.second
        barisStat.addView(s1.first)
        barisStat.addView(s2.first)
        barisStat.addView(s3.first)
        ringkas.addView(barisStat)

        val barisStatSphp = Ui.row(this)
        val m1 = statCard("MASUK")
        val m2 = statCard("KELUAR")
        val m3 = statCard("SISA")
        statMasuk = m1.second
        statKeluar = m2.second
        statSisa = m3.second
        barisStatSphp.addView(m1.first)
        barisStatSphp.addView(m2.first)
        barisStatSphp.addView(m3.first)
        barisStatSphpLayout = barisStatSphp
        ringkas.addView(barisStatSphp)
        root.addView(ringkas)

        // Form
        val form = Ui.card(this)
        form.addView(Ui.title(this, "INPUT HARIAN"))

        form.addView(Ui.section(this, "TANGGAL"))
        tanggalButton = Button(this).apply {
            text = tanggal
            isAllCaps = false
            textSize = 14f
            setTextColor(Ui.PRIMARY)
            background = Ui.pressable(Ui.ACCENT_LIGHT, 10f, Ui.ACCENT)
            minimumHeight = dp(this@MainActivity, 46f)
            setOnClickListener { pilihTanggal() }
        }
        form.addView(tanggalButton)

        form.addView(Ui.section(this, "TOTAL HASIL REBAG (akumulasi)"))
        totalEdit = Ui.input(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            isEnabled = false
            setTextColor(Ui.PRIMARY)
            background = Ui.rounded(Ui.ACCENT_LIGHT, 10f, Ui.ACCENT)
        }
        form.addView(totalEdit)

        form.addView(Ui.section(this, "JUMLAH KOLI PER HARI"))
        koliEdit = Ui.input(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "0"
        }
        form.addView(koliEdit)
        koliEdit.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { hitung() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

        kuantumTotalText = Ui.hint(this, "Kuantum total rebag: 0 kg")
        form.addView(kuantumTotalText)
        kuantumText = Ui.hint(this, "Kuantum koli hari ini: 0 kg")
        form.addView(kuantumText)

        form.addView(Ui.section(this, "LOKASI TUMPUKAN"))
        lokasiSpinner = Spinner(this)
        lokasiSpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, LOKASI
        ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        form.addView(lokasiSpinner)
        form.addView(Ui.hint(this, "Pilih A01.1.1 s/d D04.1.1"))

        form.addView(Ui.row(this,
            Ui.button(this, labelSimpan(mode), true) { simpanJenis(false) }
                .also { simpanRebagButton = it },
            Ui.button(this, "Tarik Data", false) { tarik() }
        ))
        root.addView(form)

        // Kalkulator tanggal
        val kalkulator = Ui.card(this)
        kalkulator.addView(Ui.title(this, "KALKULATOR TANGGAL"))
        kalkulator.addView(Ui.section(this, "Pilih tanggal (ketuk untuk memilih)"))
        kalkulatorPilihLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        kalkulator.addView(kalkulatorPilihLayout)
        kalkulatorTotalText = Ui.label(this, "Belum ada tanggal dipilih.")
        kalkulator.addView(kalkulatorTotalText)
        kalkulator.addView(Ui.section(this, "Tambah koli per tanggal"))
        kalkulatorEntriLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        kalkulator.addView(kalkulatorEntriLayout)
        kalkulatorTotalTambahanText = Ui.label(this, "TOTAL TAMBAHAN: 0 koli • 0 kg")
        kalkulator.addView(kalkulatorTotalTambahanText)
        kalkulator.addView(Ui.row(this,
            Ui.button(this, "+ Tambah Tanggal", false) {
                kalkulatorEntri.add(TambahKoli(hariIni(), 0.0))
                renderKalkulatorEntri()
            },
            Ui.button(this, "Simpan Koli", true) { simpanKalkulator() }
        ))
        kalkulator.addView(Ui.hint(this,
            "Lokasi tumpukan mengikuti pilihan di Input Harian."))
        root.addView(kalkulator)

        // Kartu pengeluaran — tetap di dalam menu SPHP
        pengeluaranCard = Ui.card(this)
        pengeluaranCard.addView(Ui.title(this, "PENGELUARAN"))
        pengeluaranCard.addView(Ui.hint(this, "Beras yang dikeluarkan mengurangi total akumulasi."))
        pengeluaranCard.addView(Ui.section(this, "TANGGAL PENGELUARAN"))
        tanggalKeluarButton = Button(this).apply {
            text = tanggalKeluar
            isAllCaps = false
            textSize = 14f
            setTextColor(Ui.DANGER)
            background = Ui.pressable(Ui.DANGER_LIGHT, 10f, Ui.DANGER)
            minimumHeight = dp(this@MainActivity, 46f)
            setOnClickListener { pilihTanggalKeluar() }
        }
        pengeluaranCard.addView(tanggalKeluarButton)
        pengeluaranCard.addView(Ui.section(this, "BERAS KELUAR"))
        keluarEdit = Ui.input(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "0"
        }
        pengeluaranCard.addView(keluarEdit)
        pengeluaranCard.addView(Ui.section(this, "KETERANGAN"))
        keluarKetEdit = Ui.input(this).apply {
            hint = "Misal: dibeli pak RT"
            isSingleLine = true
        }
        pengeluaranCard.addView(keluarKetEdit)
        keluarEdit.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { hitung() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        pengeluaranCard.addView(Ui.row(this,
            Ui.button(this, "Simpan Pengeluaran", true) { simpanJenis(true) }
        ).apply {
            setPadding(dp(this@MainActivity, 0f), dp(this@MainActivity, 6f),
                dp(this@MainActivity, 0f), dp(this@MainActivity, 0f))
        })
        root.addView(pengeluaranCard)

        // Clear data (hanya data lokal + sheet)
        val clearData = Ui.card(this)
        clearData.addView(Ui.title(this, "HAPUS DATA"))
        clearData.addView(Ui.label(this, "Hapus semua baris yang sudah direkam di sheet dan penyimpanan lokal. Aksi ini tidak terbalik."))
        clearData.addView(Ui.row(this,
            Ui.button(this, "Hapus Semua", true) { hapusSemua() }.apply {
                setTextColor(Ui.DANGER)
                background = Ui.pressable(Ui.DANGER_LIGHT, 10f, Ui.DANGER)
            },
            Ui.button(this, "Ekspor CSV", false) { eksporCsv() }
        ))
        clearData.addView(Ui.title(this, "HAPUS PER RENTANG TANGGAL"))
        clearData.addView(Ui.row(this,
            Ui.button(this, "Dari: $rentangDari", false) { pilihTanggalRentang(true) }
                .also { rentangDariButton = it },
            Ui.button(this, "Sampai: $rentangSampai", false) { pilihTanggalRentang(false) }
                .also { rentangSampaiButton = it }
        ))
        clearData.addView(Ui.row(this,
            Ui.button(this, "Hapus Rentang Tanggal", true) { hapusRentang() }.apply {
                setTextColor(Ui.DANGER)
                background = Ui.pressable(Ui.DANGER_LIGHT, 10f, Ui.DANGER)
            }
        ))
        clearData.addView(Ui.row(this,
            Ui.button(this, "Ekspor Excel", false) { eksporExcel() }
        ))
        clearData.addView(Ui.row(this,
            Ui.button(this, "Simpan Excel", false) { simpanExcelKeDownload() },
            Ui.button(this, "Simpan CSV", false) { simpanCsvKeDownload() },
            Ui.button(this, "Impor File", false) { pilihFileImpor() }
        ))
        clearData.addView(Ui.hint(this, "Simpan menulis file langsung ke folder Downloads."))
        root.addView(clearData)

        // Daftar rebag harian
        val daftar = Ui.card(this)
        daftar.addView(Ui.title(this, "DATA REBAG HARIAN"))
        daftar.addView(Ui.hint(this, "Ketuk baris untuk edit • tombol Hapus menghapus data"))
        cariEdit = Ui.input(this).apply {
            hint = "Cari tanggal / lokasi / keterangan"
            isSingleLine = true
            textSize = 13f
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { refresh() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        daftar.addView(cariEdit)
        daftarLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        daftar.addView(daftarLayout)
        root.addView(daftar)

        // Daftar pengeluaran (hanya SPHP)
        daftarKeluarCard = Ui.card(this)
        daftarKeluarCard.addView(Ui.title(this, "DATA PENGELUARAN"))
        daftarKeluarCard.addView(Ui.hint(this, "Baris beras keluar (angka negatif di sheet)."))
        daftarKeluarLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        daftarKeluarCard.addView(daftarKeluarLayout)
        root.addView(daftarKeluarCard)

        // Rekap per tanggal (dipakai di kedua mode)
        keluarRingkasCard = Ui.card(this)
        keluarRingkasCard.addView(Ui.title(this, "REKAP PER TANGGAL"))
        keluarRingkasLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        keluarRingkasCard.addView(keluarRingkasLayout)
        keluarRingkasCard.addView(Ui.row(this,
            Ui.button(this, "Simpan Rekap", false) { simpanRekap() },
            Ui.button(this, "Bagikan Rekap", false) { bagikanRekap() }
        ))
        root.addView(keluarRingkasCard)

        rows = muatRows()
        sheetTerakhir = tabPemasukanAktif()
        muatDraft()
        refresh()
        hitung()
        updateModeUi()

        val lokalSaja = modeStandalone()
        if (!lokalSaja && prefs.getBoolean("autoUpdate", true)) {
            UpdateManager(this).cek(false)
        }

        val notifAktif = !lokalSaja && DataBaruWorker.notifikasiAktif(prefs)
        if (notifAktif && Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS), 771
            )
        }
        if (notifAktif) DataBaruWorker.jadwalkan(this)
        else DataBaruWorker.batalkan(this)
        perbaruiIndikatorAntrean()
        val firstCreate = savedInstanceState == null
        if (!lokalSaja && harusTarikOtomatis(
                intent.getBooleanExtra(DataBaruWorker.EXTRA_TARIK, false),
                firstCreate
            )
        ) {
            tarik()
            intent.removeExtra(DataBaruWorker.EXTRA_TARIK)
        }
    }

    override fun onPause() {
        simpanDraft()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        val temaBerubah = gelapTerakhir != null &&
            gelapTerakhir != prefs.getBoolean("tema_gelap", false)
        val standaloneBerubah = standaloneTerakhir != null &&
            standaloneTerakhir != modeStandalone()
        if (temaBerubah || standaloneBerubah) {
            recreate()
            return
        }
        val sheet = tabPemasukanAktif()
        val lama = sheetTerakhir
        if (lama != null && sheetBerubah(lama, sheet)) muatUlangSheet()
        else sheetTerakhir = sheet
    }

    private fun muatUlangSheet() {
        val sheet = tabPemasukanAktif()
        sheetTerakhir = sheet
        resetKalkulator()
        rows = muatRows()
        muatDraft()
        refresh()
        hitung()
        perbaruiBaseline()
        statusText.text = "Sheet '$sheet' dimuat."
    }

    private fun resetKalkulator() {
        kalkulatorDipilih.clear()
        kalkulatorEntri.clear()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        val diterima = intent ?: return
        if (diterima.getBooleanExtra(DataBaruWorker.EXTRA_TARIK, false)) {
            tarik()
            diterima.removeExtra(DataBaruWorker.EXTRA_TARIK)
        }
    }

    private fun simpanDraft() {
        val d = JSONObject()
            .put("koli", koliEdit.text.toString())
            .put("keluar", keluarEdit.text.toString())
            .put("keterangan", keluarKetEdit.text.toString())
            .put("tanggal", tanggal)
            .put("tanggalKeluar", tanggalKeluar)
            .put("lokasi", lokasiSpinner.selectedItem.toString())
        prefs.edit().putString(draftKeyAktif(), d.toString()).apply()
    }

    private fun muatDraft() {
        val teks = prefs.getString(draftKeyAktif(), null)
            ?: if (RebagMode.key(mode) == RebagMode.SPHP &&
                   tabPemasukanAktif() == RebagMode.SPHP_TAB)
                prefs.getString(RebagMode.draftKey(mode), null) else null
        if (teks.isNullOrBlank()) {
            koliEdit.setText("")
            keluarEdit.setText("")
            keluarKetEdit.setText("")
            tanggal = hariIni()
            tanggalKeluar = hariIni()
            tanggalButton.text = tanggal
            tanggalKeluarButton.text = tanggalKeluar
            lokasiSpinner.setSelection(0)
            return
        }
        try {
            val d = JSONObject(teks)
            koliEdit.setText(d.optString("koli", ""))
            keluarEdit.setText(d.optString("keluar", ""))
            keluarKetEdit.setText(d.optString("keterangan", ""))
            tanggal = d.optString("tanggal", hariIni())
            tanggalKeluar = d.optString("tanggalKeluar", hariIni())
            tanggalButton.text = tanggal
            tanggalKeluarButton.text = tanggalKeluar
            val pos = LOKASI.indexOf(d.optString("lokasi", ""))
            lokasiSpinner.setSelection(if (pos >= 0) pos else 0)
        } catch (_: Exception) {
            koliEdit.setText("")
            keluarEdit.setText("")
            keluarKetEdit.setText("")
        }
    }

    private fun gantiMode(baru: String) {
        val next = RebagMode.key(baru)
        if (next == mode) return
        prefs.edit().putString(rowsKeyAktif(), rows.toString()).apply()
        simpanDraft()
        mode = next
        sheetTerakhir = tabPemasukanAktif()
        resetKalkulator()
        prefs.edit().putString("mode", mode).apply()
        rows = muatRows()
        muatDraft()
        refresh()
        hitung()
        updateModeUi()
        statusText.text = "Mode: ${RebagMode.label(mode)}."
    }

    private fun updateModeUi() {
        val banpangAktif = mode == RebagMode.BANPANG
        btnBanpang.background = Ui.pressable(
            if (banpangAktif) Ui.ACCENT else Ui.SURFACE, 10f,
            if (banpangAktif) null else Ui.ACCENT
        )
        btnBanpang.setTextColor(if (banpangAktif) Ui.ON_ACCENT else Ui.ACCENT_DARK)
        btnSphp.background = Ui.pressable(
            if (banpangAktif) Ui.SURFACE else Ui.ACCENT, 10f,
            if (banpangAktif) Ui.ACCENT else null
        )
        btnSphp.setTextColor(if (banpangAktif) Ui.ACCENT_DARK else Ui.ON_ACCENT)
        val sphpAktif = !banpangAktif
        if (::pengeluaranCard.isInitialized) {
            pengeluaranCard.visibility = if (sphpAktif) View.VISIBLE else View.GONE
        }
        if (::daftarKeluarCard.isInitialized) {
            daftarKeluarCard.visibility = if (sphpAktif) View.VISIBLE else View.GONE
        }
        if (::barisStatSphpLayout.isInitialized) {
            barisStatSphpLayout.visibility = if (sphpAktif) View.VISIBLE else View.GONE
        }
        if (::simpanRebagButton.isInitialized) {
            simpanRebagButton.text = labelSimpan(mode)
        }
    }

    private fun statCard(label: String): Pair<LinearLayout, TextView> {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rounded(Ui.ACCENT_LIGHT, 12f)
            setPadding(dp(this@MainActivity, 8f), dp(this@MainActivity, 10f),
                dp(this@MainActivity, 8f), dp(this@MainActivity, 10f))
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(context, 6f) }
        }
        box.addView(TextView(this).apply {
            text = label
            textSize = 10f
            isSingleLine = true
            setAutoSizeTextTypeUniformWithConfiguration(
                8, 10, 1, android.util.TypedValue.COMPLEX_UNIT_SP
            )
            setTextColor(Ui.MUTED)
        })
        val nilai = TextView(this).apply {
            text = "0"
            textSize = 18f
            setTextColor(Ui.SURFACE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            maxLines = 1
            setAutoSizeTextTypeUniformWithConfiguration(
                8, 18, 1, android.util.TypedValue.COMPLEX_UNIT_SP
            )
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val sorotan = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rounded(Ui.ACCENT_DARK, 10f)
            setPadding(dp(context, 4f), dp(context, 4f), dp(context, 4f), dp(context, 4f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(context, 6f) }
            addView(nilai)
        }
        box.addView(sorotan)
        return box to nilai
    }

    private fun pilihTanggal() {
        val cal = Calendar.getInstance()
        try {
            val p = tanggal.split("-").map { it.toInt() }
            cal.set(p[2], p[1] - 1, p[0])
        } catch (_: Exception) {}
        DatePickerDialog(
            this, { _, y, m, d ->
                tanggal = "%02d-%02d-%04d".format(d, m + 1, y)
                tanggalButton.text = tanggal
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun pilihTanggalKeluar() {
        val cal = Calendar.getInstance()
        try {
            val p = tanggalKeluar.split("-").map { it.toInt() }
            cal.set(p[2], p[1] - 1, p[0])
        } catch (_: Exception) {}
        DatePickerDialog(
            this, { _, y, m, d ->
                tanggalKeluar = "%02d-%02d-%04d".format(d, m + 1, y)
                tanggalKeluarButton.text = tanggalKeluar
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun perbaruiBaseline() {
        val (m, k) = hitungJumlahPerTab(rows, mode, tabKeluarAktif())
        simpanBaseline(this, mode, m, k, tabPemasukanAktif())
    }

    private fun totalSebelumnya(): Double = totalSebelumnya(rows)

    private fun hitung() {
        val koli = angka(koliEdit.text.toString())
        val keluar = angka(keluarEdit.text.toString())
        val delta = nettoKoli(mode, koli, keluar)
        val total = pratinjauTotal(totalSebelumnya(), koli, keluar)
        totalEdit.setText(rapih(total))
        kuantumTotalText.text = "Kuantum total rebag: ${rapih(total * RebagMode.pengali(mode))} kg"
        kuantumText.text = "Kuantum koli hari ini: ${rapih(delta * RebagMode.pengali(mode))} kg"
    }

    private fun simpanJenis(keluarSaja: Boolean) {
        if (modeStandalone()) {
            simpanJenisLanjut(keluarSaja)
            return
        }
        post("cekbaru", JSONArray()) { resp, _ ->
            if (!resp.optBoolean("ok")) {
                simpanJenisLanjut(keluarSaja)
                return@post
            }
            val (lokalMasuk, lokalKeluar) = hitungJumlahPerTab(
                rows, mode, tabKeluarAktif())
            if (adaKonflik(lokalMasuk, lokalKeluar,
                    resp.optInt("masuk"), resp.optInt("keluar"))
            ) {
                AlertDialog.Builder(this)
                    .setTitle("Data sheet berubah")
                    .setMessage("Ada baris baru dari perangkat lain. Tarik data dulu supaya tidak tertimpa?")
                    .setPositiveButton("Tarik Data") { _, _ -> tarik() }
                    .setNegativeButton("Tetap kirim") { _, _ -> simpanJenisLanjut(keluarSaja) }
                    .show()
            } else {
                simpanJenisLanjut(keluarSaja)
            }
        }
    }

    private fun simpanJenisLanjut(keluarSaja: Boolean) {
        val teks = koliEdit.text.toString().trim()
        val teksKeluar = keluarEdit.text.toString().trim()
        if (keluarSaja && teksKeluar.isEmpty()) {
            statusText.text = "Isi Beras Keluar dulu."
            return
        }
        if (!keluarSaja && teks.isEmpty()) {
            statusText.text = "Isi Jumlah Koli per Hari dulu."
            return
        }
        val koli = if (keluarSaja) 0.0 else angka(teks)
        val keluar = if (keluarSaja) angka(teksKeluar) else 0.0
        val deltas = deltasSimpan(mode, koli, keluar)
        if (deltas.isEmpty()) {
            statusText.text = "Isi jumlah lebih dari 0."
            return
        }
        val tanggalDipakai = if (keluarSaja) tanggalKeluar else tanggal
        val keteranganDipakai = if (keluarSaja)
            bersihkanKeterangan(keluarKetEdit.text.toString()) else ""
        var saldo = totalSebelumnya()
        val pengali = RebagMode.pengali(mode)
        val noAwal = noBerikutnya(
            rows, mode, tabPemasukanAktif(), keluarSaja, tabKeluarAktif())
        val baru = JSONArray()
        for ((e, h) in deltas) {
            saldo += e
            val baris = JSONArray()
                .put((noAwal + baru.length()).toString())
                .put(tanggalDipakai)
                .put(rapih(saldo))
                .put(rapih(saldo * pengali))
                .put(rapih(e))
                .put(rapih(e * pengali))
                .put(if (h > 0) "KELUAR" else lokasiSpinner.selectedItem.toString())
                .put(rapih(h))
                .put(keteranganDipakai)
            rows.put(baris)
            baru.put(baris)
        }
        prefs.edit().putString(rowsKeyAktif(), rows.toString()).apply()
        if (keluarSaja) {
            keluarEdit.setText("")
            keluarKetEdit.setText("")
        } else koliEdit.setText("")
        simpanDraft()
        refresh()
        hitung()
        perbaruiBaseline()

        if (keluarSaja) {
            post("tambah", baru, ekstraTab(tabKeluarAktif(), tabKeluarAktif())) { resp, _ ->
                if (!resp.optBoolean("ok")) {
                    statusText.text = pesanGagal(resp.optString("error"))
                    return@post
                }
                post("setSaldo", JSONArray(),
                    ekstraSetSaldo(tabPemasukanAktif(), saldo, pengali)) { respS, _ ->
                    statusText.text = if (respS.optBoolean("ok"))
                        "Terkirim ${resp.optInt("count")} baris ke sheet."
                    else pesanGagal(respS.optString("error"))
                }
            }
        } else {
            post("tambah", baru) { resp, _ ->
                statusText.text = if (resp.optBoolean("ok"))
                    "Terkirim ${resp.optInt("count")} baris ke sheet."
                else pesanGagal(resp.optString("error"))
            }
        }
    }

    private fun tarik() {
        if (modeStandalone()) {
            statusText.text = "Mode standalone: data diambil dari penyimpanan lokal."
            refresh()
            hitung()
            return
        }
        post("baca", JSONArray()) { resp, reqMode ->
            if (!resp.optBoolean("ok")) {
                if (mode == reqMode) statusText.text = pesanGagal(resp.optString("error"))
                return@post
            }
            val baru = terapkanBacaan(
                resp.optJSONArray("rows") ?: JSONArray(), reqMode, true
            )
            if (RebagMode.key(mode) != RebagMode.SPHP || reqMode != mode) {
                if (reqMode == mode) statusText.text = "Ditarik $baru baris baru dari sheet."
                return@post
            }
            post("bacaPengeluaran", JSONArray(), ekstraTab(tabKeluarAktif(), tabKeluarAktif())) { respK, reqModeK ->
                if (reqModeK != mode) return@post
                if (!respK.optBoolean("ok")) {
                    statusText.text = "Ditarik $baru baris baru dari sheet. (pengeluaran gagal)"
                    return@post
                }
                val baruK = terapkanBacaan(
                    respK.optJSONArray("rows") ?: JSONArray(), reqModeK, false
                )
                // Baris pengeluaran dari sheet tidak membawa saldo; hitung ulang
                // setelah kedua tab digabung supaya SISA tidak menjadi 0.
                rehitungSaldo(rows, mode)
                prefs.edit().putString(rowsKeyAktif(), rows.toString()).apply()
                refresh()
                hitung()
                statusText.text = "Ditarik ${baru + baruK} baris baru dari sheet."
            }
        }
    }

    private fun terapkanBacaan(
        data: JSONArray, reqMode: String, ganti: Boolean
    ): Int {
        // Mode lain tidak boleh ditimpa. Mode aktif dibangun ulang dari sheet
        // supaya baris lama yang sudah tidak ada tidak ikut terbawa.
        val target = if (reqMode != mode)
            JSONArray(prefs.getString(rowsKeyUntuk(reqMode), null)
                ?: RebagMode.rowsAwal(reqMode, prefs.getString("rows", null)))
        else if (ganti) JSONArray()
        else rows

        val baru = terapkanBarisBacaan(data, target)
        // Baris sheet yang baru ditarik menggantikan versi lokal yang basi,
        // supaya penjumlahan koli tidak dobol.
        val terakhir = LinkedHashMap<String, JSONArray>()
        for (i in 0 until target.length()) {
            val b = target.optJSONArray(i) ?: continue
            // No sekarang urut per tab, jadi No saja bisa bentrok antar tab.
            terakhir[kunciBaris(b, reqMode)] = b
        }
        while (target.length() > 0) target.remove(target.length() - 1)
        val urut = gabungBaris(JSONArray().apply {
            terakhir.values.forEach { put(it) }
        }, JSONArray())
        for (i in 0 until urut.length()) target.put(urut.optJSONArray(i))

        prefs.edit().putString(rowsKeyUntuk(reqMode), target.toString()).apply()
        if (reqMode == mode) {
            rows = target
            refresh()
            hitung()
            perbaruiBaseline()
        }
        return baru
    }

    private fun barisRekap(
        teks: List<String>, ukuran: Float, tebal: Boolean
    ): LinearLayout {
        val baris = Ui.row(this, *teks.map { isi ->
            TextView(this).apply {
                text = isi
                textSize = ukuran
                setTextColor(if (tebal) Ui.ACCENT_DARK else Ui.TEXT)
                if (tebal) setTypeface(null, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                )
            }
        }.toTypedArray())
        baris.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        return baris
    }

    private fun refresh() {
        daftarLayout.removeAllViews()
        if (::daftarKeluarLayout.isInitialized) daftarKeluarLayout.removeAllViews()
        var hasil = 0.0
        var koli = 0.0
        val nilai = ArrayList<Double>()
        for (i in 0 until rows.length()) {
            val b = normalisasiBaris(rows.optJSONArray(i) ?: continue)
            var masuk = angka(b.optString(4))
            var keluar = angka(b.optString(7))
            if (mode == RebagMode.SPHP && masuk < 0) {
                keluar = -masuk
                masuk = 0.0
            }
            val netto = masuk - keluar
            koli += netto
            nilai.add(netto)
        }
        val query = if (::cariEdit.isInitialized) cariEdit.text.toString() else ""
        val tampil = filterRows(rows, query)
        for (i in 0 until tampil.length()) {
            val mentah = tampil.optJSONArray(i) ?: continue
            val b = normalisasiBaris(mentah)
            val keluar = angka(b.optString(7))
            val asli = (0 until rows.length())
                .firstOrNull { rows.optJSONArray(it) === mentah } ?: i
            if (mode == RebagMode.SPHP && keluar > 0)
                daftarKeluarLayout.addView(barisView(b, asli))
            else
                daftarLayout.addView(barisView(b, asli))
        }
        hasil = if (rows.length() > 0)
            angka(rows.optJSONArray(rows.length() - 1)?.optString(2)) else 0.0
        statTotal.text = rapih(hasil)
        statKuantum.text = rapih(hasil * RebagMode.pengali(mode))
        statKoli.text = rapih(koli)
        if (daftarLayout.childCount == 0) {
            daftarLayout.addView(Ui.hint(this, "Belum ada data."))
        }
        if (::daftarKeluarLayout.isInitialized && daftarKeluarLayout.childCount == 0) {
            daftarKeluarLayout.addView(Ui.hint(this, "Belum ada pengeluaran."))
        }
        val s = statSphp(nilai)
        statMasuk.text = rapih(s.first)
        statKeluar.text = rapih(s.second)
        statSisa.text = rapih(s.third)

        keluarRingkasLayout.removeAllViews()
        val rekap = rekapPerTanggal(rows, mode)
        keluarRingkasLayout.addView(barisRekap(labelKolomRekap(mode), 10f, true))
        if (rekap.isEmpty()) {
            keluarRingkasLayout.addView(Ui.hint(this, "Belum ada data."))
        } else {
            for (r in rekap) {
                val nilaiBaris = if (mode == RebagMode.SPHP)
                    listOf(r.tanggal, rapih(r.masuk), rapih(r.keluar), rapih(r.kuantum))
                else
                    listOf(r.tanggal, rapih(r.masuk), rapih(r.kuantum))
                keluarRingkasLayout.addView(barisRekap(nilaiBaris, 11f, false))
            }
        }
        perbaruiIndikatorAntrean()
        renderKalkulator()
    }

    private fun renderKalkulator() {
        if (!::kalkulatorPilihLayout.isInitialized) return
        val rekap = rekapPerTanggal(rows, mode)
        val tanggalAda = rekap.map { it.tanggal }.toSet()
        kalkulatorDipilih.retainAll(tanggalAda)
        kalkulatorPilihLayout.removeAllViews()
        if (rekap.isEmpty()) {
            kalkulatorPilihLayout.addView(Ui.hint(this, "Belum ada tanggal."))
        } else {
            for (r in rekap) {
                val dipilih = r.tanggal in kalkulatorDipilih
                val netto = r.masuk - r.keluar
                var teks = "${r.tanggal} → ${rapih(netto)} koli • ${rapih(r.kuantum)} kg"
                if (RebagMode.key(mode) == RebagMode.SPHP && r.keluar > 0) {
                    teks += " (masuk ${rapih(r.masuk)}, keluar ${rapih(r.keluar)})"
                }
                if (dipilih) teks = "✓ $teks"
                kalkulatorPilihLayout.addView(Button(this).apply {
                    text = teks
                    isAllCaps = false
                    textSize = 12f
                    gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
                    setTextColor(if (dipilih) Ui.ON_ACCENT else Ui.TEXT)
                    background = Ui.pressable(
                        if (dipilih) Ui.ACCENT else Ui.SURFACE, 10f,
                        if (dipilih) null else Ui.LINE
                    )
                    minimumHeight = dp(this@MainActivity, 44f)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(this@MainActivity, 4f) }
                    setOnClickListener {
                        if (!kalkulatorDipilih.remove(r.tanggal)) kalkulatorDipilih.add(r.tanggal)
                        renderKalkulator()
                    }
                })
            }
        }
        val total = totalTanggalTerpilih(rekap, kalkulatorDipilih)
        kalkulatorTotalText.text = if (kalkulatorDipilih.isEmpty())
            "Belum ada tanggal dipilih."
        else "TOTAL TERPILIH: ${rapih(total.first)} koli • ${rapih(total.second)} kg"
        renderKalkulatorEntri()
    }

    private fun renderKalkulatorEntri() {
        if (!::kalkulatorEntriLayout.isInitialized) return
        kalkulatorEntriLayout.removeAllViews()
        val pengali = RebagMode.pengali(mode)
        for (i in kalkulatorEntri.indices) {
            val entri = kalkulatorEntri[i]
            val kotak = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = Ui.rounded(Ui.BG, 10f, Ui.LINE)
                setPadding(dp(this@MainActivity, 10f), dp(this@MainActivity, 8f),
                    dp(this@MainActivity, 10f), dp(this@MainActivity, 8f))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(this@MainActivity, 6f) }
            }
            val barisAtas = Ui.row(this)
            val tombolTanggal = Button(this).apply {
                text = entri.tanggal
                isAllCaps = false
                textSize = 13f
                setTextColor(Ui.ACCENT_DARK)
                background = Ui.pressable(Ui.ACCENT_LIGHT, 10f, Ui.ACCENT)
                minimumHeight = dp(this@MainActivity, 44f)
                layoutParams = LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                )
                setOnClickListener { pilihTanggalKalkulator(i) }
            }
            barisAtas.addView(tombolTanggal)
            barisAtas.addView(Ui.chip(this, "Hapus", true) {
                if (i in kalkulatorEntri.indices) {
                    kalkulatorEntri.removeAt(i)
                    renderKalkulatorEntri()
                }
            })
            kotak.addView(barisAtas)

            val barisBawah = Ui.row(this)
            val kuantumLabel = TextView(this).apply {
                text = "Kuantum: ${rapih(entri.koli * pengali)} kg"
                textSize = 12f
                setTextColor(Ui.ACCENT_DARK)
                setTypeface(null, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { leftMargin = dp(this@MainActivity, 8f) }
            }
            val koliInput = Ui.input(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                hint = "0"
                if (entri.koli > 0) setText(rapih(entri.koli))
                layoutParams = LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                )
                addTextChangedListener(object : TextWatcher {
                    override fun afterTextChanged(s: Editable?) {
                        if (i !in kalkulatorEntri.indices) return
                        val nilai = angka(s?.toString())
                        kalkulatorEntri[i] = kalkulatorEntri[i].copy(koli = nilai)
                        kuantumLabel.text = "Kuantum: ${rapih(nilai * pengali)} kg"
                        perbaruiTotalTambahan()
                    }
                    override fun beforeTextChanged(
                        s: CharSequence?, a: Int, b: Int, c: Int
                    ) {}
                    override fun onTextChanged(
                        s: CharSequence?, a: Int, b: Int, c: Int
                    ) {}
                })
            }
            barisBawah.addView(koliInput)
            barisBawah.addView(kuantumLabel)
            kotak.addView(barisBawah)
            kalkulatorEntriLayout.addView(kotak)
        }
        perbaruiTotalTambahan()
    }

    private fun perbaruiTotalTambahan() {
        if (!::kalkulatorTotalTambahanText.isInitialized) return
        val total = totalTambahanKoli(kalkulatorEntri, mode)
        kalkulatorTotalTambahanText.text =
            "TOTAL TAMBAHAN: ${rapih(total.first)} koli • ${rapih(total.second)} kg"
    }

    private fun pilihTanggalKalkulator(index: Int) {
        if (index !in kalkulatorEntri.indices) return
        val cal = Calendar.getInstance()
        try {
            val p = kalkulatorEntri[index].tanggal.split("-").map { it.toInt() }
            cal.set(p[2], p[1] - 1, p[0])
        } catch (_: Exception) {}
        DatePickerDialog(
            this, { _, y, m, d ->
                if (index !in kalkulatorEntri.indices) return@DatePickerDialog
                val tgl = "%02d-%02d-%04d".format(d, m + 1, y)
                kalkulatorEntri[index] = kalkulatorEntri[index].copy(tanggal = tgl)
                renderKalkulatorEntri()
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun simpanKalkulator() {
        if (kalkulatorEntri.none { it.koli > 0 }) {
            statusText.text = "Isi koli lebih dari 0 untuk minimal satu tanggal."
            return
        }
        if (modeStandalone()) {
            simpanKalkulatorLanjut()
            return
        }
        post("cekbaru", JSONArray()) { resp, _ ->
            if (!resp.optBoolean("ok")) {
                simpanKalkulatorLanjut()
                return@post
            }
            val (lokalMasuk, lokalKeluar) = hitungJumlahPerTab(
                rows, mode, tabKeluarAktif())
            if (adaKonflik(lokalMasuk, lokalKeluar,
                    resp.optInt("masuk"), resp.optInt("keluar"))
            ) {
                AlertDialog.Builder(this)
                    .setTitle("Data sheet berubah")
                    .setMessage("Ada baris baru dari perangkat lain. Tarik data dulu supaya tidak tertimpa?")
                    .setPositiveButton("Tarik Data") { _, _ -> tarik() }
                    .setNegativeButton("Tetap kirim") { _, _ -> simpanKalkulatorLanjut() }
                    .show()
            } else {
                simpanKalkulatorLanjut()
            }
        }
    }

    private fun simpanKalkulatorLanjut() {
        val baru = tambahBarisKalkulator(
            rows, mode, kalkulatorEntri.toList(),
            lokasiSpinner.selectedItem.toString(),
            tabPemasukanAktif(), tabKeluarAktif()
        )
        if (baru.length() == 0) {
            statusText.text = "Isi koli lebih dari 0 untuk minimal satu tanggal."
            return
        }
        kalkulatorEntri.clear()
        prefs.edit().putString(rowsKeyAktif(), rows.toString()).apply()
        refresh()
        hitung()
        perbaruiBaseline()
        statusText.text = "Menyimpan ${baru.length()} baris kalkulator..."
        post("tambah", baru) { resp, _ ->
            statusText.text = if (resp.optBoolean("ok"))
                "Terkirim ${resp.optInt("count")} baris ke sheet."
            else pesanGagal(resp.optString("error"))
        }
    }

    private fun barisView(mentah: JSONArray, index: Int): LinearLayout {
        val b = normalisasiBaris(mentah)
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
            )
        }
        info.addView(TextView(this).apply {
            text = "${b.optString(0)}. ${normalisasiTanggal(b.optString(1))} • ${b.optString(6)}"
            textSize = 13f
            setTextColor(Ui.TEXT)
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        var masuk = angka(b.optString(4))
        var keluar = angka(b.optString(7))
        if (mode == RebagMode.SPHP && masuk < 0) {
            keluar = -masuk
            masuk = 0.0
        }
        info.addView(TextView(this).apply {
            text = teksNilaiBaris(mode, masuk, keluar, angka(b.optString(2)))
            textSize = 14f
            setTextColor(Ui.ACCENT_DARK)
            setTypeface(null, android.graphics.Typeface.BOLD)
            background = Ui.rounded(Ui.ACCENT_LIGHT, 8f)
            setPadding(dp(context, 8f), dp(context, 4f), dp(context, 8f), dp(context, 4f))
        })
        val catatan = b.optString(8).trim()
        if (catatan.isNotEmpty()) {
            info.addView(TextView(this).apply {
                text = catatan
                textSize = 12f
                setTextColor(Ui.MUTED)
            })
        }
        return Ui.row(
            this, info,
            Ui.chip(this, "Ubah") { editBaris(index) },
            Ui.chip(this, "Hapus", true) { konfirmasiHapus(index) }
        ).apply {
            background = Ui.pressable(Ui.SURFACE, 10f, Ui.LINE)
            setPadding(dp(context, 10f), dp(context, 8f), dp(context, 10f), dp(context, 8f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(context, 6f) }
        }
    }

    private fun rehitungTotal() {
        rehitungSaldo(rows, mode)
    }

    private fun editBaris(index: Int) {
        val lama = normalisasiBaris(rows.optJSONArray(index) ?: return)
        var tgl = lama.optString(1)

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(this@MainActivity, 20f), dp(this@MainActivity, 16f),
                dp(this@MainActivity, 20f), dp(this@MainActivity, 8f))
        }
        box.addView(Ui.section(this, "TANGGAL"))
        val tglBtn = Button(this).apply {
            text = tgl
            isAllCaps = false
            textSize = 14f
            setTextColor(Ui.ACCENT_DARK)
            background = Ui.pressable(Ui.ACCENT_LIGHT, 10f, Ui.ACCENT)
            minimumHeight = dp(this@MainActivity, 48f)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                val cal = Calendar.getInstance()
                try {
                    val p = tgl.split("-").map { it.toInt() }
                    cal.set(p[2], p[1] - 1, p[0])
                } catch (_: Exception) {}
                DatePickerDialog(
                    this@MainActivity, { _, y, m, d ->
                        tgl = "%02d-%02d-%04d".format(d, m + 1, y)
                        text = tgl
                    },
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
        }
        box.addView(tglBtn)

        var masukLama = angka(lama.optString(4))
        var keluarLama = angka(lama.optString(7))
        if (mode == RebagMode.SPHP && masukLama < 0) {
            keluarLama = -masukLama
            masukLama = 0.0
        }
        val editKeluar = mode == RebagMode.SPHP && keluarLama > 0
        val koliEditDialog: EditText? = if (editKeluar) null else Ui.input(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(rapih(masukLama))
            hint = "0"
        }
        if (koliEditDialog != null) {
            box.addView(Ui.section(this, "JUMLAH KOLI PER HARI"))
            box.addView(koliEditDialog)
        }
        val keluarEditDialog: EditText? = if (editKeluar) Ui.input(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(rapih(keluarLama))
            hint = "0"
        } else null
        if (keluarEditDialog != null) {
            box.addView(Ui.section(this, "BERAS KELUAR PER HARI"))
            box.addView(keluarEditDialog)
        }
        val ketEditDialog: EditText? = if (editKeluar) Ui.input(this).apply {
            setText(lama.optString(8))
            hint = "Keterangan"
            isSingleLine = true
        } else null
        if (ketEditDialog != null) {
            box.addView(Ui.section(this, "KETERANGAN"))
            box.addView(ketEditDialog)
        }

        box.addView(Ui.section(this, "LOKASI TUMPUKAN"))
        val lokasiDialog = Spinner(this)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, LOKASI)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        lokasiDialog.adapter = adapter
        val pos = LOKASI.indexOf(lama.optString(6))
        if (pos >= 0) lokasiDialog.setSelection(pos)
        box.addView(lokasiDialog)
        box.addView(Ui.hint(this, "Total dan kuantum dihitung ulang otomatis."))

        AlertDialog.Builder(this)
            .setTitle("Edit data")
            .setView(box)
            .setPositiveButton("Simpan") { _, _ ->
                val teks = koliEditDialog?.text?.toString()?.trim().orEmpty()
                val teksKeluar = keluarEditDialog?.text?.toString()?.trim().orEmpty()
                if (teks.isEmpty() && teksKeluar.isEmpty()) {
                    statusText.text = "Isi jumlah koli atau beras keluar dulu."
                    return@setPositiveButton
                }
                val eBaru = angka(teks)
                val hBaru = angka(teksKeluar)
                val ketBaru = if (editKeluar)
                    bersihkanKeterangan(ketEditDialog?.text?.toString()) else ""
                val baru = JSONArray()
                    .put(lama.optString(0))
                    .put(tgl)
                    .put("0").put(rapih(angka(lama.optString(2)) * RebagMode.pengali(mode)))
                    .put(rapih(eBaru)).put(rapih(eBaru * RebagMode.pengali(mode)))
                    .put(if (hBaru > 0) "KELUAR" else lokasiDialog.selectedItem.toString())
                    .put(rapih(hBaru))
                    .put(ketBaru)
                rows.put(index, baru)
                rehitungTotal()
                prefs.edit().putString(rowsKeyAktif(), rows.toString()).apply()
                refresh()
                hitung()
                perbaruiBaseline()
                statusText.text = "Baris diubah. Menyinkron ke sheet..."
                if (modeStandalone()) {
                    statusText.text = "Perubahan tersimpan di data lokal (mode standalone)."
                    return@setPositiveButton
                }
                val tabEdit = tabUntukBaris(
                    baru, mode, tabPemasukanAktif(), tabKeluarAktif())
                post("edit", JSONArray(),
                    JSONObject().put("lama", lama).put("baru", baru)
                        .put("sheet", tabEdit)
                ) { resp, _ ->
                    if (!resp.optBoolean("ok")) {
                        statusText.text = pesanGagal(resp.optString("error"))
                        return@post
                    }
                    if (tabEdit == tabKeluarAktif()) {
                        post("setSaldo", JSONArray(),
                            ekstraSetSaldo(
                                tabPemasukanAktif(), totalSebelumnya(),
                                RebagMode.pengali(mode)
                            )) { respS, _ ->
                            statusText.text = if (respS.optBoolean("ok"))
                                "Perubahan terkirim ke sheet."
                            else pesanGagal(respS.optString("error"))
                        }
                    } else statusText.text = "Perubahan terkirim ke sheet."
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun konfirmasiHapus(index: Int) {
        AlertDialog.Builder(this)
            .setTitle("Hapus baris")
            .setMessage(if (modeStandalone()) "Hapus baris ini dari data lokal?"
            else "Hapus baris ini juga dari sheet?")
            .setPositiveButton("Hapus") { _, _ ->
                val b = rows.optJSONArray(index)
                if (b != null) {
                    val tabHapus = tabUntukBaris(
                        b, mode, tabPemasukanAktif(), tabKeluarAktif())
                    rows.remove(index)
                    rehitungTotal()
                    prefs.edit().putString(rowsKeyAktif(), rows.toString()).apply()
                    refresh()
                    hitung()
                    perbaruiBaseline()
                    if (modeStandalone()) {
                        statusText.text = "Baris dihapus dari data lokal (mode standalone)."
                        return@setPositiveButton
                    }
                    post("hapus", JSONArray().put(b), ekstraTab(tabHapus)) { resp, _ ->
                        if (!resp.optBoolean("ok")) {
                            statusText.text = pesanGagal(resp.optString("error"))
                            return@post
                        }
                        if (tabHapus == tabKeluarAktif()) {
                            post("setSaldo", JSONArray(),
                                ekstraSetSaldo(
                                    tabPemasukanAktif(), totalSebelumnya(),
                                    RebagMode.pengali(mode)
                                )) { respS, _ ->
                                statusText.text = if (respS.optBoolean("ok"))
                                    "${resp.optInt("count")} baris dihapus dari sheet."
                                else pesanGagal(respS.optString("error"))
                            }
                        } else statusText.text =
                            "${resp.optInt("count")} baris dihapus dari sheet."
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun tabPemasukanAktif(): String = RebagMode.sheetTersimpan(
        RebagMode.key(mode),
        prefs.getString(RebagMode.sheetKey(mode), null),
        prefs.getString("sheetName", "REBAG HARIAN")
    )

    private fun tabKeluarAktif(): String {
        val k = RebagMode.key(mode)
        if (k != RebagMode.SPHP) return ""
        val sheet = tabPemasukanAktif()
        val kunciMap = RebagMode.sheetKeluarMapKey(k)
        val peta = RebagMode.bacaPetaKeluar(prefs.getString(kunciMap, null))
        val nama = RebagMode.tabKeluarEfektif(k, sheet, peta)
        prefs.edit().putString(kunciMap,
            RebagMode.petaKeluarDengan(peta, sheet, nama)).apply()
        return nama
    }

    private fun rowsKeyUntuk(m: String): String {
        val k = RebagMode.key(m)
        if (k != RebagMode.SPHP) return RebagMode.rowsKey(k)
        val sheet = RebagMode.sheetTersimpan(k,
            prefs.getString(RebagMode.sheetKey(k), null),
            prefs.getString("sheetName", "REBAG HARIAN"))
        return if (sheet == RebagMode.SPHP_TAB) RebagMode.rowsKey(k)
            else RebagMode.rowsSheetKey(k, sheet)
    }

    private fun rowsKeyAktif(): String = rowsKeyUntuk(mode)

    private fun draftKeyAktif(): String {
        if (RebagMode.key(mode) != RebagMode.SPHP) return RebagMode.draftKey(mode)
        val sheet = tabPemasukanAktif()
        return if (sheet == RebagMode.SPHP_TAB) RebagMode.draftKey(mode)
            else RebagMode.draftSheetKey(mode, sheet)
    }

    private fun muatRows(): JSONArray {
        val tersimpan = prefs.getString(rowsKeyAktif(), null)
            ?: if (RebagMode.key(mode) == RebagMode.SPHP &&
                    tabPemasukanAktif() == RebagMode.SPHP_TAB)
                prefs.getString(RebagMode.rowsKey(mode), null) else null
        return JSONArray(tersimpan ?: RebagMode.rowsAwal(
            mode, prefs.getString("rows", null)))
    }

    private fun modeStandalone(): Boolean = standaloneAktif(
        if (prefs.contains("standalone")) prefs.getBoolean("standalone", false)
        else null
    )

    private fun antreanMode(modeIni: String): JSONArray {
        val teks = prefs.getString(kunciAntrean(modeIni), null) ?: return JSONArray()
        return try {
            JSONArray(teks)
        } catch (_: Exception) {
            JSONArray()
        }
    }

    private fun simpanAntreanMode(modeIni: String, antrean: JSONArray) {
        prefs.edit().putString(kunciAntrean(modeIni), antrean.toString()).apply()
    }

    private fun hapusAntreanItem(modeIni: String, id: String) {
        simpanAntreanMode(modeIni, hapusAntrean(antreanMode(modeIni), id))
    }

    private fun perbaruiIndikatorAntrean() {
        if (!::antreanText.isInitialized) return
        val antrean = antreanMode(RebagMode.key(mode))
        val jumlah = jumlahAntrean(antrean)
        antreanText.visibility = if (jumlah > 0) View.VISIBLE else View.GONE
        retryButton.visibility = if (jumlah > 0) View.VISIBLE else View.GONE
        if (jumlah > 0) antreanText.text = "$jumlah operasi menunggu Retry."
        if (!::antreanCard.isInitialized) return
        antreanCard.visibility = if (jumlah > 0) View.VISIBLE else View.GONE
        antreanDaftarLayout.removeAllViews()
        for (r in ringkasAntrean(antrean)) {
            antreanDaftarLayout.addView(Ui.hint(this,
                "${r.tanggal} • ${r.aksi} • ${r.jumlah} baris"))
        }
    }

    private fun konfirmasiHapusAntrean() {
        val modeIni = RebagMode.key(mode)
        val jumlah = jumlahAntrean(antreanMode(modeIni))
        AlertDialog.Builder(this)
            .setTitle("Hapus antrean")
            .setMessage("Hapus $jumlah operasi yang belum terkirim? Data lokal tidak berubah.")
            .setPositiveButton("Hapus") { _, _ ->
                simpanAntreanMode(modeIni, hapusSemuaAntrean(antreanMode(modeIni)))
                statusText.text = "Antrean dihapus."
                perbaruiIndikatorAntrean()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun retryAntrean() {
        if (modeStandalone()) {
            statusText.text = "Mode standalone: antrean tidak dikirim ke sheet."
            return
        }
        val modeIni = RebagMode.key(mode)
        val antrean = antreanMode(modeIni)
        if (antrean.length() == 0) {
            statusText.text = "Tidak ada data yang menunggu."
            perbaruiIndikatorAntrean()
            return
        }
        statusText.text = "Mengirim ulang ${antrean.length()} operasi..."
        for (i in 0 until antrean.length()) {
            val item = antrean.optJSONObject(i) ?: continue
            kirimUlangItem(modeIni, item)
        }
    }

    private fun kirimUlangItem(modeIni: String, item: JSONObject) {
        Thread {
            try {
                val body = JSONObject().apply {
                    put("token", tokenDariPrefs(prefs.getString("tokenWebapp", null)))
                    put("sheet", item.optString("sheet"))
                    put("spreadsheetId", item.optString("sid"))
                    put("pengali", item.optInt("pengali"))
                    put("action", item.optString("action"))
                    put("rows", item.optJSONArray("rows") ?: JSONArray())
                    val e = item.optJSONObject("extra")
                    e?.keys()?.forEach { k -> put(k, e.get(k)) }
                }.toString()
                val conn = URL(item.optString("url")).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 20000
                conn.readTimeout = 30000
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                if (code !in 200..299) throw Exception("HTTP $code")
                val resp = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                runOnUiThread {
                    val sukses = resp.optBoolean("ok")
                    if (sukses) hapusAntreanItem(modeIni, item.optString("id"))
                    statusText.text = if (sukses) "Operasi terkirim ulang."
                    else pesanGagal(resp.optString("error"))
                    perbaruiIndikatorAntrean()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    statusText.text = pesanGagal(e.message ?: "")
                    perbaruiIndikatorAntrean()
                }
            }
        }.start()
    }

    private fun post(
        action: String, data: JSONArray,
        extra: JSONObject? = null, cb: (JSONObject, String) -> Unit
    ) {
        if (modeStandalone()) {
            statusText.text = "Mode standalone: data tersimpan lokal, tidak dikirim ke sheet."
            return
        }
        val url = urlWebApp(prefs.getString("url", ""))
        if (!url.startsWith("https://")) {
            statusText.text = "Buka Pengaturan dan isi URL Web App dulu."
            Toast.makeText(this, "URL Web App belum diisi.", Toast.LENGTH_SHORT).show()
            return
        }
        val requestMode = RebagMode.key(mode)
        val sid = SheetsManager.idSheet(
            requestMode,
            prefs.getString(RebagMode.sidKey(requestMode), SheetTemplate.SPREADSHEET_ID_SPHP),
            SheetTemplate.SPREADSHEET_ID
        )
        if (sid.isBlank()) {
            statusText.text = "Isi ID spreadsheet SPHP di Pengaturan."
            Toast.makeText(this, "Isi ID spreadsheet SPHP di Pengaturan.", Toast.LENGTH_SHORT).show()
            return
        }
        val requestSheet = tabPemasukanAktif()
        val requestKeluar = tabKeluarAktif()
        val bisaAntre = action !in setOf(
            "baca", "bacaPengeluaran", "cekbaru", "daftar", "update"
        )
        val idAntrean = UUID.randomUUID().toString()
        Thread {
            try {
                val body = JSONObject().apply {
                    put("token", tokenDariPrefs(prefs.getString("tokenWebapp", null)))
                    put("sheet", requestSheet)
                    if (requestKeluar.isNotBlank()) put("sheetKeluar", requestKeluar)
                    put("spreadsheetId", sid)
                    put("pengali", RebagMode.pengali(requestMode))
                    put("action", action)
                    put("rows", data)
                    extra?.let { e ->
                        e.keys().forEach { k -> put(k, e.get(k)) }
                    }
                }.toString()
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 20000
                conn.readTimeout = 30000
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val teks = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw Exception("HTTP $code: $teks")
                val resp = JSONObject(teks)
                runOnUiThread {
                    if (bisaAntre) hapusAntreanItem(requestMode, idAntrean)
                    cb(resp, requestMode)
                    perbaruiIndikatorAntrean()
                }
            } catch (e: Exception) {
                val pesan = pesanGagal(e.message ?: "")
                runOnUiThread {
                    if (bisaAntre) {
                        val item = JSONObject()
                            .put("id", idAntrean)
                            .put("action", action)
                            .put("rows", data)
                            .put("extra", extra ?: JSONObject())
                            .put("sheet", requestSheet)
                            .put("sheetKeluar", requestKeluar)
                            .put("sid", sid)
                            .put("url", url)
                            .put("token", tokenDariPrefs(prefs.getString("tokenWebapp", null)))
                            .put("pengali", RebagMode.pengali(requestMode))
                            .put("waktu", hariIni())
                        val lama = antreanMode(requestMode)
                        simpanAntreanMode(requestMode, tambahAntrean(lama, item))
                        statusText.text = "$pesan — " +
                            "${jumlahAntrean(antreanMode(requestMode))} operasi menunggu Retry."
                        SinkronWorker.jadwalkan(this)
                    } else {
                        statusText.text = pesan
                    }
                    perbaruiIndikatorAntrean()
                }
            }
        }.start()
    }

    private fun pilihFileImpor() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, reqImpor)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == reqSettings) {
            if (resultCode == RESULT_OK &&
                !data?.getStringExtra("sheetAktif").isNullOrBlank()) muatUlangSheet()
            return
        }
        if (requestCode != reqImpor || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val nama = uri.lastPathSegment.orEmpty()
            val isi = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return
            val dariXlsx = nama.endsWith(".xlsx", true)
            val hasil = if (dariXlsx)
                DataImporter.xlsx(isi)
            else
                DataImporter.csvHasil(String(isi, Charsets.UTF_8), RebagMode.key(mode))
            val jumlahCsv = if (RebagMode.key(mode) == RebagMode.BANPANG)
                hasil.banpang.length() else hasil.sphp.length()
            AlertDialog.Builder(this)
                .setTitle("Impor data")
                .setMessage(if (dariXlsx)
                    "Timpa data lokal dengan ${hasil.sphp.length()} baris SPHP " +
                        "dan ${hasil.banpang.length()} baris Banpang?"
                else
                    "Timpa data ${RebagMode.label(RebagMode.key(mode))} lokal " +
                        "dengan $jumlahCsv baris?")
                .setPositiveButton("Impor") { _, _ ->
                    val editor = prefs.edit()
                    pasanganImpor(
                        mode, dariXlsx, tabPemasukanAktif(),
                        hasil.sphp.toString(), hasil.banpang.toString()
                    ).forEach { (k, v) -> editor.putString(k, v) }
                    editor.apply()
                    rows = muatRows()
                    refresh()
                    hitung()
                    perbaruiBaseline()
                    statusText.text = "Data berhasil diimpor."
                }
                .setNegativeButton("Batal", null)
                .show()
        } catch (e: Exception) {
            statusText.text = "Gagal membaca file: ${e.message}"
        }
    }

    private fun dataExcel(): Pair<String, ByteArray> {
        val teksSphp = if (mode == RebagMode.SPHP) rows.toString()
        else prefs.getString(rowsKeyUntuk(RebagMode.SPHP), null) ?: "[]"
        val teksBanpang = if (mode == RebagMode.BANPANG) rows.toString()
        else prefs.getString(RebagMode.rowsKey(RebagMode.BANPANG), null) ?: "[]"
        val isi = ExcelExporter.buatXlsx(
            JSONArray(teksSphp), JSONArray(teksBanpang),
            RebagMode.pengali(RebagMode.SPHP), RebagMode.pengali(RebagMode.BANPANG)
        )
        return "rebag-${hariIni().replace("-", "")}.xlsx" to isi
    }

    private fun dataCsv(): Pair<String, ByteArray>? {
        if (rows.length() == 0) return null
        val nama = "rebag-${RebagMode.key(mode)}-${hariIni().replace("-", "")}.csv"
        return nama to csvBaris(rows).toByteArray(Charsets.UTF_8)
    }

    private fun simpanKeDownload(nama: String, mime: String, isi: ByteArray): Boolean {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val nilai = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, nama)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, nilai
                ) ?: throw Exception("Gagal membuka Downloads")
                try {
                    contentResolver.openOutputStream(uri)?.use { it.write(isi) }
                    nilai.clear()
                    nilai.put(MediaStore.Downloads.IS_PENDING, 0)
                    contentResolver.update(uri, nilai, null, null)
                } catch (e: Exception) {
                    contentResolver.delete(uri, null, null)
                    throw e
                }
                statusText.text = "Tersimpan di Downloads: $nama"
                return true
            } else {
                val folder = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: cacheDir
                val file = File(folder, nama)
                file.writeBytes(isi)
                statusText.text = "Tersimpan: ${file.absolutePath}"
                return true
            }
        } catch (e: Exception) {
            statusText.text = "Gagal menyimpan: ${e.message}"
            return false
        }
    }

    private fun simpanExcelKeDownload() {
        val (nama, isi) = dataExcel()
        simpanKeDownload(nama,
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", isi)
    }

    private fun simpanCsvKeDownload() {
        val data = dataCsv() ?: run {
            statusText.text = "Belum ada data untuk disimpan."
            return
        }
        simpanKeDownload(data.first, "text/csv", data.second)
    }

    private fun simpanRekap() {
        val modeIni = RebagMode.key(mode)
        val data = LaporanRekap.buatPng(rekapPerTanggal(rows, modeIni), modeIni)
        simpanKeDownload("rekap-${hariIni().replace("-", "")}.png", "image/png", data)
    }

    private fun bagikanRekap() {
        try {
            val modeIni = RebagMode.key(mode)
            val data = LaporanRekap.buatPng(rekapPerTanggal(rows, modeIni), modeIni)
            val nama = "rekap-${hariIni().replace("-", "")}.png"
            val file = File(cacheDir, nama)
            file.writeBytes(data)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Bagikan Rekap"))
            statusText.text = "Rekap siap dibagikan."
        } catch (e: Exception) {
            statusText.text = "Gagal membuat rekap: ${e.message}"
        }
    }

    private fun eksporExcel() {
        try {
            val (nama, data) = dataExcel()
            val file = File(cacheDir, nama)
            file.writeBytes(data)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Bagikan Excel"))
            statusText.text = "Excel siap dibagikan."
        } catch (e: Exception) {
            statusText.text = "Gagal membuat Excel: ${e.message}"
        }
    }

    private fun eksporCsv() {
        val data = dataCsv() ?: run {
            statusText.text = "Belum ada data untuk diekspor."
            return
        }
        try {
            val file = File(cacheDir, data.first)
            file.writeBytes(data.second)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Bagikan CSV"))
            statusText.text = "CSV siap dibagikan."
        } catch (e: Exception) {
            statusText.text = "Gagal membuat CSV: ${e.message}"
        }
    }

    private fun pilihTanggalRentang(awal: Boolean) {
        val nilai = if (awal) rentangDari else rentangSampai
        val cal = Calendar.getInstance()
        try {
            val p = nilai.split("-").map { it.toInt() }
            cal.set(p[2], p[1] - 1, p[0])
        } catch (_: Exception) {}
        DatePickerDialog(
            this, { _, y, m, d ->
                val tgl = "%02d-%02d-%04d".format(d, m + 1, y)
                if (awal) {
                    rentangDari = tgl
                    rentangDariButton.text = "Dari: $tgl"
                } else {
                    rentangSampai = tgl
                    rentangSampaiButton.text = "Sampai: $tgl"
                }
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun hapusRentang() {
        if (tanggalUrut(rentangDari) == null || tanggalUrut(rentangSampai) == null) {
            statusText.text = "Format tanggal tidak valid."
            return
        }
        val (_, terhapus) = hapusRentangTanggal(
            JSONArray(rows.toString()), rentangDari, rentangSampai, mode)
        val jumlah = terhapus.length()
        if (jumlah == 0) {
            statusText.text = "Tidak ada baris pada rentang tanggal itu."
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Hapus Rentang Tanggal")
            .setMessage(if (modeStandalone())
                "Hapus $jumlah baris bertanggal $rentangDari sampai " +
                    "$rentangSampai dari data lokal?\n\n" +
                    "Tindakan ini tidak dapat dibatalkan."
            else "Hapus $jumlah baris bertanggal $rentangDari sampai " +
                "$rentangSampai dari data lokal dan Google Sheet?\n\n" +
                "Tindakan ini tidak dapat dibatalkan.")
            .setPositiveButton("Hapus") { _, _ -> jalankanHapusRentang() }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun jalankanHapusRentang() {
        val (sisa, terhapus) = hapusRentangTanggal(rows, rentangDari, rentangSampai, mode)
        rows = sisa
        prefs.edit().putString(rowsKeyAktif(), rows.toString()).apply()
        refresh()
        hitung()
        perbaruiBaseline()
        val jumlah = terhapus.length()
        if (modeStandalone()) {
            statusText.text = "$jumlah baris dihapus dari data lokal."
            return
        }
        val (bagianMasuk, bagianKeluar) = pisahBarisPerTab(
            terhapus, mode, tabPemasukanAktif(), tabKeluarAktif())
        statusText.text = "Menghapus $jumlah baris dari sheet..."
        hapusBagianSheet(bagianMasuk, tabPemasukanAktif()) { nMasuk ->
            if (nMasuk < 0) return@hapusBagianSheet
            hapusBagianSheet(bagianKeluar, tabKeluarAktif()) { nKeluar ->
                if (nKeluar < 0) return@hapusBagianSheet
                val totalSheet = nMasuk + nKeluar
                if (rows.length() == 0) {
                    statusText.text = "$jumlah baris dihapus ($totalSheet dari sheet)."
                    return@hapusBagianSheet
                }
                post("setSaldo", JSONArray(),
                    ekstraSetSaldo(tabPemasukanAktif(), totalSebelumnya(),
                        RebagMode.pengali(mode))
                ) { respS, _ ->
                    statusText.text = if (respS.optBoolean("ok"))
                        "$jumlah baris dihapus ($totalSheet dari sheet)."
                    else "$jumlah baris dihapus lokal. " +
                        pesanGagal(respS.optString("error"))
                }
            }
        }
    }

    private fun hapusBagianSheet(bagian: JSONArray, tab: String, selesai: (Int) -> Unit) {
        if (bagian.length() == 0) {
            selesai(0)
            return
        }
        post("hapus", bagian, ekstraTab(tab)) { resp, _ ->
            if (!resp.optBoolean("ok")) {
                statusText.text = pesanGagal(resp.optString("error"))
                selesai(-1)
            } else selesai(resp.optInt("count", bagian.length()))
        }
    }

    private fun hapusSemua() {
        AlertDialog.Builder(this)
            .setTitle("Hapus Semua Data")
            .setMessage(if (modeStandalone())
                "Yakin ingin menghapus semua baris data yang tersimpan di penyimpanan lokal?\n\nIni bukan tindakan yang dapat dibatalkan."
            else "Yakin ingin menghapus semua baris data yang tersimpan di Google Sheet dan penyimpanan lokal?\n\nIni bukan tindakan yang dapat dibatalkan.")
            .setPositiveButton("Hapus Semua") { _, _ ->
                val backup = dataExcel()
                if (!simpanKeDownload(backup.first,
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        backup.second)
                ) {
                    statusText.text = "Backup gagal. Hapus dibatalkan."
                    return@setPositiveButton
                }
                // Salin baris untuk dikirim ke sheet sebelum lokal dihapus
                val semua = JSONArray(rows.toString())
                rows = JSONArray()
                prefs.edit().putString(rowsKeyAktif(), rows.toString()).apply()
                refresh()
                hitung()
                perbaruiBaseline()
                Toast.makeText(this, "Data dihapus.", Toast.LENGTH_SHORT).show()
                if (modeStandalone()) {
                    statusText.text = "Data lokal dihapus (mode standalone)."
                    return@setPositiveButton
                }
                statusText.text = "Backup tersimpan. Data lokal dihapus. Menghapus dari sheet..."
                val (bagianMasuk, bagianKeluar) =
                    pisahBarisPerTab(
                        semua, mode, tabPemasukanAktif(), tabKeluarAktif())
                post("clear", bagianMasuk) { resp, _ ->
                    if (!resp.optBoolean("ok")) {
                        statusText.text = pesanGagal(resp.optString("error"))
                        return@post
                    }
                    if (bagianKeluar.length() == 0) {
                        statusText.text =
                            "Data dihapus (${resp.optInt("count")} baris dari sheet)."
                        return@post
                    }
                    post("clear", bagianKeluar, ekstraTab(tabKeluarAktif(), tabKeluarAktif())) { respK, _ ->
                        statusText.text = if (respK.optBoolean("ok"))
                            "Data dihapus (${resp.optInt("count") + respK.optInt("count")} baris dari sheet)."
                        else pesanGagal(respK.optString("error"))
                    }
                }
                Toast.makeText(this, "Data dihapus.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
