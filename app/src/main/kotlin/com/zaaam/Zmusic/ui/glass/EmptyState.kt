package com.zaaam.Zmusic.ui.glass

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * EmptyState — keadaan kosong sesuai spec:
 * icon outline 48dp warna sekunder TANPA background circle solid,
 * judul 17sp/600, deskripsi 14sp sekunder, center, max-width 280dp.
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = GlassInkDim,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(GlassS16))
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = GlassInk,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(GlassS8))
        Text(
            text = message,
            fontSize = GlassType.subtitleSize,
            color = GlassInkDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp)
        )
        if (action != null) {
            Spacer(Modifier.height(GlassS16))
            action()
        }
    }
}
