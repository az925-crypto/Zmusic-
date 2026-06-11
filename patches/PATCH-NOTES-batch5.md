# Patch Zmusic — Batch 5 (poles tema: biru lama → Dark Plum)

Extract di **root project** (timpa), setelah batch sebelumnya. INI PATCH VISUAL —
layar-layar di bawah akan berubah warna (tata letak & fungsi tidak berubah).

## Pemetaan warna
| Lama (biru/navy) | Baru (Dark Plum) |
|---|---|
| Aksen biru `#5EB7F6` | `AccentMagenta` `#FF4D8D` |
| Teks `#EBEFF5` / `#9EA7B8` | `TextPrimary` `#F3EEFB` / `TextMuted` `#9A90AD` |
| Kartu navy `#151929` | `Bg2` `#1E1828` |
| Gradient navy (variasi `#0B0E14…#12162E`) | `PageBgPlum` (token baru di ZmusicTheme.kt, senada SettingsScreen) |
| Streak chart biru (Stats) | pasangan violet `#B66BFF`/`#8E4DE8` |
| Player default bg navy | `Bg1` → `Bg0` |

## File (12)
1. `ui/theme/ZmusicTheme.kt` — token baru `PageBgPlum`
2. `ui/artist/ArtistScreen.kt` — gradient + 4 token → theme
3. `ui/equalizer/EqualizerScreen.kt` — idem
4. `ui/smartplaylist/SmartPlaylistScreen.kt` — idem
5. `ui/trending/TrendingScreen.kt` — gradient + tint icon + border info card
6. `ui/explore/ExploreScreen.kt` — gradient
7. `ui/recent/RecentlyPlayedScreen.kt` — gradient
8. `ui/home/HomeScreen.kt` — gradient + `CardSurface`→`Bg2` (Gold/Silver/Bronze ranking TETAP)
9. `ui/library/PlaylistDetailScreen.kt` — 2 warna teks inline yang lolos migrasi lama
10. `ui/stats/StatsScreen.kt` — warna streak <3 hari: biru → violet
11. `ui/player/PlayerScreen.kt` — HANYA 2 baris `DefaultBgStart/End` (navy → `Bg1`/`Bg0`)
12. `CLAUDE.md` — §8 sisa redesign ditandai selesai

Verifikasi otomatis yang sudah dilakukan: grep semua hex warna lama di `ui/` = 0 hasil;
keseimbangan `{}` `()` semua file OK.

## Checklist verifikasi setelah build
1. Musik masih bunyi.
2. Artist / Equalizer / Trending / Explore / Riwayat / Smart Playlist: background plum
   (ungu gelap, bukan biru navy), aksen magenta, teks senada layar Search/Library.
3. Home: kartu sedikit lebih ungu (sebelumnya navy), badge ranking emas/perak/perunggu tetap.
4. Player saat cover gagal di-load: background default ungu gelap wajar.
5. Search / Library / Settings / Mood TIDAK berubah.
