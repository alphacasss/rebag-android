package id.cctv.rebag

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.io.ByteArrayOutputStream

/** Membuat ringkasan rekap per tanggal sebagai teks dan gambar PNG. */
object LaporanRekap {

    fun barisLaporan(
        rekap: List<MainActivity.Companion.RekapTanggal>, mode: String
    ): List<String> {
        val sphp = RebagMode.key(mode) == RebagMode.SPHP
        val hasil = ArrayList<String>()
        hasil.add("REKAP HASIL REBAG")
        hasil.add(if (sphp)
            "Tanggal | Koli Masuk | Keluar | Kuantum"
        else
            "Tanggal | Koli Masuk | Kuantum")
        if (rekap.isEmpty()) {
            hasil.add("Belum ada data.")
            return hasil
        }
        for (r in rekap.take(18)) {
            val angka = if (sphp)
                "${MainActivity.rapih(r.masuk)} | ${MainActivity.rapih(r.keluar)} | " +
                    MainActivity.rapih(r.kuantum)
            else
                "${MainActivity.rapih(r.masuk)} | ${MainActivity.rapih(r.kuantum)}"
            hasil.add("${r.tanggal} | $angka")
        }
        return hasil
    }

    fun buatPng(rekap: List<MainActivity.Companion.RekapTanggal>, mode: String): ByteArray {
        val baris = barisLaporan(rekap, mode)
        val lebar = 1000
        val tinggi = 90 + baris.size * 46
        val gambar = Bitmap.createBitmap(lebar, tinggi, Bitmap.Config.ARGB_8888)
        val kanvas = Canvas(gambar)
        kanvas.drawColor(Color.WHITE)
        val cat = Paint().apply {
            color = Color.parseColor("#1F3A5F")
            textSize = 26f
            isAntiAlias = true
            typeface = Typeface.DEFAULT_BOLD
        }
        baris.forEachIndexed { i, teks ->
            kanvas.drawText(teks, 28f, 56f + i * 46f, cat)
        }
        val hasil = ByteArrayOutputStream()
        gambar.compress(Bitmap.CompressFormat.PNG, 100, hasil)
        gambar.recycle()
        return hasil.toByteArray()
    }
}
