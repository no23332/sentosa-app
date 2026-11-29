package ro.sentosa.app.designsystem.paint

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap

/**
 * Draws the wallpaper patterns as small repeatable tiles. Used for the swatches,
 * the product picture and the room painter.
 */
object Wallpapers {
    private val cache = HashMap<String, Bitmap>()

    /** A square tile of [sizePx] pixels that repeats seamlessly. */
    @Synchronized
    fun tile(pattern: String, sizePx: Int): Bitmap = cache.getOrPut("$pattern@$sizePx") {
        val bmp = createBitmap(sizePx, sizePx)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val s = sizePx.toFloat()
        fun fill(color: Long) { p.style = Paint.Style.FILL; p.color = color.toInt() }
        when (pattern) {
            "stripes" -> {
                c.drawColor(0xFFEFE6D6.toInt()); fill(0xFFE2D3BA)
                c.drawRect(0f, 0f, s * 7 / 16, s, p)
            }
            "dots" -> {
                c.drawColor(0xFF2B3A4A.toInt()); fill(0xFFC9A96A)
                c.drawCircle(s / 2, s / 2, s * 0.12f, p)
                for ((x, y) in listOf(0f to 0f, s to 0f, 0f to s, s to s)) c.drawCircle(x, y, s * 0.067f, p)
            }
            "diamond" -> {
                c.drawColor(0xFFF3F1EC.toInt())
                p.style = Paint.Style.STROKE; p.strokeWidth = s * 0.055f; p.color = 0xFFB9B2A5.toInt()
                val path = Path().apply {
                    moveTo(s / 2, s * 0.05f); lineTo(s * 0.95f, s / 2); lineTo(s / 2, s * 0.95f); lineTo(s * 0.05f, s / 2); close()
                }
                c.drawPath(path, p)
            }
            "leaves" -> {
                c.drawColor(0xFFDFE8DF.toInt())
                fun leaf(cx: Float, cy: Float, angle: Float, color: Long) {
                    fill(color); c.save(); c.rotate(angle, cx, cy)
                    c.drawOval(cx - s * 0.1f, cy - s * 0.23f, cx + s * 0.1f, cy + s * 0.23f, p); c.restore()
                }
                leaf(s * 0.3f, s * 0.33f, 35f, 0xFF7F9C7C)
                leaf(s * 0.77f, s * 0.73f, -30f, 0xFF6B8A69)
            }
            "brick" -> {
                c.drawColor(0xFFB9673F.toInt())
                p.style = Paint.Style.STROKE; p.strokeWidth = s * 0.05f; p.color = 0xFFE6D8C8.toInt()
                for (row in 0..3) {
                    val y = row * s / 4; c.drawLine(0f, y, s, y, p)
                    val offset = if (row % 2 == 0) s / 4 else s * 3 / 4
                    c.drawLine(offset, y, offset, y + s / 4, p)
                }
            }
            "hearts" -> {
                c.drawColor(0xFFF4D9D2.toInt()); fill(0xFFE2A79A)
                val h = Path().apply {
                    moveTo(s / 2, s * 0.75f)
                    cubicTo(s * 0.05f, s * 0.45f, s * 0.2f, s * 0.05f, s / 2, s * 0.3f)
                    cubicTo(s * 0.8f, s * 0.05f, s * 0.95f, s * 0.45f, s / 2, s * 0.75f)
                    close()
                }
                c.drawPath(h, p)
            }
            else -> c.drawColor(0xFFEEEEEE.toInt())
        }
        bmp
    }

    fun imageTile(pattern: String, sizePx: Int): ImageBitmap = tile(pattern, sizePx).asImageBitmap()
}
