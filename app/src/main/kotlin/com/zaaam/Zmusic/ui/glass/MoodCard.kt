package com.zaaam.Zmusic.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage

/**
 * MoodCard — treatment sama seperti [BrowseTile].
 * Kalau ada foto ([artworkUrl]): full-bleed + gradient keterbacaan.
 * Kalau belum ada foto: warna solid [baseColor] yang saturasinya
 * diturunkan ~30% (lerp ke abu) + icon outline/line-art (bukan filled).
 */
@Composable
fun MoodCard(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    artworkUrl: String? = null,
    baseColor: Color = GlassAmbientNeutral,
    selected: Boolean = false,
    onClick: () -> Unit = {}
) {
    val borderMod =
        if (selected) Modifier.border(GlassBorderWidth, GlassInk.copy(alpha = 0.5f), RoundedCornerShape(GlassRadiusLarge))
        else Modifier
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(GlassRadiusLarge))
            .then(borderMod)
            .background(lerp(baseColor, Color.Gray, 0.3f).copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!artworkUrl.isNullOrEmpty()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                        )
                    )
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GlassInk.copy(alpha = 0.9f),
                modifier = Modifier.padding(GlassS8)
            )
            Spacer(Modifier.height(GlassS4))
            Text(
                text = label,
                fontSize = GlassType.cardSize,
                fontWeight = FontWeight.SemiBold,
                color = GlassInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
