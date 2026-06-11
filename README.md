# Zmusic

Aplikasi pemutar musik Android — Kotlin + Jetpack Compose, streaming via
NewPipeExtractor. Repo privat: kode sumber lengkap (sudah termasuk patch
Batch 1–5) + dokumentasi.

## Build otomatis (GitHub Actions)

Setiap push ke `main`/`claude/**` memicu workflow **Build APK Zmusic**
(`.github/workflows/build-apk.yml`):

1. Buka tab **Actions** → pilih run terbaru.
2. Tunggu hijau (±10–20 menit), lalu unduh dari bagian **Artifacts**:
   - `zmusic-debug-apk` — langsung bisa di-install untuk dites.
   - `zmusic-release-unsigned-apk` — hasil R8/minify (belum ditandatangani,
     perlu signing dulu kalau mau di-install).

> Build dari HP (AndroidIDE/Termux) tetap jalan — override aapt2 di
> `gradle.properties` dipertahankan dan hanya di-strip saat build CI.

## Isi repo

- `app/`, `gradle/`, `build.gradle.kts`, dst. — project Android lengkap
- [`CLAUDE.md`](CLAUDE.md) — panduan codebase (untuk AI assistant & dokumentasi)
- [`ANALISA-ZMUSIC.md`](ANALISA-ZMUSIC.md) — laporan review menyeluruh v2.2.1
- [`patches/`](patches/) — arsip patch zip Batch 1–5 + catatannya
