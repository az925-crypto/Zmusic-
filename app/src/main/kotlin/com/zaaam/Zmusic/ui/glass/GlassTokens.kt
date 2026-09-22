package com.zaaam.Zmusic.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit

/**
 * ── LIQUID GLASS DESIGN TOKENS ────────────────────────────────────────────
 * Satu-satunya sumber kebenaran untuk resep kaca + tipografi + radius + spacing.
 * Dipakai di SEMUA layar (Now Playing, Home, Search, Koleksi, Statistik).
 * Jangan definisikan ulang nilai glass/ink-dim/radius di file layar.
 */

// ── Warna ─────────────────────────────────────────────────────────────────
val GlassInk = Color(0xFFFFF8F2) // putih hangat teks utama
val GlassInkDim = Color.White.copy(alpha = 0.62f) // teks sekunder — KONSISTEN 62%
val GlassBase = Color(0xFF0A090C) // lapisan paling belakang tiap layar

// ── Resep glass TUNGGAL (jangan variasikan blur/opacity/border per layar) ──
val GlassBg = Color.White.copy(alpha = 0.14f) // putih 12-16% → ambil tengah 14%
val GlassBorder = Color.White.copy(alpha = 0.21f) // border 1dp putih 20-22%
val GlassBlurRadius: Dp = 24.dp
val GlassBorderWidth: Dp = 1.dp

// ── Radius (skala tetap) ──────────────────────────────────────────────────
val GlassRadiusPill = 999.dp // nav, search bar, chip, tombol
val GlassRadiusLg = 22.dp // platter kontrol, empty state, art besar (20-24)
val GlassRadiusMd = 13.dp // art kecil di list, ring wrapper (12-14)

// ── Spacing (kelipatan 4/8/12/16/24) ──────────────────────────────────────
val GlassS4 = 4.dp
val GlassS8 = 8.dp
val GlassS12 = 12.dp
val GlassS16 = 16.dp
val GlassS24 = 24.dp

// ── Tipografi (1 skala, jangan bikin baru per halaman) ────────────────────
data class GlassTypeScale(
    val headlineSize: TextUnit = 28.sp, // judul besar / Now Playing: 26-30
    val cardSize: TextUnit = 14.sp, // judul kartu/list: 14-15
    val bodySize: TextUnit = 12.sp, // body/sekunder: 12-13
    val statSize: TextUnit = 42.sp // angka statistik: 40-44
)

val GlassType = GlassTypeScale()

// ── Ambient default (netral, dipakai Search/Koleksi saat belum ada konteks) ─
val GlassAmbientNeutral = Color(0xFFB66BFF)
