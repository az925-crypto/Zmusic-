package com.zaaam.Zmusic.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ── LIQUID GLASS DESIGN TOKENS (Apple Music iOS 26) ───────────────────────
 * Satu-satunya sumber kebenaran resep kaca + warna + radius + spacing + tipe.
 * Dipakai di SEMUA layar. Jangan definisikan ulang nilai ini di file layar.
 *
 * Infrastruktur: Haze 1.0.2 (API haze/hazeChild — stabil, terbukti hijau
 * debug+release di compileSdk 35). Modul haze-glass experimental TIDAK dipakai;
 * `GlassPanel` adalah padanannya yang stabil (hazeChild + tint setara thin).
 * Squircle TIDAK dipakai — RoundedCornerShape di bawah adalah baseline aman
 * (brief melarang nulis graphics-shapes/squircle dari ingatan).
 *
 * Fallback API<31: blur GPU (RenderEffect) cuma penuh di Android 12+; di bawah
 * itu Haze 1.0.2 otomatis fallback ke scrim solid (tidak crash). GlassBg yang
 * pekat-cukup (7%) + border menjaga desain tetap enak di fallback state.
 */

// ── Warna dasar (HAPUS hardcode ungu/pink lama) ────────────────────────────
val GlassBase = Color(0xFF0A0A0C) // background
val GlassInk = Color(0xFFF5F5F7) // teks primer
val GlassInkDim = Color(0xFFA0A0A8) // teks sekunder (eksplisit, jangan opacity acak)
val GlassAccentFallback = Color(0xFFFF375F) // fallback ekstraksi Palette gagal / belum ada lagu

// ── Resep glass TUNGGAL (jangan variasikan per layar) ─────────────────────
val GlassBg = Color.White.copy(alpha = 0.07f) // fill 6-8% → tengah 7%
val GlassBorder = Color.White.copy(alpha = 0.12f) // border putih 12%
val GlassBorderWidth: Dp = 0.5.dp
val GlassBlurRadius: Dp = 24.dp

// Shadow HANYA kalau perlu (tanpa hard drop shadow):
val GlassShadowAlpha = 0.15f
val GlassShadowBlur: Dp = 20.dp
val GlassShadowOffsetY: Dp = 4.dp

// ── Radius (skala tetap) ──────────────────────────────────────────────────
val GlassRadiusPill = 999.dp // nav, tombol
val GlassRadiusSmall = 12.dp // chip, tombol kecil
val GlassRadiusMedium = 16.dp // list item, search bar
val GlassRadiusLarge = 24.dp // browse tile, mood card, bottom sheet, platter
val GlassRadiusXL = 28.dp // album art player

// Kompat: nama lama → nilai baru (jangan pakai untuk kode baru)
val GlassRadiusLg = GlassRadiusLarge
val GlassRadiusMd = GlassRadiusMedium

// ── Spacing (skala tetap) ─────────────────────────────────────────────────
val GlassS4 = 4.dp
val GlassS8 = 8.dp
val GlassS12 = 12.dp
val GlassS16 = 16.dp
val GlassS20 = 20.dp
val GlassMarginH = 20.dp // margin horizontal SEMUA screen — seragam, tanpa kecuali
val GlassS24 = 24.dp
val GlassS32 = 32.dp
val GlassS40 = 40.dp

// ── Tipografi (1 skala; family tetap Sora display + Grotesk utility) ──────
data class GlassTypeScale(
    val greetingSize: TextUnit = 32.sp, // "Mau dengerin apa?" 32sp/700/-0.5
    val headlineSize: TextUnit = 28.sp, // judul display (Now Playing) — dalam rentang headline
    val sectionSize: TextUnit = 20.sp, // section header 20sp/600
    val subtitleSize: TextUnit = 14.sp, // section subtitle 14sp/400 sekunder
    val listSize: TextUnit = 16.sp, // list title 16sp/500
    val captionSize: TextUnit = 13.sp, // durasi/meta 13sp/400 sekunder
    val cardSize: TextUnit = 14.sp, // judul kartu kecil
    val bodySize: TextUnit = 12.sp, // body ringkas
    val statSize: TextUnit = 42.sp // angka statistik besar
)

val GlassType = GlassTypeScale()
val GlassGreetingSpacing = (-0.5).sp

// ── Ambient default (netral, dipakai saat belum ada konteks) ──────────────
val GlassAmbientNeutral = Color(0xFF8E8E93)

// ── Ikon: outline/thin-line konsisten; transport media (play/pause/skip)
// tetap filled standar — jangan campur keduanya dalam satu baris aksi.
