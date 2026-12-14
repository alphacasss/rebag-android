# Kelola Antrean Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Pengguna bisa melihat dan menghapus antrean operasi yang belum terkirim.

**Spec:** `docs/superpowers/specs/2026-12-14-kelola-antrean-design.md`

**Global Constraints:** Apps Script tidak berubah; autopilot push + rilis APK.

## Review Focus
- Antrean kosong → daftar kosong, kartu tersembunyi. Tes: `ringkasAntreanKosong`.
- Item tanpa tanggal tetap tampil dengan tanggal kosong. Tes: `ringkasAntreanItemMentah`.
- `hapusSemuaAntrean` mengembalikan JSONArray kosong. Tes: `hapusSemuaAntrean`.
- Hapus hanya antrean mode aktif. Tes kontrak: `kelolaAntreanUi`.

---

### Task 1: Helper
**Files:** `MainActivity.kt`, `MainActivityTest.kt`
- [ ] RED: 3 tes helper di atas.
- [ ] GREEN: `AntreanRingkas`, `ringkasAntrean`, `hapusSemuaAntrean`.
- [ ] Commit.

### Task 2: UI
**Files:** `MainActivity.kt`, `ScriptContractTest.kt`
- [ ] RED: kontrak `BELUM TERKIRIM`, `Hapus Antrean`, `ringkasAntrean(`.
- [ ] GREEN: kartu + daftar + tombol; `perbaruiIndikatorAntrean()` mengisi daftar.
- [ ] GREEN: `gradlew testDebugUnitTest assembleDebug`.
- [ ] Commit.

### Task 3: Rilis
- Self-review, bump versi, push, GitHub Release + APK.
