package id.cctv.rebag

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/** Pengecek berkala apakah sheet menerima baris baru dari perangkat lain. */
class DataBaruWorker(
    context: Context, params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        return try {
            val prefs = applicationContext.getSharedPreferences(
                "rebag", Context.MODE_PRIVATE
            )
            if (prefs.getBoolean("standalone", false)) return Result.success()
            if (!notifikasiAktif(prefs)) return Result.success()
            val mode = RebagMode.key(prefs.getString("mode", RebagMode.BANPANG))
            val url = MainActivity.urlWebApp(prefs.getString("url", ""))
            if (!url.startsWith("https://")) return Result.success()

            val sheet = RebagMode.sheetTersimpan(
                mode,
                prefs.getString(RebagMode.sheetKey(mode), null),
                prefs.getString("sheetName", "REBAG HARIAN")
            )
            val sid = SheetsManager.idSheet(
                mode,
                prefs.getString(RebagMode.sidKey(mode), SheetTemplate.SPREADSHEET_ID_SPHP),
                SheetTemplate.SPREADSHEET_ID
            )
            if (sid.isBlank()) return Result.success()

            val kunciMap = RebagMode.sheetKeluarMapKey(mode)
            val peta = RebagMode.bacaPetaKeluar(prefs.getString(kunciMap, null))
            val keluarTab = RebagMode.tabKeluarEfektif(mode, sheet, peta)
            val body = JSONObject().apply {
                put("token", MainActivity.tokenDariPrefs(
                    prefs.getString("tokenWebapp", null)))
                put("action", "cekbaru")
                put("sheet", sheet)
                if (keluarTab.isNotBlank()) put("sheetKeluar", keluarTab)
                put("spreadsheetId", sid)
                put("rows", org.json.JSONArray())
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
            if (code !in 200..299) return Result.retry()

            val resp = JSONObject(teks)
            if (!resp.optBoolean("ok")) return Result.retry()
            val masukSheet = resp.optInt("masuk")
            val keluarSheet = resp.optInt("keluar")

            val perSheet = RebagMode.key(mode) == RebagMode.SPHP &&
                sheet.trim() != RebagMode.SPHP_TAB
            val keyM = if (perSheet) RebagMode.notifMasukSheetKey(mode, sheet)
                else RebagMode.notifMasukKey(mode)
            val keyK = if (perSheet) RebagMode.notifKeluarSheetKey(mode, sheet)
                else RebagMode.notifKeluarKey(mode)
            val masukLokal = prefs.getInt(keyM, -1)
            val keluarLokal = prefs.getInt(keyK, -1)
            if (masukLokal < 0 || keluarLokal < 0) {
                MainActivity.simpanBaseline(
                    applicationContext, mode, masukSheet, keluarSheet, sheet
                )
                return Result.success()
            }

            if (MainActivity.adaDataBaru(
                    masukLokal, keluarLokal, masukSheet, keluarSheet
                )) {
                val bolehNotifikasi = Build.VERSION.SDK_INT < 33 ||
                    ContextCompat.checkSelfPermission(
                        applicationContext, Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                if (bolehNotifikasi) {
                    buatChannel()
                    tampilkanNotifikasi()
                }
            }
            MainActivity.simpanBaseline(
                applicationContext, mode, masukSheet, keluarSheet, sheet
            )
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun buatChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(
                NotificationManager::class.java
            )
            manager?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID, "Data baru", NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
    }

    private fun tampilkanNotifikasi() {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARIK, true)
        }
        val pending = PendingIntent.getActivity(
            applicationContext, 1, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notifikasi = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Rebag Harian")
            .setContentText("Ada data baru — tekan Tarik Data")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(1, notifikasi)
    }

    companion object {
        const val CHANNEL_ID = "data_baru"
        const val EXTRA_TARIK = "tarik_data"
        private const val NAMA_WORK = "cek_data_baru"

        fun notifikasiAktifDariNilai(tersimpan: Boolean?): Boolean = tersimpan ?: true

        fun notifikasiAktif(prefs: SharedPreferences): Boolean =
            notifikasiAktifDariNilai(
                if (prefs.contains("notif_aktif"))
                    prefs.getBoolean("notif_aktif", true)
                else null
            )

        fun intervalMenit(tersimpan: Int): Long = when (tersimpan) {
            30 -> 30L
            60 -> 60L
            else -> 15L
        }

        fun jadwalkan(context: Context, ganti: Boolean = false) {
            val prefs = context.getSharedPreferences("rebag", Context.MODE_PRIVATE)
            val menit = intervalMenit(prefs.getInt("notif_interval", 15))
            val permintaan = PeriodicWorkRequestBuilder<DataBaruWorker>(
                menit, TimeUnit.MINUTES
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                NAMA_WORK,
                if (ganti) ExistingPeriodicWorkPolicy.REPLACE
                else ExistingPeriodicWorkPolicy.KEEP,
                permintaan
            )
        }

        fun jadwalkanUlang(context: Context) = jadwalkan(context, true)

        fun batalkan(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(NAMA_WORK)
        }
    }
}
