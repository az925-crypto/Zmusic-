# UI-INVENTORY — Zmusic (catatan sebelum rombak besar)

> Tujuan: daftar SEMUA bagian UI supaya perubahan besar tidak ada yang ketinggalan.
> Centang `[x]` tiap item yang sudah disentuh redesign. Acuan awal: Liquid Glass (lihat `liquid-glass-preview.html`).
> Update file ini tiap kali ada layar/komponen baru atau yang dihapus.

Legenda status glass: ✅ = sudah GlassPanel/AmbientBackground/ListRow · ⬜ = masih resep lama · 💀 = kode mati.

## 1. Scaffold-level (`ui/MainActivity.kt`) — 1x pasang, tampil di semua tab

- [x] `GlassTabBar` (glass, `ui/glass/GlassTabBar.kt`) — pil 64dp 5 tab: Home/Cari/Koleksi/Statistik/Mood, margin 16, accent dinamis dari lagu jalan
- [x] `GlassMiniPlayerBar` (glass, `ui/glass/GlassMiniPlayer.kt`) — persist semua layar KECUALI Now Playing
- [ ] Dialog "Tambah ke Playlist" + "Belum Ada Playlist" (AlertDialog di `ZmusicApp()`)
- [ ] Transisi antar layar (fade+scale di `NavHost`)

## 2. Layar aktif (16 route)

| # | Route | File | Section dalam | Status |
|---|-------|------|---------------|--------|
| 1 | `home` | `ui/home/HomeScreen.kt` + `HomeSections.kt` | Greeting 32/700, hero `GlassSurface`+accent, margin 20, top bar outline, Quick Access, Featured, Artis, Trending, Lanjutkan, Pilihan Cepat, Jelajahi + list | ✅ tahap 3 |
| 2 | `search` | `ui/search/SearchScreen.kt` | Header transparan 20/600, searchbar `GlassSurface` Medium, grid `BrowseTile` tanpa blob, hasil `ListRow` | ✅ tahap 4 |
| 3 | `library` | `ui/library/LibraryScreen.kt` (751) | Header+subtitle, segmented Playlist/Tersimpan/Smart, `PlaylistTab` (empty+list), `DownloadedTab`, `SmartPlaylistEntryTab`, FAB buat+Import/Export, dialog buat/export-picker | ✅ |
| 4 | `stats` | `ui/stats/StatsScreen.kt` (703) | Summary cards, `StreakCard`, `MoodDetectorSection`+`RecentMoodCard`, Top Songs, Top Artists, `MilestonesSection` | ✅ |
| 5 | `mood` | `ui/mood/MoodScreen.kt` (255) | Grid `MoodCard`, header hasil, list lagu | ⬜ |
| 6 | `player` | `ui/player/PlayerScreen.kt` (815) | Platter, artwork, judul/artis, visualizer, slider, kontrol, skip 10s, `LyricsSection`, `FullLyricsOverlay`, sheet sleep/queue/speed, overflow menu | ✅ |
| 7 | `playlist/{id}` | `ui/library/PlaylistDetailScreen.kt` (307) | Header playlist, `PlaylistSongRow`, menu hapus | ⬜ |
| 8 | `about` | `ui/about/AboutScreen.kt` (226) | `SectionCard`, info versi, link | ⬜ |
| 9 | `dev` | `ui/about/DevScreen.kt` (269) | Donasi `LinkCard`, peringatan, footer | ⬜ |
| 10 | `settings` | `ui/settings/SettingsScreen.kt` (179) | `SettingsSectionHeader`, `SettingsToggleItem`, `SettingsClickItem` | ⬜ |
| 11 | `trending` | `ui/trending/TrendingScreen.kt` (261) | Info card, `TrendingSongItem` | ⬜ |
| 12 | `recently_played` | `ui/recent/RecentlyPlayedScreen.kt` (318) | Summary card, `RecentSongItem`, dialog hapus | ⬜ |
| 13 | `explore` | `ui/explore/ExploreScreen.kt` (270) | `GenreSectionRow`, `GenreSongCard` | ⬜ |
| 14 | `equalizer` | `ui/equalizer/EqualizerScreen.kt` (214) | `EqBandSlider`, preset | ⬜ |
| 15 | `artist/{name}` | `ui/artist/ArtistScreen.kt` (213) | Header artis, `ArtistSongRow` | ⬜ |
| 16 | `smart_playlist` | `ui/smartplaylist/SmartPlaylistScreen.kt` (359) | `SmartPlaylistCard` (expand), list lagu | ⬜ |

## 3. Layar mati (ada file, TIDAK ada route) — putuskan: sambungkan atau hapus

- [ ] 💀 `ui/wrapped/WrappedScreen.kt` (515) + `WrappedViewModel.kt` — `WrappedContent`, `StatPill`, `SectionHeader`, `TopSongRow`, `TopArtistRow`, `MoodBar`. Tidak direferensikan route manapun.

## 4. Komponen reusable (pakai ulang, JANGAN bikin tandingan per layar)

`ui/glass/` (resep tunggal — Liquid Glass):
- [x] `GlassTokens.kt` · [x] `GlassPanel.kt` · [x] `GlassSurface.kt` · [x] `AmbientBackground.kt` · [x] `GlassTabBar.kt` · [x] `GlassMiniPlayer.kt` · [x] `ListRow.kt` · [x] `ProgressRing.kt` · [x] `BrowseTile.kt` · [x] `MoodCard.kt` · [x] `EmptyState.kt` · [x] `AccentExtract.kt`

`ui/components/` (lama — unifikasi bertahap ke glass, lihat hutang #13 di `CLAUDE.md`):
- [ ] `AlbumArt.kt` (dipakai ListRow + miniplayer + semua row) — PERTAHANKAN, dipakai glass
- [ ] `SongItem.kt` — ganti pemakaian ke `ListRow` per layar
- [ ] `GlassCard.kt` — ganti ke `GlassPanel` (sisa: Trending, Wrapped, Riwayat, Lirik, SmartPlaylist, FAB Library)
- [ ] `GradientPlayButton.kt` (dipakai platter Player) — PERTAHANKAN
- [ ] `EqualizerBars.kt` (indikator lagu jalan) — PERTAHANKAN
- [ ] `StateDisplay.kt` (empty/error) — PERTAHANKAN

## 5. Sheet & dialog per layar (jangan lupa — bagian UI juga)

- [ ] Player: `SleepTimerSheetContent`, `QueueSheetContent` (`PlayerSheets.kt`), speed/pitch sheet, overflow `DropdownMenu`, `FullLyricsOverlay`
- [ ] MainActivity: dialog tambah-ke-playlist (lihat §1)
- [ ] Library: dialog buat playlist, export-picker, dropdown Import/Export + titik-tiga per playlist
- [ ] PlaylistDetail: dialog/menu hapus lagu
- [ ] SongItem: `DropdownMenu` per baris · Riwayat: dialog hapus · Settings: dialog konfirmasi (cek file)

## 6. UI non-Compose (di luar redesign Compose — catat supaya tidak dikira ketinggalan)

- [ ] Widget: `res/layout/widget_zmusic.xml` + `ZmusicWidgetProvider.kt` (RemoteViews, BUKAN Compose)
- [ ] Bubble player: `res/layout/layout_floating_bubble.xml` + `layout_floating_player.xml` + `FloatingPlayerService.kt` (View XML)
- [ ] Notifikasi media: `MusicService.kt` (MediaSession, BUKAN Compose)
- [ ] Share card bitmap: `util/NowPlayingCardGenerator.kt` (Canvas, teks "Zmusic" tanpa simbol)

## 7. Token & tema (`ui/theme/`)

- [x] `ui/glass/GlassTokens.kt` (ink/ink-dim 62%/base/ambient, glass 14%+blur24+border21%, radius, spacing, type)
- [ ] `ZmusicTheme.kt` (Bg0-3, Text*, Accent*, PageBgPlum) · `Type.kt` (Sora/Grotesk) · `Accent.kt` (Palette dinamis) · `MoodColors.kt`
- [ ] Aturan ikon: NOL emoji di UI, semua Material Icons (detail di `CLAUDE.md` §6)

## 8. Cara pakai file ini saat rombak

1. Pilih layar dari tabel §2 → kerjakan section-nya satu per satu → centang.
2. Tiap ganti `SongItem`/`GlassCard` → coret dari §4 + catat di tabel layar.
3. Layar mati (§3): sebelum rombak, putuskan dulu dengan user (sambung/hapus).
4. Sheet/dialog (§5) ikut diganti segaya layar induknya, JANGAN dibiarkan gaya lama.
5. Non-Compose (§6) eksplisit DI LUAR scope kecuali user minta.
