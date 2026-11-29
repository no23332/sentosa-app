package ro.sentosa.app.feature.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ro.sentosa.app.data.catalog.Swatch
import ro.sentosa.app.designsystem.paint.Wallpapers
import ro.sentosa.app.designsystem.theme.SentosaColors

/** A round paint colour or a square wallpaper sample. */
@Composable
fun SwatchDot(
    swatch: Swatch,
    selected: Boolean,
    onClick: () -> Unit,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val shape = if (swatch.isWallpaper) RoundedCornerShape(4.dp) else CircleShape
    val brush = remember(swatch.id) {
        swatch.pattern?.let { ShaderBrush(ImageShader(Wallpapers.imageTile(it, 40), TileMode.Repeated, TileMode.Repeated)) }
    }
    Box(
        modifier
            .scale(if (selected) 1.1f else 1f)
            .size(size)
            .border(2.dp, if (selected) SentosaColors.Dark else Color(0xFFCCCCCC), shape)
            .padding(3.dp)
            .clip(shape)
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(Color(swatch.hex ?: 0xFFEEEEEE.toInt())))
            .clickable(onClick = onClick),
    )
}

/** Small swatch used in cart lines. */
@Composable
fun SwatchMini(hex: Int?, pattern: String?) {
    val brush = remember(pattern) {
        pattern?.let { ShaderBrush(ImageShader(Wallpapers.imageTile(it, 24), TileMode.Repeated, TileMode.Repeated)) }
    }
    Box(
        Modifier
            .size(10.dp)
            .border(1.dp, Color(0x26000000))
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(Color(hex ?: 0))),
    )
}
