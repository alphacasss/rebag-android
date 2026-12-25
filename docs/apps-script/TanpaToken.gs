/**
 * REBAG HARIAN - Web App Apps Script
 * Template 7 kolom: No | Tanggal | Total Hasil Rebag | Kuantum |
 *                   Koli Masuk / Keluar (-) | Kuantum | Lokasi Tumpukan
 * Tanpa Google Cloud / OAuth Client. Token tidak diverifikasi.
 */
var SPREADSHEET_ID = '17GjcoLD8i5gmUa0G2fnJaD17naeiT24RPM5obgB0mQI';
var NAMA_TAB = 'REBAG HARIAN';
var NAMA_TAB_SPHP = 'REBAG SPHP';
var NAMA_TAB_KELUAR = 'PENGELUARAN';
var JUMLAH_KOLOM_KELUAR = 5;
var NAMA_KELUAR_AKTIF = NAMA_TAB_KELUAR;

/** Buka file spreadsheet yang diminta; kosong = file bawaan (Windows). */
function _bukaSS(id) {
  return SpreadsheetApp.openById(id || SPREADSHEET_ID);
}

/** Pengali kuantum; tanpa nilai valid memakai 10 (Windows / request lama). */
function _pengali(v) {
  if (v === null || v === undefined) return 10;
  if (typeof v !== 'number' && typeof v !== 'string') return 10;
  var s = String(v).trim();
  if (!/^\d+(?:\.\d+)?$/.test(s)) return 10;
  var n = Number(s);
  return Number.isFinite(n) && n > 0 ? n : 10;
}

/** Nama tab pengeluaran pasangan untuk sebuah tab pemasukan. */
function _namaTabKeluar(namaMasuk) {
  var nama = String(namaMasuk || NAMA_TAB_SPHP).trim();
  return nama === NAMA_TAB_SPHP ? NAMA_TAB_KELUAR : nama + ' - PENGELUARAN';
}

/** Resolusi tab pengeluaran: explicit > legacy, jangan menebak dari nama pemasukan. */
function _namaKeluarDariBody(body) {
  if (body.sheet === NAMA_TAB_KELUAR) return NAMA_TAB_KELUAR;
  if (body.sheetKeluar && String(body.sheetKeluar).trim() !== '') {
    return String(body.sheetKeluar).trim();
  }
  return NAMA_TAB_KELUAR;
}

/** Ambil (atau buat) tab pengeluaran yang diminta aplikasi. */
function _tabKeluar(ss, body, pengali) {
  var nama = _namaKeluarDariBody(body);
  var sh = ss.getSheetByName(nama);
  if (!sh) {
    sh = ss.insertSheet(nama);
    _formatPengeluaran(sh, pengali);
  }
  return sh;
}

var TOKEN = '***';

var APP_VERSION = 23;
var APK_URL = 'https://github.com/alphacasss/rebag-android/releases/download/v23.0/RebagHarian-v23.0.apk';
var CATATAN_UPDATE = 'Versi 23.0: keterangan pengeluaran di kolom I, Tarik Data lebih cepat.';

var HEADER = [
  'No', 'Tanggal', 'Total Hasil Rebag', 'Kuantum',
  'Koli Masuk', 'Kuantum Masuk', 'Lokasi Tumpukan', 'Beras Keluar', 'Keterangan'
];
var JUMLAH_KOLOM = HEADER.length;
var BARIS_DATA_AWAL = 5;
var BARIS_DATA_AKHIR = 100;
var RINGKASAN = 104;

/** Cek koneksi, info update OTA, dan rapikan template. */
function doGet(e) {
  try {
    if (e && e.parameter && e.parameter.update) {
      return _out({
        ok: true,
        versi: APP_VERSION,
        url: APK_URL,
        catatan: CATATAN_UPDATE
      });
    }
    var pengali = _pengali(e && e.parameter ? e.parameter.pengali : 10);
    NAMA_KELUAR_AKTIF = _namaKeluarDariBody(e && e.parameter ? e.parameter : {});
    var ss = _bukaSS(e && e.parameter ? e.parameter.spreadsheetId : '');
    var sh = _pastikanTab(ss, e && e.parameter.sheet ? e.parameter.sheet : NAMA_TAB, pengali);
    _refreshRingkasanRingan(sh, pengali);
    return _out({
      ok: true,
      status: 'Rebag Web App aktif',
      sheet: NAMA_TAB,
      template: 'siap'
    });
  } catch (err) {
    return _out({ ok: false, error: String(err && err.message ? err.message : err) });
  }
}

/** Terima data dari Windows / Android. */
function doPost(e) {
  try {
    if (!e || !e.postData || !e.postData.contents) {
      return _out({ ok: false, error: 'Body permintaan kosong' });
    }
    var body;
    try {
      body = JSON.parse(e.postData.contents);
    } catch (err) {
      return _out({ ok: false, error: 'JSON tidak valid' });
    }

    if (TOKEN !== '***' && body.token !== TOKEN) {
      return _out({ ok: false, error: 'Token Web App salah' });
    }

    NAMA_KELUAR_AKTIF = _namaKeluarDariBody(body);
    var aksi = body.action || 'tambah';
    if ((!body.rows || !body.rows.length) && aksi !== 'baca' && aksi !== 'hapus' && aksi !== 'clear' && aksi !== 'edit' && aksi !== 'format' && aksi !== 'daftar' && aksi !== 'buat' && aksi !== 'hapusTab' && aksi !== 'bersihRingkasan' && aksi !== 'migrasiKeluar' && aksi !== 'setSaldo' && aksi !== 'bacaPengeluaran' && aksi !== 'migrasiPemisahan' && aksi !== 'cekbaru') {
      return _out({ ok: false, error: 'Tidak ada baris' });
    }

    // "daftar" hanya membaca daftar tab; jangan membuat/format tab apa pun.
    if (aksi === 'daftar') {
      var ssDaftar = _bukaSS(body.spreadsheetId);
      var shsDaftar = ssDaftar.getSheets();
      var namaDaftar = [];
      for (var iDaftar = 0; iDaftar < shsDaftar.length; iDaftar++) {
        namaDaftar.push(shsDaftar[iDaftar].getName());
      }
      return _out({ ok: true, sheets: namaDaftar.join(","), count: namaDaftar.length });
    }

    var pengali = _pengali(body.pengali);
    var ss = _bukaSS(body.spreadsheetId);

    // Hapus tab tanpa membuat/format tab yang akan dihapus.
    if (aksi === 'hapusTab') {
      var namaHapus = body.sheet || body.namaTab || '';
      var namaHapusKeluar = body.sheetKeluar ? String(body.sheetKeluar).trim() : '';
      var shHapus = namaHapus ? ss.getSheetByName(namaHapus) : null;
      var shHapusKeluar = namaHapusKeluar ? ss.getSheetByName(namaHapusKeluar) : null;
      // Idempoten: bila satu/kedua tab sudah terhapus (mis. retry setelah
      // sebagian berhasil), anggap selesai tanpa error.
      if (!shHapus && !shHapusKeluar) {
        return _out({ ok: true, action: 'hapusTab', sheet: namaHapus,
          sheetKeluar: namaHapusKeluar, sudahTerhapus: true });
      }
      var jumlahHapus = (shHapus ? 1 : 0) + (shHapusKeluar ? 1 : 0);
      var minimalSisa = namaHapusKeluar ? 2 : 1;
      if (ss.getSheets().length - jumlahHapus < minimalSisa) {
        return _out({ ok: false,
          error: namaHapusKeluar
            ? 'Tidak bisa menghapus pasangan sheet terakhir.'
            : 'Tidak bisa menghapus satu-satunya sheet.' });
      }
      if (shHapus) ss.deleteSheet(shHapus);
      if (shHapusKeluar) ss.deleteSheet(shHapusKeluar);
      return _out({ ok: true, action: 'hapusTab', sheet: namaHapus,
        sheetKeluar: namaHapusKeluar });
    }

    if (aksi === 'bersihRingkasan') {
      var shBersih = ss.getSheetByName(body.sheet || body.tab || NAMA_TAB);
      if (!shBersih) return _out({ ok: false, error: 'Tab tidak ditemukan.' });
      shBersih.getRange(38, 1, 12, 20).clear();
      _refreshRingkasan(shBersih, pengali);
      return _out({ ok: true, action: 'bersihRingkasan' });
    }

    if (aksi === 'migrasiKeluar') {
      if (body.pengali === undefined || body.pengali === null || body.pengali === '') {
        return _out({ ok: false, error: 'pengali wajib diisi untuk migrasi.' });
      }
      var shM = ss.getSheetByName(body.sheet || body.tab || NAMA_TAB);
      if (!shM) return _out({ ok: false, error: 'Tab tidak ditemukan.' });
      var luasM = BARIS_DATA_AKHIR - BARIS_DATA_AWAL + 1;
      var isiM = shM.getRange(BARIS_DATA_AWAL, 1, luasM, JUMLAH_KOLOM).getValues();
      var diubahM = 0;
      for (var i = 0; i < isiM.length; i++) {
        var x = isiM[i];
        if (_angka(x[4]) < 0) {
          x[7] = Math.abs(_angka(x[4]));
          x[4] = 0;
          if (String(x[6] === null || x[6] === undefined ? '' : x[6]).trim() === '') x[6] = 'KELUAR';
          diubahM++;
        }
      }
      var saldoM = 0;
      for (var j = 0; j < isiM.length; j++) {
        var y = isiM[j];
        if (String(y[1] === null || y[1] === undefined ? '' : y[1]).trim() === '') continue;
        saldoM += _angka(y[4]) - _angka(y[7]);
        y[2] = saldoM;
        y[3] = saldoM * pengali;
        y[5] = _angka(y[4]) * pengali;
      }
      shM.getRange(BARIS_DATA_AWAL, 1, luasM, JUMLAH_KOLOM).setValues(isiM);
      _refreshRingkasanRingan(shM, pengali);
      return _out({ ok: true, action: 'migrasiKeluar', diubah: diubahM });
    }

    // baca tidak boleh memformat ulang sheet — itu yang bikin lambat sampai timeout.
    // Hitung cepat jumlah baris tanpa menulis apa pun (dipakai notifikasi).
    if (aksi === 'cekbaru') {
      var shCek = ss.getSheetByName(body.sheet || body.tab || NAMA_TAB);
      var masukCek = 0;
      if (shCek) {
        var ringCek = _cariRingkasan(shCek);
        var akhirCek = ringCek ? ringCek - 1
          : Math.max(shCek.getLastRow(), BARIS_DATA_AKHIR);
        var isiCek = shCek.getRange(BARIS_DATA_AWAL, 1,
          Math.max(1, akhirCek - BARIS_DATA_AWAL + 1), JUMLAH_KOLOM).getValues();
        for (var ic = 0; ic < isiCek.length; ic++) {
          var kosongCek = isiCek[ic].every(function (v) {
            return String(v === null || v === undefined ? '' : v).trim() === '';
          });
          if (!kosongCek && _angka(isiCek[ic][0]) !== 0 &&
              _teks(isiCek[ic][6]).trim() !== '') masukCek++;
        }
      }
      var keluarCek = 0;
      var shCekK = ss.getSheetByName(NAMA_KELUAR_AKTIF);
      if (shCekK) {
        var ringCekK = _cariRingkasan(shCekK);
        var akhirCekK = ringCekK ? ringCekK - 1
          : Math.max(shCekK.getLastRow(), BARIS_DATA_AKHIR);
        var isiCekK = shCekK.getRange(BARIS_DATA_AWAL, 1,
          Math.max(1, akhirCekK - BARIS_DATA_AWAL + 1),
          JUMLAH_KOLOM_KELUAR).getValues();
        for (var jc = 0; jc < isiCekK.length; jc++) {
          var kosongCekK = isiCekK[jc].every(function (v) {
            return String(v === null || v === undefined ? '' : v).trim() === '';
          });
          if (!kosongCekK) keluarCek++;
        }
      }
      return _out({ ok: true, action: 'cekbaru',
        masuk: masukCek, keluar: keluarCek });
    }

    if (aksi === 'baca') {
      var shBaca = ss.getSheetByName(body.sheet || body.tab || NAMA_TAB);
      if (!shBaca) return _out({ ok: true, rows: [], count: 0, action: 'baca' });
      var ringBaca = _cariRingkasan(shBaca);
      var akhirBaca = ringBaca ? ringBaca - 1
        : Math.max(shBaca.getLastRow(), BARIS_DATA_AKHIR);
      var isiBaca = shBaca.getRange(BARIS_DATA_AWAL, 1,
        Math.max(1, akhirBaca - BARIS_DATA_AWAL + 1), JUMLAH_KOLOM).getValues();
      var keluar = [];
      isiBaca.forEach(function (r) {
        var kosong = r.every(function (x) {
          return String(x === null || x === undefined ? '' : x).trim() === '';
        });
        if (!kosong) {
          keluar.push([
            String(Math.round(_angka(r[0]))),
            _tanggal(r[1]),
            _rapih(_angka(r[2])),
            _rapih(_angka(r[3])),
            _rapih(_angka(r[4])),
            _rapih(_angka(r[5])),
            _teks(r[6]),
            _rapih(_angka(r[7])),
            _teks(r[8])
          ]);
        }
      });
      return _out({ ok: true, rows: keluar, count: keluar.length, action: 'baca' });
    }

    // Baca pengeluaran dalam bentuk 9 kolom supaya aplikasi bisa menggabungkannya.
    if (aksi === 'bacaPengeluaran') {
      var shBacaKeluar = _tabKeluar(ss, body, pengali);
      var ringBacaKeluar = _cariRingkasan(shBacaKeluar);
      var akhirBacaKeluar = ringBacaKeluar ? ringBacaKeluar - 1
        : Math.max(shBacaKeluar.getLastRow(), BARIS_DATA_AKHIR);
      var isiBacaKeluar = shBacaKeluar.getRange(BARIS_DATA_AWAL, 1,
        Math.max(1, akhirBacaKeluar - BARIS_DATA_AWAL + 1),
        JUMLAH_KOLOM_KELUAR).getValues();
      var hasilBacaKeluar = [];
      isiBacaKeluar.forEach(function (r) {
        var kosong = r.every(function (x) {
          return String(x === null || x === undefined ? '' : x).trim() === '';
        });
        if (!kosong) {
          hasilBacaKeluar.push([
            String(Math.round(_angka(r[0]))),
            _tanggal(r[1]),
            0, 0, 0, 0,
            "KELUAR",
            _rapih(_angka(r[2])),
            _teks(r[4])
          ]);
        }
      });
      return _out({ ok: true, rows: hasilBacaKeluar,
        count: hasilBacaKeluar.length, action: 'bacaPengeluaran' });
    }

    // Perbarui saldo netto di tab pemasukan setelah pengeluaran berubah.
    if (aksi === 'setSaldo') {
      var shSaldo = ss.getSheetByName(body.sheet || body.tab || NAMA_TAB);
      if (!shSaldo) return _out({ ok: false, error: 'Tab tidak ditemukan.' });
      var ringSaldo = _cariRingkasan(shSaldo);
      var akhirSaldo = ringSaldo ? ringSaldo - 1
        : Math.max(shSaldo.getLastRow(), BARIS_DATA_AWAL);
      var targetSaldo = -1;
      for (var sSaldo = akhirSaldo; sSaldo >= BARIS_DATA_AWAL; sSaldo--) {
        if (String(shSaldo.getRange(sSaldo, 1, 1, 1).getValue() || '').trim() !== '') {
          targetSaldo = sSaldo;
          break;
        }
      }
      if (targetSaldo < 0) {
        return _out({ ok: false, error: 'Belum ada baris data di tab pemasukan.' });
      }
      var nilaiSaldo = _angka(body.saldo);
      shSaldo.getRange(targetSaldo, 3, 1, 2).setValues([[
        nilaiSaldo, nilaiSaldo * pengali
      ]]).setNumberFormat('#,##0');
      shSaldo.getRange(targetSaldo, 3, 1, 2).setFontSize(10);
      _refreshRingkasanRingan(shSaldo, pengali);
      return _out({ ok: true, action: 'setSaldo', baris: targetSaldo });
    }

    // Pindahkan baris KELUAR lama dari tab pemasukan ke tab PENGELUARAN.
    if (aksi === 'migrasiPemisahan') {
      // Migrasi selalu menargetkan tab pemasukan SPHP, tidak tab lain.
      var shMigrasi = ss.getSheetByName(NAMA_TAB_SPHP);
      if (!shMigrasi) return _out({ ok: false, error: 'Tab pemasukan tidak ditemukan.' });
      var kunciM = LockService.getScriptLock();
      try {
        kunciM.waitLock(30000);
      } catch (err) {
        return _out({ ok: false, error: 'Sheet sedang dipakai. Coba lagi.' });
      }
      var ringM = _cariRingkasan(shMigrasi);
      var akhirM = ringM ? ringM - 1 : Math.max(shMigrasi.getLastRow(), BARIS_DATA_AKHIR);
      var luasM = Math.max(1, akhirM - BARIS_DATA_AWAL + 1);
      var isiM = shMigrasi.getRange(BARIS_DATA_AWAL, 1, luasM, JUMLAH_KOLOM).getValues();
      var pindahM = [];
      var tinggalM = [];
      var saldoM = 0;
      for (var iM = 0; iM < isiM.length; iM++) {
        var xM = isiM[iM];
        if (_teks(xM[0]).trim() === '' && _teks(xM[1]).trim() === '') continue;
        saldoM += _angka(xM[4]);
        if (_angka(xM[7]) > 0 || _teks(xM[6]).toUpperCase() === 'KELUAR') {
          pindahM.push([_angka(xM[0]), _tanggal(xM[1]),
            _angka(xM[7]), _angka(xM[7]) * pengali, _teks(xM[8])]);
        } else {
          xM[2] = saldoM;
          xM[3] = saldoM * pengali;
          xM[7] = 0;
          xM[8] = '';
          tinggalM.push(xM);
        }
      }
      if (!pindahM.length) {
        // Tidak ada yang dipindah, tapi nomor kedua tab tetap dirapikan.
        _rapikanNoTab(shMigrasi, JUMLAH_KOLOM, pengali);
        _rapikanAkumulasi(shMigrasi, JUMLAH_KOLOM, pengali);
        var shRapiK = ss.getSheetByName(NAMA_KELUAR_AKTIF);
        if (shRapiK) {
          _rapikanKolomKeluar(shRapiK, pengali);
          _rapikanNoTab(shRapiK, JUMLAH_KOLOM_KELUAR, pengali);
        }
        _refreshRingkasanRingan(shMigrasi, pengali);
        if (shRapiK) _refreshRingkasanPengeluaran(shRapiK, pengali);
        kunciM.releaseLock();
        return _out({ ok: true, action: 'migrasiPemisahan', dipindah: 0 });
      }
      shMigrasi.getRange(BARIS_DATA_AWAL, 1, luasM, JUMLAH_KOLOM).clear();
      if (tinggalM.length) {
        shMigrasi.getRange(BARIS_DATA_AWAL, 1, tinggalM.length, JUMLAH_KOLOM)
          .setFontSize(10).setValues(tinggalM);
      }
      var shTujuan = _pastikanTabKeluar(ss);
      var ringTujuan = _cariRingkasan(shTujuan);
      var akhirTujuan = ringTujuan ? ringTujuan - 1
        : Math.max(shTujuan.getLastRow(), BARIS_DATA_AKHIR);
      var targetTujuan = BARIS_DATA_AWAL;
      for (var tM = BARIS_DATA_AWAL; tM <= akhirTujuan; tM++) {
        var kosongM = shTujuan.getRange(tM, 1, 1,
          JUMLAH_KOLOM_KELUAR).getValues()[0]
          .every(function (v) {
            return String(v === null || v === undefined ? '' : v).trim() === '';
          });
        if (kosongM) break;
        targetTujuan = tM + 1;
      }
      shTujuan.getRange(targetTujuan, 1, pindahM.length, JUMLAH_KOLOM_KELUAR)
        .setFontSize(10).setValues(pindahM);
      _rapikanNoTab(shMigrasi, JUMLAH_KOLOM, pengali);
      _rapikanNoTab(shTujuan, JUMLAH_KOLOM_KELUAR, pengali);
      _refreshRingkasanRingan(shMigrasi, pengali);
      _refreshRingkasanPengeluaran(shTujuan, pengali);
      kunciM.releaseLock();
      return _out({ ok: true, action: 'migrasiPemisahan', dipindah: pindahM.length });
    }

    // Tab pengeluaran punya format 4 kolom; jangan dibuat lewat _pastikanTab.
    var sh = body.sheet === NAMA_KELUAR_AKTIF ? null
      : _pastikanTab(ss, body.sheet || body.tab || NAMA_TAB, pengali);
    var ringData = sh ? _cariRingkasan(sh) : 0;

    // Pengeluaran ditulis ke tab sendiri dan tidak mengubah saldo pemasukan.
    if (aksi === 'tambah' && body.sheet === NAMA_KELUAR_AKTIF) {
      var shTambahK = _tabKeluar(ss, body, pengali);
      var kunciK = LockService.getScriptLock();
      try {
        kunciK.waitLock(30000);
      } catch (err) {
        return _out({ ok: false, error: 'Sheet sedang dipakai. Coba lagi.' });
      }
      var ringK = _cariRingkasan(shTambahK);
      var akhirK = ringK ? ringK - 1 : Math.max(shTambahK.getLastRow(), BARIS_DATA_AKHIR);
      var isiK = shTambahK.getRange(BARIS_DATA_AWAL, 1,
        Math.max(1, akhirK - BARIS_DATA_AWAL + 1),
        JUMLAH_KOLOM_KELUAR).getValues();
      var unikK = [];
      body.rows.forEach(function (rr) {
        var x = _barisNormal(rr);
        var calon = [_angka(x[0]), _tanggal(x[1]), _angka(x[7]),
          _angka(x[7]) * pengali, _teks(x[8])];
        var sudah = isiK.some(function (y) {
          return _angka(y[0]) === calon[0] && _tanggal(y[1]) === calon[1] &&
            _angka(y[2]) === calon[2] && _teks(y[4]) === calon[4];
        });
        if (!sudah) {
          unikK.push(calon);
          isiK.push(calon);
        }
      });
      var dilewatiK = body.rows.length - unikK.length;
      if (unikK.length) {
        var targetK = BARIS_DATA_AWAL;
        for (var tK = BARIS_DATA_AWAL; tK <= akhirK; tK++) {
          var kosongK = shTambahK.getRange(tK, 1, 1,
            JUMLAH_KOLOM_KELUAR).getValues()[0]
            .every(function (v) {
              return String(v === null || v === undefined ? '' : v).trim() === '';
            });
          if (kosongK) break;
          targetK = tK + 1;
        }
        if (ringK && targetK + unikK.length - 1 >= ringK) {
          shTambahK.getRange(ringK, 1, 12, JUMLAH_KOLOM_KELUAR).clear();
        }
        var selK = shTambahK.getRange(targetK, 1, unikK.length,
          JUMLAH_KOLOM_KELUAR);
        selK.setBackground('#ffffff').setFontColor('#000000').setFontSize(10)
          .setBorder(true, true, true, true, true, true, '#B7C9E2',
            SpreadsheetApp.BorderStyle.SOLID);
        selK.setValues(unikK);
      }
      _refreshRingkasanPengeluaran(shTambahK, pengali);
      kunciK.releaseLock();
      return _out({ ok: true, count: unikK.length, action: 'tambah',
        sheet: NAMA_KELUAR_AKTIF, dilewati: dilewatiK });
    }

    if (aksi === 'hapus') {
      if (body.sheet === NAMA_KELUAR_AKTIF) {
        var shHapusK = _tabKeluar(ss, body, pengali);
        var ringHapusK = _cariRingkasan(shHapusK);
        var akhirHapusK = ringHapusK ? ringHapusK - 1
          : Math.max(shHapusK.getLastRow(), BARIS_DATA_AWAL);
        var isiHapusK = shHapusK.getRange(BARIS_DATA_AWAL, 1,
          Math.max(1, akhirHapusK - BARIS_DATA_AWAL + 1),
          JUMLAH_KOLOM_KELUAR).getValues();
        var dicariHapusK = body.rows.map(_barisNormal);
        var ketemuHapusK = [];
        for (var ha = 0; ha < isiHapusK.length; ha++) {
          for (var hb = 0; hb < dicariHapusK.length; hb++) {
            if (_samaKeluar(isiHapusK[ha], dicariHapusK[hb])) {
              ketemuHapusK.push(BARIS_DATA_AWAL + ha);
              dicariHapusK.splice(hb, 1);
              break;
            }
          }
        }
        ketemuHapusK.sort(function (x, y) { return y - x; });
        ketemuHapusK.forEach(function (r) { shHapusK.deleteRow(r); });
        _refreshRingkasanPengeluaran(shHapusK, pengali);
        return _out({ ok: true, count: ketemuHapusK.length,
          action: 'hapus', sheet: NAMA_KELUAR_AKTIF });
      }
      var dicari = body.rows.map(_barisNormal);
      var akhir = ringData ? ringData - 1
        : Math.max(sh.getLastRow(), BARIS_DATA_AWAL);
      var isi = sh.getRange(BARIS_DATA_AWAL, 1,
        Math.max(1, akhir - BARIS_DATA_AWAL + 1), JUMLAH_KOLOM).getValues();
      var ketemu = [];
      for (var a = 0; a < isi.length; a++) {
        for (var b = 0; b < dicari.length; b++) {
          if (_sama(isi[a], dicari[b])) {
            ketemu.push(BARIS_DATA_AWAL + a);
            dicari.splice(b, 1);
            break;
          }
        }
      }
      ketemu.sort(function (x, y) { return y - x; });
      ketemu.forEach(function (r) { sh.deleteRow(r); });
      _refreshRingkasanRingan(sh, pengali);
      return _out({ ok: true, count: ketemu.length, action: 'hapus' });
    }

    if (aksi === 'setdate') {
      var jumlahTanggal = 0;
      body.rows.forEach(function (x) {
        var barisT = Number(x[0]);
        var tahunT = Number(x[1]);
        var bulanT = Number(x[2]);
        var hariT = Number(x[3]);
        var selT = sh.getRange(barisT, 2);
        // Tulis sebagai teks biasa supaya tidak ada konversi timezone
        // antara script (GMT+8) dan spreadsheet (GMT+7).
        selT.setNumberFormat('@');
        selT.setValue(_dua(hariT) + '-' + _dua(bulanT) + '-' + tahunT);
        jumlahTanggal++;
      });
      return _out({ ok: true, action: 'setdate', count: jumlahTanggal });
    }

    if (aksi === 'rapikanKuantum') {
      // Koreksi sekali jalan: kolom D = kolom C x pengali (saldo berjalan).
      var akhirKuantum = ringData ? ringData - 1 : Math.max(sh.getLastRow(), BARIS_DATA_AKHIR);
      var diubahKuantum = 0;
      for (var rk = BARIS_DATA_AWAL; rk <= akhirKuantum; rk++) {
        var areaKuantum = sh.getRange(rk, 1, 1, JUMLAH_KOLOM).getValues()[0];
        if (String(areaKuantum[6] === null || areaKuantum[6] === undefined ? '' : areaKuantum[6]).trim() === '') continue;
        var nilaiD = _angka(areaKuantum[2]) * pengali;
        if (_angka(areaKuantum[3]) !== nilaiD) {
          sh.getRange(rk, 4).setValue(nilaiD);
          diubahKuantum++;
        }
      }
      return _out({ ok: true, action: 'rapikanKuantum', count: diubahKuantum });
    }

    if (aksi === 'rapikanD') {
      // Koreksi satu kali: kolom D = kolom C x 10 (F tetap koli x 10).
      var akhirD = ringData ? ringData - 1 : Math.max(sh.getLastRow(), BARIS_DATA_AKHIR);
      var diubahD = 0;
      for (var rd = BARIS_DATA_AWAL; rd <= akhirD; rd++) {
        var barisD = sh.getRange(rd, 1, 1, JUMLAH_KOLOM).getValues()[0];
        if (String(barisD[6] === null || barisD[6] === undefined ? '' : barisD[6]).trim() === '') continue;
        var nilaiD = _angka(barisD[2]) * pengali;
        if (_angka(barisD[3]) !== nilaiD) {
          sh.getRange(rd, 4).setValue(nilaiD);
          diubahD++;
        }
      }
      _refreshRingkasanRingan(sh, pengali);
      return _out({ ok: true, action: 'rapikanD', count: diubahD });
    }

    if (aksi === 'format') {
      // Pasang ulang judul, header, kotak, dan ringkasan TANPA menghapus data
      _formatTab(sh, pengali);
      return _out({ ok: true, action: 'format' });
    }

    if (aksi === 'balikdesember') {
      // Koreksi sekali jalan: "12-MM-YYYY" dari B13 ke bawah adalah
      // "MM-12-YYYY" (tanggal Desember yang komponennya tertukar).
      var akhirBalik = ringData ? ringData - 1 : Math.max(sh.getLastRow(), BARIS_DATA_AKHIR);
      var diubah = 0;
      for (var rb = 13; rb <= akhirBalik; rb++) {
        var selBalik = sh.getRange(rb, 2);
        var nilaiBalik = selBalik.getValue();
        var isiBalik = _teks(nilaiBalik);
        var mBalik = isiBalik.match(/^12-(\d{1,2})-(\d{4})$/);
        if (mBalik) {
          selBalik.setValue(new Date(Number(mBalik[2]), 11, Number(mBalik[1])));
          selBalik.setNumberFormat('@');
          diubah++;
        } else if (Object.prototype.toString.call(nilaiBalik) === '[object Date]' &&
                   nilaiBalik.getDate() === 12 && nilaiBalik.getMonth() !== 11) {
          // Objek Date bertukar: 12 Maret harus jadi 3 Desember.
          // Tulis sebagai Date, bukan string, supaya Sheets tidak mengubahnya
          // kembali ke 12 Maret saat membaca "03-12-2026".
          var bulanLama = nilaiBalik.getMonth() + 1;
          selBalik.setValue(new Date(nilaiBalik.getFullYear(), 11, bulanLama));
          selBalik.setNumberFormat('@');
          diubah++;
        }
      }
      return _out({ ok: true, action: 'balikdesember', count: diubah });
    }

    if (aksi === 'buat') {
      // Buat tab baru (format 7 kolom) dan, bila diminta, tab pengeluarannya.
      var namaTab = body.sheet || body.tab || NAMA_TAB;
      var namaTabKeluar = body.sheetKeluar ? String(body.sheetKeluar).trim() : '';
      _buatTab(ss, namaTab, pengali);
      if (namaTabKeluar && !ss.getSheetByName(namaTabKeluar)) {
        var shBaruKeluar = ss.insertSheet(namaTabKeluar);
        _formatPengeluaran(shBaruKeluar, pengali);
      }
      return _out({ ok: true, action: 'buat', sheet: namaTab,
        sheetKeluar: namaTabKeluar });
    }

    if (aksi === 'edit') {
      if (body.sheet === NAMA_KELUAR_AKTIF) {
        var lamaK = body.lama;
        var baruK = body.baru;
        if (!lamaK || !baruK) {
          return _out({ ok: false, error: 'Data edit tidak lengkap' });
        }
        var shEditK = _tabKeluar(ss, body, pengali);
        var ringEditK = _cariRingkasan(shEditK);
        var akhirEditK = ringEditK ? ringEditK - 1
          : Math.max(shEditK.getLastRow(), BARIS_DATA_AWAL);
        var isiEditK = shEditK.getRange(BARIS_DATA_AWAL, 1,
          Math.max(1, akhirEditK - BARIS_DATA_AWAL + 1),
          JUMLAH_KOLOM_KELUAR).getValues();
        var ketemuEditK = -1;
        for (var ek = 0; ek < isiEditK.length; ek++) {
          if (_samaKeluar(isiEditK[ek], lamaK)) {
            ketemuEditK = ek;
            break;
          }
        }
        if (ketemuEditK < 0) {
          return _out({ ok: false, error: 'Baris tidak ditemukan di sheet' });
        }
        var gantiK = _barisNormal(baruK);
        shEditK.getRange(BARIS_DATA_AWAL + ketemuEditK, 1, 1,
          JUMLAH_KOLOM_KELUAR).setValues([[
          _angka(gantiK[0]), _tanggal(gantiK[1]),
          _angka(gantiK[7]), _angka(gantiK[7]) * pengali, _teks(gantiK[8])
        ]]).setFontSize(10);
        _refreshRingkasanPengeluaran(shEditK, pengali);
        return _out({ ok: true, count: 1, action: 'edit', sheet: NAMA_KELUAR_AKTIF });
      }
      var lama = body.lama;
      var baru = body.baru;
      if (!lama || !baru) {
        return _out({ ok: false, error: 'Data edit tidak lengkap' });
      }
      var akhirEdit = ringData ? ringData - 1
        : Math.max(sh.getLastRow(), BARIS_DATA_AKHIR);
      var ketemuEdit = -1;
      var isiEdit = sh.getRange(BARIS_DATA_AWAL, 1,
        Math.max(1, akhirEdit - BARIS_DATA_AWAL + 1), JUMLAH_KOLOM).getValues();
      for (var e = 0; e < isiEdit.length; e++) {
        if (_sama(isiEdit[e], lama)) {
          ketemuEdit = e;
          break;
        }
      }
      if (ketemuEdit < 0) {
        return _out({ ok: false, error: 'Baris tidak ditemukan di sheet' });
      }
      var ganti = _barisNormal(baru);
      isiEdit[ketemuEdit] = [
        ganti[0], ganti[1], 0, 0, ganti[4], 0, ganti[6], ganti[7], ganti[8]
      ];
      var saldoEdit = 0;
      var bersihEdit = [];
      isiEdit.forEach(function (x) {
        if (String(x[0] || '').trim() === '' &&
            String(x[1] || '').trim() === '' &&
            String(x[6] || '').trim() === '') return;
        var koliEdit = _angka(x[4]);
        var keluarEdit = _angka(x[7]);
        saldoEdit += koliEdit - keluarEdit;
        bersihEdit.push([
          bersihEdit.length + 1,
          _tanggal(x[1]),
          saldoEdit,
          saldoEdit * pengali,
          koliEdit,
          koliEdit * pengali,
          _teks(x[6]),
          keluarEdit,
          _teks(x[8])
        ]);
      });
      if (bersihEdit.length) {
        sh.getRange(BARIS_DATA_AWAL, 1, bersihEdit.length, JUMLAH_KOLOM)
          .setValues(bersihEdit);
      }
      _refreshRingkasanRingan(sh, pengali);
      return _out({ ok: true, count: 1, action: 'edit' });
    }

    if (aksi === 'clear') {
      if (body.sheet === NAMA_KELUAR_AKTIF) {
        var shClearK = _tabKeluar(ss, body, pengali);
        var ringClearK = _cariRingkasan(shClearK);
        var akhirClearK = ringClearK ? ringClearK - 1
          : Math.max(shClearK.getLastRow(), BARIS_DATA_AWAL);
        var jumlahClearK = 0;
        for (var rc = akhirClearK; rc >= BARIS_DATA_AWAL; rc--) {
          var isiClearK = shClearK.getRange(rc, 1, 1,
            JUMLAH_KOLOM_KELUAR).getValues()[0];
          if (isiClearK.some(function (v) {
            return String(v || '').trim() !== '';
          })) {
            shClearK.deleteRow(rc);
            jumlahClearK++;
          }
        }
        _refreshRingkasanPengeluaran(shClearK, pengali);
        return _out({ ok: true, count: jumlahClearK,
          action: 'clear', sheet: NAMA_KELUAR_AKTIF });
      }
      // Hapus semua baris data (biar sinkron dengan Hapus Semua di Android)
      var akhirData = ringData ? ringData - 1
        : Math.max(sh.getLastRow(), BARIS_DATA_AKHIR);
      var jumlah = 0;
      for (var r = akhirData; r >= BARIS_DATA_AWAL; r--) {
        var isi = sh.getRange(r, 1, 1, JUMLAH_KOLOM).getValues()[0];
        if (isi.some(function (v) { return String(v || '').trim() !== ''; })) {
          sh.deleteRow(r);
          jumlah++;
        }
      }
      // Bersihkan sisa fill/warna di area data
      var sisa = ringData ? ringData + 6 : Math.max(sh.getLastRow(), BARIS_DATA_AKHIR);
      for (var r2 = BARIS_DATA_AWAL; r2 <= sisa; r2++) {
        sh.getRange(r2, 1, 1, JUMLAH_KOLOM).setBackground('#ffffff');
        sh.getRange(r2, 2).setNumberFormat('@');
      }
      _refreshRingkasanRingan(sh, pengali);
      return _out({ ok: true, count: jumlah, action: 'clear' });
    }

    if (!sh) {
      return _out({ ok: false, error: 'Aksi tidak didukung untuk tab PENGELUARAN.' });
    }

    var kunci = LockService.getScriptLock();
    try {
      kunci.waitLock(30000);
    } catch (err) {
      return _out({ ok: false, error: 'Sheet sedang dipakai. Coba lagi.' });
    }

    // Lewati baris yang isinya sudah ada di sheet
    var areaCek = sh.getRange(BARIS_DATA_AWAL, 1,
      (ringData ? ringData - 1 : Math.max(sh.getLastRow(), BARIS_DATA_AKHIR))
        - BARIS_DATA_AWAL + 1, JUMLAH_KOLOM).getValues();
    var unikRows = [];
    body.rows.forEach(function (rr) {
      var sudah = areaCek.some(function (x) { return _sama(x, rr); });
      if (!sudah) {
        unikRows.push(rr);
        areaCek.push(_barisNormal(rr));
      }
    });
    var dilewati = body.rows.length - unikRows.length;
    body.rows = unikRows;
    if (!body.rows.length) {
      kunci.releaseLock();
      return _out({ ok: true, count: 0, action: 'tambah', info: 'sudah ada' });
    }

    // Saldo akumulasi dari baris data terakhir di sheet
    var saldo = 0;
    var sAwalData = ringData ? ringData - 1
      : Math.max(sh.getLastRow(), BARIS_DATA_AKHIR);
    for (var s = sAwalData; s >= BARIS_DATA_AWAL; s--) {
      var aSaldo = String(sh.getRange(s, 1, 1, 1).getValue() || '').trim();
      if (aSaldo !== '') {
        saldo = _angka(sh.getRange(s, 3, 1, 1).getValue());
        break;
      }
    }

    var batasCari = ringData ? ringData - 1
      : Math.max(sh.getLastRow(), BARIS_DATA_AKHIR);
    var target = -1;
    var tersedia = 0;
    for (var t = BARIS_DATA_AWAL; t <= batasCari; t++) {
      var kosong = sh.getRange(t, 1, 1, JUMLAH_KOLOM).getValues()[0]
        .every(function (x) {
          return String(x === null || x === undefined ? '' : x).trim() === '';
        });
      if (kosong) {
        if (target === -1) target = t;
        tersedia++;
      }
    }
    // Jangan menyisip baris: tulis saja setelah slot terakhir.
    // _refreshRingkasan akan memindahkan ringkasan ke bawah data terakhir.
    var inserted = 0;
    if (target === -1) {
      target = ringData ? ringData : batasCari + 1;
    }

    // Baris baru (insert otomatis) putih, bergaris, format angka rapi
    for (var i = 0; i < body.rows.length; i++) {
      var barisBaru = sh.getRange(target + i, 1, 1, JUMLAH_KOLOM);
      barisBaru.setBackground('#ffffff')
        .setFontColor('#000000')
        .setFontSize(10)
        .setBorder(true, true, true, true, true, true, '#B7C9E2',
          SpreadsheetApp.BorderStyle.SOLID);
      for (var k = 0; k <= 8; k++) {
        if (k !== 1 && k !== 8) sh.getRange(target + i, k + 1).setNumberFormat('#,##0');
      }
      sh.getRange(target + i, 2).setNumberFormat('@');
    }

    var rows = body.rows.map(function (r) {
      var x = Array.isArray(r) ? r.slice() : [];
      for (var k = 0; k < JUMLAH_KOLOM; k++) {
        if (x[k] === undefined || x[k] === null) x[k] = '';
      }
      [0, 2, 3, 4, 5, 7].forEach(function (k) {
        x[k] = _angka(x[k]);
      });
      x[1] = _tanggal(x[1]);
      return x;
    });

    rows.forEach(function (x) {
      saldo += x[4] - x[7];
      x[2] = saldo;
      x[3] = saldo * pengali;
      x[5] = x[4] * pengali;
      x[6] = _teks(x[6]);
      x[8] = _teks(x[8]);
    });

    // Data yang tumbuh ke area ringkasan harus membuka merge dulu,
    // kalau tidak kolom A:C tidak bisa ditulis.
    if (ringData && target + rows.length - 1 >= ringData) {
      sh.getRange(ringData, 1, 12, 3).breakApart();
      sh.getRange(ringData, 1, 12, JUMLAH_KOLOM).clear();
    }
    sh.getRange(target, 1, rows.length, JUMLAH_KOLOM).setValues(rows);
    _refreshRingkasanRingan(sh, pengali);
    kunci.releaseLock();
    return _out({
      ok: true, count: rows.length, target: target, dilewati: dilewati,
      ring: ringData, batas: batasCari, tersedia: tersedia, inserted: inserted
    });

  } catch (err) {
    return _out({ ok: false, error: String(err && err.message ? err.message : err) });
  }
}

function _cariRingkasan(sh) {
  var kol = sh.getRange(1, 1, Math.max(sh.getLastRow(), 1), 1).getValues();
  for (var i = 0; i < kol.length; i++) {
    if (String(kol[i][0] || '').toUpperCase().indexOf('RINGKASAN') === 0) {
      return i + 1;
    }
  }
  return 0;
}

/** Pastikan tab ada dan berformat. */
function _pastikanTab(ss, nama, pengali) {
  nama = nama || NAMA_TAB;
  pengali = _pengali(pengali);
  var sh = ss.getSheetByName(nama);
  if (!sh) {
    sh = ss.insertSheet(nama);
    _formatTab(sh, pengali);
    return sh;
  }

  // Sheet sudah ada: jangan format ulang di setiap aksi — itu yang bikin
  // tambah/edit/hapus lambat > 30 detik dan memicu error validasi lama.
  // Gunakan aksi 'format' bila memang ingin memasang ulang template.
  return sh;
}

/** Buat tab baru + format 7 kolom. */
function _buatTab(ss, nama, pengali) {
  nama = nama || NAMA_TAB;
  pengali = _pengali(pengali);
  if (ss.getSheetByName(nama)) {
    return ss.getSheetByName(nama);
  }
  var sh = ss.insertSheet(nama);
  _formatTab(sh, pengali);
  return sh;
}

/** Pasang judul, header 7 kolom, kotak data, dan ringkasan. */
function _formatTab(sh, pengali) {
  pengali = _pengali(pengali);
  var biru = '#1F3A5F';
  var muda = '#DCE6F1';
  var kuning = '#FFF2CC';
  var putih = '#FFFFFF';
  var gaya = SpreadsheetApp.BorderStyle.SOLID;

  sh.getRange(1, 1, 1, JUMLAH_KOLOM).merge()
    .setValue('REKAP HASIL REBAG HARIAN')
    .setBackground(muda).setFontColor(biru).setFontSize(16)
    .setFontWeight('bold').setHorizontalAlignment('center');
  sh.getRange(2, 1, 1, JUMLAH_KOLOM).merge()
    .setValue('Template kotak - diisi otomatis dari aplikasi Rebag')
    .setBackground(muda).setFontColor(biru).setHorizontalAlignment('center');
  sh.getRange(3, 1, 1, JUMLAH_KOLOM).merge()
    .setValue('Baris 4 = judul kolom. Baris 5 s/d 100 = kotak data.')
    .setFontColor('#666666').setFontSize(9);

  sh.getRange(4, 1, 1, JUMLAH_KOLOM).setValues([HEADER])
    .setBackground(muda).setFontColor(biru).setFontWeight('bold')
    .setHorizontalAlignment('center')
    .setBorder(true, true, true, true, true, true, '#8FAADC', gaya);

  var luas = BARIS_DATA_AKHIR - BARIS_DATA_AWAL + 1;
  var area = sh.getRange(BARIS_DATA_AWAL, 1, luas, JUMLAH_KOLOM);
  area.setBorder(true, true, true, true, true, true, '#B7C9E2', gaya);
  area.setBackground('#FFFFFF');
  area.setFontColor('#000000');
  area.setFontSize(10);
  for (var i = 0; i < luas; i++) {
    for (var k = 0; k <= 8; k++) {
      if (k !== 1 && k !== 8) sh.getRange(BARIS_DATA_AWAL + i, k + 1).setNumberFormat('#,##0');
    }
    var selTanggal = sh.getRange(BARIS_DATA_AWAL + i, 2);
    var isiTanggal = selTanggal.getValue();
    if (String(isiTanggal === null || isiTanggal === undefined ? '' : isiTanggal).trim() !== '') {
      var tanggalRapi = _tanggal(isiTanggal);
      if (String(isiTanggal) !== tanggalRapi) selTanggal.setValue(tanggalRapi);
    }
    selTanggal.setNumberFormat('@');
  }

  sh.setColumnWidth(1, 55);
  sh.setColumnWidth(2, 115);
  sh.setColumnWidth(3, 165);
  sh.setColumnWidth(4, 120);
  sh.setColumnWidth(5, 165);
  sh.setColumnWidth(6, 120);
  sh.setColumnWidth(7, 165);
  sh.setColumnWidth(8, 130);
  sh.setColumnWidth(9, 200);
  sh.setFrozenRows(4);
  _tulisRingkasan(sh, RINGKASAN, pengali);
  _tulisRekapTanggal(sh, RINGKASAN - 1, pengali);
  _tulisTumpukan(sh, RINGKASAN - 1, pengali);
  sh.hideColumns(20); // T pembantu
  sh.hideColumns(21); // U pembantu
}

/** Pastikan tab PENGELUARAN ada dan berformat. */
function _pastikanTabKeluar(ss) {
  var sh = ss.getSheetByName(NAMA_TAB_KELUAR);
  if (!sh) {
    sh = ss.insertSheet(NAMA_TAB_KELUAR);
    _formatPengeluaran(sh, 10);
  }
  return sh;
}

/** Pasang format tab PENGELUARAN tanpa menghapus data. */
function _formatPengeluaran(sh, pengali) {
  pengali = _pengali(pengali);
  var biru = '#1F3A5F';
  var muda = '#DCE6F1';
  var gaya = SpreadsheetApp.BorderStyle.SOLID;

  sh.getRange(1, 1, 1, JUMLAH_KOLOM_KELUAR).merge()
    .setValue('REKAP PENGELUARAN BERAS')
    .setBackground(muda).setFontColor(biru).setFontSize(16)
    .setFontWeight('bold').setHorizontalAlignment('center');
  sh.getRange(2, 1, 1, JUMLAH_KOLOM_KELUAR).merge()
    .setValue('Data pengeluaran dari aplikasi Rebag')
    .setBackground(muda).setFontColor(biru).setFontSize(10)
    .setHorizontalAlignment('center');
  sh.getRange(3, 1, 1, JUMLAH_KOLOM_KELUAR).merge()
    .setValue('Baris 4 = judul kolom. Baris 5 s/d 100 = kotak data.')
    .setFontColor('#666666').setFontSize(9);

  sh.getRange(4, 1, 1, JUMLAH_KOLOM_KELUAR).setValues([[
    'No', 'Tanggal', 'Beras Keluar', 'Kuantum Keluar', 'Keterangan'
  ]]).setBackground(muda).setFontColor(biru).setFontWeight('bold')
    .setHorizontalAlignment('center')
    .setBorder(true, true, true, true, true, true, '#8FAADC', gaya);

  var luas = BARIS_DATA_AKHIR - BARIS_DATA_AWAL + 1;
  var area = sh.getRange(BARIS_DATA_AWAL, 1, luas, JUMLAH_KOLOM_KELUAR);
  area.setBorder(true, true, true, true, true, true, '#B7C9E2', gaya);
  area.setBackground('#FFFFFF');
  area.setFontColor('#000000');
  area.setFontSize(10);
  for (var i = 0; i < luas; i++) {
    sh.getRange(BARIS_DATA_AWAL + i, 1).setNumberFormat('#,##0');
    sh.getRange(BARIS_DATA_AWAL + i, 2).setNumberFormat('@');
    sh.getRange(BARIS_DATA_AWAL + i, 3).setNumberFormat('#,##0');
    sh.getRange(BARIS_DATA_AWAL + i, 4).setNumberFormat('#,##0');
  }
  sh.setColumnWidth(1, 55);
  sh.setColumnWidth(2, 115);
  sh.setColumnWidth(3, 130);
  sh.setColumnWidth(4, 130);
  sh.setColumnWidth(5, 200);
  sh.setFrozenRows(4);
  _tulisRingkasanPengeluaran(sh, BARIS_DATA_AKHIR, pengali);
}

/** Ringkasan dan rekap pengeluaran di bawah area data. */
function _tulisRingkasanPengeluaran(sh, akhirData, pengali, ring) {
  pengali = _pengali(pengali);
  var biru = '#1F3A5F';
  var putih = '#FFFFFF';
  var kuning = '#FFF2CC';
  var muda = '#DCE6F1';
  var gaya = SpreadsheetApp.BorderStyle.SOLID;
  var h = ring || RINGKASAN;
  while (akhirData >= BARIS_DATA_AWAL &&
         String(sh.getRange(akhirData, 1, 1, 1).getValue() || '').trim() === '') {
    akhirData--;
  }
  if (akhirData < BARIS_DATA_AWAL) akhirData = BARIS_DATA_AWAL;

  sh.getRange(h, 1, 1, 2).merge().setValue('RINGKASAN PENGELUARAN')
    .setBackground(putih).setFontColor(biru).setFontWeight('bold')
    .setFontSize(11).setHorizontalAlignment('center');
  sh.getRange(h + 1, 1, 1, 2).merge().setValue('KETERANGAN')
    .setBackground(putih).setFontColor(biru).setFontWeight('bold')
    .setHorizontalAlignment('center');
  sh.getRange(h + 1, 3, 1, 1).setValue('NILAI')
    .setBackground(putih).setFontColor(biru).setFontWeight('bold')
    .setHorizontalAlignment('center');

  var label = ['Jumlah Baris', 'Total Beras Keluar', 'Total Kuantum Keluar (KG)'];
  var rumus = [
    '=COUNTA(B' + BARIS_DATA_AWAL + ':B' + akhirData + ')',
    '=SUM(C' + BARIS_DATA_AWAL + ':C' + akhirData + ')',
    '=SUM(D' + BARIS_DATA_AWAL + ':D' + akhirData + ')'
  ];
  for (var i = 0; i < label.length; i++) {
    var baris = h + 2 + i;
    var latar = i % 2 ? kuning : putih;
    sh.getRange(baris, 1, 1, 2).merge().setValue(label[i])
      .setBackground(latar).setFontColor(biru).setFontWeight('bold')
      .setHorizontalAlignment('left');
    sh.getRange(baris, 3, 1, 1).setFormula(rumus[i])
      .setBackground(latar).setFontColor(biru)
      .setNumberFormat('#,##0').setHorizontalAlignment('right');
    sh.setRowHeight(baris, 32);
  }
  sh.getRange(h, 1, 5, 3).setBorder(
    true, true, true, true, true, true, '#D6B656', gaya);

  // Bersihkan sisa rekap lama versi 4 kolom di E:H sebelum menulis yang baru.
  sh.getRange(1, 5, 3, 6).clear();

  // Rekap per tanggal mulai G1 (F sengaja dikosongkan sebagai spasi).
  sh.getRange(1, 6, 20, 5).clear();
  sh.setColumnWidth(6, 30);
  sh.setColumnWidth(7, 115);
  sh.setColumnWidth(8, 130);
  sh.setColumnWidth(9, 110);
  sh.setColumnWidth(10, 200);
  sh.getRange(1, 7, 1, 4).merge().setValue('REKAP PENGELUARAN PER TANGGAL')
    .setBackground(muda).setFontColor(biru).setFontWeight('bold');
  sh.getRange(2, 7, 1, 4).setValues([[
    'Tanggal', 'Beras Keluar', 'Jumlah Baris', 'Keterangan'
  ]]).setBackground(muda).setFontColor(biru).setFontWeight('bold');
  var kolomB = sh.getRange(BARIS_DATA_AWAL, 2,
    Math.max(1, akhirData - BARIS_DATA_AWAL + 1), 1).getValues();
  var unik = [];
  for (var t = 0; t < kolomB.length; t++) {
    var val = _tanggal(kolomB[t][0]);
    if (val && unik.indexOf(val) < 0) unik.push(val);
  }
  if (unik.length > 18) unik = unik.slice(0, 18);
  unik.forEach(function (nama, i) {
    var r = 3 + i;
    sh.getRange(r, 7, 1, 4).setValues([[
      nama,
      '=SUMIF($B$' + BARIS_DATA_AWAL + ':$B$' + akhirData + ',$G' + r +
        ',$C$' + BARIS_DATA_AWAL + ':$C$' + akhirData + ')',
      '=COUNTIF($B$' + BARIS_DATA_AWAL + ':$B$' + akhirData + ',$G' + r + ')',
      ''
    ]]).setBackground(i % 2 ? kuning : '#FFFFFF').setFontColor(biru)
      .setBorder(true, true, true, true, true, true, '#8FAADC', gaya);
  });
}

/** Ubah tab pengeluaran lama 4 kolom jadi 5 kolom dengan kuantum. */
function _rapikanKolomKeluar(sh, pengali) {
  pengali = _pengali(pengali);
  var biru = '#1F3A5F';
  var muda = '#DCE6F1';
  var gaya = SpreadsheetApp.BorderStyle.SOLID;
  sh.getRange(4, 1, 1, JUMLAH_KOLOM_KELUAR).setValues([[
    'No', 'Tanggal', 'Beras Keluar', 'Kuantum Keluar', 'Keterangan'
  ]]).setBackground(muda).setFontColor(biru).setFontWeight('bold')
    .setHorizontalAlignment('center')
    .setBorder(true, true, true, true, true, true, '#8FAADC', gaya);
  sh.setColumnWidth(4, 130);
  sh.setColumnWidth(5, 200);

  var ring = _cariRingkasan(sh);
  var akhir = ring ? ring - 1 : Math.max(sh.getLastRow(), BARIS_DATA_AWAL);
  for (var r = BARIS_DATA_AWAL; r <= akhir; r++) {
    var isi = sh.getRange(r, 1, 1, JUMLAH_KOLOM_KELUAR).getValues()[0];
    var kosong = isi.every(function (v) {
      return String(v === null || v === undefined ? '' : v).trim() === '';
    });
    if (kosong) continue;
    var beras = _angka(isi[2]);
    var ket = _teks(isi[4]) || _teks(isi[3]);
    var tgAsli = _teks(isi[1]);
    var tg = tgAsli;
    if (/^\d{4,6}(\.\d{3})?$/.test(tgAsli)) {
      // Tanggal pernah tersimpan sebagai nomor seri Sheets.
      var nTg = Number(tgAsli.replace(/\./g, ''));
      var dTg = new Date(Date.UTC(1899, 11, 30) + nTg * 86400000);
      tg = _dua(dTg.getUTCDate()) + '-' + _dua(dTg.getUTCMonth() + 1) +
        '-' + dTg.getUTCFullYear();
    } else {
      tg = _tanggal(isi[1]);
    }
    sh.getRange(r, 2).setNumberFormat('@');
    sh.getRange(r, 1, 1, JUMLAH_KOLOM_KELUAR).setValues([[
      _angka(isi[0]), tg, beras, beras * pengali, ket
    ]]).setFontSize(10);
    sh.getRange(r, 1).setNumberFormat('#,##0');
    sh.getRange(r, 3, 1, 2).setNumberFormat('#,##0');
  }
}

/** Rapikan kolom No menjadi 1..n pada sebuah tab tanpa mengubah saldo. */
function _rapikanNoTab(sh, lebar, pengali) {
  pengali = _pengali(pengali);
  var ring = _cariRingkasan(sh);
  var akhir = ring ? ring - 1 : Math.max(sh.getLastRow(), BARIS_DATA_AKHIR);
  var n = 0;
  for (var r = BARIS_DATA_AWAL; r <= akhir; r++) {
    var isi = sh.getRange(r, 1, 1, lebar).getValues()[0];
    var kosong = isi.every(function (v) {
      return String(v === null || v === undefined ? '' : v).trim() === '';
    });
    if (kosong) continue;
    n++;
    sh.getRange(r, 1).setValue(n);
  }
  return n;
}

/** Isi ulang kolom C/D dengan akumulasi koli masuk (tanpa pengeluaran). */
function _rapikanAkumulasi(sh, lebar, pengali) {
  pengali = _pengali(pengali);
  var ring = _cariRingkasan(sh);
  var akhir = ring ? ring - 1 : Math.max(sh.getLastRow(), BARIS_DATA_AWAL);
  var saldo = 0;
  for (var r = BARIS_DATA_AWAL; r <= akhir; r++) {
    var isi = sh.getRange(r, 1, 1, lebar).getValues()[0];
    var kosong = isi.every(function (v) {
      return String(v === null || v === undefined ? '' : v).trim() === '';
    });
    if (kosong) continue;
    saldo += _angka(isi[4]);
    sh.getRange(r, 3, 1, 2).setValues([[saldo, saldo * pengali]])
      .setFontSize(10);
  }
  return saldo;
}

/** Segarkan ringkasan tab pengeluaran tanpa menyentuh tab pemasukan. */
function _refreshRingkasanPengeluaran(sh, pengali) {
  pengali = _pengali(pengali);
  var ring = _cariRingkasan(sh);
  if (!ring) ring = Math.max(RINGKASAN, sh.getLastRow() + 1);
  sh.getRange(ring, 1, 12, JUMLAH_KOLOM_KELUAR).clear();
  _tulisRingkasanPengeluaran(sh, ring - 1, pengali, ring);
}

/** Tulis tabel ringkasan di bawah area data. */
function _tulisRingkasan(sh, ring, pengali, namaKeluar) {
  pengali = _pengali(pengali);
  var refKeluar = "'" + (namaKeluar || NAMA_KELUAR_AKTIF || NAMA_TAB_KELUAR) + "'!C5:C100";
  var biru = '#1F3A5F';
  var putih = '#FFFFFF';
  var kuning = '#FFF2CC';
  var gaya = SpreadsheetApp.BorderStyle.SOLID;
  var h = ring;
  var akhirData = ring - 1;
  while (akhirData >= BARIS_DATA_AWAL &&
         String(sh.getRange(akhirData, 1, 1, 1).getValue() || '').trim() === '') {
    akhirData--;
  }
  if (akhirData < BARIS_DATA_AWAL) akhirData = BARIS_DATA_AWAL;

  // Judul ringkasan: gabung A:C biar muat
  sh.getRange(h, 1, 1, 3).merge().setValue('RINGKASAN (otomatis)')
    .setBackground(putih).setFontColor(biru).setFontWeight('bold')
    .setFontSize(11).setHorizontalAlignment('center');

  // Header kolom: A:B = keterangan, C = nilai
  sh.getRange(h + 1, 1, 1, 2).merge().setValue('KETERANGAN')
    .setBackground(putih).setFontColor(biru).setFontWeight('bold')
    .setHorizontalAlignment('center');
  sh.getRange(h + 1, 3, 1, 1).setValue('NILAI')
    .setBackground(putih).setFontColor(biru).setFontWeight('bold')
    .setHorizontalAlignment('center');

  var label = [
    'Jumlah Baris',
    'Total Hasil Rebag (Koli)',
    'Total Kuantum Hasil Rebag (KG)',
    'Total Koli Masuk',
    'Total Beras Keluar',
    'SISA (Masuk - Keluar)',
    'SISA Kuantum (KG)'
  ];
  var rumus = [
    '=COUNTA(B' + BARIS_DATA_AWAL + ':B' + akhirData + ')',
    '=IFERROR(INDEX(C' + BARIS_DATA_AWAL + ':C' + akhirData + ',' +
      'COUNTA(C' + BARIS_DATA_AWAL + ':C' + akhirData + ')),0)',
    '=C' + (h + 3) + '*' + pengali,
    '=SUM(E' + BARIS_DATA_AWAL + ':E' + akhirData + ')',
    '=IFERROR(SUM(' + refKeluar + '),0)',
    '=IFERROR(C' + (h + 3) + '-SUM(' + refKeluar + '),C' + (h + 3) + ')',
    '=C' + (h + 7) + '*' + pengali
  ];
  for (var i = 0; i < label.length; i++) {
    var baris = h + 2 + i;
    sh.getRange(baris, 1, 1, 2).merge().setValue(label[i])
      .setBackground(i % 2 ? kuning : putih)
      .setWrap(true).setVerticalAlignment('middle')
      .setFontWeight('bold').setFontColor(biru)
      .setHorizontalAlignment('left');
    sh.getRange(baris, 3, 1, 1).setFormula(rumus[i])
      .setBackground(i % 2 ? kuning : putih)
      .setNumberFormat('#,##0').setFontColor(biru)
      .setHorizontalAlignment('right');
    sh.setRowHeight(baris, 32);
  }

  sh.getRange(h, 1, 9, 3).setBorder(
    true, true, true, true, true, true, '#D6B656', gaya);

  sh.getRange('A2').setFormula(
    '="Total Hasil Rebag: "&TEXT(IFERROR(INDEX(C' + BARIS_DATA_AWAL + ':C' +
    akhirData + ',COUNTA(C' + BARIS_DATA_AWAL + ':C' + akhirData + ')),0),"#,##0")' +
    '&" KOLI | Total Kuantum: "&TEXT(IFERROR(INDEX(D' + BARIS_DATA_AWAL + ':D' +
    akhirData + ',COUNTA(D' + BARIS_DATA_AWAL + ':D' + akhirData + ')),0),"#,##0")&" KG"'
  ).setFontWeight('bold').setFontColor(biru).setHorizontalAlignment('center');
}

/** Rekap total rebag per tanggal (J:M). */
function _tulisRekapTanggal(sh, akhirData, pengali) {
  pengali = _pengali(pengali);
  if (akhirData < BARIS_DATA_AWAL) return;
  var biru = '#1F3A5F';
  var muda = '#DCE6F1';
  var kuning = '#FFF2CC';
  var gaya = SpreadsheetApp.BorderStyle.SOLID;

  // J adalah spasi: hapus isi lama, tulis tabel mulai K.
  sh.getRange('J2').setDataValidation(null);
  sh.getRange(1, 10, 20, 5).clear(); // J:N — J sengaja dikosongkan
  sh.setColumnWidth(10, 30);
  sh.setColumnWidth(11, 115);
  sh.setColumnWidth(12, 120);
  sh.setColumnWidth(13, 110);
  sh.setColumnWidth(14, 110);

  sh.getRange(1, 11, 1, 4).merge()
    .setValue('   REKAP HASIL REBAG PER TANGGAL')
    .setBackground(muda).setFontColor(biru)
    .setFontWeight('bold').setHorizontalAlignment('left');
  sh.getRange(2, 11, 1, 4).setValues([[
    'Tanggal', 'Koli Masuk', 'Keluar', 'Kuantum'
  ]]).setBackground(muda).setFontColor(biru)
    .setFontWeight('bold').setHorizontalAlignment('center')
    .setBorder(true, true, true, true, true, true, '#8FAADC', gaya);

  var tanggalUnik = [];
  var kolomB = sh.getRange(BARIS_DATA_AWAL, 2, akhirData - BARIS_DATA_AWAL + 1, 1).getValues();
  for (var t = 0; t < kolomB.length; t++) {
    var val = _tanggal(kolomB[t][0]);
    if (val && tanggalUnik.indexOf(val) < 0) tanggalUnik.push(val);
  }
  if (tanggalUnik.length > 18) tanggalUnik = tanggalUnik.slice(0, 18);

  tanggalUnik.forEach(function (nama, i) {
    var r = 3 + i;
    var latar = i % 2 ? kuning : '#FFFFFF';
    sh.getRange(r, 11, 1, 4).setNumberFormat('@').setValues([[
      nama,
      '=SUMIFS($E$' + BARIS_DATA_AWAL + ':$E$' + akhirData +
        ',$B$' + BARIS_DATA_AWAL + ':$B$' + akhirData + ',$K' + r + ')',
      '=SUMIFS($H$' + BARIS_DATA_AWAL + ':$H$' + akhirData +
        ',$B$' + BARIS_DATA_AWAL + ':$B$' + akhirData + ',$K' + r + ')',
      '=(L' + r + '-M' + r + ')*' + pengali
    ]]).setBackground(latar).setFontColor(biru)
      .setBorder(true, true, true, true, true, true, '#8FAADC', gaya);
    sh.getRange(r, 12, 1, 3).setNumberFormat('#,##0');
  });
}

/** Tabel jumlah tumpukan harian per lokasi dengan dropdown tanggal (P1:S21). */
function _tulisTumpukan(sh, akhirData, pengali) {
  pengali = _pengali(pengali);
  if (akhirData < BARIS_DATA_AWAL) return;
  var pilihanSebelumnya = _tanggal(sh.getRange(2, 16).getValue());
  var biru = '#1F3A5F';
  var muda = '#DCE6F1';
  var kuning = '#FFF2CC';
  var gaya = SpreadsheetApp.BorderStyle.SOLID;

  // Validation lama di P2 (dropdown sebelum digeser) harus dihapus.
  sh.getRange('P2').setDataValidation(null);
  sh.getRange('Q2').setDataValidation(null);
  sh.getRange(1, 15, 200, 7).clear(); // O:U — O spasi, P:S tabel, T:U pembantu

  sh.setColumnWidth(15, 30);
  sh.setColumnWidth(16, 130);
  sh.setColumnWidth(17, 130);
  sh.setColumnWidth(18, 130);
  sh.setColumnWidth(19, 130);
  sh.setColumnWidth(20, 110);
  sh.setColumnWidth(21, 110);
  sh.hideColumns(20); // T sumber dropdown
  sh.hideColumns(21); // U pembantu akumulasi

  var tanggalUnik = [];
  var kolomB = sh.getRange(BARIS_DATA_AWAL, 2, akhirData - BARIS_DATA_AWAL + 1, 1).getValues();
  for (var t = 0; t < kolomB.length; t++) {
    var val = _tanggal(kolomB[t][0]);
    if (val && tanggalUnik.indexOf(val) < 0) tanggalUnik.push(val);
  }
  if (tanggalUnik.length > 19) tanggalUnik = tanggalUnik.slice(0, 19);

  // U5:U<akhir> berisi yyyymmdd agar akumulasi bisa dibandingkan.
  var angkaTanggal = [];
  for (var s = 0; s < kolomB.length; s++) {
    var vt = _tanggal(kolomB[s][0]).split('-');
    angkaTanggal.push([vt.length === 3
      ? Number(vt[2]) * 10000 + Number(vt[1]) * 100 + Number(vt[0]) : 0]);
  }
  sh.getRange(BARIS_DATA_AWAL, 21, angkaTanggal.length, 1).setValues(angkaTanggal);

  if (tanggalUnik.length) {
    sh.getRange(2, 20, tanggalUnik.length, 1)
      .setNumberFormat('@')
      .setValues(tanggalUnik.map(function (x) { return [x]; }));
  }

  sh.getRange(1, 16, 1, 4).merge()
    .setValue('TOTAL TUMPUKAN HARI INI')
    .setBackground(muda).setFontColor(biru)
    .setFontWeight('bold').setHorizontalAlignment('center');

  sh.getRange(2, 16).setValue('Tanggal')
    .setFontColor(biru).setFontWeight('bold');
  var selTanggal = sh.getRange(2, 17);
  var pilihan = tanggalUnik.indexOf(pilihanSebelumnya) >= 0
    ? pilihanSebelumnya
    : (tanggalUnik.length ? tanggalUnik[tanggalUnik.length - 1] : '');
  selTanggal.setNumberFormat('@')
    .setFontColor(biru).setFontWeight('bold')
    .setValue(pilihan);
  if (tanggalUnik.length) {
    var aturan = SpreadsheetApp.newDataValidation()
      .requireValueInRange(sh.getRange(2, 20, tanggalUnik.length, 1), true)
      .setAllowInvalid(false)
      .build();
    selTanggal.setDataValidation(aturan);
  }
  sh.getRange(2, 21).setFormula(
    '=INDEX($U$' + BARIS_DATA_AWAL + ':$U$' + akhirData +
    ',MATCH($Q$2,$B$' + BARIS_DATA_AWAL + ':$B$' + akhirData + ',0))'
  ).setNumberFormat('0');

  sh.getRange(3, 16, 1, 4).setValues([[
    'Lokasi', 'Jumlah Tumpukan', 'Total Koli', 'Kuantum'
  ]]).setBackground(muda).setFontColor(biru)
    .setFontWeight('bold').setHorizontalAlignment('center')
    .setBorder(true, true, true, true, true, true, '#8FAADC', gaya);

  var lokasiUnik = [];
  var kolomG = sh.getRange(BARIS_DATA_AWAL, 7, akhirData - BARIS_DATA_AWAL + 1, 1).getValues();
  for (var g = 0; g < kolomG.length; g++) {
    var loc = _teks(kolomG[g][0]);
    if (loc && lokasiUnik.indexOf(loc) < 0) lokasiUnik.push(loc);
  }
  sh.getRange(4, 16, 197, 4).clear(); // P4:S200 — hapus tabel lama

  if (!lokasiUnik.length) {
    var kosong = [
      ['TOTAL HARI INI', '=0', '=0', '=0'],
      ['TOTAL SAMPAI TANGGAL INI', '=0', '=0', '=0']
    ];
    kosong.forEach(function (baris, i) {
      sh.getRange(4 + i, 16, 1, 4).setValues([baris])
        .setBackground(muda).setFontColor(biru).setFontWeight('bold')
        .setHorizontalAlignment('right').setNumberFormat('#,##0')
        .setBorder(true, true, true, true, true, true, '#8FAADC', gaya);
    });
    return;
  }

  lokasiUnik.forEach(function (nama, i) {
    var r = 4 + i;
    var latar = i % 2 ? kuning : '#FFFFFF';
    sh.getRange(r, 16, 1, 4).setValues([[
      nama,
      '=COUNTIFS($G$' + BARIS_DATA_AWAL + ':$G$' + akhirData + ',$P' + r +
        ',$B$' + BARIS_DATA_AWAL + ':$B$' + akhirData + ',$Q$2)',
      '=SUMIFS($E$' + BARIS_DATA_AWAL + ':$E$' + akhirData +
        ',$G$' + BARIS_DATA_AWAL + ':$G$' + akhirData + ',$P' + r +
        ',$B$' + BARIS_DATA_AWAL + ':$B$' + akhirData + ',$Q$2)',
      '=R' + r + '*' + pengali
    ]]).setBackground(latar).setFontColor(biru)
      .setNumberFormat('#,##0')
      .setBorder(true, true, true, true, true, true, '#8FAADC', gaya);
    sh.getRange(r, 17, 1, 3).setHorizontalAlignment('right');
    sh.getRange(r, 16).setHorizontalAlignment('left');
  });

  var akhirLok = Math.max(4, 3 + lokasiUnik.length);
  var total1 = 4 + lokasiUnik.length;
  var totalBaris = [
    ['TOTAL HARI INI',
      '=SUM(Q4:Q' + akhirLok + ')', '=SUM(R4:R' + akhirLok + ')',
      '=R' + total1 + '*' + pengali],
    ['TOTAL SAMPAI TANGGAL INI',
      '=COUNTIFS($U$' + BARIS_DATA_AWAL + ':$U$' + akhirData + ',"<="&$U$2' +
        ',$U$' + BARIS_DATA_AWAL + ':$U$' + akhirData + ',"' + '>0' + '")',
      '=SUMIF($U$' + BARIS_DATA_AWAL + ':$U$' + akhirData +
        ',"<="&$U$2,$E$' + BARIS_DATA_AWAL + ':$E$' + akhirData + ')',
      '=R' + (total1 + 1) + '*' + pengali]
  ];
  totalBaris.forEach(function (baris, i) {
    var r = total1 + i;
    sh.getRange(r, 16, 1, 4).setValues([baris])
      .setBackground(muda).setFontColor(biru).setFontWeight('bold')
      .setHorizontalAlignment('right')
      .setNumberFormat('#,##0')
      .setBorder(true, true, true, true, true, true, '#8FAADC', gaya);
    sh.getRange(r, 16).setHorizontalAlignment('left');
  });
}

/** Segarkan ringkasan tanpa mengubah data. */
function _refreshRingkasan(sh, pengali) {
  pengali = _pengali(pengali);
  var kolA = sh.getRange(1, 1, Math.max(sh.getLastRow(), 1), 1).getValues();
  var ring = 0;
  for (var i = 0; i < kolA.length; i++) {
    if (String(kolA[i][0] || '').toUpperCase().indexOf('RINGKASAN') === 0) {
      ring = i + 1;
      break;
    }
  }
  if (ring && ring < RINGKASAN) {
    sh.insertRowsBefore(ring, RINGKASAN - ring);
    ring = RINGKASAN;
  }
  if (!ring) ring = Math.max(RINGKASAN, sh.getLastRow() + 1);

  // Baris sisipan mewarisi format biru dari baris atas -> paksa putih & tanpa border
  sh.getRange(BARIS_DATA_AWAL, 1, ring - BARIS_DATA_AWAL, JUMLAH_KOLOM)
    .setBackground('#ffffff')
    .setFontColor('#000000')
    .setFontSize(10);
  sh.getRange(BARIS_DATA_AWAL, 2, ring - BARIS_DATA_AWAL, 1)
    .setNumberFormat('@');
  if (ring > BARIS_DATA_AKHIR + 1) {
    sh.getRange(BARIS_DATA_AKHIR + 1, 1, ring - BARIS_DATA_AKHIR - 1, JUMLAH_KOLOM)
      .setBorder(false, false, false, false, false, false, null,
        SpreadsheetApp.BorderStyle.SOLID);
  }
  sh.getRange(ring, 1, 12, JUMLAH_KOLOM).clear();
  _tulisRingkasan(sh, ring, pengali);
  _tulisRekapTanggal(sh, ring - 1, pengali);
  _tulisTumpukan(sh, ring - 1, pengali);
  sh.hideColumns(20); // T pembantu
  sh.hideColumns(21); // U pembantu
}

/** Segarkan ringkasan + rekap saja. Dipakai setiap tambah/edit/hapus supaya cepat. */
function _refreshRingkasanRingan(sh, pengali) {
  pengali = _pengali(pengali);
  var ring = _cariRingkasan(sh);
  if (!ring) ring = Math.max(RINGKASAN, sh.getLastRow() + 1);
  sh.getRange(ring, 1, 12, JUMLAH_KOLOM).clear();
  _tulisRingkasan(sh, ring, pengali);
  _tulisRekapTanggal(sh, ring - 1, pengali);
}

function _teks(x) {
  return String(x === null || x === undefined ? '' : x).trim();
}

/** Samakan semua bentuk tanggal ke dd-MM-yyyy supaya cocok dengan aplikasi. */
function _tanggal(x) {
  if (Object.prototype.toString.call(x) === '[object Date]') {
    return _dua(x.getDate()) + '-' + _dua(x.getMonth() + 1) + '-' + x.getFullYear();
  }
  var s = _teks(x);
  if (!s) return '';
  var bulan = {
    Jan: 1, Feb: 2, Mar: 3, Apr: 4, Mei: 5, Jun: 6,
    Jul: 7, Agu: 8, Sep: 9, Okt: 10, Nov: 11, Des: 12,
    January: 1, February: 2, March: 3, April: 4, May: 5, June: 6,
    July: 7, August: 8, September: 9, October: 10, November: 11, December: 12
  };
  // "Thu Feb 12 2026 16:00:00 GMT+0800 ..."
  var m = s.match(/^[A-Za-z]{3}\s+([A-Za-z]{3,9})\s+(\d{1,2})\s+(\d{4})/);
  if (m && bulan[m[1]]) return _dua(m[2]) + '-' + _dua(bulan[m[1]]) + '-' + m[3];
  m = s.match(/^(\d{4})-(\d{1,2})-(\d{1,2})$/);
  if (m) return _dua(m[3]) + '-' + _dua(m[2]) + '-' + m[1];
  m = s.match(/^(\d{1,2})[\/](\d{1,2})[\/](\d{4})$/);
  if (m) return _dua(m[1]) + '-' + _dua(m[2]) + '-' + m[3];
  m = s.match(/^(\d{1,2})-(\d{1,2})-(\d{4})$/);
  if (m) return _dua(m[1]) + '-' + _dua(m[2]) + '-' + m[3];
  return s;
}

function _dua(n) {
  return ('0' + n).slice(-2);
}

function _angka(x) {
  var n = Number(_teks(x).replace(/\./g, '').replace(',', '.'));
  return isNaN(n) ? 0 : n;
}

function _rapih(n) {
  return String(Math.round(n)).replace(/\B(?=(\d{3})+(?!\d))/g, '.');
}

function _barisNormal(r) {
  var x = Array.isArray(r) ? r.slice() : [];
  for (var i = 0; i < JUMLAH_KOLOM; i++) {
    if (x[i] === undefined || x[i] === null) x[i] = '';
  }
  return [
    _angka(x[0]), _tanggal(x[1]), _angka(x[2]), _angka(x[3]),
    _angka(x[4]), _angka(x[5]), _teks(x[6]), _angka(x[7]), _teks(x[8])
  ];
}

function _sama(a, b) {
  var x = _barisNormal(a);
  var y = _barisNormal(b);
  for (var i = 0; i < JUMLAH_KOLOM; i++) {
    if (x[i] !== y[i]) return false;
  }
  return true;
}

/** Cocokkan baris tab pengeluaran (A:D) dengan baris aplikasi (0,1,7,8). */
function _samaKeluar(isi, dicari) {
  var x = _barisNormal(dicari);
  return _angka(isi[0]) === _angka(x[0]) &&
    _tanggal(isi[1]) === _tanggal(x[1]) &&
    _angka(isi[2]) === _angka(x[7]) &&
    _teks(isi[4]) === _teks(x[8]);
}

function _out(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
