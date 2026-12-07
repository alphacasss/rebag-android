// Regression test untuk normalisasi tanggal di TanpaToken.gs (dijalankan dengan node).
const fs = require('fs');
const vm = require('vm');
const assert = require('assert');

const src = fs.readFileSync(__dirname + '/TanpaToken.gs', 'utf8');
const ctx = { SpreadsheetApp: {}, ContentService: {}, Utilities: {} };
vm.createContext(ctx);
vm.runInContext(src, ctx);

const t = ctx._tanggal;
assert.strictEqual(typeof t, 'function', '_tanggal belum ada di TanpaToken.gs');

assert.strictEqual(
  t('Thu Feb 12 2026 16:00:00 GMT+0800 (Waktu Standar Singapura)'),
  '12-02-2026'
);
assert.strictEqual(t('2026-02-12'), '12-02-2026');
assert.strictEqual(t('12/02/2026'), '12-02-2026');
assert.strictEqual(t('12-02-2026'), '12-02-2026');
assert.strictEqual(t('12-3-2026'), '12-03-2026');
assert.strictEqual(t(new Date(2026, 1, 12, 16, 0, 0)), '12-02-2026');

// Baris mentah dari sheet (Date.toString) harus dianggap sama dengan baris
// lokal aplikasi yang sudah dinormalisasi — ini akar bug edit & tarik.
const barisSheet = [
  '11', 'Thu Feb 12 2026 16:00:00 GMT+0800 (Waktu Standar Singapura)',
  21486, 214860, 2696, 26960, 'B02.1.1'
];
const barisApp = ['11', '12-02-2026', '21.486', '214860', '2.696', '26960', 'B02.1.1'];
assert.strictEqual(ctx._sama(barisSheet, barisApp), true, '_sama gagal mencocokkan tanggal');

console.log('OK: normalisasi tanggal & _sama sesuai');
