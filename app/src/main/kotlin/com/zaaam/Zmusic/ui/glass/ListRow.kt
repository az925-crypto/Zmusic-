package com.zaaam.Zmusic.ui.glass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.zaaam.Zmusic.ui.components.AlbumArt

/**
 * ListRow — SATU komponen list untuk semua section/layar.
 * Dipakai: trending, starter template, achievement, continue-listening,
 * featured horizontal, hasil search. Jangan bikin struktur row lain.
 *
 * Ikon aksi pakai Material Icons (bukan emoji).
 *
 * @param rank nomor urut opsional (trending)
 * @param trailing slot aksi kanan (durasi, ProgressRing, tombol play)
 */
@Composable
fun ListRow(
    title: String,
    subtitle: String,
    artUrl: String = "",
    modifier: Modifier = Modifier,
    rank: Int? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val clickableMod = if (onClick != null) {
        modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(),
            onClick = onClick
        )
    } else modifier
    Row(
        modifier = clickableMod
            .fillMaxWidth()
            .padding(start = GlassS16, end = GlassS4, top = GlassS8, bottom = GlassS8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rank != null) {
            Text(
                text = rank.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = GlassInkDim,
                modifier = Modifier.width(GlassS24)
            )
        }
        AlbumArt(thumbnailUrl = artUrl, size = GlassS16 * 2 + GlassS12, cornerRadius = GlassRadiusMd)
        Spacer(modifier = Modifier.width(GlassS12))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = GlassInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = GlassInkDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(GlassS4))
        if (trailing != null) {
            trailing()
            Spacer(modifier = Modifier.size(GlassS4))
        }
    }
}
