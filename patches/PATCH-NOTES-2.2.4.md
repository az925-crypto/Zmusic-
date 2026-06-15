# Patch Notes — Zmusic 2.2.3 → 2.2.4

## ✨ Animasi UI (biar nggak kaku)
- **MainActivity.kt** — `NavHost` dapat transisi fade + zoom halus (enter/exit/pop);
  ikon navbar "pop" springy saat tab dipilih.
- **SearchScreen.kt** — Crossfade antar state (loading→hasil/empty/error);
  hasil pencarian pakai `Modifier.animateItem()`.
- **SongItem.kt** — umpan-balik tekan (baris mengecil halus + spring), ripple tetap.

## 🔧 Fix versi mismatch
- **build.gradle.kts** — `buildFeatures.buildConfig = true`; versi naik ke 2.2.4 (224).
- **AboutScreen.kt** & **SettingsScreen.kt** — versi diambil dari
  `BuildConfig.VERSION_NAME` (tadinya hardcode 2.1.0 & 2.0.0 yang meleset).

## Cara apply
- Zip `zmusic-patch-2.2.3-to-2.2.4.zip`: extract di root project (timpa 6 file).
- Atau `zmusic-2.2.3-to-2.2.4.patch`: `git apply zmusic-2.2.3-to-2.2.4.patch`.
