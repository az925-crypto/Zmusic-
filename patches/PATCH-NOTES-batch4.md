# Patch Zmusic — Batch 4 ("sisa aman")

Extract di **root project** (timpa), idealnya SETELAH batch 1-3 ter-apply
(tidak ada file yang tumpang tindih dengan batch 1-3, jadi urutan tidak fatal).
Zero perubahan visual; satu perubahan perilaku yang disengaja (lihat searchByArtist).

## Isi (12 file)

### Sapu logging — `catch (_: Exception)` turun dari 47 → 11
Semua fallback dipertahankan persis; hanya ditambah `Log.w/e` + rethrow
`CancellationException` di catch yang membungkus suspend call (ikuti pola
yang sudah ada di `MusicRepository.search()`).

| File | Titik |
|---|---|
| `data/LyricsRepository.kt` | 4 (lirik, translasi, 2 fallback) — TAG `ZmusicLyrics` |
| `util/DailyMixGenerator.kt` | 4 (familiar/mood/discovery/total) — TAG `ZmusicDailyMix` |
| `data/MilestoneRepository.kt` | 3 (parse tanggal streak) — TAG `ZmusicMilestone` |
| `ui/player/PlayerViewModel.kt` | 4 (MediaController connect/release, EQ sistem) — TAG `ZmusicPlayerVM` |
| `util/AudioVisualizerView.kt` | 1 (init Visualizer → fake bars) — TAG `ZmusicVisualizer` |
| `data/local/MusicRepository.kt` | 4 (discovery/genre/mood/artist-fallback) |
| `ui/home/HomeViewModel.kt` | 1 (loadMore) |
| `ui/explore/ExploreViewModel.kt` | 2 (load/reload genre) |
| `ui/wrapped/WrappedViewModel.kt` | 1 (agregasi) |
| `ui/about/DevScreen.kt` | 1 (openUrl) |
| `ui/player/PlayerScreen.kt` | 1 (ekstraksi warna Palette) |

11 catch bisu yang TERSISA itu disengaja: jalur cleanup `removeView` di
FloatingPlayerService, paginasi parsial di `search()`, prefetch gapless di
MusicService (error sumbernya sudah di-log `getStreamUrl`), dan URLDecoder
MainActivity. Aman dibiarkan.

### `util/NowPlayingCardGenerator.kt`
- `shareNowPlayingCard()` di-guard `OutOfMemoryError` + `Exception` → log, batal share
  tanpa crash (bitmap 1080×1080 ≈ 4,5MB per panggilan).
- PNG share lama (>24 jam) di `cacheDir/shares` dibersihkan otomatis sebelum buat baru.
- ⚠️ **TEMUAN: object ini DEAD CODE** — tidak dipanggil dari layar mana pun
  (hanya disebut di komentar ZmusicApp). Keputusan di kamu: wire ke tombol share
  di PlayerScreen, atau hapus filenya.

### `data/local/MusicRepository.kt` — `searchByArtist` (PERUBAHAN PERILAKU, disengaja)
Catch terluar dihapus → error jaringan sekarang DILEMPAR ke pemanggil.
Kedua pemanggil sudah siap: `ArtistViewModel.loadArtist()` (state Error + retry) dan
`PlayerViewModel.playArtist()` (errorMessage). Hasil: internet mati → "Gagal memuat
lagu" (bukan "artis tidak ditemukan" yang menyesatkan).

## Koreksi temuan analisa sebelumnya (tidak perlu di-fix)
- `ZmusicPoTokenProvider`: SUDAH retry otomatis — `ensureReady()` dipanggil ulang
  tiap `getToken()`; klaim "tanpa recovery sampai restart" keliru.
- `JavaScriptUtil`: kedua catch-nya SUDAH punya `Log.e` sejak awal.

## Checklist verifikasi setelah build
1. Musik masih bunyi.
2. Layar Artist dengan internet MATI → "Gagal memuat lagu" + tombol retry.
3. Lirik + terjemahan masih jalan; kalau gagal sekarang kelihatan di logcat `ZmusicLyrics`.
4. Daily Mix & Explore masih terisi normal.
5. Tidak ada perubahan tampilan di layar mana pun.
