# Zmusic

Aplikasi pemutar musik Android — Kotlin + Jetpack Compose, streaming via
NewPipeExtractor. Repo privat: kode sumber lengkap (sudah termasuk patch
Batch 1–5) + dokumentasi.

## Build otomatis (GitHub Actions)

Workflow **Build APK Zmusic** (`.github/workflows/build-apk.yml`) jalan tiap
push ke `main`/`claude/**`:

1. Buka tab **Actions** → pilih run terbaru.
2. Tunggu hijau (±10–20 menit), lalu unduh dari bagian **Artifacts**:
   - `zmusic-debug-apk` — langsung bisa di-install untuk dites.

Rilis `2.2.8` (R8/minify + StringFog) dibuat lewat workflow terpisah
**Build Release APK** (`.github/workflows/release-apk.yml`):

1. Tab **Actions** → **Build Release APK** → **Run workflow**, isi tag
   (misal `v2.2.8`) — atau push tag `v*`.
2. Unduh artifact `zmusic-release-apk-<tag>` (±30 hari): APK
   **trial-signed** (sudah bisa sideload langsung) + `mapping.txt`.
   Ini kunci uji-coba, bukan kunci rilis resmi.

> Build dari HP (AndroidIDE/Termux) tetap jalan — override Termux di
> `gradle.properties` (`aapt2FromMavenOverride`, `org.gradle.java.home`)
> dipertahankan dan hanya di-strip saat build CI.

## Isi repo

- `app/`, `gradle/`, `build.gradle.kts`, dst. — project Android lengkap
- [`CLAUDE.md`](CLAUDE.md) — panduan codebase (untuk AI assistant & dokumentasi)
- [`ANALISA-ZMUSIC.md`](ANALISA-ZMUSIC.md) — laporan review menyeluruh v2.2.1
- [`patches/`](patches/) — arsip patch zip Batch 1–5 + catatannya
