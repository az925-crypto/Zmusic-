# Ztube

Aplikasi Android **nonton video** (streaming dari YouTube via NewPipeExtractor) —
saudara dari Zmusic, tapi dengan **video aktif**.

> ⚠️ Streaming YouTube via NewPipeExtractor melanggar ToS YouTube, tidak bisa
> masuk Play Store, dan tunduk lisensi GPL-3.0 (karena NewPipeExtractor GPL).
> Proyek edukasi / penggunaan pribadi.

## Status: SCAFFOLD (kerangka awal)

Yang sudah jalan:
- 🔎 **Search video** (NewPipe `VIDEOS`) → daftar hasil dengan thumbnail + durasi.
- ▶️ **Player video** (ExoPlayer + `PlayerView`) — muxed stream (video+audio), kontrol bawaan.
- 🧱 Arsitektur: Kotlin + Compose + Hilt + Media3, di-reuse dari fondasi Zmusic.
- 🤖 CI GitHub Actions → build `ztube-debug-apk` tiap push.

## Yang BELUM (langkah berikutnya)
- **Kualitas tinggi (720p/1080p):** sekarang pakai muxed (umumnya maks 360p/720p).
  Untuk HD: pakai `StreamInfo.dashMpdUrl` + `media3-exoplayer-dash`, atau gabung
  `videoOnlyStreams` + `audioStreams` via `MergingMediaSource`. Lihat TODO di
  `data/VideoRepository.kt`.
- Pilih resolusi manual, full-screen + rotasi, gesture seek/volume/brightness, PiP.
- Feed/trending halaman depan, channel, video terkait, riwayat, komentar.
- poToken (kalau YouTube memperketat integrity check — sama seperti saga Zmusic).

## Struktur
```
ZtubeApp.kt              → Application; init NewPipe + Coil
di/AppModule.kt          → OkHttp singleton (Hilt)
data/
  NewPipeDownloader.kt   → downloader OkHttp untuk NewPipe
  VideoRepository.kt     → JANTUNG: search() & getStream() (ekstraksi video)
model/Video.kt           → Video + StreamResult
ui/
  MainActivity.kt        → host Compose + NavHost (search → player)
  search/                → SearchScreen + SearchViewModel
  player/                → PlayerScreen (PlayerView) + PlayerViewModel (ExoPlayer)
  components/VideoItem.kt → baris hasil pencarian
  theme/Theme.kt         → tema gelap (aksen merah)
```

## Build
- Package: `com.zaaam.Ztube` · minSdk 26 · targetSdk 35 · versionName 1.0.0
- `./gradlew assembleDebug` (atau ambil artifact dari tab Actions).
- Catatan: `gradle.properties` punya override aapt2 khusus Termux — CI menghapusnya
  otomatis; di PC hapus baris `android.aapt2FromMavenOverride`.
