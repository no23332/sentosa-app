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

/** Finds the region (a wall, or a piece of furniture) under a tapped point. */
interface WallFinder : AutoCloseable {
    /** A mask the size of the photo, or null if nothing sensible was found. */
    suspend fun regionAt(x: Int, y: Int): BooleanArray?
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

    /** Loads the model ahead of the first tap. */
    suspend fun warmUp() = withContext(Dispatchers.Default) { mutex.withLock { runCatching { segmenter() } } }

    /** The photo, lightly blurred, for the smart fill. */
    private val smoothed by lazy {
        val px = IntArray(photo.width * photo.height)
        photo.getPixels(px, 0, photo.width, 0, 0, photo.width, photo.height)
        RoomPainter.smooth(px, photo.width, photo.height)
    }

    /**
     * Asks the AI first. Plain walls are the hard case for this model (it is trained on
     * objects), so when it doesn't return a wall-sized area the smart fill takes over.
     */
    override suspend fun regionAt(x: Int, y: Int): BooleanArray? = withContext(Dispatchers.Default) {
        val w = photo.width
        val h = photo.height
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

    override fun close() { segmenter?.close(); segmenter = null }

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
    override suspend fun regionAt(x: Int, y: Int): BooleanArray? =
        regions.firstOrNull { it[y * w + x] }
}
