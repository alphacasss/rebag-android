package id.cctv.rebag

import android.app.Activity
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.client.extensions.android.http.AndroidHttp
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.sheets.v4.Sheets
import com.google.api.services.sheets.v4.model.BatchUpdateSpreadsheetRequest
import com.google.api.services.sheets.v4.model.DeleteSheetRequest

class SheetsManager(private val activity: Activity) {

    companion object {
        fun adaDiApi(nama: String, dariApi: List<String>, dariPrefs: List<String>): Boolean {
            // daftar prefs sengaja diabaikan: yang authoritative adalah hasil API.
            @Suppress("UNUSED_PARAMETER")
            val diabaikan = dariPrefs
            return SheetNameValidator.sudahAda(nama, dariApi)
        }

        fun bisaHapus(nama: String, daftar: List<String>): Boolean =
            daftar.any { it != nama }

        fun sheetIdUntuk(nama: String, sheets: List<Pair<Int, String>>): Int? =
            sheets.firstOrNull { it.second == nama }?.first

        fun sheetPengganti(nama: String, daftar: List<String>): String? {
            val sisa = daftar.filter { it != nama }
            return if ("REBAG HARIAN" in sisa) "REBAG HARIAN" else sisa.firstOrNull()
        }

        fun idSheet(mode: String, tersimpan: String?, lama: String): String =
            RebagMode.spreadsheetId(mode, tersimpan, lama)
    }

    fun akunMasuk(): GoogleSignInAccount? = GoogleSignIn.getLastSignedInAccount(activity)

    fun intentLogin(): Intent {
        val opsi = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(SheetTemplate.SCOPE))
            .build()
        return GoogleSignIn.getClient(activity, opsi).signInIntent
    }

    fun buatSheet(
        spreadsheetId: String, nama: String, pengali: Int,
        selesai: (Boolean, String) -> Unit
    ) {
        val akun = akunMasuk()
        if (akun == null) {
            selesai(false, "Login Google dulu untuk membuat sheet.")
            return
        }

        Thread {
            try {
                val credential = GoogleAccountCredential.usingOAuth2(
                    activity, listOf(SheetTemplate.SCOPE)
                )
                credential.selectedAccountName = akun.email
                val sheets = Sheets.Builder(
                    AndroidHttp.newCompatibleTransport(), GsonFactory(), credential
                ).setApplicationName("RebagHarian").build()

                val info = sheets.spreadsheets().get(spreadsheetId)
                    .setFields("sheets.properties.title")
                    .execute()
                val judul = info.sheets?.mapNotNull { it.properties?.title } ?: emptyList()
                if (adaDiApi(nama, judul, emptyList())) {
                    activity.runOnUiThread { selesai(false, "Sheet sudah ada.") }
                    return@Thread
                }

                val tambah = sheets.spreadsheets().batchUpdate(
                    spreadsheetId,
                    BatchUpdateSpreadsheetRequest()
                        .setRequests(SheetTemplate.requestTambahSheet(nama))
                ).execute()
                val sheetId = tambah.replies[0].addSheet.properties.sheetId

                sheets.spreadsheets().batchUpdate(
                    spreadsheetId,
                    BatchUpdateSpreadsheetRequest()
                        .setRequests(SheetTemplate.requestFormat(sheetId, pengali))
                ).execute()

                activity.runOnUiThread { selesai(true, "") }
            } catch (e: GoogleJsonResponseException) {
                val pesan = when (e.details?.code) {
                    403 -> "Share spreadsheet ke akun Google Anda sebagai Editor."
                    400 -> "Sheet sudah ada."
                    else -> e.message ?: "Gagal membuat sheet."
                }
                activity.runOnUiThread { selesai(false, pesan) }
            } catch (e: Exception) {
                activity.runOnUiThread { selesai(false, e.message ?: "Gagal membuat sheet.") }
            }
        }.start()
    }

    fun hapusSheet(spreadsheetId: String, nama: String, selesai: (Boolean, String) -> Unit) {
        val akun = akunMasuk()
        if (akun == null) {
            selesai(false, "Login Google dulu untuk menghapus sheet.")
            return
        }

        Thread {
            try {
                val credential = GoogleAccountCredential.usingOAuth2(
                    activity, listOf(SheetTemplate.SCOPE)
                )
                credential.selectedAccountName = akun.email
                val sheets = Sheets.Builder(
                    AndroidHttp.newCompatibleTransport(), GsonFactory(), credential
                ).setApplicationName("RebagHarian").build()

                val info = sheets.spreadsheets().get(spreadsheetId)
                    .setFields("sheets.properties(sheetId,title)")
                    .execute()
                val daftar = info.sheets?.mapNotNull {
                    val id = it.properties?.sheetId ?: return@mapNotNull null
                    val judul = it.properties?.title ?: return@mapNotNull null
                    id to judul
                } ?: emptyList()
                if (!bisaHapus(nama, daftar.map { it.second })) {
                    activity.runOnUiThread {
                        selesai(false, "Tidak bisa menghapus satu-satunya sheet.")
                    }
                    return@Thread
                }
                val sheetId = sheetIdUntuk(nama, daftar)
                if (sheetId == null) {
                    activity.runOnUiThread {
                        selesai(false, "Sheet tidak ditemukan di spreadsheet.")
                    }
                    return@Thread
                }

                sheets.spreadsheets().batchUpdate(
                    spreadsheetId,
                    BatchUpdateSpreadsheetRequest().setRequests(
                        listOf(com.google.api.services.sheets.v4.model.Request()
                            .setDeleteSheet(DeleteSheetRequest().setSheetId(sheetId)))
                    )
                ).execute()

                activity.runOnUiThread { selesai(true, "") }
            } catch (e: GoogleJsonResponseException) {
                val pesan = when (e.details?.code ?: e.statusCode) {
                    403 -> "Share spreadsheet ke akun Google Anda sebagai Editor."
                    else -> e.message ?: "Gagal menghapus sheet."
                }
                activity.runOnUiThread { selesai(false, pesan) }
            } catch (e: Exception) {
                activity.runOnUiThread { selesai(false, e.message ?: "Gagal menghapus sheet.") }
            }
        }.start()
    }
}
