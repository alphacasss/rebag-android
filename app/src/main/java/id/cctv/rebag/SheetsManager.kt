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

class SheetsManager(private val activity: Activity) {

    companion object {
        fun adaDiApi(nama: String, dariApi: List<String>, dariPrefs: List<String>): Boolean {
            // daftar prefs sengaja diabaikan: yang authoritative adalah hasil API.
            @Suppress("UNUSED_PARAMETER")
            val diabaikan = dariPrefs
            return SheetNameValidator.sudahAda(nama, dariApi)
        }
    }

    fun akunMasuk(): GoogleSignInAccount? = GoogleSignIn.getLastSignedInAccount(activity)

    fun intentLogin(): Intent {
        val opsi = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(SheetTemplate.SCOPE))
            .build()
        return GoogleSignIn.getClient(activity, opsi).signInIntent
    }

    fun buatSheet(nama: String, selesai: (Boolean, String) -> Unit) {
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

                val info = sheets.spreadsheets().get(SheetTemplate.SPREADSHEET_ID)
                    .setFields("sheets.properties.title")
                    .execute()
                val judul = info.sheets?.mapNotNull { it.properties?.title } ?: emptyList()
                if (adaDiApi(nama, judul, emptyList())) {
                    activity.runOnUiThread { selesai(false, "Sheet sudah ada.") }
                    return@Thread
                }

                val tambah = sheets.spreadsheets().batchUpdate(
                    SheetTemplate.SPREADSHEET_ID,
                    BatchUpdateSpreadsheetRequest()
                        .setRequests(SheetTemplate.requestTambahSheet(nama))
                ).execute()
                val sheetId = tambah.replies[0].addSheet.properties.sheetId

                sheets.spreadsheets().batchUpdate(
                    SheetTemplate.SPREADSHEET_ID,
                    BatchUpdateSpreadsheetRequest()
                        .setRequests(SheetTemplate.requestFormat(sheetId))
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
}
