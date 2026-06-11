# Patch Zmusic — Batch 1+2+3 (perbaikan hasil analisa)

Extract zip ini di **root project** (timpa). Lalu cek file beneran ke-replace
(lihat CLAUDE.md §9). File yang diubah/ditambah:

## Batch 1 — Kritis
| File | Perubahan |
|---|---|
| `app/build.gradle.kts` | **versionCode 1 → 221** (wajib naik tiap rilis) + migrasi dependensi ke `libs.*` |
| `app/src/main/kotlin/.../widget/ZmusicWidgetProvider.kt` | **Fix bocor DB**: Hilt EntryPoint → pakai `PlaylistDao` singleton, tidak bikin `AppDatabase` baru lagi |
| `app/src/main/kotlin/.../service/MusicService.kt` | Log.e di catch `ACTION_PLAY_PLAYLIST` (widget tap gagal kini kelihatan di logcat) |
| `app/src/main/kotlin/.../service/FloatingPlayerService.kt` | Log.e di 2 titik `addView` gagal (izin overlay) + TAG baru `ZmusicFloating` |
| `app/src/main/kotlin/.../util/EqualizerManager.kt` | Log.w di 6 catch bisu + TAG baru `ZmusicEq` |

## Batch 2 — Kebersihan build
| File | Perubahan |
|---|---|
| `gradle/libs.versions.toml` | Jadi sumber kebenaran tunggal. Versi DISAMAKAN dengan yang terbukti nge-build (BUKAN upgrade): BOM 2024.09.03, Coil 2.6.0, lifecycle 2.7.0, navigation 2.7.7, activity 1.9.0. Tambah entri: desugar, coroutines, lifecycle-compose x2. Artifact disamakan: `hilt-compiler`, `palette` |
| `gradle.properties` | `enableJetifier=false` (build lebih cepat) + `kotlin.compiler.execution.strategy=in-process` |
| `CLAUDE.md` | Tabel hutang teknis & workflow build di-update sesuai kondisi baru |

## Batch 3 — Kualitas UI (zero perubahan visual kecuali 2 empty state baru)
| File | Perubahan |
|---|---|
| `app/src/main/kotlin/.../ui/theme/MoodColors.kt` | **BARU** — peta warna mood terpusat |
| `app/src/main/kotlin/.../ui/mood/MoodScreen.kt` | `moodColors` → refer ke `MoodGradientColors` |
| `app/src/main/kotlin/.../ui/stats/StatsScreen.kt` | `moodStatsColors` → refer ke `MoodGradientColors` + **empty state** "Belum ada statistik" saat `totalPlays == 0` |
| `app/src/main/kotlin/.../ui/trending/TrendingScreen.kt` | **Empty state** "Trending lagi kosong" + tombol Muat Ulang (cabang baru di `when`) |
| `app/src/main/kotlin/.../ui/search/SearchScreen.kt` | Token warna lokal → alias ke token `ZmusicTheme` (nilai sama persis) |
| `app/src/main/kotlin/.../ui/library/LibraryScreen.kt` | idem |
| `app/src/main/kotlin/.../ui/settings/SettingsScreen.kt` | idem (CardBorder 0.09 tetap lokal) |

## Yang TIDAK diubah (sengaja)
- Token biru lama di Artist/Equalizer/Home gradient — itu sisa tema lama yang belum
  di-redesign; menyamakannya = perubahan visual, masuk "sisa redesign opsional" CLAUDE.md §8.
- PlayerScreen/HomeScreen tidak dipecah (opsional, risiko tinggi tanpa build lokal).

## Checklist verifikasi setelah build
1. App launch normal, **musik masih bunyi** (wajib per CLAUDE.md §7).
2. Widget: tap playlist → musik jalan; cek logcat `ZmusicService` kalau tidak.
3. Layar Statistik saat history kosong → tampil "Belum ada statistik".
4. Layar Search/Library/Settings → tampilan TIDAK berubah sama sekali.
5. Equalizer masih berfungsi (preset + slider).
6. Kalau build gagal dengan error `android.support.*` → set `android.enableJetifier=true` lagi.
7. Kalau build gagal di konfigurasi Gradle (accessor `libs.*` tidak ditemukan) → laporkan
   baris errornya; itu typo katalog, perbaikannya satu baris.
