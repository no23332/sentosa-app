package ro.sentosa.app

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ro.sentosa.app.feature.visualizer.MediaPipeWallFinder
import ro.sentosa.app.feature.visualizer.RoomPainter

class RoomPainterTest {

    @Test
    fun connectedRegion_keepsOnlyThePartTouchingTheTap() {
        // two separate blocks of "true" in a 6x1 row
        val mask = booleanArrayOf(true, true, false, false, true, true)
        val region = RoomPainter.connectedRegion(mask, 6, 1, 0, 0)
        assertArrayEquals(booleanArrayOf(true, true, false, false, false, false), region)
    }

    @Test
    fun feather_softensEdgesButKeepsTheCentreSolid() {
        val w = 9
        val mask = BooleanArray(w * w) { i -> (i % w) in 2..6 && (i / w) in 2..6 }
        val a = RoomPainter.feather(mask, w, w, 1)
        assertEquals(255, a[4 * w + 4].toInt() and 0xFF)
        val edge = a[4 * w + 2].toInt() and 0xFF
        assertTrue("edge should be partly transparent, was $edge", edge in 1..254)
        assertEquals(0, a[0].toInt() and 0xFF)
    }

    @Test
    fun render_keepsShadowsWhenPainting() {
        // a wall of two pixels: one in light, one in shadow
        val original = intArrayOf(0xFFC8C8C8.toInt(), 0xFF646464.toInt())
        val lum = RoomPainter.luminance(original)
        val mask = booleanArrayOf(true, true)
        val layer = RoomPainter.Layer(
            alpha = byteArrayOf(-1, -1),
            bounds = intArrayOf(0, 0, 1, 0),
            meanLum = RoomPainter.meanLuminance(mask, lum),
            fill = RoomPainter.Fill(0xFF3F6FAE.toInt(), null),
        )
        val out = RoomPainter.render(original, lum, 2, listOf(layer))
        val lit = (out[0] shr 16) and 0xFF
        val dark = (out[1] shr 16) and 0xFF
        assertTrue("shadow pixel must stay darker ($lit vs $dark)", dark < lit)
        // and the result is blue-ish, not grey
        assertTrue((out[0] and 0xFF) > ((out[0] shr 16) and 0xFF))
    }

    @Test
    fun render_leavesUnmaskedPixelsAlone() {
        val original = intArrayOf(0xFF102030.toInt(), 0xFF405060.toInt())
        val lum = RoomPainter.luminance(original)
        val layer = RoomPainter.Layer(byteArrayOf(0, -1), intArrayOf(1, 0, 1, 0), 0.3f, RoomPainter.Fill(0xFFFF0000.toInt(), null))
        val out = RoomPainter.render(original, lum, 2, listOf(layer))
        assertEquals(original[0], out[0])
    }

    @Test
    fun maskToRegion_usesTheValueUnderTheFinger() {
        // 10x10 mask: left half value 0, right half value 1; tap on the right
        val w = 10
        val raw = ByteArray(w * w) { if (it % w >= 5) 1 else 0 }
        val region = MediaPipeWallFinder.maskToRegion(raw, w, w, w, w, 8, 5)!!
        assertTrue(region[5 * w + 8])
        assertTrue(!region[5 * w + 2])
        assertEquals(50, region.count { it })
    }

    @Test
    fun maskToRegion_rejectsAlmostWholeImage() {
        val w = 10
        val raw = ByteArray(w * w) { 0 }
        assertNull(MediaPipeWallFinder.maskToRegion(raw, w, w, w, w, 5, 5))
    }
}

class SmartFillTest {
    @Test
    fun growRegion_followsShadingButStopsAtAnEdge() {
        // 20x10 image: a blue wall getting gradually darker to the right (x 0..13),
        // then a grey sofa edge (x 14..19)
        val w = 20; val h = 10
        val px = IntArray(w * h) { i ->
            val x = i % w
            if (x < 14) {
                val k = 1f - x * 0.03f
                (0xFF shl 24) or ((63 * k).toInt() shl 16) or ((111 * k).toInt() shl 8) or (174 * k).toInt()
            } else 0xFF4A4A4A.toInt()
        }
        val region = RoomPainter.growRegion(px, w, h, 2, 5)
        assertTrue("whole wall, including the shaded part", (0 until h).all { y -> region[y * w + 13] })
        assertTrue("sofa not included", (0 until h).none { y -> region[y * w + 15] })
    }
}

class EdgeTest {
    @Test
    fun sharpenEdges_movesACoarseBorderToTheRealEdge() {
        // 40x10: wall (light grey) on x<23, ceiling (warmer white) on x>=23.
        // The coarse region from the room model wrongly stops at x=18.
        val w = 40; val h = 10
        val px = IntArray(w * h) { i -> if (i % w < 23) 0xFFD8D8D8.toInt() else 0xFFF4EFE6.toInt() }
        val coarse = BooleanArray(w * h) { it % w < 18 }
        val sharp = RoomPainter.sharpenEdges(coarse, px, w, h, band = 6)
        assertTrue("wall pixels up to the real edge", (0 until h).all { y -> sharp[y * w + 22] })
        assertTrue("ceiling stays out", (0 until h).none { y -> sharp[y * w + 24] })
    }

    @Test
    fun dilateAndErodeAreOpposites() {
        val w = 12; val h = 12
        val m = BooleanArray(w * h) { i -> (i % w) in 4..7 && (i / w) in 4..7 }
        assertEquals(64, RoomPainter.dilate(m, w, h, 2).count { it })
        assertEquals(0, RoomPainter.erode(m, w, h, 2).count { it })
        assertEquals(16, RoomPainter.erode(RoomPainter.dilate(m, w, h, 2), w, h, 2).count { it })
    }
}

class BusyTest {
    @Test
    fun patternIsBusyButAShadowIsNot() {
        // left half: smooth shadow gradient; right half: black/white stripes (a weaving)
        val w = 40; val h = 10
        val px = IntArray(w * h) { i ->
            val x = i % w
            val v = if (x < 20) 200 - x * 3 else if (x % 2 == 0) 30 else 220
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val busy = RoomPainter.busyPixels(px, w, h, r = 2, minStd = 9f)
        assertTrue("shadow is smooth", !busy[5 * w + 8])
        assertTrue("stripes are busy", busy[5 * w + 32])
    }
}

class CornerTest {
    @Test
    fun findsTheTwoCornersOfThreeWalls() {
        // 300x120 room: left wall (x<100) brighter, back wall (100..199), right wall (>=200)
        // darker, each with a gentle light fall-off that must not count as a corner
        val w = 300; val h = 120
        val px = IntArray(w * h) { i ->
            val x = i % w
            val base = when { x < 100 -> 215; x < 200 -> 195; else -> 175 }
            val v = (base - x * 0.04f).toInt()
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val wall = BooleanArray(w * h) { true }
        val lines = RoomPainter.findWallCorners(px, w, h, wall)
        assertEquals(2, lines.size)
        assertTrue("left corner near x=100, was ${lines[0].xMid}", kotlin.math.abs(lines[0].xMid - 100) < 8)
        assertTrue("right corner near x=200, was ${lines[1].xMid}", kotlin.math.abs(lines[1].xMid - 200) < 8)

        val back = RoomPainter.splitByLines(wall, w, h, lines, 150, 60)
        assertTrue(back[60 * w + 150] && !back[60 * w + 50] && !back[60 * w + 250])
    }

    @Test
    fun aSmoothLightFallOffIsNotACorner() {
        val w = 300; val h = 120
        val px = IntArray(w * h) { i -> val v = 230 - (i % w) / 4; (0xFF shl 24) or (v shl 16) or (v shl 8) or v }
        assertTrue(RoomPainter.findWallCorners(px, w, h, BooleanArray(w * h) { true }).isEmpty())
    }
}
