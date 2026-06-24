package com.zaaam.Ztube.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zaaam.Ztube.R

// Sora = display/body. Space Grotesk = utility (angka, durasi, eyebrow, nav).
val SoraFamily = FontFamily(
    Font(R.font.sora_regular, FontWeight.Normal),
    Font(R.font.sora_medium, FontWeight.Medium),
    Font(R.font.sora_semibold, FontWeight.SemiBold),
    Font(R.font.sora_bold, FontWeight.Bold)
)

val GroteskFamily = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold)
)

val ZtubeTypography = Typography(
    headlineLarge  = TextStyle(fontFamily = SoraFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.3).sp),
    headlineSmall  = TextStyle(fontFamily = SoraFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleLarge     = TextStyle(fontFamily = SoraFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = (-0.3).sp),
    titleMedium    = TextStyle(fontFamily = SoraFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall     = TextStyle(fontFamily = SoraFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodyLarge      = TextStyle(fontFamily = SoraFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium     = TextStyle(fontFamily = SoraFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 18.sp),
    bodySmall      = TextStyle(fontFamily = SoraFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge     = TextStyle(fontFamily = GroteskFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp),
    labelMedium    = TextStyle(fontFamily = GroteskFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.3.sp),
    labelSmall     = TextStyle(fontFamily = GroteskFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 1.5.sp)
)
