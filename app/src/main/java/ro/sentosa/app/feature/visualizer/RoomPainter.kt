package ro.sentosa.app.feature.visualizer

import kotlin.math.max
import kotlin.math.min

/**
 * The maths behind "Probează culoarea", kept free of Android classes so it can be unit tested.
 *
 * Painting keeps the photo's light: each pixel's brightness relative to the wall's average
 * brightness (shadows, light from the window, texture) is applied to the new colour or
 * wallpaper. So the wall looks painted, not covered with a flat sticker.
 */
object RoomPainter {

    /** Perceived brightness 0..1 of every pixel. */
    fun luminance(pixels: IntArray): FloatArray = FloatArray(pixels.size) { i ->
        val c = pixels[i]
        (0.2126f * ((c shr 16) and 0xFF) + 0.7152f * ((c shr 8) and 0xFF) + 0.0722f * (c and 0xFF)) / 255f
    }

    /** Keeps only the part of [mask] connected to the tapped pixel. */
    fun connectedRegion(mask: BooleanArray, w: Int, h: Int, seedX: Int, seedY: Int): BooleanArray {
        val out = BooleanArray(mask.size)
        val seed = seedY * w + seedX
        if (seed !in mask.indices || !mask[seed]) return out
        val queue = IntArray(mask.size)
        var head = 0
        var tail = 0
        queue[tail++] = seed
        out[seed] = true
        while (head < tail) {
            val p = queue[head++]
            val x = p % w
            val y = p / w
            fun visit(q: Int) { if (mask[q] && !out[q]) { out[q] = true; queue[tail++] = q } }
            if (x > 0) visit(p - 1)
            if (x < w - 1) visit(p + 1)
            if (y > 0) visit(p - w)
            if (y < h - 1) visit(p + w)
        }
        return out
    }

    /** Light 3×3 blur of the photo, so camera noise doesn't stop [growRegion]. */
    fun smooth(pixels: IntArray, w: Int, h: Int): IntArray {
        val out = IntArray(pixels.size)
        for (y in 0 until h) for (x in 0 until w) {
            var r = 0; var g = 0; var b = 0; var n = 0
            for (dy in -1..1) {
                val yy = y + dy
                if (yy !in 0 until h) continue
                for (dx in -1..1) {
                    val xx = x + dx
                    if (xx !in 0 until w) continue
                    val c = pixels[yy * w + xx]
                    r += (c shr 16) and 0xFF; g += (c shr 8) and 0xFF; b += c and 0xFF; n++
                }
            }
            out[y * w + x] = (0xFF shl 24) or ((r / n) shl 16) or ((g / n) shl 8) or (b / n)
        }
        return out
    }

    /**
     * "Smart fill": spreads from the tapped pixel across similar colour, stopping at edges.
     * Neighbouring pixels must be close (so gentle shading passes but the edge of a sofa
     * or a corner stops it), and every pixel must keep roughly the tapped colour's hue
     * (light and shadow may differ a lot, the hue may not).
     */
    fun growRegion(
        smoothed: IntArray, w: Int, h: Int, sx: Int, sy: Int,
        localTol: Int = 12, hueTol: Float = 0.05f, allowed: BooleanArray? = null,
    ): BooleanArray {
        val out = BooleanArray(smoothed.size)
        val seed = sy * w + sx
        if (seed !in smoothed.indices) return out
        fun chroma(c: Int): Pair<Float, Float> {
            val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
            val s = (r + g + b).coerceAtLeast(1).toFloat()
            return r / s to g / s
        }
        val (sr, sg) = chroma(smoothed[seed])
        val seedLum = luminance(intArrayOf(smoothed[seed]))[0].coerceAtLeast(0.03f)
        val queue = IntArray(smoothed.size)
        var head = 0; var tail = 0
        queue[tail++] = seed; out[seed] = true
        while (head < tail) {
            val p = queue[head++]
            val pc = smoothed[p]
            val x = p % w; val y = p / w
            fun visit(q: Int) {
                if (out[q]) return
                if (allowed != null && !allowed[q]) return
                val qc = smoothed[q]
                val d = max(
                    max(kotlin.math.abs(((qc shr 16) and 0xFF) - ((pc shr 16) and 0xFF)), kotlin.math.abs(((qc shr 8) and 0xFF) - ((pc shr 8) and 0xFF))),
                    kotlin.math.abs((qc and 0xFF) - (pc and 0xFF)),
                )
                if (d > localTol) return
                val (qr, qg) = chroma(qc)
                if (kotlin.math.abs(qr - sr) > hueTol || kotlin.math.abs(qg - sg) > hueTol) return
                val ql = (0.2126f * ((qc shr 16) and 0xFF) + 0.7152f * ((qc shr 8) and 0xFF) + 0.0722f * (qc and 0xFF)) / 255f
                if (ql / seedLum !in 0.35f..2.2f) return
                out[q] = true; queue[tail++] = q
            }
            if (x > 0) visit(p - 1)
            if (x < w - 1) visit(p + 1)
            if (y > 0) visit(p - w)
            if (y < h - 1) visit(p + w)
        }
        return out
    }

    /** For every pixel, how many mask pixels lie in the (2r+1)² square around it. */
    private fun boxCount(mask: BooleanArray, w: Int, h: Int, r: Int): IntArray {
        val tmp = IntArray(mask.size)
        for (y in 0 until h) {
            val row = y * w
            var sum = 0
            for (x in -r..r) if (x in 0 until w && mask[row + x]) sum++
            for (x in 0 until w) {
                tmp[row + x] = sum
                val add = x + r + 1
                val rem = x - r
                if (add < w && mask[row + add]) sum++
                if (rem >= 0 && mask[row + rem]) sum--
            }
        }
        val out = IntArray(mask.size)
        for (x in 0 until w) {
            var sum = 0
            for (y in -r..r) if (y in 0 until h) sum += tmp[y * w + x]
            for (y in 0 until h) {
                out[y * w + x] = sum
                val add = y + r + 1
                val rem = y - r
                if (add < h) sum += tmp[add * w + x]
                if (rem >= 0) sum -= tmp[rem * w + x]
            }
        }
        return out
    }

    /** Grows a mask by [r] pixels. */
    fun dilate(mask: BooleanArray, w: Int, h: Int, r: Int): BooleanArray {
        val c = boxCount(mask, w, h, r)
        return BooleanArray(mask.size) { c[it] > 0 }
    }

    /** Shrinks a mask by [r] pixels (the photo's border counts as inside). */
    fun erode(mask: BooleanArray, w: Int, h: Int, r: Int): BooleanArray {
        val c = boxCount(mask, w, h, r)
        return BooleanArray(mask.size) { i ->
            val x = i % w; val y = i / w
            val cols = (minOf(x + r, w - 1) - maxOf(x - r, 0) + 1)
            val rows = (minOf(y + r, h - 1) - maxOf(y - r, 0) + 1)
            c[i] == cols * rows
        }
    }

    /** Sum of [values] over the (2r+1)² square around each pixel. */
    private fun boxSum(values: IntArray, w: Int, h: Int, r: Int): IntArray {
        val tmp = IntArray(values.size)
        for (y in 0 until h) {
            val row = y * w
            var sum = 0
            for (x in -r..r) if (x in 0 until w) sum += values[row + x]
            for (x in 0 until w) {
                tmp[row + x] = sum
                val add = x + r + 1; val rem = x - r
                if (add < w) sum += values[row + add]
                if (rem >= 0) sum -= values[row + rem]
            }
        }
        val out = IntArray(values.size)
        for (x in 0 until w) {
            var sum = 0
            for (y in -r..r) if (y in 0 until h) sum += tmp[y * w + x]
            for (y in 0 until h) {
                out[y * w + x] = sum
                val add = y + r + 1; val rem = y - r
                if (add < h) sum += tmp[add * w + x]
                if (rem >= 0) sum -= tmp[rem * w + x]
            }
        }
        return out
    }

    /**
     * Sharp edges for a coarse region: every pixel near its border goes to whichever side
     * it resembles more, comparing it with the average colour of the sure-inside and the
     * sure-outside pixels close to it. A white wall next to a slightly warmer white ceiling
     * still gets a clean line.
     */
    fun sharpenEdges(region: BooleanArray, smoothed: IntArray, w: Int, h: Int, band: Int, minContrast: Float = 24f): BooleanArray {
        val inner = erode(region, w, h, band)
        val outside = dilate(region, w, h, band).let { d -> BooleanArray(d.size) { !d[it] } }
        val win = band * 2
        val chans = intArrayOf(16, 8, 0)
        val inCnt = boxSum(IntArray(region.size) { if (inner[it]) 1 else 0 }, w, h, win)
        val outCnt = boxSum(IntArray(region.size) { if (outside[it]) 1 else 0 }, w, h, win)
        val inSum = chans.map { s -> boxSum(IntArray(region.size) { if (inner[it]) (smoothed[it] shr s) and 0xFF else 0 }, w, h, win) }
        val outSum = chans.map { s -> boxSum(IntArray(region.size) { if (outside[it]) (smoothed[it] shr s) and 0xFF else 0 }, w, h, win) }
        return BooleanArray(region.size) { i ->
            when {
                inner[i] -> true
                outside[i] -> false
                inCnt[i] == 0 -> false
                outCnt[i] == 0 -> true
                else -> {
                    var dIn = 0f; var dOut = 0f; var contrast = 0f
                    for (k in 0..2) {
                        val v = (smoothed[i] shr chans[k]) and 0xFF
                        val mIn = inSum[k][i].toFloat() / inCnt[i]
                        val mOut = outSum[k][i].toFloat() / outCnt[i]
                        dIn += kotlin.math.abs(v - mIn)
                        dOut += kotlin.math.abs(v - mOut)
                        contrast += kotlin.math.abs(mIn - mOut)
                    }
                    // both sides look alike (white wall, white ceiling): pixel colours can't
                    // tell them apart, so keep the model's smooth line instead of streaks
                    if (contrast < minContrast) region[i] else dIn <= dOut
                }
            }
        }
    }

    /** A near-vertical line: x = xMid + slope · (y − h/2); [score] = how corner-like it is. */
    data class Line(val xMid: Float, val slope: Float, val score: Float, val strength: Float = 0f) {
        fun xAt(y: Int, h: Int) = xMid + slope * (y - h / 2f)
    }

    /**
     * Finds the corners where two walls meet. Walls facing different ways catch different
     * light, so a corner is a straight, near-vertical line along which the brightness steps
     * the same way from top to bottom. A picture or window edge doesn't qualify: it is short,
     * or its steps go both ways.
     */
    fun findWallCorners(smoothed: IntArray, w: Int, h: Int, wall: BooleanArray): List<Line> {
        val blur = smooth(smooth(smoothed, w, h), w, h)
        val lum = IntArray(blur.size) { i ->
            val c = blur[i]
            (54 * ((c shr 16) and 0xFF) + 183 * ((c shr 8) and 0xFF) + 19 * (c and 0xFF)) shr 8
        }
        // plain wall only: patterns (a weaving, a frame) say nothing about corners
        val busy = busyPixels(smoothed, w, h, r = 3, minStd = 9f)
        val valid = BooleanArray(wall.size) { wall[it] && !busy[it] }
        // per-row running sums, to average a strip of plain wall quickly
        val sum = IntArray(h * (w + 1)); val cnt = IntArray(h * (w + 1))
        for (y in 0 until h) {
            val o = y * (w + 1)
            for (x in 0 until w) {
                val i = y * w + x
                sum[o + x + 1] = sum[o + x] + if (valid[i]) lum[i] else 0
                cnt[o + x + 1] = cnt[o + x] + if (valid[i]) 1 else 0
            }
        }
        val gap = max(2, w / 400)        // skip right next to the line (the soft corner itself)
        val band = max(10, w / 45)       // compare strips this wide on each side
        val minFill = (band - gap) / 2
        val minStep = 2f
        val wallRows = (0 until h).count { y -> (0 until w).any { wall[y * w + it] } }
        if (wallRows == 0) return emptyList()
        val slopes = floatArrayOf(-0.1f, -0.07f, -0.045f, -0.02f, 0f, 0.02f, 0.045f, 0.07f, 0.1f)
        val candidates = ArrayList<Line>()
        fun mean(o: Int, a: Int, b: Int): Float? {
            val c = cnt[o + b] - cnt[o + a]
            return if (c < minFill) null else (sum[o + b] - sum[o + a]).toFloat() / c
        }
        var x0 = 2 * band
        while (x0 < w - 2 * band) {
            for (s in slopes) {
                var n = 0; var pos = 0; var neg = 0; var sumG = 0f
                for (y in 0 until h) {
                    val x = (x0 + s * (y - h / 2f)).toInt()
                    if (x - 2 * band < 0 || x + 2 * band >= w) continue
                    if (!wall[y * w + x]) continue
                    val o = y * (w + 1)
                    // four strips: far-left, left | line | right, far-right
                    val l = mean(o, x - band, x - gap) ?: continue
                    val r = mean(o, x + gap, x + band) ?: continue
                    val ll = mean(o, x - 2 * band, x - band)
                    val rr = mean(o, x + band, x + 2 * band)
                    n++
                    // a corner is a jump; light falling off across a wall is a slope, so
                    // subtract the slope seen on either side (where there is wall to see it)
                    val slope = when {
                        ll != null && rr != null -> 0.5f * ((rr - r) + (l - ll))
                        ll != null -> l - ll
                        rr != null -> rr - r
                        else -> 0f
                    }
                    val g = (r - l) - slope
                    sumG += g
                    if (g > minStep) pos++ else if (g < -minStep) neg++
                }
                if (n >= wallRows * 0.35f) {
                    val score = max(pos, neg).toFloat() / n
                    if (score >= 0.6f) candidates += Line(x0.toFloat(), s, score, kotlin.math.abs(sumG / n))
                }
            }
            x0 += 2
        }
        // a corner separates two real walls: enough wall on both sides
        val wallTotal = wall.count { it }
        fun wallLeftOf(line: Line): Int {
            var n = 0
            for (y in 0 until h) {
                val xl = line.xAt(y, h).toInt().coerceIn(0, w)
                val row = y * w
                for (x in 0 until xl) if (wall[row + x]) n++
            }
            return n
        }
        // keep the strongest line in each neighbourhood
        val chosen = ArrayList<Line>()
        for (c in candidates.sortedByDescending { it.score }) {
            if (chosen.any { kotlin.math.abs(it.xMid - c.xMid) < w * 0.08f }) continue
            // agreement decides which corners exist; the exact spot is where the step is
            // biggest (next to a corner, all lines agree, but the step peaks on it)
            val best = candidates.filter { kotlin.math.abs(it.xMid - c.xMid) < w * 0.08f && it.score >= c.score - 0.1f }
                .maxByOrNull { it.strength } ?: c
            val left = wallLeftOf(best)
            if (minOf(left, wallTotal - left) < wallTotal * 0.12f) continue
            chosen += best
            // a photo of a room shows at most three walls, so at most two corners
            if (chosen.size == 2) break
        }
        return chosen.sortedBy { it.xMid }
    }

    /** Cuts [region] at the [lines] and keeps the part on the tapped pixel's side of each. */
    fun splitByLines(region: BooleanArray, w: Int, h: Int, lines: List<Line>, sx: Int, sy: Int): BooleanArray {
        if (lines.isEmpty()) return region
        val tapSide = lines.map { sx < it.xAt(sy, h) }
        val out = BooleanArray(region.size) { i ->
            region[i] && lines.indices.all { k -> ((i % w) < lines[k].xAt(i / w, h)) == tapSide[k] }
        }
        return if (out[sy * w + sx]) connectedRegion(out, w, h, sx, sy) else out
    }

    /** Pixels whose surroundings vary in brightness (texture, patterns, object edges). */
    fun busyPixels(smoothed: IntArray, w: Int, h: Int, r: Int, minStd: Float): BooleanArray {
        val lum = IntArray(smoothed.size) { i ->
            val c = smoothed[i]
            (54 * ((c shr 16) and 0xFF) + 183 * ((c shr 8) and 0xFF) + 19 * (c and 0xFF)) shr 8
        }
        val sum = boxSum(lum, w, h, r)
        val sumSq = boxSum(IntArray(lum.size) { lum[it] * lum[it] }, w, h, r)
        val cnt = boxSum(IntArray(lum.size) { 1 }, w, h, r)
        val limit = minStd * minStd
        return BooleanArray(lum.size) { i ->
            val m = sum[i].toFloat() / cnt[i]
            sumSq[i].toFloat() / cnt[i] - m * m > limit
        }
    }

    /** Rounds off a stair-step outline: keeps pixels where most of the (2r+1)² square is inside. */
    fun smoothOutline(mask: BooleanArray, w: Int, h: Int, r: Int): BooleanArray {
        val c = boxCount(mask, w, h, r)
        return BooleanArray(mask.size) { i ->
            val x = i % w; val y = i / w
            val cols = (minOf(x + r, w - 1) - maxOf(x - r, 0) + 1)
            val rows = (minOf(y + r, h - 1) - maxOf(y - r, 0) + 1)
            c[i] * 2 > cols * rows
        }
    }

    /** Soft 0..255 edges from a hard mask (box blur), so painted edges don't look cut out. */
    fun feather(mask: BooleanArray, w: Int, h: Int, radius: Int): ByteArray {
        val src = IntArray(mask.size) { if (mask[it]) 255 else 0 }
        if (radius <= 0) return ByteArray(mask.size) { src[it].toByte() }
        val tmp = IntArray(mask.size)
        val win = 2 * radius + 1
        // horizontal pass
        for (y in 0 until h) {
            val row = y * w
            var sum = 0
            for (x in -radius..radius) sum += src[row + x.coerceIn(0, w - 1)]
            for (x in 0 until w) {
                tmp[row + x] = sum / win
                sum += src[row + (x + radius + 1).coerceAtMost(w - 1)] - src[row + (x - radius).coerceAtLeast(0)]
            }
        }
        // vertical pass
        val out = ByteArray(mask.size)
        for (x in 0 until w) {
            var sum = 0
            for (y in -radius..radius) sum += tmp[y.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) {
                out[y * w + x] = (sum / win).toByte()
                sum += tmp[(y + radius + 1).coerceAtMost(h - 1) * w + x] - tmp[(y - radius).coerceAtLeast(0) * w + x]
            }
        }
        return out
    }

    /** Bounding box [left, top, right, bottom] (inclusive) of non-zero alpha; null if empty. */
    fun bounds(alpha: ByteArray, w: Int, h: Int): IntArray? {
        var l = w; var t = h; var r = -1; var b = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (alpha[row + x].toInt() != 0) {
                    if (x < l) l = x
                    if (x > r) r = x
                    if (y < t) t = y
                    if (y > b) b = y
                }
            }
        }
        return if (r < 0) null else intArrayOf(l, t, r, b)
    }

    fun meanLuminance(mask: BooleanArray, lum: FloatArray): Float {
        var sum = 0.0
        var n = 0
        for (i in mask.indices) if (mask[i]) { sum += lum[i]; n++ }
        return if (n == 0) 0.5f else (sum / n).toFloat()
    }

    /** How the light at a pixel changes the paint: 1 = average light on that wall. */
    fun shade(lum: Float, mean: Float): Float {
        val ratio = lum / max(mean, 0.04f)
        return (1f + (ratio - 1f) * 0.85f).coerceIn(0.15f, 1.6f)
    }

    /** A wallpaper tile as raw pixels. */
    class Tile(val pixels: IntArray, val w: Int, val h: Int)

    /** What to put on a wall: a paint colour or a wallpaper tile. */
    class Fill(val color: Int?, val tile: Tile?)

    class Layer(val alpha: ByteArray, val bounds: IntArray, val meanLum: Float, val fill: Fill)

    /** Paints every layer onto a copy of the original photo. */
    fun render(original: IntArray, lum: FloatArray, w: Int, layers: List<Layer>): IntArray {
        val out = original.copyOf()
        for (layer in layers) {
            val (l, t, r, b) = layer.bounds
            val color = layer.fill.color
            val tile = layer.fill.tile
            val tr = color?.let { (it shr 16) and 0xFF } ?: 0
            val tg = color?.let { (it shr 8) and 0xFF } ?: 0
            val tb = color?.let { it and 0xFF } ?: 0
            for (y in t..b) {
                val row = y * w
                for (x in l..r) {
                    val i = row + x
                    val a = layer.alpha[i].toInt() and 0xFF
                    if (a == 0) continue
                    val k = shade(lum[i], layer.meanLum)
                    var pr: Int; var pg: Int; var pb: Int
                    if (tile != null) {
                        val tc = tile.pixels[(y % tile.h) * tile.w + (x % tile.w)]
                        pr = (tc shr 16) and 0xFF; pg = (tc shr 8) and 0xFF; pb = tc and 0xFF
                    } else {
                        pr = tr; pg = tg; pb = tb
                    }
                    pr = min(255, (pr * k).toInt()); pg = min(255, (pg * k).toInt()); pb = min(255, (pb * k).toInt())
                    val c = out[i]
                    val inv = 255 - a
                    val nr = (((c shr 16) and 0xFF) * inv + pr * a) / 255
                    val ng = (((c shr 8) and 0xFF) * inv + pg * a) / 255
                    val nb = ((c and 0xFF) * inv + pb * a) / 255
                    out[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }
        return out
    }

    /** White see-through highlight of the selected wall. */
    fun selectionOverlay(alpha: ByteArray): IntArray = IntArray(alpha.size) { i ->
        val a = (alpha[i].toInt() and 0xFF) * 110 / 255
        (a shl 24) or 0xFFFFFF
    }
}

private operator fun IntArray.component1() = this[0]
private operator fun IntArray.component2() = this[1]
private operator fun IntArray.component3() = this[2]
private operator fun IntArray.component4() = this[3]
