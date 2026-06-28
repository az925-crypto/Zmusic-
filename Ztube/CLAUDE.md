# CLAUDE.md — Ztube

Panduan untuk AI assistant (dan diri sendiri di masa depan) yang bekerja di codebase ini.
**Baca ini dulu sebelum menyentuh kode.** Ztube adalah saudara dari **Zmusic** (pemutar musik) —
keduanya streaming YouTube via NewPipeExtractor tanpa akun. Referensi NewPipe lengkap ada di
`NEWPIPE-EXTRACTOR.md` (root project, dipakai bareng Zmusic & Ztube).

---

## 1. Apa Ini

**Ztube** — aplikasi nonton video Android, klon YouTube ringan (streaming dari YouTube via
NewPipeExtractor, **murni scraping, TANPA akun/API resmi**). Ada feed Home, Cari, Player (kualitas/
audio track/fullscreen/PiP), Pustaka (Riwayat/Tersimpan/Disukai/Playlist), Langganan lokal, halaman
Channel, Komentar (baca), dan **Shorts/FYP**.

- Package: `com.zaaam.Ztube`
- versionName: `1.11.5` · versionCode: `1115` (konvensi X.Y.Z → XYZ, **WAJIB naik tiap rilis**)
- minSdk 26 · targetSdk 35 · compileSdk 35
- Dibangun solo, sering di-build dari HP. **Build lambat** → utamakan perubahan aman & terverifikasi.
- Verifikasi via CI GitHub Actions workflow **"Build APK Ztube"** (APK debug jadi artifact).

---

## 2. Stack

| Area | Teknologi |
|------|-----------|
| Bahasa | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material3 (compose-bom 2024.09.03) |
| Navigasi | navigation-compose 2.7.7 |
| DI | Hilt 2.51 |
| Player | Media3 / ExoPlayer 1.4.1 (exoplayer + ui + session) |
| Sumber video | NewPipeExtractor **v0.26.3** (YouTube) — lihat `NEWPIPE-EXTRACTOR.md` |
| DB lokal | Room 2.6.1 |
| HTTP | OkHttp 4.12.0 |
| Gambar | Coil 2.6.0 |
| Coroutines | kotlinx-coroutines 1.8.0 |
| AGP | 8.12.0 |

> Sumber kebenaran versi tunggal: `gradle/libs.versions.toml`. `app/build.gradle.kts` pakai `libs.*`.
> Jangan hardcode versi beda.

---

## 3. Peta Arah Cepat

```
ZtubeApp.kt              → Application; init NewPipe (Localization id/ID) + Coil singleton
service/PlaybackService → MediaSessionService (ExoPlayer singleton untuk background play)
data/
  VideoRepository.kt     → JANTUNG: search(), getTrending(), getStreams() (ekstraksi+kualitas),
                            getChannel/getChannelVideos/getChannelShorts, getComments,
                            getFyp/getShorts/getMoreFyp (mesin FYP — lihat §5)
  LibraryRepository.kt   → riwayat, simpan, suka, langganan, playlist (Room)
  AppPrefs.kt            → SharedPreferences: incognito, nama, autoplay, recently-shown FYP
  NowPlaying.kt          → state video yang sedang diputar
  NewPipeDownloader.kt   → Downloader OkHttp untuk NewPipe
  local/                 → Entities.kt, LibraryDao.kt, ZtubeDatabase.kt (Room, version 3)
model/Video.kt           → Video, VideoStreams, QualityOption, AudioTrackOption, Channel, Comment
di/AppModule.kt          → Hilt: OkHttp, Room DB (fallbackToDestructiveMigration!), DAO
ui/
  MainActivity.kt        → NavHost + bottom nav 5 item (Beranda/Shorts/[+]/Langganan/Koleksi)
  home, search, library (+PlaylistDetail), player, shorts, subscription, channel, profile
  components/            → VideoItem, MiniPlayer, ComingSoon
  theme/                 → Theme.kt, Type.kt
```

> **Jebakan paket:** `data/VideoRepository.kt` deklarasi `package com.zaaam.Ztube.data` (bukan
> `.data.local`). Disengaja — Kotlin tak paksa folder=package. Jangan "perbaiki".

---

## 4. ⚠️ PLAYBACK / STREAMING — BACA SEBELUM UTAK-ATIK

Ini bagian paling rapuh (sama seperti Zmusic). **Akar masalah:** YouTube memberlakukan **SABR** +
integrity check (poToken). Akibatnya sering **stream audio terpisah & resolusi tinggi hilang**,
cuma tersisa **MP4 360p muxed** (itag 18). Detail lengkap + sejarah versi: `NEWPIPE-EXTRACTOR.md`.

**Pola ekstraksi (`getStreams()` di VideoRepository):**
- `muxed` (videoStreams, video+audio jadi satu, ~360p) + `videoOnly` (HD tanpa audio) + `audioStreams`.
- **HANYA pakai stream progresif** (`it.content != null && it.isUrl`) — DASH/HLS = manifest, bukan URL,
  bikin `ProgressiveMediaSource` gagal.
- Audio track di-group per bahasa; **prioritaskan `audioTrackType == ORIGINAL`** biar HD nggak ketuker
  ke dubbing (pernah ada bug "audio bahasa Arab" karena ambil bitrate tertinggi yang ternyata dubbing).
- `qualities` = map height→opsi, muxed diprioritaskan, diurut tinggi→rendah. `needsAudio=true` untuk
  video-only (HD) yang perlu digabung audio.

**HD beneran = video-only + audio digabung pakai `MergingMediaSource`** (lihat
`PlayerViewModel.buildSource()` & `ShortsViewModel.buildSource()`). Yang kena SABR tetap mentok 360p —
itu **di luar kendali kita**, bukan bug app.

**Diagnostik sudah terpasang — JANGAN dihapus.** Log tag `ZtubeService` (ekstraksi) & `ZtubeShorts`
(shorts/playback). Cetak muxed/videoOnly/audioTracks count + `info.errors`.

```
adb logcat -d | grep -iE "ZtubeService|ZtubeShorts"
```

**Aturan emas:** JANGAN `catch (_: Exception)` yang menelan error diam-diam. Selalu `Log.e(TAG, .., e)`.
Teruskan `CancellationException` (`catch (e: CancellationException) { throw e }`).

---

## 5. FYP / Shorts — Mesin Rekomendasi (TANPA akun)

Tab **Shorts** = feed video pendek vertikal. Karena tanpa akun, **tak ada FYP algoritmik YouTube**.
Yang dipakai = **adaptasi funnel rekomendasi YouTube** (Covington dkk. 2016) ke scraping. Logika di
`VideoRepository.getFyp()`:

**Tahap 1 — Candidate Generation** (paralel via `coroutineScope`/`async`, semua sinyal PERSISTEN):
1. **Kolam related** (`relatedPool`, in-memory) — dipanen GRATIS tiap `getStreams()` jalan (player
   utama / shorts): related berdurasi short masuk kolam. Sinyal co-watch terkuat.
2. **`search("<channel baru ditonton> shorts")`** — channel diambil by **recency**
   (`dao.recentUploaders`, ORDER BY MAX(watchedAt)). Inilah yang bikin konten baru ditonton nyusul
   **tanpa perlu subscribe**.
3. **Shorts langganan** — `getChannelShorts(channelUrl)` pakai `ChannelTabs.SHORTS` (didukung YouTube
   di NewPipe 0.26.3). Andal (shorts asli).
4. **Eksplorasi** — trending + 1 query generik (`shortsQueries`).

**Tahap 2/3 — Rank + Diversify** (`assembleFeed()`):
- Buang `watched` + `seenThisSession` + `recentlyShownIds` (persisten di SharedPreferences,
  FIFO cap 150 — **kunci anti-"itu-itu lagi tiap relog"**).
- **Cap 3 per channel** → anti-monokultur ("MrBeast doang").
- **Epsilon-greedy ~30%** slot dari pool eksplorasi → anti-bubble, selalu segar.
- Tiap sumber di-`shuffle` (rotasi).
- Fallback: kalau hasil < 8 (semua sudah dilihat), longgarkan filter recently-shown.

**Detail penting:**
- **Shorts kini ≤ 180 detik** (sejak Okt 2024). Filter durasi pakai `isShort()` (1..180) —
  JANGAN balik ke 60/75 (nuke hasil). Item dari tab `/shorts` tak difilter durasi (sudah pasti shorts).
- `getMoreFyp()` = `getFyp()` (infinite scroll; sinyal & recently-shown dibaca ulang tiap halaman).
- `ShortsViewModel`: feed dibangun di `init`; `maybeRefresh(atTop)` rebuild saat tab kembali aktif
  **kalau ada tontonan baru** (`watchedCount` berubah) & user di atas. `recordWatch` di-skip saat
  **incognito**, dan dipanggil dari `ShortsScreen` hanya setelah short ditonton **≥3 detik** (dwell).

**Shorts UI (`ShortsScreen.kt`):** `VerticalPager`. **PlayerView di-host SEKALI** (single instance);
JANGAN taruh instance yang sama di dalam item pager — satu View tak boleh pindah parent antar page
→ `IllegalStateException` "already has a parent" → force close. Player satu ExoPlayer terpisah
(REPEAT_ONE) di `ShortsViewModel`.

---

## 6. Database (Room)

- `ZtubeDatabase` version **3**, entities: WatchHistory, SavedVideo, LikedVideo, Subscription,
  Playlist, PlaylistItem. Satu DAO: `LibraryDao`.
- **⚠️ Dibangun dengan `fallbackToDestructiveMigration()`** (`di/AppModule.kt`). Artinya: **kalau skema
  berubah (nambah/ubah entity/kolom) tanpa Migration, SEMUA data lokal user KEHAPUS saat update**
  (playlist/langganan/suka/riwayat hilang). 
- **Aturan:** hindari ubah skema. Kalau butuh nyimpen sesuatu yang baru, pertimbangkan
  **SharedPreferences** (`AppPrefs`) dulu (contoh: recently-shown FYP). Kalau memang harus nambah
  kolom, **tulis Migration(3→4) yang benar** (bukan andalkan destructive) biar data aman.

---

## 7. Konvensi

- **Bahasa UI: Indonesia** (kasual). Semua teks yang dilihat user pakai bahasa Indonesia.
- **Edit bertarget** lebih disukai daripada tulis ulang file besar. Verifikasi keseimbangan kurung
  `{}` `()` setelah edit terprogram (abaikan `(` di dalam regex triple-quote & komentar bernomor `1)`).
- **Hati-hati hapus import "tak terpakai":** `getValue`/`setValue` dipakai diam-diam oleh delegasi `by`
  (`collectAsState`). Jangan dibuang.
- **Naikkan `versionCode` tiap rilis** (X.Y.Z → XYZ). Tanpa ini user tak bisa update tanpa uninstall.
- Setelah refactor playback/Shorts, **konfirmasi masih bunyi & swipe lancar**.

---

## 8. Workflow Build & Verifikasi

- Push ke branch → CI **"Build APK Ztube"** (GitHub Actions) build APK debug.
- **Cek CI hijau sebelum anggap selesai.** Kalau merah, ambil log job (cari baris `e: ...kt:NN:` =
  error Kotlin; muncul SEBELUM stacktrace Gradle).
- Kotlin daemon low-RAM & desugaring sudah diatur (NewPipe pakai `java.time` → butuh core library
  desugaring di minSdk < 33). ProGuard rules untuk Rhino JS engine wajib di release.
- APK debug ada di **Artifacts** tiap run.

---

## 9. Known Issues / Hutang Teknis (per v1.11.5)

| # | Item | Status |
|---|------|--------|
| 1 | **Resolusi Shorts burik** | `ShortsViewModel.buildSource` pakai `firstOrNull { it.height in 1..1080 }`. Untuk video PORTRAIT (short), tinggi piksel besar (mis. 1920) → cap ≤1080 malah ngeskip kualitas terbaik & ambil yang lebih rendah. **Fix:** ambil tertinggi (`qualities.first()`) + merge audio. (Yang kena SABR tetap 360p.) |
| 2 | **Belum ada tombol Like di Shorts** | `ShortsScreen` cuma teks uploader/judul. Fitur suka lokal ada di `LibraryRepository` (like/unlike/isLiked) — tinggal pasang overlay aksi ala TikTok di kanan. |
| 3 | FYP "bahasa asing / video lama" | Localization sudah `id/ID`. Konten related ngikut apa yang ditonton (nonton channel Inggris → related Inggris). Kontrol terbatas tanpa akun. |
| 4 | Kolam related in-memory (hilang saat proses mati) | Sengaja in-memory biar tak ubah skema DB. Sinyal lintas-relog mengandalkan riwayat (persisten) + recently-shown (SharedPreferences). |
| 5 | `recordWatch` dari Shorts ngisi Riwayat | Short yang ditonton ≥3 dtk masuk Riwayat (bahan FYP) → ikut ngewarnai Home & tab Riwayat. Diterima sebagai tradeoff. |
| 6 | SABR → sebagian video 360p muxed | Diterima (di luar kendali). Pantau; upgrade NewPipe kalau ada versi yang mengembalikan HD/audio. |

---

## 10. Batasan (mustahil tanpa akun YouTube)

Login Google, like/subscribe yang sync ke akun, posting komentar, "Video Anda"/upload, riwayat &
rekomendasi akun YouTube. Semua fitur sosial = **versi LOKAL** (langganan lokal, suka lokal, komentar
baca-saja). Posisi legal: scraping web interface YouTube = area abu-abu ToS; untuk tools pribadi.

---

*Acuan NewPipe: `NEWPIPE-EXTRACTOR.md` (v0.26.3). Saat YouTube berubah, cek apakah pola fallback &
ekstraksi masih relevan, dan cek logcat (`ZtubeService`/`ZtubeShorts`) dulu sebelum nebak.*
