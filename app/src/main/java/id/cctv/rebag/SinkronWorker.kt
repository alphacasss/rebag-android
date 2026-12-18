package id.cctv.rebag

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Menguras antrean operasi gagal begitu jaringan tersedia. */
class SinkronWorker(
    context: Context, params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("rebag", Context.MODE_PRIVATE)
        if (prefs.getBoolean("standalone", false)) return Result.success()
        var gagal = false
        for (mode in listOf(RebagMode.BANPANG, RebagMode.SPHP)) {
            val kunci = MainActivity.kunciAntrean(mode)
            val antrean = try {
                JSONArray(prefs.getString(kunci, "[]") ?: "[]")
            } catch (_: Exception) {
                JSONArray()
            }
            if (antrean.length() == 0) continue
            val sisa = JSONArray()
            for (i in 0 until antrean.length()) {
                val item = antrean.optJSONObject(i) ?: continue
                if (kirim(item)) {
                    android.util.Log.i("SinkronWorker", "Terkirim ulang ${item.optString("action")}")
                } else {
                    sisa.put(item)
                    gagal = true
                }
            }
            prefs.edit().putString(kunci, sisa.toString()).apply()
        }
        return if (gagal) Result.retry() else Result.success()
    }

    private fun kirim(item: JSONObject): Boolean = try {
        val body = JSONObject().apply {
            put("token", token(item))
            put("sheet", item.optString("sheet"))
            val keluar = item.optString("sheetKeluar")
            if (keluar.isNotBlank()) put("sheetKeluar", keluar)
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
        val teks = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        code in 200..299 && JSONObject(teks).optBoolean("ok")
    } catch (_: Exception) {
        false
    }

    private fun token(item: JSONObject): String {
        val tersimpan = item.optString("token")
        return if (tersimpan.isBlank()) "bebas" else tersimpan
    }

    companion object {
        const val NAMA_WORK = "sinkron_antrean"

        fun jadwalkan(context: Context) {
            val permintaan = OneTimeWorkRequestBuilder<SinkronWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                NAMA_WORK, ExistingWorkPolicy.KEEP, permintaan
            )
        }
    }
}
