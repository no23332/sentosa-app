package ro.sentosa.app.designsystem.paint

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import ro.sentosa.app.designsystem.theme.Playfair
import kotlin.math.min

/**
 * Drawn product pictures (tins, tubes, brushes…) in the product's colour, as in the
 * mockups. Real product photos can replace these later.
 */
@Composable
fun ProductArt(art: String, color: Color, modifier: Modifier = Modifier, pattern: String? = null, showLabel: Boolean = true) {
    val measurer = rememberTextMeasurer()
    val tile = remember(pattern) { pattern?.let { Wallpapers.imageTile(it, 48) } }
    Canvas(modifier) {
        val k = min(size.width / 100f, size.height / 112f)
        translate((size.width - 100f * k) / 2, (size.height - 112f * k) / 2) {
            scale(k, pivot = Offset.Zero) {
                drawArt(art, color, tile?.let { ShaderBrush(ImageShader(it, TileMode.Repeated, TileMode.Repeated)) })
                if (art == "can" && showLabel) {
                    drawRect(Color.White, Offset(24f, 66f), Size(52f, 24f))
                    val layout = measurer.measure("SENTOSA", TextStyle(fontFamily = Playfair, fontSize = 8.5f.toSp(), letterSpacing = 1.2f.toSp(), color = Color(0xFF272727)))
                    // the canvas is already scaled by k, so the font is sized in viewbox units
                    val tw = layout.size.width.toFloat()
                    val th = layout.size.height.toFloat()
                    drawText(layout, topLeft = Offset(50f - tw / 2, 78f - th / 2))
                }
            }
        }
    }
}

private fun DrawScope.drawArt(art: String, color: Color, wallBrush: ShaderBrush?) {
    val dark = Color(0xFF272727)
    val shadow = Color(0x14000000)
    drawOval(shadow, Offset(12f, 98f), Size(76f, 12f))
    when (art) {
        "can" -> {
            drawRoundRect(Color(0xFFD9D9D9), Offset(14f, 20f), Size(72f, 82f), CornerRadius(4f))
            drawRect(Color(0xFFBDBDBD), Offset(14f, 20f), Size(72f, 10f))
            val drip = Path().apply {
                moveTo(14f, 30f); lineTo(86f, 30f); lineTo(86f, 48f)
                cubicTo(80f, 48f, 80f, 58f, 74f, 58f); cubicTo(68f, 58f, 68f, 52f, 63f, 52f)
                cubicTo(58f, 52f, 58f, 64f, 52f, 64f); cubicTo(46f, 64f, 47f, 56f, 42f, 56f)
                cubicTo(36f, 56f, 36f, 61f, 31f, 61f); cubicTo(25f, 61f, 25f, 50f, 20f, 50f)
                cubicTo(16f, 50f, 14f, 54f, 14f, 54f); close()
            }
            drawPath(drip, color)
            drawArc(Color(0xFF999999), 180f, 180f, false, Offset(20f, 6f), Size(60f, 28f), style = Stroke(2.5f))
        }
        "tube" -> {
            drawRect(dark, Offset(40f, 8f), Size(20f, 10f))
            val body = Path().apply { moveTo(34f, 18f); lineTo(66f, 18f); lineTo(62f, 92f); lineTo(38f, 92f); close() }
            drawPath(body, Color(0xFFEEEEEE)); drawPath(body, Color(0xFFCCCCCC), style = Stroke(1f))
            drawRect(color, Offset(36f, 32f), Size(28f, 30f))
            drawRect(Color(0xFFBBBBBB), Offset(38f, 92f), Size(24f, 6f))
        }
        "brush" -> {
            drawRoundRect(Color(0xFF8B5A2B), Offset(44f, 4f), Size(12f, 50f), CornerRadius(5f))
            drawRect(Color(0xFFBDBDBD), Offset(38f, 52f), Size(24f, 12f))
            val bristle = Path().apply {
                moveTo(36f, 64f); lineTo(64f, 64f); lineTo(64f, 92f)
                cubicTo(60f, 92f, 60f, 86f, 57f, 86f); cubicTo(54f, 86f, 54f, 94f, 50f, 94f)
                cubicTo(46f, 94f, 47f, 88f, 43f, 88f); cubicTo(40f, 88f, 40f, 92f, 36f, 92f); close()
            }
            drawPath(bristle, Color(0xFFF40009))
        }
        "roller" -> {
            drawRoundRect(color, Offset(14f, 18f), Size(60f, 24f), CornerRadius(6f))
            val handle = Path().apply { moveTo(74f, 30f); lineTo(84f, 30f); lineTo(84f, 54f); lineTo(50f, 54f); lineTo(50f, 64f) }
            drawPath(handle, dark, style = Stroke(4f))
            drawRoundRect(dark, Offset(44f, 62f), Size(12f, 34f), CornerRadius(4f))
        }
        "tray" -> {
            val tray = Path().apply { moveTo(10f, 50f); lineTo(90f, 40f); lineTo(84f, 92f); lineTo(18f, 96f); close() }
            drawPath(tray, color)
            for (i in 0..4) drawLine(Color(0xFF555555), Offset(56f + i * 6f, 46f), Offset(52f + i * 6f, 92f), 1.5f)
            drawPath(Path().apply { moveTo(18f, 70f); lineTo(48f, 68f); lineTo(46f, 92f); lineTo(20f, 94f); close() }, Color(0xFFF40009).copy(alpha = 0.85f))
        }
        "cartridge" -> {
            drawPath(Path().apply { moveTo(44f, 4f); lineTo(56f, 4f); lineTo(53f, 20f); lineTo(47f, 20f); close() }, dark)
            drawRoundRect(Color(0xFFF5F5F5), Offset(32f, 20f), Size(36f, 74f), CornerRadius(6f))
            drawRoundRect(Color(0xFFCCCCCC), Offset(32f, 20f), Size(36f, 74f), CornerRadius(6f), style = Stroke(1f))
            drawRect(color, Offset(32f, 42f), Size(36f, 24f))
        }
        "tape" -> {
            drawCircle(color, 34f, Offset(50f, 58f))
            drawCircle(Color(0xFFF7F0D8), 18f, Offset(50f, 58f))
            drawCircle(Color(0x22000000), 34f, Offset(50f, 58f), style = Stroke(1f))
        }
        "tool" -> {
            rotate(-45f, Offset(50f, 56f)) {
                drawRect(Color(0xFFC9C9C9), Offset(30f, 14f), Size(40f, 38f))
                drawRect(dark, Offset(44f, 52f), Size(12f, 10f))
                drawRoundRect(Color(0xFFF40009), Offset(42f, 62f), Size(16f, 36f), CornerRadius(5f))
            }
        }
        "cutter" -> {
            rotate(-35f, Offset(50f, 56f)) {
                drawPath(Path().apply { moveTo(44f, 6f); lineTo(56f, 20f); lineTo(44f, 20f); close() }, Color(0xFFBDBDBD))
                drawRoundRect(color, Offset(40f, 20f), Size(20f, 76f), CornerRadius(5f))
                drawRect(dark, Offset(48f, 34f), Size(4f, 26f))
            }
        }
        "gloves" -> {
            val g = Path().apply {
                moveTo(30f, 98f); lineTo(30f, 54f); lineTo(24f, 32f)
                cubicTo(23f, 27f, 30f, 25f, 32f, 30f); lineTo(38f, 48f); lineTo(38f, 20f)
                cubicTo(38f, 15f, 46f, 15f, 46f, 20f); lineTo(46f, 46f); lineTo(46f, 16f)
                cubicTo(46f, 11f, 54f, 11f, 54f, 16f); lineTo(54f, 46f); lineTo(54f, 22f)
                cubicTo(54f, 17f, 62f, 17f, 62f, 22f); lineTo(62f, 54f); lineTo(68f, 44f)
                cubicTo(71f, 40f, 77f, 43f, 75f, 48f); lineTo(66f, 80f); lineTo(66f, 98f); close()
            }
            drawPath(g, color)
            drawRect(dark, Offset(30f, 90f), Size(36f, 8f))
        }
        "sheet" -> {
            val sheet = Path().apply { moveTo(14f, 30f); lineTo(80f, 22f); lineTo(88f, 90f); lineTo(20f, 96f); close() }
            drawPath(sheet, color.copy(alpha = 0.6f))
            drawPath(sheet, Color.White, style = Stroke(1.5f))
            drawLine(Color.White, Offset(30f, 40f), Offset(70f, 80f), 1.2f)
            drawLine(Color.White, Offset(60f, 30f), Offset(40f, 86f), 1.2f)
        }
        "wallroll" -> {
            drawRect(wallBrush ?: ShaderBrush(ImageShader(Wallpapers.imageTile("leaves", 48), TileMode.Repeated, TileMode.Repeated)), Offset(22f, 20f), Size(44f, 78f))
            drawOval(Color(0xFFCFC8BC), Offset(54f, 14f), Size(26f, 12f))
            drawRect(Color(0xFFE7E1D6), Offset(54f, 20f), Size(26f, 72f))
            drawOval(Color(0xFFCFC8BC), Offset(54f, 86f), Size(26f, 12f))
        }
        else -> drawRect(color, Offset(25f, 25f), Size(50f, 70f))
    }
}
