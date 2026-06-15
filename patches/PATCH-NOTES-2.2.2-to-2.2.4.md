# Patch Notes — Zmusic 2.2.2 → 2.2.4

Mencakup dua rilis: 2.2.3 (Firebase Analytics) + 2.2.4 (animasi UI & fix versi).

## 2.2.3 — Firebase Analytics (lihat jumlah pengguna aktif)
- **libs.versions.toml** — Firebase BoM + firebase-analytics + plugin google-services.
- **build.gradle.kts** (root) — deklarasi plugin google-services (apply false).
- **app/build.gradle.kts** — apply plugin KONDISIONAL (hanya kalau google-services.json ada).
- **analytics/AnalyticsManager.kt** (BARU) — pembungkus crash-proof (guard FirebaseApp).
- **SettingsRepository.kt** — preferensi analyticsEnabled (default ON / opt-out).
- **ZmusicApp.kt** — terapkan preferensi saat startup.
- **SettingsViewModel.kt** & **SettingsScreen.kt** — toggle "Kirim statistik anonim" (Privasi).
- **app/google-services.json** — config Firebase (project ***REMOVED***).

## 2.2.4 — Animasi UI & fix versi
- **MainActivity.kt** — transisi NavHost (fade+zoom) + ikon navbar pop springy.
- **SearchScreen.kt** — Crossfade antar state + animateItem() pada hasil.
- **SongItem.kt** — umpan-balik tekan (scale + spring), ripple tetap.
- **AboutScreen.kt** & **SettingsScreen.kt** — versi dari BuildConfig.VERSION_NAME.
- **app/build.gradle.kts** — buildConfig=true; versi 2.2.4 (224).

## Cara apply
- Zip: extract `zmusic-patch-2.2.2-to-2.2.4.zip` di root project (timpa 13 file).
- Atau git: `git apply zmusic-2.2.2-to-2.2.4.patch`.
- CATATAN: google-services.json sudah disertakan; tanpa itu Analytics inert (build tetap jalan).
