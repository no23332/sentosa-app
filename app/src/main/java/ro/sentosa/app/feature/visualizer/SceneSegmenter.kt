package ro.sentosa.app.feature.visualizer

import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.scale
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Room understanding: labels every pixel of a photo as wall, floor, ceiling, bed…
 *
 * Model: DeepLabV3+ MobileNetV2 trained on ADE20K (MLPerf Mobile v0.7, MediaTek,
 * Apache 2.0), quantised to uint8, 512×512 input. It knows the 31 most common ADE20K
 * classes plus "other" (0), numbered as in ADE20K.
 */
class SceneSegmenter(context: Context) : AutoCloseable {

    private val interpreter: Interpreter = run {
        val fd = context.assets.openFd(MODEL)
        val buffer = FileInputStream(fd.fileDescriptor).channel.use {
            it.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        }
        Interpreter(buffer, Interpreter.Options().apply { numThreads = 4 })
    }

    /**
     * One class number per photo pixel (row by row). A wide photo would waste a third of the
     * model's 512×512 input, so it is read as overlapping squares, each getting the full
     * resolution; every pixel takes its answer from the square whose centre is nearest.
     */
    fun labels(photo: Bitmap): ByteArray {
        val w = photo.width
        val h = photo.height
        val long = max(w, h)
        val short = minOf(w, h)
        if (long <= short * 1.15f) return labelsOf(photo)
        val horizontal = w >= h
        val n = kotlin.math.ceil(long / (short * 0.8f)).toInt().coerceAtLeast(2)
        val starts = IntArray(n) { ((long - short).toLong() * it / (n - 1)).toInt() }
        val out = ByteArray(w * h)
        for ((i, st) in starts.withIndex()) {
            val crop = if (horizontal) Bitmap.createBitmap(photo, st, 0, short, short)
            else Bitmap.createBitmap(photo, 0, st, short, short)
            val lab = labelsOf(crop)
            if (crop !== photo) crop.recycle()
            // this square owns the pixels closer to its centre than to its neighbours'
            val from = if (i == 0) 0 else (starts[i - 1] + st) / 2 + short / 2
            val to = if (i == n - 1) long else (st + starts[i + 1]) / 2 + short / 2
            for (a in from until to) for (b in 0 until short) {
                val (x, y) = if (horizontal) a to b else b to a
                val (cx, cy) = if (horizontal) (a - st) to b else b to (a - st)
                out[y * w + x] = lab[cy * short + cx]
            }
        }
        return out
    }

    private fun labelsOf(photo: Bitmap): ByteArray {
        val w = photo.width
        val h = photo.height
        val inTensor = interpreter.getInputTensor(0)
        val size = inTensor.shape()[1]
        // keep the proportions: the photo fills the top-left, the rest is neutral grey
        val k = size / max(w, h).toFloat()
        val sw = (w * k).roundToInt().coerceIn(1, size)
        val sh = (h * k).roundToInt().coerceIn(1, size)
        val scaled = photo.scale(sw, sh)
        val px = IntArray(sw * sh).also { scaled.getPixels(it, 0, sw, 0, 0, sw, sh) }
        if (scaled !== photo) scaled.recycle()

        val isFloat = inTensor.dataType() == DataType.FLOAT32
        val input = ByteBuffer.allocateDirect(size * size * 3 * (if (isFloat) 4 else 1)).order(ByteOrder.nativeOrder())
        for (y in 0 until size) for (x in 0 until size) {
            val c = if (x < sw && y < sh) px[y * sw + x] else 0xFF808080.toInt()
            for (shift in intArrayOf(16, 8, 0)) {
                val v = (c shr shift) and 0xFF
                if (isFloat) input.putFloat((v - 127.5f) / 127.5f) else input.put(v.toByte())
            }
        }
        input.rewind()

        val outTensor = interpreter.getOutputTensor(0)
        val output = ByteBuffer.allocateDirect(outTensor.numBytes()).order(ByteOrder.nativeOrder())
        interpreter.run(input, output)
        output.rewind()
        val small = decode(output, outTensor.shape(), outTensor.dataType(), size)

        // back to photo resolution (nearest neighbour)
        val out = ByteArray(w * h)
        for (y in 0 until h) {
            val ly = (y * k).toInt().coerceAtMost(sh - 1)
            for (x in 0 until w) {
                val lx = (x * k).toInt().coerceAtMost(sw - 1)
                out[y * w + x] = small[ly * size + lx].toByte()
            }
        }
        return out
    }

    /** Works for both "class per pixel" and "score per class" outputs. */
    private fun decode(buf: ByteBuffer, shape: IntArray, type: DataType, size: Int): IntArray {
        val n = size * size
        val channels = if (shape.size == 4) shape[3] else 1
        val out = IntArray(n)
        if (channels > 1) {
            for (i in 0 until n) {
                var best = 0
                var bestV = Float.NEGATIVE_INFINITY
                for (c in 0 until channels) {
                    val v = when (type) {
                        DataType.FLOAT32 -> buf.getFloat()
                        DataType.INT8 -> buf.get().toFloat()
                        else -> (buf.get().toInt() and 0xFF).toFloat()
                    }
                    if (v > bestV) { bestV = v; best = c }
                }
                out[i] = best
            }
        } else {
            for (i in 0 until n) {
                out[i] = when (type) {
                    DataType.INT64 -> buf.getLong().toInt()
                    DataType.INT32 -> buf.getInt()
                    DataType.FLOAT32 -> buf.getFloat().toInt()
                    else -> buf.get().toInt() and 0xFF
                }
            }
        }
        return out
    }

    override fun close() = interpreter.close()

    companion object {
        const val MODEL = "ade20k_deeplabv3_q.tflite"
        const val WALL = 1
        const val FLOOR = 4
        const val CEILING = 6
    }
}
