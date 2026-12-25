package id.cctv.rebag

import android.app.AlertDialog
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class SettingsActivity : Activity() {

    private val prefs by lazy { getSharedPreferences("rebag", Context.MODE_PRIVATE) }
    private lateinit var urlEdit: EditText
    private lateinit var tokenEdit: EditText
    private lateinit var updateEdit: EditText
    private lateinit var autoCheck: CheckBox
    private lateinit var notifAktif: CheckBox
    private lateinit var standaloneCheck: CheckBox
    private lateinit var temaGelapCheck: CheckBox
    private lateinit var intervalSpn: Spinner
    private lateinit var etSheetBaru: EditText
    private lateinit var etKeluarTab: EditText
    private lateinit var sheetSpn: Spinner
    private lateinit var sheetsManager: SheetsManager
    private lateinit var akunHint: TextView
    private lateinit var sidBanpangEdit: EditText
    private lateinit var sidSphpEdit: EditText
    private lateinit var tabBanpangEdit: EditText
    private lateinit var tabSphpEdit: EditText
    private var mode = RebagMode.BANPANG
    private var namaTertunda: String? = null
    private var loginUntukBuat = false
    private var hapusTertunda = false
    private val reqLogin = 991

    override fun onCreate(savedInstanceState: Bundle?) {
        val gelap = getSharedPreferences("rebag", Context.MODE_PRIVATE)
            .getBoolean("tema_gelap", false)
        Ui.terapkanTema(gelap)
        setTheme(if (gelap) android.R.style.Theme_Material_NoActionBar
        else android.R.style.Theme_Material_Light_NoActionBar)
        super.onCreate(savedInstanceState)
        title = "Pengaturan"
        sheetsManager = SheetsManager(this)
        mode = RebagMode.key(prefs.getString("mode", RebagMode.BANPANG))

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Ui.BG)
            setPadding(dp(this@SettingsActivity, 16f), dp(this@SettingsActivity, 16f),
                dp(this@SettingsActivity, 16f), dp(this@SettingsActivity, 16f))
        }
        setContentView(ScrollView(this).apply {
            addView(root, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        })

        val card = Ui.card(this).apply {
            addView(Ui.title(context, "KONEKSI GOOGLE SHEET"))
            addView(Ui.hint(context, "URL Web App Apps Script yang berakhir /exec"))
        }

        urlEdit = Ui.input(this).apply {
            hint = "https://script.google.com/macros/s/.../exec"
            setText(prefs.getString("url", "")?.takeIf { it.isNotBlank() }
                ?: "https://script.google.com/macros/s/AKfycbxjOFDff84XTZWwwjoLyYuA-2aqQruuxdf8AdlVd4OhMgCYRlIrBGKsvzigCQ2k44lk/exec")
            setSingleLine(true)
            textSize = 14f
        }
        card.addView(urlEdit)

        card.addView(Ui.label(this, "Token Web App"))
        tokenEdit = Ui.input(this).apply {
            hint = "bebas"
            setText(prefs.getString("tokenWebapp", "bebas") ?: "bebas")
            setSingleLine(true)
            textSize = 14f
        }
        card.addView(tokenEdit)
        card.addView(Ui.hint(this,
            "Isi sama dengan TOKEN di Apps Script. Biarkan 'bebas' bila script masih memakai '***'."))

        card.addView(Ui.label(this, "ID Spreadsheet Banpang (file lama)"))
        sidBanpangEdit = Ui.input(this).apply {
            setText(prefs.getString(RebagMode.sidKey(RebagMode.BANPANG), null)
                ?: SheetTemplate.SPREADSHEET_ID)
            setSingleLine(true)
            textSize = 14f
            isEnabled = false
            setTextColor(Ui.MUTED)
        }
        card.addView(sidBanpangEdit)
        card.addView(Ui.hint(this, "Banpang selalu memakai file bawaan. Hanya SPHP yang bisa diganti."))
        card.addView(Ui.label(this, "Link/ID Sheet SPHP"))
        sidSphpEdit = Ui.input(this).apply {
            hint = "https://docs.google.com/spreadsheets/d/.../edit"
            setText(prefs.getString(RebagMode.sidKey(RebagMode.SPHP), null)
                ?: SheetTemplate.SPREADSHEET_ID_SPHP)
            setSingleLine(true)
            textSize = 14f
            isEnabled = true
        }
        card.addView(sidSphpEdit)
        card.addView(Ui.hint(this, "Tempel link sheet Anda. Sheet baru harus di-share ke email pemilik script."))

        card.addView(Ui.label(this, "URL Update (opsional)"))
        updateEdit = Ui.input(this).apply {
            hint = "Kosongkan untuk memakai URL Web App + ?update=1"
            setText(prefs.getString("updateUrl", "") ?: "")
            setSingleLine(true)
            textSize = 14f
        }
        card.addView(updateEdit)
        card.addView(Ui.hint(this, "Isi manual kalau manifest update di hosting lain."))

        autoCheck = CheckBox(this).apply {
            Ui.rapikanCheckBox(this)
            text = "Cek update otomatis saat aplikasi dibuka"
            textSize = 13f
            isChecked = prefs.getBoolean("autoUpdate", true)
            setPadding(0, dp(this@SettingsActivity, 12f), 0, dp(this@SettingsActivity, 8f))
        }
        card.addView(autoCheck)
        root.addView(card)

        // --- NOTIFIKASI DATA BARU ---
        val cardNotif = Ui.card(this).apply {
            addView(Ui.title(context, "NOTIFIKASI DATA BARU"))
        }
        notifAktif = CheckBox(this).apply {
            Ui.rapikanCheckBox(this)
            text = "Notifikasi data baru aktif"
            textSize = 13f
            isChecked = prefs.getBoolean("notif_aktif", true)
            setPadding(0, dp(this@SettingsActivity, 8f), 0, dp(this@SettingsActivity, 4f))
        }
        cardNotif.addView(notifAktif)
        cardNotif.addView(Ui.label(this, "Interval pengecekan sheet"))
        val pilihanInterval = arrayOf("15 menit", "30 menit", "60 menit")
        intervalSpn = Spinner(this).apply {
            adapter = ArrayAdapter(this@SettingsActivity,
                android.R.layout.simple_spinner_item, pilihanInterval).also {
                it.setDropDownViewResource(android.R.layout.simple_dropdown_item_1line)
            }
        }
        val intervalTersimpan = prefs.getInt("notif_interval", 15)
        intervalSpn.setSelection(if (intervalTersimpan == 30) 1
            else if (intervalTersimpan == 60) 2 else 0)
        cardNotif.addView(intervalSpn)
        standaloneCheck = CheckBox(this).apply {
            Ui.rapikanCheckBox(this)
            text = "Mode standalone (tanpa Apps Script)"
            textSize = 13f
            isChecked = prefs.getBoolean("standalone", false)
            setPadding(0, dp(this@SettingsActivity, 8f), 0, 0)
        }
        cardNotif.addView(standaloneCheck)
        cardNotif.addView(Ui.hint(this,
            "Mode standalone memakai data lokal saja: tanpa Tarik Data, kirim ke sheet, notifikasi, dan cek update."))
        temaGelapCheck = CheckBox(this).apply {
            Ui.rapikanCheckBox(this)
            text = "Mode gelap"
            textSize = 13f
            isChecked = prefs.getBoolean("tema_gelap", false)
            setPadding(0, dp(this@SettingsActivity, 8f), 0, 0)
            setOnCheckedChangeListener { _, checked ->
                if (prefs.getBoolean("tema_gelap", false) != checked) {
                    prefs.edit().putBoolean("tema_gelap", checked).apply()
                    recreate()
                }
            }
        }
        cardNotif.addView(temaGelapCheck)
        root.addView(cardNotif)

        // --- MANAJEMEN SHEET ---
        val cardSheet = Ui.card(this).apply { addView(Ui.title(context, "MANAJEMEN SHEET")) }
        cardSheet.addView(Ui.label(this, "Mode aktif: ${RebagMode.label(mode)}"))
        cardSheet.addView(Ui.label(this, "Nama tab Banpang"))
        tabBanpangEdit = Ui.input(this).apply {
            setText(prefs.getString(RebagMode.sheetKey(RebagMode.BANPANG), null)
                ?: RebagMode.sheetAwal(RebagMode.BANPANG,
                    prefs.getString("sheetName", "REBAG HARIAN")))
            setSingleLine(true)
            textSize = 14f
        }
        cardSheet.addView(tabBanpangEdit)
        cardSheet.addView(Ui.label(this, "Nama tab SPHP"))
        tabSphpEdit = Ui.input(this).apply {
            setText(prefs.getString(RebagMode.sheetKey(RebagMode.SPHP), null)
                ?: RebagMode.SPHP_TAB)
            setSingleLine(true)
            textSize = 14f
        }
        cardSheet.addView(tabSphpEdit)
        cardSheet.addView(Ui.row(this, Ui.button(this, "Login Google", false) {
            mulaiLogin()
        }))
        val emailAkun = sheetsManager.akunMasuk()?.email
        akunHint = Ui.hint(this,
            if (emailAkun.isNullOrBlank()) "Login Google hanya diperlukan untuk manajemen sheet Banpang."
            else "Login sebagai $emailAkun")
        cardSheet.addView(akunHint)
        cardSheet.addView(Ui.label(this, "Sheet aktif (tab Google Sheet yang dipakai aplikasi)"))
        val daftar = filterTabPemasukan(daftarTabPrefs()
            .split(",").map { it.trim() }.filter { it.isNotEmpty() })
        sheetSpn = Spinner(this).apply {
            setPrompt("Pilih sheet")
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { height = dp(this@SettingsActivity, 48f) }
        }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, daftar.toTypedArray())
        adapter.setDropDownViewResource(android.R.layout.simple_dropdown_item_1line)
        sheetSpn.adapter = adapter
        sheetSpn.setSelection(daftar.indexOf(tabAktif()).coerceAtLeast(0))
        cardSheet.addView(sheetSpn)
        cardSheet.addView(Ui.label(this, "Nama sheet baru"))
        etSheetBaru = Ui.input(this).apply {
            setText(tabAktif())
            setSingleLine(true)
            textSize = 14f
        }
        cardSheet.addView(etSheetBaru)
        if (mode == RebagMode.SPHP) {
            cardSheet.addView(Ui.label(this, "Nama tab pengeluaran"))
            etKeluarTab = Ui.input(this).apply {
                setText(keluarTabAktif())
                setSingleLine(true)
                textSize = 14f
            }
            cardSheet.addView(etKeluarTab)
        }
        cardSheet.addView(Ui.row(this, Ui.button(this, "Simpan Sheet Aktif", false) {
            simpanSheetAktif(sheetSpn.selectedItem.toString())
        }))
        cardSheet.addView(Ui.row(this, Ui.button(this, "Buat Sheet Baru", false) { buatSheetBaru() }))
        cardSheet.addView(Ui.row(this, Ui.button(this, "Hapus Sheet", false) { konfirmasiHapusSheet() }))
        cardSheet.addView(Ui.row(this, Ui.button(this, "Sync Sheet List", false) { syncSheetList() }))
        if (mode == RebagMode.SPHP) {
            cardSheet.addView(Ui.row(this, Ui.button(this, "Pindahkan Pengeluaran Lama", false) {
                konfirmasiMigrasi()
            }))
        }
        cardSheet.addView(Ui.hint(this, "Baca nama sheet dari spreadsheet."))
        root.addView(cardSheet)

        val info = Ui.card(this).apply {
            addView(Ui.title(context, "VERSI APLIKASI"))
            addView(TextView(context).apply {
                text = try {
                    "Versi ${packageManager.getPackageInfo(packageName, 0).versionName} " +
                        "(${packageManager.getPackageInfo(packageName, 0).versionCode})"
                } catch (_: Exception) { "Versi 1.0" }
                textSize = 13f
                setTextColor(Ui.MUTED)
            })
        }
        root.addView(info)

        val bar = Ui.row(this,
            Ui.button(this, "Simpan", true) { simpan() },
            Ui.button(this, "Cek Update", false) {
                simpan()
                UpdateManager(this@SettingsActivity).cek(true)
            },
            Ui.button(this, "Kembali", false) { finish() }
        )
        bar.setPadding(0, dp(this, 4f), 0, dp(this, 12f))
        root.addView(bar)
    }

    private fun daftarTabPrefs(): String =
        prefs.getString(RebagMode.sheetNamesKey(mode), null)
            ?: if (mode == RebagMode.BANPANG)
                (prefs.getString("sheetNames", null) ?: "REBAG HARIAN")
            else RebagMode.SPHP_TAB

    private fun tabAktif(): String = RebagMode.sheetTersimpan(
        mode,
        prefs.getString(RebagMode.sheetKey(mode), null),
        prefs.getString("sheetName", "REBAG HARIAN")
    )

    private fun keluarTabAktif(): String {
        val k = RebagMode.key(mode)
        if (k != RebagMode.SPHP) return ""
        val sheet = tabAktif()
        val kunci = RebagMode.sheetKeluarMapKey(k)
        val peta = RebagMode.bacaPetaKeluar(prefs.getString(kunci, null))
        val nama = RebagMode.tabKeluarEfektif(k, sheet, peta)
        prefs.edit().putString(kunci,
            RebagMode.petaKeluarDengan(peta, sheet, nama)).apply()
        return nama
    }

    private fun simpanKeluarAktif(nama: String) {
        val k = RebagMode.key(mode)
        if (k != RebagMode.SPHP) return
        val kunci = RebagMode.sheetKeluarMapKey(k)
        val peta = RebagMode.bacaPetaKeluar(prefs.getString(kunci, null))
        prefs.edit().putString(kunci,
            RebagMode.petaKeluarDengan(peta, tabAktif(), nama)).apply()
    }

    private fun tulisPetaKeluar(peta: Map<String, String>) {
        val kunci = RebagMode.sheetKeluarMapKey(RebagMode.SPHP)
        val obj = JSONObject()
        peta.forEach { (key, value) -> obj.put(key, value) }
        prefs.edit().putString(kunci, obj.toString()).apply()
    }

    private fun hapusEntriKeluar(sheet: String) {
        val kunci = RebagMode.sheetKeluarMapKey(RebagMode.SPHP)
        val peta = RebagMode.bacaPetaKeluar(prefs.getString(kunci, null)).toMutableMap()
        peta.remove(sheet)
        tulisPetaKeluar(peta)
    }

    private fun hapusDataLokalSheet(nama: String, aktif: Boolean) {
        val editor = prefs.edit()
        kunciLokalSheet(mode, nama, aktif).forEach { editor.remove(it) }
        editor.apply()
    }

    private fun modeStandalone(): Boolean = prefs.getBoolean("standalone", false)

    private fun tolakStandalone(): Boolean {
        if (!modeStandalone()) return false
        Toast.makeText(this,
            "Mode standalone: aksi sheet/online dinonaktifkan.", Toast.LENGTH_SHORT).show()
        return true
    }

    private fun mulaiLogin() {
        if (tolakStandalone()) return
        startActivityForResult(sheetsManager.intentLogin(), reqLogin)
    }

    private fun sidAktif(): String = SheetsManager.idSheet(
        mode, prefs.getString(RebagMode.sidKey(mode), SheetTemplate.SPREADSHEET_ID_SPHP),
        SheetTemplate.SPREADSHEET_ID
    )

    private fun mintaSid(): Boolean {
        if (sidAktif().isNotBlank()) return true
        Toast.makeText(this, "Isi ID spreadsheet mode ini dulu.", Toast.LENGTH_SHORT).show()
        return false
    }

    private fun simpan() {
        val url = urlEdit.text.toString().trim()
        val standaloneBaru = standaloneCheck.isChecked
        val standaloneLama = prefs.getBoolean("standalone", false)
        if (!standaloneBaru && !url.startsWith("https://")) {
            Toast.makeText(this, "URL Web App harus https://", Toast.LENGTH_SHORT).show()
            return
        }
        val tabBaru = etSheetBaru.text.toString().trim()
        if (tabBaru.isNotBlank()) {
            if (mode == RebagMode.BANPANG) tabBanpangEdit.setText(tabBaru)
            else tabSphpEdit.setText(tabBaru)
        }
        if (mode == RebagMode.SPHP) {
            val lamaSphp = tabAktif()
            val namaSphp = tabSphpEdit.text.toString().trim().ifBlank { RebagMode.SPHP_TAB }
            val galat = SheetNameValidator.validasiNamaPemasukan(namaSphp)
            if (galat != null) {
                Toast.makeText(this, galat, Toast.LENGTH_SHORT).show()
                return
            }
            if (::etKeluarTab.isInitialized) {
                val namaKeluar = etKeluarTab.text.toString().trim()
                if (namaKeluar.isNotBlank()) {
                    val daftarMasuk = daftarTabPrefs()
                        .split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val peta = RebagMode.bacaPetaKeluar(
                        prefs.getString(RebagMode.sheetKeluarMapKey(RebagMode.SPHP), null))
                    val legacy = lamaSphp == RebagMode.SPHP_TAB &&
                        namaKeluar.equals(RebagMode.TAB_KELUAR, ignoreCase = true)
                    val galatK = validasiOverride(namaKeluar, daftarMasuk,
                        peta.values.filter { it != keluarTabAktif() }, legacy)
                    if (galatK != null) {
                        Toast.makeText(this, galatK, Toast.LENGTH_SHORT).show()
                        return
                    }
                    simpanKeluarAktif(namaKeluar)
                }
            }
            if (namaSphp != lamaSphp) {
                RebagMode.kunciLegacyKeSheet(RebagMode.SPHP, namaSphp)
                    .forEach { (dari, ke) ->
                        if (dari.startsWith("notif_")) {
                            val nilai = prefs.getInt(dari, -1)
                            if (nilai >= 0) prefs.edit().putInt(ke, nilai).apply()
                        } else {
                            val nilai = prefs.getString(dari, null)
                            if (nilai != null) prefs.edit().putString(ke, nilai).apply()
                        }
                    }
                val peta = RebagMode.bacaPetaKeluar(
                    prefs.getString(RebagMode.sheetKeluarMapKey(RebagMode.SPHP), null))
                    .toMutableMap()
                val nilai = peta.remove(lamaSphp) ?: RebagMode.TAB_KELUAR
                peta[namaSphp] = nilai
                tulisPetaKeluar(peta)
            }
        }
        val temaLama = prefs.getBoolean("tema_gelap", false)
        val lamaAktif = prefs.getBoolean("notif_aktif", true)
        val lamaInterval = prefs.getInt("notif_interval", 15)
        val baruAktif = notifAktif.isChecked
        val baruInterval = when (intervalSpn.selectedItemPosition) {
            1 -> 30
            2 -> 60
            else -> 15
        }
        prefs.edit()
            .putString("url", url)
            .putString("tokenWebapp", tokenEdit.text.toString().trim().ifBlank { "bebas" })
            .putString("updateUrl", updateEdit.text.toString().trim())
            .putBoolean("autoUpdate", autoCheck.isChecked)
            .putBoolean("notif_aktif", baruAktif)
            .putBoolean("standalone", standaloneBaru)
            .putBoolean("tema_gelap", temaGelapCheck.isChecked)
            .putInt("notif_interval", baruInterval)
            .putString(RebagMode.sidKey(RebagMode.BANPANG), sidBanpangEdit.text.toString().trim())
            .putString(RebagMode.sidKey(RebagMode.SPHP),
                RebagMode.sheetIdDariLink(sidSphpEdit.text.toString()))
            .putString(RebagMode.sheetKey(RebagMode.BANPANG),
                tabBanpangEdit.text.toString().trim().ifBlank {
                    RebagMode.sheetAwal(RebagMode.BANPANG,
                        prefs.getString("sheetName", "REBAG HARIAN"))
                })
            .putString(RebagMode.sheetKey(RebagMode.SPHP),
                tabSphpEdit.text.toString().trim().ifBlank { RebagMode.SPHP_TAB })
            .apply()
        val notifBerubah = notifikasiBerubah(
            lamaAktif, lamaInterval, baruAktif, baruInterval)
        if (standaloneBaru) {
            DataBaruWorker.batalkan(this)
        } else if (notifBerubah || standaloneLama) {
            if (baruAktif) DataBaruWorker.jadwalkanUlang(this)
            else DataBaruWorker.batalkan(this)
            if (perluMintaIzin(baruAktif, Build.VERSION.SDK_INT,
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED)
            ) {
                requestPermissions(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS), 771
                )
            }
        }
        if (temaLama != temaGelapCheck.isChecked) {
            recreate()
            return
        }
        Toast.makeText(this, "Pengaturan disimpan.", Toast.LENGTH_SHORT).show()
    }

    private fun simpanSheetAktif(nama: String) {
        if (mode == RebagMode.SPHP) {
            val galat = SheetNameValidator.validasiNamaPemasukan(nama)
            if (galat != null) {
                Toast.makeText(this, galat, Toast.LENGTH_SHORT).show()
                return
            }
        }
        prefs.edit()
            .putString(RebagMode.sheetKey(mode), nama)
            .apply()
        val daftar = daftarTabPrefs()
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
        if (!daftar.contains(nama)) daftar.add(0, nama)
        prefs.edit().putString(RebagMode.sheetNamesKey(mode), daftar.joinToString(",")).apply()
        etSheetBaru.setText(nama)
        setResult(RESULT_OK, Intent().putExtra("sheetAktif", nama))
        Toast.makeText(this, R.string.simpan_selesai, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun buatSheetBaru() {
        if (tolakStandalone()) return
        val nama = etSheetBaru.text.toString().trim()
        val galat = if (mode == RebagMode.SPHP)
            SheetNameValidator.validasiNamaPemasukan(nama)
        else SheetNameValidator.validasi(nama)
        if (galat != null) {
            Toast.makeText(this, galat, Toast.LENGTH_SHORT).show()
            return
        }
        val pasangan = if (mode == RebagMode.SPHP) RebagMode.namaTabKeluar(nama) else ""
        val pesan = if (pasangan.isEmpty()) "Buat tab '$nama' di Google Sheet?"
        else "Buat tab '$nama' dan tab pengeluaran '$pasangan' di Google Sheet SPHP?"
        AlertDialog.Builder(this)
            .setTitle("Buat sheet")
            .setMessage(pesan)
            .setPositiveButton("Buat") { _, _ ->
                if (mode == RebagMode.SPHP) {
                    buatSheetLewatScript(nama)
                } else if (sheetsManager.akunMasuk() == null) {
                    namaTertunda = nama
                    loginUntukBuat = true
                    startActivityForResult(sheetsManager.intentLogin(), reqLogin)
                } else {
                    buatSheetLewatApi(nama)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun buatSheetLewatScript(nama: String) {
        if (tolakStandalone()) return
        if (!mintaSid()) return
        val url = urlEdit.text.toString().trim()
            .ifEmpty { prefs.getString("url", "")?.trim().orEmpty() }
        if (!url.startsWith("https://")) {
            Toast.makeText(this, "Isi URL Web App dulu di Pengaturan.", Toast.LENGTH_SHORT).show()
            return
        }
        val keluar = RebagMode.namaTabKeluar(nama)
        Thread {
            try {
                val body = JSONObject().apply {
                    put("token", MainActivity.tokenDariPrefs(prefs.getString("tokenWebapp", null)))
                    put("action", "buat")
                    put("sheet", nama)
                    put("sheetKeluar", keluar)
                    put("spreadsheetId", sidAktif())
                    put("pengali", RebagMode.pengali(mode))
                    put("rows", JSONArray())
                }
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 20000
                conn.readTimeout = 30000
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val resp = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                runOnUiThread {
                    if (resp.optBoolean("ok")) {
                        val daftar = daftarSheetPrefs().toMutableList()
                        if (!SheetNameValidator.sudahAda(nama, daftar)) daftar.add(0, nama)
                        val peta = RebagMode.bacaPetaKeluar(
                            prefs.getString(RebagMode.sheetKeluarMapKey(RebagMode.SPHP), null)
                        ).toMutableMap()
                        peta[nama] = resp.optString("sheetKeluar").ifBlank { keluar }
                        tulisPetaKeluar(peta)
                        prefs.edit()
                            .putString(RebagMode.sheetKey(mode), nama)
                            .putString(RebagMode.sheetNamesKey(mode), daftar.joinToString(","))
                            .apply()
                        etSheetBaru.setText(nama)
                        if (::etKeluarTab.isInitialized) etKeluarTab.setText(peta[nama])
                        pilihSheetList(daftar)
                        Toast.makeText(this@SettingsActivity,
                            "Sheet '$nama' dan '${peta[nama]}' dibuat.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@SettingsActivity,
                            "Gagal: ${resp.optString("error")}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@SettingsActivity,
                        "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun buatSheetLewatApi(nama: String) {
        if (tolakStandalone()) return
        if (!mintaSid()) return
        sheetsManager.buatSheet(sidAktif(), nama, RebagMode.pengali(mode)) { berhasil, pesan ->
            if (berhasil) {
                val daftar = daftarTabPrefs()
                    .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
                if (!SheetNameValidator.sudahAda(nama, daftar)) daftar.add(0, nama)
                prefs.edit()
                    .putString(RebagMode.sheetKey(mode), nama)
                    .putString(RebagMode.sheetNamesKey(mode), daftar.joinToString(","))
                    .apply()
                etSheetBaru.setText(nama)
                pilihSheetList(daftar)
                Toast.makeText(this@SettingsActivity, "Sheet '$nama' dibuat.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@SettingsActivity, pesan, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun daftarSheetPrefs(): List<String> =
        daftarTabPrefs().split(",").map { it.trim() }.filter { it.isNotEmpty() }

    private fun konfirmasiHapusSheet() {
        if (tolakStandalone()) return
        val nama = sheetSpn.selectedItem as? String
        if (nama.isNullOrBlank()) {
            Toast.makeText(this, "Pilih sheet yang akan dihapus dulu.", Toast.LENGTH_SHORT).show()
            return
        }
        val sisa = daftarSheetPrefs().filter { it != nama }
        if (!SheetsManager.bisaHapus(nama, daftarSheetPrefs())) {
            Toast.makeText(this, "Tidak bisa menghapus satu-satunya sheet.", Toast.LENGTH_SHORT).show()
            return
        }
        val petaHapus = RebagMode.bacaPetaKeluar(
            prefs.getString(RebagMode.sheetKeluarMapKey(RebagMode.SPHP), null))
        val pasangan = if (mode == RebagMode.SPHP)
            RebagMode.tabKeluarEfektif(RebagMode.SPHP, nama, petaHapus) else ""
        val pesanHapus = if (pasangan.isEmpty())
            "Hapus sheet '$nama'? Semua data di sheet ini akan hilang permanen."
        else "Hapus sheet '$nama' dan sheet pengeluaran '$pasangan'? Data keduanya akan hilang permanen."
        AlertDialog.Builder(this)
            .setTitle("Hapus sheet")
            .setMessage(pesanHapus)
            .setPositiveButton("HAPUS") { _, _ ->
                if (mode == RebagMode.SPHP) {
                    hapusSheetLewatScript(nama, sisa)
                } else if (sheetsManager.akunMasuk() == null) {
                    namaTertunda = nama
                    hapusTertunda = true
                    startActivityForResult(sheetsManager.intentLogin(), reqLogin)
                } else {
                    jalankanHapusSheet(nama, sisa)
                }
            }
            .setNegativeButton("BATAL", null)
            .show()
    }

    private fun jalankanHapusSheet(nama: String, sisa: List<String>) {
        if (tolakStandalone()) return
        if (mode == RebagMode.SPHP) {
            hapusSheetLewatScript(nama, sisa)
            return
        }
        if (!mintaSid()) return
        sheetsManager.hapusSheet(sidAktif(), nama) { berhasil, pesan ->
            if (berhasil) {
                val aktifDihapus = nama == tabAktif()
                val sisaSekarang = daftarSheetPrefs().filter { it != nama }.ifEmpty { sisa }
                val editor = prefs.edit()
                    .putString(RebagMode.sheetNamesKey(mode), sisaSekarang.joinToString(","))
                if (aktifDihapus) {
                    val pengganti = SheetsManager.sheetPengganti(nama, daftarSheetPrefs())
                        ?: RebagMode.sheetAwal(mode, "REBAG HARIAN")
                    editor.putString(RebagMode.sheetKey(mode), pengganti)
                    etSheetBaru.setText(pengganti)
                }
                editor.apply()
                hapusDataLokalSheet(nama, aktifDihapus)
                pilihSheetList(sisaSekarang)
                Toast.makeText(this@SettingsActivity, "Sheet '$nama' dihapus.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@SettingsActivity, pesan, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun hapusSheetLewatScript(nama: String, sisa: List<String>) {
        if (tolakStandalone()) return
        if (!mintaSid()) return
        val url = urlEdit.text.toString().trim()
            .ifEmpty { prefs.getString("url", "")?.trim().orEmpty() }
        if (!url.startsWith("https://")) {
            Toast.makeText(this, "Isi URL Web App dulu di Pengaturan.", Toast.LENGTH_SHORT).show()
            return
        }
        val peta = RebagMode.bacaPetaKeluar(
            prefs.getString(RebagMode.sheetKeluarMapKey(RebagMode.SPHP), null))
        val keluar = RebagMode.tabKeluarEfektif(RebagMode.SPHP, nama, peta)
        Thread {
            try {
                val body = JSONObject().apply {
                    put("token", MainActivity.tokenDariPrefs(prefs.getString("tokenWebapp", null)))
                    put("action", "hapusTab")
                    put("sheet", nama)
                    put("sheetKeluar", keluar)
                    put("spreadsheetId", sidAktif())
                    put("pengali", RebagMode.pengali(mode))
                    put("rows", JSONArray())
                }
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 20000
                conn.readTimeout = 30000
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val resp = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                runOnUiThread {
                    if (resp.optBoolean("ok")) {
                        val aktifDihapus = nama == tabAktif()
                        val sisaSekarang = daftarSheetPrefs().filter { it != nama }.ifEmpty { sisa }
                        val editor = prefs.edit()
                            .putString(RebagMode.sheetNamesKey(mode), sisaSekarang.joinToString(","))
                        if (aktifDihapus) {
                            val pengganti = SheetsManager.sheetPengganti(nama, daftarSheetPrefs())
                                ?: RebagMode.SPHP_TAB
                            editor.putString(RebagMode.sheetKey(mode), pengganti)
                            etSheetBaru.setText(pengganti)
                            if (::etKeluarTab.isInitialized) {
                                etKeluarTab.setText(keluarTabAktif())
                            }
                        }
                        editor.apply()
                        hapusDataLokalSheet(nama, aktifDihapus)
                        hapusEntriKeluar(nama)
                        pilihSheetList(sisaSekarang)
                        Toast.makeText(this@SettingsActivity,
                            "Sheet '$nama' dan '$keluar' dihapus.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@SettingsActivity,
                            "Gagal: ${resp.optString("error")}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@SettingsActivity,
                        "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != reqLogin) return
        val email = sheetsManager.akunMasuk()?.email
        akunHint.text = if (email.isNullOrBlank())
            "Login Google hanya diperlukan untuk manajemen sheet Banpang."
        else "Login sebagai $email"
        val nama = namaTertunda
        val untukBuat = loginUntukBuat
        val untukHapus = hapusTertunda
        namaTertunda = null
        loginUntukBuat = false
        hapusTertunda = false
        if (resultCode == RESULT_OK) {
            if (untukHapus && !nama.isNullOrBlank()) {
                jalankanHapusSheet(nama, daftarSheetPrefs().filter { it != nama })
            } else if (untukBuat && !nama.isNullOrBlank()) {
                buatSheetLewatApi(nama)
            }
        } else {
            Toast.makeText(this, "Login Google gagal.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun buatSheet(nama: String) {
        if (tolakStandalone()) return
        if (!mintaSid()) return
        val url = urlEdit.text.toString().trim()
            .ifEmpty { prefs.getString("url", "")?.trim().orEmpty() }
        if (url.isEmpty() || !url.startsWith("https://")) {
            Toast.makeText(this, "Isi URL Web App dulu di Pengaturan.", Toast.LENGTH_SHORT).show()
            return
        }
        Thread {
            try {
                val body = JSONObject().apply {
                    put("token", MainActivity.tokenDariPrefs(prefs.getString("tokenWebapp", null)))
                    put("sheet", nama)
                    put("spreadsheetId", sidAktif())
                    put("action", "buat")
                    put("rows", org.json.JSONArray())
                }
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 20000
                conn.readTimeout = 30000
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toString().toByteArray(charset("UTF-8"))) }
                val resp = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                runOnUiThread {
                    if (resp.optBoolean("ok")) {
                        val editor = prefs.edit()
                        val daftar = daftarTabPrefs()
                            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
                        if (!daftar.contains(nama)) daftar.add(0, nama)
                        editor.putString(RebagMode.sheetNamesKey(mode), daftar.joinToString(","))
                        editor.putString(RebagMode.sheetKey(mode), nama)
                        editor.apply()
                        pilihSheetList(daftar)
                        Toast.makeText(this@SettingsActivity, R.string.simpan_selesai, Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this@SettingsActivity, "Gagal: ${resp.optString("error")}", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@SettingsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun konfirmasiMigrasi() {
        if (tolakStandalone()) return
        if (mode != RebagMode.SPHP) {
            Toast.makeText(this, "Pemisahan pengeluaran hanya untuk mode Rebag SPHP.",
                Toast.LENGTH_SHORT).show()
            return
        }
        if (!mintaSid()) return
        val url = urlEdit.text.toString().trim()
            .ifEmpty { prefs.getString("url", "")?.trim().orEmpty() }
        if (!url.startsWith("https://")) {
            Toast.makeText(this, "Isi URL Web App dulu di Pengaturan.",
                Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Pindahkan Pengeluaran Lama")
            .setMessage("Pindahkan baris pengeluaran dari tab '${tabAktif()}' ke tab 'PENGELUARAN'?\nSaldo dihitung ulang. Aman dijalankan lagi.")
            .setPositiveButton("Pindahkan") { _, _ ->
                Thread {
                    try {
                        val body = JSONObject().apply {
                            put("token", MainActivity.tokenDariPrefs(prefs.getString("tokenWebapp", null)))
                            put("action", "migrasiPemisahan")
                            put("sheet", tabAktif())
                            put("spreadsheetId", sidAktif())
                            put("pengali", RebagMode.pengali(mode))
                            put("rows", org.json.JSONArray())
                        }
                        val conn = URL(url).openConnection() as HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.doOutput = true
                        conn.connectTimeout = 20000
                        conn.readTimeout = 30000
                        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        conn.outputStream.use {
                            it.write(body.toString().toByteArray(Charsets.UTF_8))
                        }
                        val resp = JSONObject(
                            conn.inputStream.bufferedReader().use { it.readText() }
                        )
                        runOnUiThread {
                            if (resp.optBoolean("ok")) {
                                Toast.makeText(this@SettingsActivity,
                                    "Dipindah ${resp.optInt("dipindah")} baris pengeluaran.",
                                    Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(this@SettingsActivity,
                                    "Gagal: ${resp.optString("error")}",
                                    Toast.LENGTH_LONG).show()
                            }
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            Toast.makeText(this@SettingsActivity,
                                "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }.start()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun syncSheetList() {
        if (tolakStandalone()) return
        if (!mintaSid()) return
        val url = urlEdit.text.toString().trim()
            .ifEmpty { prefs.getString("url", "")?.trim().orEmpty() }
        if (url.isEmpty() || !url.startsWith("https://")) {
            Toast.makeText(this, "Isi URL Web App dulu di Pengaturan.", Toast.LENGTH_SHORT).show()
            return
        }
        Thread {
            try {
                val body = JSONObject().apply {
                    put("token", MainActivity.tokenDariPrefs(prefs.getString("tokenWebapp", null)))
                    put("action", "daftar")
                    put("spreadsheetId", sidAktif())
                    put("rows", org.json.JSONArray())
                }
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 20000
                conn.readTimeout = 30000
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toString().toByteArray(charset("UTF-8"))) }
                val resp = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                runOnUiThread {
                    if (resp.optBoolean("ok")) {
                        val sheets = resp.optString("sheets", "")
                        val daftar = filterTabPemasukan(
                            sheets.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        ).toMutableList()
                        val editor = prefs.edit()
                        editor.putString(RebagMode.sheetNamesKey(mode), daftar.joinToString(","))
                        val current = tabAktif().trim()
                        if (daftar.isNotEmpty() && (current.isEmpty() || !daftar.contains(current))) {
                            editor.putString(RebagMode.sheetKey(mode), daftar[0])
                            etSheetBaru.setText(daftar[0])
                        }
                        editor.apply()
                        pilihSheetList(daftar)
                        Toast.makeText(this@SettingsActivity, "Sheet terdeteksi: ${daftar.size} | ${daftar.joinToString(", ")}", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@SettingsActivity, "Gagal: ${resp.optString("error")}", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@SettingsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun pilihSheetList(daftar: List<String>) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, daftar.toTypedArray())
        adapter.setDropDownViewResource(android.R.layout.simple_dropdown_item_1line)
        sheetSpn.adapter = adapter
        val selected = tabAktif().trim()
        val idx = if (selected != null && selected.isNotEmpty()) daftar.indexOf(selected) else -1
        sheetSpn.setSelection(if (idx >= 0) idx else 0)
    }

    companion object {
        fun kunciLokalSheet(mode: String, sheet: String, aktif: Boolean = true): List<String> {
            val k = RebagMode.key(mode)
            if (k == RebagMode.SPHP) {
                val nama = sheet.trim()
                return if (nama == RebagMode.SPHP_TAB) listOf(
                    RebagMode.rowsKey(k), RebagMode.draftKey(k),
                    RebagMode.notifMasukKey(k), RebagMode.notifKeluarKey(k)
                ) else listOf(
                    RebagMode.rowsSheetKey(k, nama), RebagMode.draftSheetKey(k, nama),
                    RebagMode.notifMasukSheetKey(k, nama),
                    RebagMode.notifKeluarSheetKey(k, nama)
                )
            }
            if (!aktif) return emptyList()
            return listOf(
                RebagMode.rowsKey(k), RebagMode.draftKey(k),
                RebagMode.notifMasukKey(k), RebagMode.notifKeluarKey(k)
            )
        }

        fun filterTabPemasukan(daftar: List<String>): List<String> = daftar.filter { n ->
            val bersih = n.trim()
            bersih != RebagMode.TAB_KELUAR &&
                !bersih.endsWith(" - ${RebagMode.TAB_KELUAR}", ignoreCase = true)
        }

        fun validasiOverride(
            nama: String, daftarPemasukan: List<String>, daftarKeluar: List<String>,
            legacy: Boolean = false
        ): String? {
            val galat = SheetNameValidator.validasi(nama)
            if (galat != null) return galat
            val bersih = nama.trim()
            if (bersih.equals(RebagMode.TAB_KELUAR, ignoreCase = true)) {
                if (legacy) return null
                return "Nama tab pengeluaran tidak boleh '${RebagMode.TAB_KELUAR}'."
            }
            if (daftarPemasukan.any { it.equals(bersih, ignoreCase = true) }) {
                return "Nama tab pengeluaran bentrok dengan tab pemasukan."
            }
            if (daftarKeluar.any { it.equals(bersih, ignoreCase = true) }) {
                return "Nama tab pengeluaran sudah dipakai sheet lain."
            }
            if (!bersih.endsWith(" - ${RebagMode.TAB_KELUAR}", ignoreCase = true)) {
                return "Nama tab pengeluaran harus diakhiri ' - ${RebagMode.TAB_KELUAR}'."
            }
            return null
        }

        fun perluMintaIzin(aktif: Boolean, api: Int, granted: Boolean): Boolean =
            aktif && api >= 33 && !granted

        fun notifikasiBerubah(
            lamaAktif: Boolean, lamaInterval: Int,
            baruAktif: Boolean, baruInterval: Int
        ): Boolean = lamaAktif != baruAktif || lamaInterval != baruInterval
    }
}
