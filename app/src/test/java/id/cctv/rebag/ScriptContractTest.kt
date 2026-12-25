package id.cctv.rebag

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/** Menjaga kedua salinan Apps Script tetap sinkron dan memuat kontrak tab pengeluaran. */
class ScriptContractTest {

    private val root: File by lazy {
        generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .first { File(it, "docs/apps-script/TanpaToken.gs").exists() }
    }

    private val skrip: List<File> by lazy {
        val lain = File(System.getProperty(
            "rebag.script.copy",
            "C:/Users/zoldy/Documents/rebag-simple/google/TanpaToken.gs"
        ) ?: "C:/Users/zoldy/Documents/rebag-simple/google/TanpaToken.gs")
        listOf(File(root, "docs/apps-script/TanpaToken.gs")) +
            if (lain.exists()) listOf(lain) else emptyList()
    }

    @Test
    fun skripTidakMembuatTabKeluarDenganFormatSalah() {
        skrip.forEach { file ->
            val isi = file.readText()
            assertTrue("$file masih memanggil _pastikanTab untuk tab pengeluaran",
                isi.contains("body.sheet === NAMA_KELUAR_AKTIF ? null"))
            assertTrue("$file tidak punya ringData yang aman untuk tab pengeluaran",
                isi.contains("var ringData = sh ? _cariRingkasan(sh) : 0"))
        }
    }

    @Test
    fun workerMenyiapkanNotifikasiDataBaru() {
        val file = File(root, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt")
        assertTrue("File Worker tidak ada: $file", file.exists())
        val isi = file.readText()
        assertTrue("Worker tidak punya channel data_baru",
            isi.contains("CHANNEL_ID = \"data_baru\""))
        assertTrue("Worker tidak punya teks notifikasi",
            isi.contains("Ada data baru — tekan Tarik Data"))
        val notif = isi.indexOf("tampilkanNotifikasi()")
        assertTrue("Worker tidak mengecek izin sebelum notifikasi",
            isi.indexOf("bolehNotifikasi") in 0 until notif)
        assertTrue("Worker tidak memperbarui baseline setelah notifikasi",
            isi.indexOf("MainActivity.simpanBaseline(", notif) > notif)
        assertTrue("cekbaru tidak memakai filter No/Lokasi yang sama dengan aplikasi",
            skrip.all { f ->
                val t = f.readText()
                t.contains("_angka(isiCek[ic][0]) !== 0") &&
                    t.contains("_teks(isiCek[ic][6]).trim() !== ''")
            })
    }

    @Test
    fun kartuRekapTidakDibatasiSphp() {
        val isi = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue("Judul kartu belum diganti",
            isi.contains("Ui.title(this, \"REKAP PER TANGGAL\")"))
        assertTrue("Kartu masih disembunyikan di Banpang",
            !isi.contains("keluarRingkasCard.visibility = if (sphpAktif)"))
        assertTrue("Rendering belum pakai rekapPerTanggal",
            isi.contains("rekapPerTanggal(rows, mode)"))
    }

    @Test
    fun laporanRekapUi() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("\"Simpan Rekap\""))
        assertTrue(m.contains("\"Bagikan Rekap\""))
        assertTrue(m.contains("LaporanRekap.buatPng("))
    }

    @Test
    fun temaGelapUi() {
        val u = File(root, "app/src/main/java/id/cctv/rebag/Ui.kt").readText()
        assertTrue(u.contains("fun terapkanTema(gelap: Boolean)"))
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("Ui.terapkanTema(gelap)"))
        val s = File(root, "app/src/main/java/id/cctv/rebag/SettingsActivity.kt").readText()
        assertTrue(s.contains("Mode gelap"))
        assertTrue(s.contains("recreate()"))
    }

    @Test
    fun temaGelapDiterapkanPenuh() {
        val u = File(root, "app/src/main/java/id/cctv/rebag/Ui.kt").readText()
        assertTrue("Ui tidak punya warna teks di atas aksen", u.contains("ON_ACCENT"))
        assertTrue("Ui tidak punya helper checkbox", u.contains("fun rapikanCheckBox("))
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue("MainActivity tidak memilih tema gelap Android",
            m.contains("Theme_Material_NoActionBar"))
        assertTrue("MainActivity tidak recreate saat tema berubah",
            m.contains("gelapTerakhir"))
        assertTrue("MainActivity masih memakai Color.WHITE hardcoded",
            !m.contains("Color.WHITE"))
        val s = File(root, "app/src/main/java/id/cctv/rebag/SettingsActivity.kt").readText()
        assertTrue("Settings tidak memilih tema gelap Android",
            s.contains("Theme_Material_NoActionBar"))
        assertTrue("Settings masih memakai EditText mentah", !s.contains("EditText(this)"))
        assertTrue("Checkbox Settings belum mengikuti tema",
            s.contains("Ui.rapikanCheckBox("))
        val awalTema = s.indexOf("temaGelapCheck = CheckBox(this)")
        val akhirTema = s.indexOf("cardNotif.addView(temaGelapCheck)", awalTema)
        assertTrue("Blok checkbox mode gelap tidak ditemukan",
            awalTema >= 0 && akhirTema > awalTema)
        val blokTema = s.substring(awalTema, akhirTema)
        assertTrue("Toggle mode gelap harus langsung menerapkan tema",
            blokTema.contains("setOnCheckedChangeListener") &&
                blokTema.contains("recreate()"))
    }

    @Test
    fun kelolaAntreanUi() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("\"BELUM TERKIRIM\""))
        assertTrue(m.contains("\"Hapus Antrean\""))
        assertTrue(m.contains("\"Kirim Ulang\""))
        assertTrue(m.contains("ringkasAntrean(antrean)"))
    }

    @Test
    fun tokenWebAppDicekScript() {
        skrip.forEach { f ->
            val t = f.readText()
            assertTrue("${f.name} tidak punya pemeriksaan token", t.contains("TOKEN !== '***'"))
            assertTrue("${f.name} tidak menolak token salah",
                t.contains("Token Web App salah"))
        }
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("tokenDariPrefs("))
        val s = File(root, "app/src/main/java/id/cctv/rebag/SettingsActivity.kt").readText()
        assertTrue(s.contains("Token Web App"))
    }

    @Test
    fun pencarianDataDiAplikasi() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("Cari tanggal / lokasi / keterangan"))
        assertTrue(m.contains("filterRows(rows,"))
    }

    @Test
    fun barisHarianMenampilkanKuantum() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue("barisView belum memakai teksNilaiBaris",
            m.contains("teksNilaiBaris(mode, masuk, keluar, angka(b.optString(2)))"))
    }

    @Test
    fun kartuKalkulatorTanggalAda() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("Ui.title(this, \"KALKULATOR TANGGAL\")"))
        assertTrue(m.contains("\"Pilih tanggal (ketuk untuk memilih)\""))
        assertTrue(m.contains("\"Tambah koli per tanggal\""))
        assertTrue(m.contains("\"Simpan Koli\""))
        assertTrue(m.contains("private fun renderKalkulator()"))
        assertTrue(m.contains("private fun simpanKalkulatorLanjut()"))
        assertTrue(m.contains("tambahBarisKalkulator("))
        assertTrue(m.contains("totalTanggalTerpilih("))
        assertTrue(m.contains("totalTambahanKoli("))
    }

    @Test
    fun pindahSheetMemuatUlangDataSecaraEksplisit() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        val s = File(root, "app/src/main/java/id/cctv/rebag/SettingsActivity.kt").readText()
        assertTrue("Settings tidak mengirim hasil sheet aktif",
            s.contains("setResult(RESULT_OK, Intent().putExtra(\"sheetAktif\""))
        assertTrue("MainActivity tidak membuka Settings untuk hasil",
            m.contains("SettingsActivity::class.java), reqSettings"))
        assertTrue("MainActivity tidak menangani hasil sheet aktif",
            m.contains("requestCode == reqSettings"))
        assertTrue("MainActivity tidak memuat ulang dari hasil",
            m.contains("muatUlangSheet("))
    }

    @Test
    fun draftTersimpanSaatActivityDitutup() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        val mulai = m.indexOf("override fun onPause()")
        assertTrue("MainActivity tidak punya onPause", mulai >= 0)
        val selesai = m.indexOf("override fun onResume()", mulai)
        assertTrue("onResume tidak ditemukan setelah onPause", selesai > mulai)
        assertTrue("onPause tidak menyimpan draft",
            m.substring(mulai, selesai).contains("simpanDraft()"))
    }

    @Test
    fun antreanMenyimpanSheetKeluar() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue("antrean tidak menyimpan sheetKeluar", m.contains("put(\"sheetKeluar\", requestKeluar)"))
        val w = File(root, "app/src/main/java/id/cctv/rebag/SinkronWorker.kt").readText()
        assertTrue("retry tidak mengirim sheetKeluar", w.contains("put(\"sheetKeluar\""))
    }

    @Test
    fun sinkronWorkerOtomatis() {
        val w = File(root, "app/src/main/java/id/cctv/rebag/SinkronWorker.kt")
        assertTrue("Worker tidak ada", w.exists())
        val isi = w.readText()
        assertTrue(isi.contains("NetworkType.CONNECTED"))
        assertTrue(isi.contains("cancelUniqueWork").not())
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("SinkronWorker.jadwalkan(this)"))
    }

    @Test
    fun backupSebelumHapusSemua() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        val awal = m.indexOf("private fun hapusSemua()")
        val backup = m.indexOf("simpanKeDownload(", awal)
        val hapus = m.indexOf("rows = JSONArray()", awal)
        assertTrue("Backup tidak ditemukan di hapusSemua", backup > awal)
        assertTrue("Backup harus sebelum rows dikosongkan", backup < hapus)
    }

    @Test
    fun tombolImporFile() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("\"Impor File\""))
        assertTrue(m.contains("Intent.ACTION_OPEN_DOCUMENT"))
        assertTrue(m.contains("DataImporter.xlsx("))
        assertTrue(m.contains("DataImporter.csvHasil("))
        assertTrue(m.contains("pasanganImpor("))
    }

    @Test
    fun tombolSimpanKeMemori() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("\"Simpan Excel\""))
        assertTrue(m.contains("\"Simpan CSV\""))
        assertTrue(m.contains("private fun simpanKeDownload("))
        assertTrue(m.contains("MediaStore.Downloads.EXTERNAL_CONTENT_URI"))
    }

    @Test
    fun standaloneMemotongJaringan() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("standaloneAktif("))
        assertTrue(m.contains("Mode standalone"))
        val w = File(root, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt").readText()
        assertTrue(w.contains("standalone"))
        val s = File(root, "app/src/main/java/id/cctv/rebag/SettingsActivity.kt").readText()
        assertTrue(s.contains("standalone"))
    }

    @Test
    fun standaloneMematikanSemuaJaringan() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        val awalRetry = m.indexOf("private fun retryAntrean()")
        val akhirRetry = m.indexOf("private fun kirimUlangItem(", awalRetry)
        assertTrue("retryAntrean tidak ditemukan",
            awalRetry >= 0 && akhirRetry > awalRetry)
        assertTrue("Retry antrean tidak dicek standalone",
            m.substring(awalRetry, akhirRetry).contains("modeStandalone()"))
        val awalResume = m.indexOf("override fun onResume()")
        val akhirResume = m.indexOf("private fun muatUlangSheet()", awalResume)
        assertTrue("onResume tidak ditemukan",
            awalResume >= 0 && akhirResume > awalResume)
        assertTrue("MainActivity tidak recreate saat standalone berubah",
            m.substring(awalResume, akhirResume).contains("standaloneTerakhir"))
        val u = File(root, "app/src/main/java/id/cctv/rebag/UpdateManager.kt").readText()
        assertTrue("UpdateManager tidak mematikan cek update saat standalone",
            u.contains("\"standalone\", false"))
        val s = File(root, "app/src/main/java/id/cctv/rebag/SettingsActivity.kt").readText()
        assertTrue("Settings tidak punya guard standalone",
            s.contains("private fun tolakStandalone()"))
        val jumlah = Regex("if \\(tolakStandalone\\(\\)\\) return").findAll(s).count()
        assertTrue("Aksi jaringan Settings belum diblokir standalone (hanya $jumlah)",
            jumlah >= 5)
        val awalSimpan = s.indexOf("private fun simpan()")
        val akhirSimpan = s.indexOf("private fun simpanSheetAktif(", awalSimpan)
        assertTrue("simpan() tidak ditemukan",
            awalSimpan >= 0 && akhirSimpan > awalSimpan)
        assertTrue("Simpan pengaturan tidak melonggarkan URL saat standalone",
            s.substring(awalSimpan, akhirSimpan)
                .contains("!standaloneBaru && !url.startsWith"))
    }

    @Test
    fun tombolEksporExcel() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("\"Ekspor Excel\""))
        assertTrue(m.contains("ExcelExporter.buatXlsx("))
        assertTrue(m.contains(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
    }

    @Test
    fun notifikasiTarikSaatAktivitasSudahDibuka() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("override fun onNewIntent("))
        assertTrue(m.contains("removeExtra(DataBaruWorker.EXTRA_TARIK)"))
    }

    @Test
    fun notifikasiMembawaExtraTarik() {
        val w = File(root, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt").readText()
        assertTrue(w.contains("EXTRA_TARIK"))
        assertTrue(w.contains("putExtra(DataBaruWorker.EXTRA_TARIK, true)") ||
            w.contains("putExtra(EXTRA_TARIK, true)"))
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(m.contains("harusTarikOtomatis("))
        assertTrue(m.contains("removeExtra(DataBaruWorker.EXTRA_TARIK)"))
    }

    @Test
    fun retryAntrean() {
        val isi = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue(isi.contains("private fun retryAntrean()"))
        assertTrue(isi.contains("\"Retry\""))
        assertTrue(isi.contains("antreanMode(requestMode)"))
        assertTrue(isi.contains("menunggu Retry"))
    }

    @Test
    fun pengaturanNotifikasi() {
        val s = File(root, "app/src/main/java/id/cctv/rebag/SettingsActivity.kt").readText()
        assertTrue(s.contains("\"NOTIFIKASI DATA BARU\""))
        assertTrue(s.contains("notif_aktif"))
        assertTrue(s.contains("notif_interval"))
        assertTrue(s.contains("DataBaruWorker.jadwalkanUlang(this)"))
        assertTrue(s.contains("DataBaruWorker.batalkan(this)"))
    }

    @Test
    fun workerHentikanSaatDimatikan() {
        val w = File(root, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt").readText()
        assertTrue(w.contains("notifikasiAktif(prefs)"))
    }

    @Test
    fun jadwalkanUlangPakaiReplace() {
        val w = File(root, "app/src/main/java/id/cctv/rebag/DataBaruWorker.kt").readText()
        assertTrue(w.contains("ExistingPeriodicWorkPolicy.REPLACE"))
    }

    @Test
    fun tombolEksporCsv() {
        val isi = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue("Tombol Ekspor CSV belum ada", isi.contains("\"Ekspor CSV\""))
        assertTrue("Chooser CSV belum ada", isi.contains("Intent.ACTION_SEND"))
        assertTrue("Tipe CSV salah", isi.contains("\"text/csv\""))
    }

    @Test
    fun barisRekapMemakaiLebarPenuh() {
        val isi = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        assertTrue("Tidak ada helper baris rekap", isi.contains("private fun barisRekap("))
        assertTrue("Baris rekap tidak memakai MATCH_PARENT",
            Regex("""baris\.layoutParams = LinearLayout\.LayoutParams\([\s\S]{0,120}?MATCH_PARENT""")
                .containsMatchIn(isi))
    }

    @Test
    fun skripMenyediakanAksiCekbaru() {
        val token = listOf(
            "aksi === 'cekbaru'",
            "masuk: masukCek",
            "keluar: keluarCek"
        )
        skrip.forEach { file ->
            val isi = file.readText()
            token.forEach { t ->
                assertTrue("$file tidak mengandung '$t'", isi.contains(t))
            }
        }
    }

    @Test
    fun skripMenghapusRekapLamaTabPengeluaran() {
        skrip.forEach { file ->
            val isi = file.readText()
            assertTrue("$file tidak menghapus rekap lama E:J",
                isi.contains("sh.getRange(1, 5, 3, 6).clear()"))
        }
    }

    @Test
    fun skripMigrasiHanyaUntukTabRebagSphp() {
        skrip.forEach { file ->
            val isi = file.readText()
            assertTrue("$file tidak punya NAMA_TAB_SPHP", isi.contains("NAMA_TAB_SPHP"))
            assertTrue("$file tidak mengunci migrasi ke tab REBAG SPHP",
                isi.contains("var shMigrasi = ss.getSheetByName(NAMA_TAB_SPHP)"))
        }
    }

    @Test
    fun skripPunyaKuantumKeluar() {
        val token = listOf(
            "JUMLAH_KOLOM_KELUAR",
            "'Kuantum Keluar'",
            "_angka(x[7]) * pengali",
            "function _rapikanKolomKeluar",
            "_rapikanKolomKeluar(shRapiK, pengali)",
            "new Date(Date.UTC(1899, 11, 30)"
        )
        skrip.forEach { file ->
            val isi = file.readText()
            token.forEach { t ->
                assertTrue("$file tidak mengandung '$t'", isi.contains(t))
            }
        }
    }

    @Test
    fun skripMigrasiMerapikanNomorPerTab() {
        skrip.forEach { file ->
            val isi = file.readText()
            assertTrue("$file tidak punya _rapikanNoTab", isi.contains("function _rapikanNoTab"))
            assertTrue("$file tidak punya _rapikanAkumulasi", isi.contains("function _rapikanAkumulasi"))
            assertTrue("$file tidak memperbaiki akumulasi saat tanpa KELUAR",
                isi.contains("_rapikanAkumulasi(shMigrasi, JUMLAH_KOLOM, pengali)"))
            assertTrue("$file tidak merapikan nomor saat tanpa KELUAR",
                isi.contains("_rapikanNoTab(shMigrasi, JUMLAH_KOLOM, pengali)"))
        }
    }

    @Test
    fun skripMigrasiMenjagaSaldoDanPengali() {
        val token = listOf(
            "saldoM += _angka(xM[4])",
            "xM[2] = saldoM",
            "xM[3] = saldoM * pengali",
            "SISA (Masuk - Keluar)",
            "SUM(' + refKeluar + ')",
            "IFERROR(C' + (h + 3) + '-SUM(' + refKeluar + ')"
        )
        skrip.forEach { file ->
            val isi = file.readText()
            token.forEach { t ->
                assertTrue("$file tidak mengandung '$t'", isi.contains(t))
            }
        }
    }

    @Test
    fun ukuranFontSepuluhDiterapkanDiTigaLokasi() {
        skrip.forEach { file ->
            val jumlah = Regex("setFontSize\\(10\\)").findAll(file.readText()).count()
            assertTrue("$file hanya punya $jumlah setFontSize(10)", jumlah >= 3)
        }
    }

    @Test
    fun keduaSkripMendukungMigrasiDanHapusEdit() {
        val token = listOf(
            "function _samaKeluar",
            "aksi === 'migrasiPemisahan'",
            "dipindah:",
            "var shClearK"
        )
        skrip.forEach { file ->
            assertTrue("File skrip tidak ada: $file", file.exists())
            val isi = file.readText()
            token.forEach { t ->
                assertTrue("$file tidak mengandung '$t'", isi.contains(t))
            }
        }
    }

    @Test
    fun keduaSkripMendukungAksiPengeluaran() {
        val token = listOf(
            "aksi === 'bacaPengeluaran'",
            "aksi === 'setSaldo'",
            "body.sheet === NAMA_TAB_KELUAR",
            "\"KELUAR\""
        )
        skrip.forEach { file ->
            assertTrue("File skrip tidak ada: $file", file.exists())
            val isi = file.readText()
            token.forEach { t ->
                assertTrue("$file tidak mengandung '$t'", isi.contains(t))
            }
        }
    }

    @Test
    fun keduaSkripMemilikiKontrakTabPengeluaran() {
        val token = listOf(
            "NAMA_TAB_KELUAR",
            "function _formatPengeluaran",
            "function _pastikanTabKeluar",
            "'setSaldo'",
            "'bacaPengeluaran'",
            "'migrasiPemisahan'",
            "setFontSize(10)"
        )
        skrip.forEach { file ->
            assertTrue("File skrip tidak ada: $file", file.exists())
            val isi = file.readText()
            token.forEach { t ->
                assertTrue("$file tidak mengandung '$t'", isi.contains(t))
            }
        }
    }

    @Test
    fun routingKeluarMendukungNamaPasangan() {
        val token = listOf(
            "function _namaTabKeluar(",
            "function _namaKeluarDariBody(",
            "function _tabKeluar(",
            "body.sheetKeluar"
        )
        skrip.forEach { file ->
            val isi = file.readText()
            token.forEach { t ->
                assertTrue("$file tidak mengandung '$t'", isi.contains(t))
            }
        }
    }

    @Test
    fun aliasLegacyKeluarTetapKeTabLama() {
        skrip.forEach { file ->
            val isi = file.readText()
            assertTrue("$file kehilangan alias legacy", isi.contains(
                "body.sheet === NAMA_TAB_KELUAR) return NAMA_TAB_KELUAR;"))
            assertFalse("$file masih memakai tab pengeluaran hardcoded", isi.contains(
                "body.sheet === NAMA_TAB_KELUAR ? null : _pastikanTab"))
        }
    }

    @Test
    fun namaKeluarMencapaiRingkasan() {
        skrip.forEach { file ->
            val isi = file.readText()
            assertTrue("$file tidak meneruskan namaKeluar", isi.contains("namaKeluar"))
            assertTrue("$file tidak punya referensi dinamis", isi.contains("'!C5:C100"))
            assertFalse("$file masih memakai referensi tetap",
                isi.contains("PENGELUARAN!C5:C100"))
        }
    }

    @Test
    fun duaSalinanScriptIdentik() {
        if (skrip.size < 2) return
        // Samakan akhir baris dulu (checkout git bisa LF, salinan lokal CRLF),
        // lalu bandingkan hash byte SHA-256 supaya isi benar-benar identik.
        assertEquals(
            "Kedua salinan TanpaToken.gs harus identik (SHA-256)",
            sha256(skrip[0]), sha256(skrip[1])
        )
    }

    private fun sha256(file: File): String {
        val isi = file.readText(Charsets.UTF_8)
            .replace("\r\n", "\n").replace('\r', '\n')
        return MessageDigest.getInstance("SHA-256")
            .digest(isi.toByteArray(Charsets.UTF_8))
            .joinToString("") { b ->
                (b.toInt() and 0xff).toString(16).padStart(2, '0')
            }
    }

    private fun cabang(isi: String, awal: String, akhir: String): String {
        val mulai = isi.indexOf(awal)
        val selesai = isi.indexOf(akhir, mulai + 1)
        assertTrue("$awal tidak ditemukan", mulai >= 0)
        assertTrue("$akhir tidak ditemukan", selesai > mulai)
        return isi.substring(mulai, selesai)
    }

    @Test
    fun buatMembuatPasangan() {
        skrip.forEach { file ->
            val c = cabang(file.readText(), "aksi === 'buat'", "aksi === 'edit'")
            assertTrue("$file cabang buat tidak memakai sheetKeluar",
                c.contains("body.sheetKeluar"))
            assertTrue("$file buat tidak mengembalikan sheetKeluar",
                c.contains("sheetKeluar: "))
        }
    }

    @Test
    fun hapusTabMenghapusPasangan() {
        skrip.forEach { file ->
            val c = cabang(file.readText(), "aksi === 'hapusTab'",
                "if (aksi === 'bersihRingkasan')")
            assertTrue("$file hapusTab tidak memeriksa jumlah tab",
                c.contains("getSheets().length"))
            assertTrue("$file hapusTab tidak memakai sheetKeluar",
                c.contains("body.sheetKeluar"))
            assertTrue("$file hapusTab tidak mengembalikan sheetKeluar",
                c.contains("sheetKeluar: "))
        }
    }

    @Test
    fun guardPasanganTerakhir() {
        skrip.forEach { file ->
            val c = cabang(file.readText(), "aksi === 'hapusTab'",
                "if (aksi === 'bersihRingkasan')")
            assertTrue("$file tidak punya guard sisa minimal dua tab pasangan",
                c.contains("minimalSisa = namaHapusKeluar ? 2 : 1"))
        }
    }

    @Test
    fun hapusTabIdempoten() {
        skrip.forEach { file ->
            val c = cabang(file.readText(), "aksi === 'hapusTab'",
                "if (aksi === 'bersihRingkasan')")
            assertTrue("$file hapusTab gagal bila kedua tab sudah terhapus",
                c.contains("!shHapus && !shHapusKeluar"))
            assertTrue("$file hapusTab tidak menghitung tab yang masih ada",
                c.contains("(shHapus ? 1 : 0) + (shHapusKeluar ? 1 : 0)"))
        }
    }

    @Test
    fun hapusSheetMembersihkanDataLokal() {
        val s = File(root, "app/src/main/java/id/cctv/rebag/SettingsActivity.kt").readText()
        val awal = s.indexOf("private fun jalankanHapusSheet(")
        val tengah = s.indexOf("private fun hapusSheetLewatScript(", awal)
        val akhir = s.indexOf("override fun onActivityResult", tengah)
        assertTrue("jalankanHapusSheet tidak ditemukan", awal >= 0)
        assertTrue("hapusSheetLewatScript tidak ditemukan", tengah > awal)
        assertTrue("onActivityResult tidak ditemukan", akhir > tengah)
        assertTrue("hapus sheet Banpang tidak membersihkan data lokal",
            s.substring(awal, tengah).contains("hapusDataLokalSheet("))
        assertTrue("hapus sheet SPHP tidak membersihkan data lokal",
            s.substring(tengah, akhir).contains("hapusDataLokalSheet("))
        assertTrue("helper hapusDataLokalSheet tidak ada",
            s.contains("private fun hapusDataLokalSheet("))
    }

    @Test
    fun resetKalkulatorSaatPindahSheetDanMode() {
        val m = File(root, "app/src/main/java/id/cctv/rebag/MainActivity.kt").readText()
        val awalMuat = m.indexOf("private fun muatUlangSheet()")
        val akhirMuat = m.indexOf("override fun onNewIntent", awalMuat)
        val awalMode = m.indexOf("private fun gantiMode(")
        val akhirMode = m.indexOf("private fun updateModeUi", awalMode)
        assertTrue("muatUlangSheet tidak ditemukan", awalMuat >= 0 && akhirMuat > awalMuat)
        assertTrue("gantiMode tidak ditemukan", awalMode >= 0 && akhirMode > awalMode)
        assertTrue("pilihan kalkulator tidak direset saat ganti sheet",
            m.substring(awalMuat, akhirMuat).contains("resetKalkulator()"))
        assertTrue("pilihan kalkulator tidak direset saat ganti mode",
            m.substring(awalMode, akhirMode).contains("resetKalkulator()"))
    }
}
