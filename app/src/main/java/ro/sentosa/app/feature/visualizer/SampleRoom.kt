package ro.sentosa.app.feature.visualizer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.StringRes
import androidx.core.graphics.createBitmap
import ro.sentosa.app.R

/**
 * The sample living room from the mockups, drawn in code at 3× the mockup size.
 * Its walls are known exactly, so painting works even without the AI.
 */
object SampleRoom {
    private const val S = 3f
    const val W = 1008
    const val H = 900

    class Wall(@StringRes val name: Int, val points: List<Pair<Float, Float>>, val base: Int)

    val walls = listOf(
        Wall(R.string.wall_ceiling, listOf(0f to 0f, 336f to 0f, 266f to 30f, 70f to 30f), 0xFFF6F5F2.toInt()),
        Wall(R.string.wall_left, listOf(0f to 0f, 70f to 30f, 70f to 195f, 0f to 248f), 0xFFECE8E1.toInt()),
        Wall(R.string.wall_back, listOf(70f to 30f, 266f to 30f, 266f to 195f, 70f to 195f), 0xFFECE8E1.toInt()),
        Wall(R.string.wall_right, listOf(336f to 0f, 266f to 30f, 266f to 195f, 336f to 248f), 0xFFECE8E1.toInt()),
    )

    private fun poly(points: List<Pair<Float, Float>>) = Path().apply {
        points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * S, y * S) else lineTo(x * S, y * S) }
        close()
    }

    fun photo(): Bitmap {
        val bmp = createBitmap(W, H)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // walls with their light: window light on the left, darker towards the right
        walls.forEachIndexed { i, wall ->
            p.shader = null; p.color = wall.base
            val path = poly(wall.points)
            c.drawPath(path, p)
            p.shader = when (i) {
                0 -> LinearGradient(0f, 0f, 0f, 30 * S, 0x1F000000, 0x05000000, Shader.TileMode.CLAMP)
                1 -> LinearGradient(0f, 0f, 70 * S, 0f, 0x2EFFFFFF, 0x1F000000, Shader.TileMode.CLAMP)
                2 -> RadialGradient(120 * S, 80 * S, 260 * S, intArrayOf(0x1FFFFFFF, 0x0F000000, 0x38000000), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
                else -> LinearGradient(266 * S, 0f, 336 * S, 0f, 0x29000000, 0x4D000000, Shader.TileMode.CLAMP)
            }
            c.drawPath(path, p)
        }
        p.shader = null
        // wooden floor
        val floor = poly(listOf(0f to 248f, 70f to 195f, 266f to 195f, 336f to 248f, 336f to 300f, 0f to 300f))
        p.shader = LinearGradient(0f, 195 * S, 0f, 300 * S, 0xFFA27650.toInt(), 0xFF6E4C30.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(floor, p)
        p.shader = null
        p.color = 0x1F000000; p.strokeWidth = S
        listOf(
            floatArrayOf(0f, 262f, 70f, 205f), floatArrayOf(0f, 280f, 70f, 215f), floatArrayOf(336f, 262f, 266f, 205f),
            floatArrayOf(336f, 280f, 266f, 215f), floatArrayOf(120f, 195f, 90f, 300f), floatArrayOf(168f, 195f, 168f, 300f),
            floatArrayOf(216f, 195f, 246f, 300f),
        ).forEach { (x1, y1, x2, y2) -> c.drawLine(x1 * S, y1 * S, x2 * S, y2 * S, p) }
        p.color = 0xB3FFFFFF.toInt()
        c.drawRect(70 * S, 191 * S, 266 * S, 195 * S, p)
        furniture(c, null)
        return bmp
    }

    /** One exact mask per wall (furniture cut out). */
    fun wallMasks(): List<BooleanArray> = walls.map { wall ->
        val bmp = createBitmap(W, H)
        val c = Canvas(bmp)
        c.drawColor(0xFF000000.toInt())
        c.drawPath(poly(wall.points), Paint().apply { color = 0xFFFFFFFF.toInt() })
        furniture(c, Paint().apply { color = 0xFF000000.toInt() })
        val px = IntArray(W * H)
        bmp.getPixels(px, 0, W, 0, 0, W, H)
        bmp.recycle()
        BooleanArray(px.size) { (px[it] and 0xFF) > 127 }
    }

    /** Window, picture, lamp, sofa and plant. With [mask] set, everything is drawn in that one paint. */
    private fun furniture(c: Canvas, mask: Paint?) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun paint(color: Long) = mask ?: p.apply { style = Paint.Style.FILL; shader = null; color.toInt().also { this.color = it } }
        fun rect(l: Float, t: Float, r: Float, b: Float, color: Long, radius: Float = 0f) =
            c.drawRoundRect(RectF(l * S, t * S, r * S, b * S), radius * S, radius * S, paint(color))

        // window on the left wall
        val window = poly(listOf(12f to 56f, 58f to 72f, 58f to 152f, 12f to 168f))
        c.drawPath(window, paint(0xFFFFFFFF))
        c.drawPath(poly(listOf(16f to 61f, 54f to 75f, 54f to 148f, 16f to 162f)), paint(0xFFCFE6F5))
        if (mask == null) {
            p.color = 0xFFFFFFFF.toInt(); p.strokeWidth = 3 * S
            c.drawLine(35 * S, 66 * S, 35 * S, 157 * S, p); c.drawLine(14 * S, 112 * S, 56 * S, 112 * S, p)
        }
        // picture frame
        rect(146f, 56f, 192f, 90f, 0xFF272727)
        rect(150f, 60f, 188f, 86f, 0xFFF40009)
        if (mask == null) c.drawPath(poly(listOf(150f to 86f, 162f to 74f, 170f to 81f, 177f to 72f, 188f to 86f)), paint(0xFF4A4A4A))
        // lamp
        rect(99f, 92f, 101f, 190f, 0xFF272727)
        c.drawPath(poly(listOf(88f to 92f, 112f to 92f, 107f to 76f, 93f to 76f)), paint(0xFFE9DCC3))
        // sofa
        rect(114f, 132f, 226f, 176f, 0xFF5B5B5B, 6f)
        rect(108f, 166f, 232f, 200f, 0xFF4A4A4A, 5f)
        rect(102f, 150f, 118f, 202f, 0xFF3D3D3D, 5f)
        rect(222f, 150f, 238f, 202f, 0xFF3D3D3D, 5f)
        rect(128f, 146f, 156f, 168f, 0xFFF40009, 4f)
        rect(184f, 146f, 212f, 168f, 0xFFD6D0C4, 4f)
        // plant
        val leaves = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 8 * S; strokeCap = Paint.Cap.ROUND
            color = mask?.color ?: 0xFF4F7A4C.toInt()
        }
        listOf(
            Path().apply { moveTo(294 * S, 228 * S); cubicTo(276 * S, 208 * S, 272 * S, 180 * S, 288 * S, 166 * S) },
            Path().apply { moveTo(294 * S, 228 * S); cubicTo(298 * S, 202 * S, 312 * S, 184 * S, 324 * S, 182 * S) },
            Path().apply { moveTo(294 * S, 228 * S); cubicTo(290 * S, 198 * S, 296 * S, 170 * S, 306 * S, 158 * S) },
            Path().apply { moveTo(294 * S, 228 * S); cubicTo(268 * S, 218 * S, 258 * S, 202 * S, 256 * S, 188 * S) },
        ).forEach { c.drawPath(it, leaves) }
        c.drawPath(poly(listOf(282f to 226f, 306f to 226f, 303f to 260f, 285f to 260f)), paint(0xFFB5562F))
    }
}
