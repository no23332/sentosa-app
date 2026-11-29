package ro.sentosa.app.feature.visualizer

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.ByteBufferExtractor
import com.google.mediapipe.tasks.components.containers.NormalizedKeypoint
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.interactivesegmenterlegacy.InteractiveSegmenterLegacy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.max

/** Finds the region (a wall, or a piece of furniture) under a tapped point. */
interface WallFinder : AutoCloseable {
    /** A mask the size of the photo, or null if nothing sensible was found. */
    suspend fun regionAt(x: Int, y: Int, preferObject: Boolean = false): BooleanArray?
    override fun close() {}
}

/**
 * On-device AI: Google MediaPipe Interactive Segmenter with the "magic touch" model,
 * plus a colour-aware smart fill for plain walls. You give it a point; it returns the
 * region at that point. Runs offline; the photo never leaves the phone.
 */
class MediaPipeWallFinder(context: Context, private val photo: Bitmap) : WallFinder {
    private val appContext = context.applicationContext
    private val mutex = Mutex()
    private var segmenter: InteractiveSegmenterLegacy? = null
    private val image by lazy { BitmapImageBuilder(photo).build() }

    private fun segmenter(): InteractiveSegmenterLegacy = segmenter ?: InteractiveSegmenterLegacy.createFromOptions(
        appContext,
        InteractiveSegmenterLegacy.InteractiveSegmenterLegacyOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("magic_touch.tflite").build())
            .setOutputCategoryMask(true)
            .setOutputConfidenceMasks(false)
            .build(),
    ).also { segmenter = it }

    private var scene: SceneSegmenter? = null
    private var labels: ByteArray? = null
    private var corners: List<RoomPainter.Line>? = null

    /** Loads both models and labels the room once, ahead of the first tap. */
    suspend fun warmUp() = withContext(Dispatchers.Default) {
        mutex.withLock {
            runCatching { segmenter() }
            runCatching {
                val seg = scene ?: SceneSegmenter(appContext).also { scene = it }
                labels = seg.labels(photo)
            }.onFailure { android.util.Log.w("SentosaAI", "room model failed", it) }
        }
    }

    /** The photo, lightly blurred, for the smart fill. */
    private val smoothed by lazy {
        val px = IntArray(photo.width * photo.height)
        photo.getPixels(px, 0, photo.width, 0, 0, photo.width, photo.height)
        RoomPainter.smooth(px, photo.width, photo.height)
    }

    /**
     * 1. The room model says what was tapped (wall, ceiling, floor, bed…); the region is
     *    that thing only, so a white wall no longer runs into a white ceiling or bed.
     * 2. Its outline is smoothed and then refined by colour, so the paint follows the real
     *    edge. If the room model has no answer, the magic-touch AI
     *    and the smart fill are used as before.
     */
    override suspend fun regionAt(x: Int, y: Int, preferObject: Boolean): BooleanArray? = withContext(Dispatchers.Default) {
        val w = photo.width
        val h = photo.height
        if (preferObject) {
            // erasing: the object AI is best at single things (a hanging, frame, plant, lamp)
            val obj = aiRegion(x, y)
            val n = obj?.count { it } ?: 0
            if (obj != null && n >= w * h / 1000 && n <= w * h * 0.35) return@withContext obj
            // otherwise: the patch around the finger whose colour stands out from the wall
            return@withContext labels?.let { objectOnSurface(it, w, h, x, y) }
        }
        val lab = labels
        if (lab != null) {
            sceneRegion(lab, w, h, x, y)?.let { return@withContext it }
        }
        val ai = aiRegion(x, y)
        val aiSize = ai?.count { it } ?: 0
        if (ai != null && aiSize >= w * h * MIN_WALL_FRACTION) return@withContext ai
        val fill = RoomPainter.growRegion(smoothed, w, h, x, y)
        val fillSize = fill.count { it }
        when {
            fillSize >= w * h / 500 && fillSize <= w * h * 0.9 -> fill
            ai != null -> ai
            else -> null
        }
    }

    /**
     * Something hanging on a wall (a weaving, a frame) that the room model counted as wall:
     * the textured pixels around the tap, joined up.
     */
    private fun objectOnSurface(lab: ByteArray, w: Int, h: Int, x: Int, y: Int): BooleanArray? {
        val cls = lab[y * w + x].toInt() and 0xFF
        if (cls == 0) return null
        val surface = RoomPainter.connectedRegion(BooleanArray(lab.size) { (lab[it].toInt() and 0xFF) == cls }, w, h, x, y)
        // shadows on a wall are smooth; a weaving, a frame or a lamp is "busy" (texture) or
        // much darker. Busy-ness = how much brightness varies in a small square.
        val differs = RoomPainter.busyPixels(smoothed, w, h, r = 3, minStd = 9f)
            .let { busy -> BooleanArray(lab.size) { surface[it] && busy[it] } }
        val r = max(3, w / 150)
        val joined = RoomPainter.erode(RoomPainter.dilate(differs, w, h, r), w, h, r)
        var sx = x; var sy = y
        if (!joined[y * w + x]) {
            var found = false
            loop@ for (d in 1..r * 2) for (dy in -d..d) for (dx in -d..d) {
                val px = x + dx; val py = y + dy
                if (px in 0 until w && py in 0 until h && joined[py * w + px]) { sx = px; sy = py; found = true; break@loop }
            }
            if (!found) return null
        }
        val region = RoomPainter.connectedRegion(joined, w, h, sx, sy)
        val size = region.count { it }
        return if (size >= w * h / 2000 && size <= w * h * 0.3) region else null
    }

    private fun sceneRegion(lab: ByteArray, w: Int, h: Int, x: Int, y: Int): BooleanArray? {
        // class under the finger: majority in a small square, ignoring "other"
        val votes = HashMap<Int, Int>()
        for (dy in -4..4) for (dx in -4..4) {
            val px = (x + dx).coerceIn(0, w - 1); val py = (y + dy).coerceIn(0, h - 1)
            val v = lab[py * w + px].toInt() and 0xFF
            if (v != 0) votes[v] = (votes[v] ?: 0) + 1
        }
        val cls = votes.maxByOrNull { it.value }?.key ?: return null
        val classMask = BooleanArray(lab.size) { (lab[it].toInt() and 0xFF) == cls }
        // start from the nearest pixel of that class (the tap may sit right on an edge)
        var sx = x; var sy = y
        if (!classMask[y * w + x]) {
            loop@ for (r in 1..4) for (dy in -r..r) for (dx in -r..r) {
                val px = x + dx; val py = y + dy
                if (px in 0 until w && py in 0 until h && classMask[py * w + px]) { sx = px; sy = py; break@loop }
            }
        }
        var component = RoomPainter.connectedRegion(classMask, w, h, sx, sy)
        if (component.count { it } < w * h / 500) return null

        // the room model only knows "wall": cut it at the corners so each wall is its own
        if (cls == SceneSegmenter.WALL) {
            val lines = corners ?: RoomPainter.findWallCorners(smoothed, w, h, classMask).also { corners = it }
            val part = RoomPainter.splitByLines(component, w, h, lines, sx, sy)
            if (part.count { it } >= w * h / 500) component = part
        }

        // the room model works at low resolution: soften its stair-step outline, then let
        // the photo's own colours decide every pixel near the border
        val region = RoomPainter.smoothOutline(component, w, h, r = max(3, w / 200))
        val sharp = RoomPainter.sharpenEdges(region, smoothed, w, h, band = max(4, w / 110))
            .let { RoomPainter.smoothOutline(it, w, h, r = max(2, w / 400)) } // remove stray specks
        val refined = if (sharp[sy * w + sx]) RoomPainter.connectedRegion(sharp, w, h, sx, sy) else region
        return if (refined.count { it } >= w * h / 500) refined else region
    }

    private suspend fun aiRegion(x: Int, y: Int): BooleanArray? = mutex.withLock {
        runCatching {
            val w = photo.width
            val h = photo.height
            val roi = InteractiveSegmenterLegacy.RegionOfInterest.create(NormalizedKeypoint.create(x / w.toFloat(), y / h.toFloat()))
            val result = segmenter().segment(image, roi)
            val maskImage = result.categoryMask().orElse(null) ?: return@runCatching null
            val mw = maskImage.width
            val mh = maskImage.height
            val buf = ByteBufferExtractor.extract(maskImage).also { it.rewind() }
            val raw = ByteArray(buf.remaining()).also { buf.get(it) }
            maskImage.close()
            maskToRegion(raw, mw, mh, w, h, x, y)
        }.getOrNull()
    }

    override fun close() {
        segmenter?.close(); segmenter = null
        scene?.close(); scene = null
    }

    companion object {
        /** An AI result smaller than this share of the photo is not taken for a wall. */
        const val MIN_WALL_FRACTION = 0.015

        /**
         * Turns the model's mask into a region around the tap. Rather than relying on which
         * number means "selected", it takes the value found under the finger.
         */
        fun maskToRegion(raw: ByteArray, mw: Int, mh: Int, w: Int, h: Int, x: Int, y: Int): BooleanArray? {
            fun at(px: Int, py: Int): Int {
                val mx = (px.toLong() * mw / w).toInt().coerceIn(0, mw - 1)
                val my = (py.toLong() * mh / h).toInt().coerceIn(0, mh - 1)
                return raw[my * mw + mx].toInt() and 0xFF
            }
            // value under the finger: majority in a small square
            val votes = HashMap<Int, Int>()
            for (dy in -3..3) for (dx in -3..3) {
                val v = at((x + dx).coerceIn(0, w - 1), (y + dy).coerceIn(0, h - 1))
                votes[v] = (votes[v] ?: 0) + 1
            }
            val target = votes.maxByOrNull { it.value }?.key ?: return null
            val mask = BooleanArray(w * h)
            for (py in 0 until h) for (px in 0 until w) mask[py * w + px] = at(px, py) == target
            val region = RoomPainter.connectedRegion(mask, w, h, x, y)
            val n = region.count { it }
            // too small = noise; almost everything = the model picked the background
            return if (n < w * h / 500 || n > w * h * 0.85) null else region
        }
    }
}

/** For the sample room the walls are known exactly, so no AI is needed. */
class KnownRegionsFinder(private val regions: List<BooleanArray>, private val w: Int) : WallFinder {
    override suspend fun regionAt(x: Int, y: Int, preferObject: Boolean): BooleanArray? =
        regions.firstOrNull { it[y * w + x] }
}
