package ro.sentosa.app.feature.visualizer

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ro.sentosa.app.R
import ro.sentosa.app.data.cart.CartRepository
import ro.sentosa.app.data.catalog.CatalogRepository
import ro.sentosa.app.data.catalog.ProductIds
import ro.sentosa.app.data.catalog.Swatch
import ro.sentosa.app.designsystem.paint.Wallpapers
import ro.sentosa.app.feature.shop.cartItem
import kotlin.math.max

enum class EditMode { Paint, Extend, Erase }

/** One painted wall: its (soft-edged) mask and what is on it. */
class WallLayer(
    val id: Int,
    val hard: BooleanArray,
    val alpha: ByteArray,
    val bounds: IntArray,
    val meanLum: Float,
    val swatch: Swatch,
    @StringRes val nameRes: Int?,
    val number: Int,
)

data class VizUiState(
    val photo: Bitmap? = null,
    val photoImage: ImageBitmap? = null,
    val rendered: ImageBitmap? = null,
    val selectionOverlay: ImageBitmap? = null,
    val layers: List<WallLayer> = emptyList(),
    val selectedId: Int? = null,
    val palette: List<Swatch> = emptyList(),
    val wallpapers: List<Swatch> = emptyList(),
    val current: Swatch? = null,
    val wallpaperTab: Boolean = false,
    val mode: EditMode = EditMode.Paint,
    val preparing: Boolean = false,
    val busy: Boolean = false,
    @StringRes val message: Int? = null,
    val canUndo: Boolean = false,
) {
    val selected: WallLayer? get() = layers.firstOrNull { it.id == selectedId }
}

class VisualizerViewModel(
    private val app: Application,
    private val catalog: CatalogRepository,
    private val cart: CartRepository,
    initialProductId: String?,
) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(VizUiState())
    val state: StateFlow<VizUiState> = _state.asStateFlow()

    private var finder: WallFinder? = null
    private var pixels = IntArray(0)
    private var lum = FloatArray(0)
    private var w = 0
    private var h = 0
    private var nextId = 1
    private val history = ArrayDeque<Pair<List<WallLayer>, Int?>>()
    private var renderJob: Job? = null

    init {
        viewModelScope.launch {
            val palette = catalog.palette()
            val wallpapers = catalog.wallpapers()
            val wallpaperFirst = initialProductId == ProductIds.WALLPAPER
            _state.update {
                it.copy(
                    palette = palette, wallpapers = wallpapers,
                    current = if (wallpaperFirst) wallpapers.firstOrNull() else palette.firstOrNull(),
                    wallpaperTab = wallpaperFirst,
                )
            }
        }
    }

    // ---- loading a photo ---------------------------------------------------------------

    fun loadUri(uri: Uri) = viewModelScope.launch {
        _state.update { it.copy(preparing = true, message = null) }
        val bmp = withContext(Dispatchers.IO) { PhotoIO.load(app, uri) }
        if (bmp == null) {
            _state.update { it.copy(preparing = false, message = R.string.viz_error) }
            return@launch
        }
        val mp = MediaPipeWallFinder(app, bmp)
        mp.warmUp()
        start(bmp, mp, emptyList())
    }

    fun loadSample() = viewModelScope.launch {
        _state.update { it.copy(preparing = true, message = null) }
        val (bmp, masks) = withContext(Dispatchers.Default) { SampleRoom.photo() to SampleRoom.wallMasks() }
        // the sample starts with two walls already painted, as in the mockup
        val palette = _state.value.palette
        val preset = listOfNotNull(
            palette.firstOrNull { it.id == "salvie" }?.let { Triple(masks[3], it, SampleRoom.walls[3].name) },
            palette.firstOrNull { it.id == "rosu" }?.let { Triple(masks[2], it, SampleRoom.walls[2].name) },
        )
        start(bmp, KnownRegionsFinder(masks, SampleRoom.W), preset, sampleNames = masks.mapIndexed { i, m -> m to SampleRoom.walls[i].name })
    }

    private var sampleNames: List<Pair<BooleanArray, Int>> = emptyList()

    private suspend fun start(
        bmp: Bitmap,
        newFinder: WallFinder,
        preset: List<Triple<BooleanArray, Swatch, Int>>,
        sampleNames: List<Pair<BooleanArray, Int>> = emptyList(),
    ) {
        finder?.close()
        finder = newFinder
        this.sampleNames = sampleNames
        w = bmp.width; h = bmp.height
        withContext(Dispatchers.Default) {
            pixels = IntArray(w * h).also { bmp.getPixels(it, 0, w, 0, 0, w, h) }
            lum = RoomPainter.luminance(pixels)
        }
        history.clear()
        nextId = 1
        val layers = withContext(Dispatchers.Default) { preset.map { (m, s, name) -> makeLayer(m, s, name) } }
        _state.update {
            it.copy(
                photo = bmp, photoImage = bmp.asImageBitmap(), layers = layers,
                selectedId = layers.lastOrNull()?.id, preparing = false, canUndo = false, mode = EditMode.Paint,
            )
        }
        rerender()
    }

    fun reset() {
        finder?.close(); finder = null
        history.clear()
        _state.update { it.copy(photo = null, photoImage = null, rendered = null, selectionOverlay = null, layers = emptyList(), selectedId = null) }
    }

    // ---- editing -------------------------------------------------------------------------

    fun setTab(wallpaper: Boolean) = _state.update {
        it.copy(wallpaperTab = wallpaper, current = if (wallpaper) it.wallpapers.firstOrNull() else it.palette.firstOrNull())
    }

    fun setMode(mode: EditMode) = _state.update { it.copy(mode = mode, message = null) }

    fun clearMessage() = _state.update { it.copy(message = null) }

    /** Picking a colour or wallpaper puts it on the selected wall. */
    fun chooseSwatch(s: Swatch) {
        _state.update { it.copy(current = s) }
        val sel = _state.value.selected ?: return
        if (sel.swatch.id == s.id) return
        commit(_state.value.layers.map { if (it.id == sel.id) it.copyWith(swatch = s) else it }, sel.id)
    }

    /** A tap on the photo at pixel ([x], [y]). Returns the colour to splash, or null. */
    fun tap(x: Int, y: Int) {
        val st = _state.value
        if (st.photo == null || st.busy || x !in 0 until w || y !in 0 until h) return
        val i = y * w + x
        val current = st.current ?: return
        val hit = st.layers.lastOrNull { it.hard[i] }

        when (st.mode) {
            EditMode.Paint -> {
                if (hit != null) {
                    val layers = if (hit.swatch.id == current.id) st.layers else st.layers.map { if (it.id == hit.id) it.copyWith(swatch = current) else it }
                    if (layers === st.layers) _state.update { it.copy(selectedId = hit.id) }.also { rerender(selectionOnly = true) }
                    else commit(layers, hit.id)
                    return
                }
                findRegion(x, y) { region ->
                    val layer = makeLayer(region, current, nameFor(region))
                    commit(st.layers + layer, layer.id)
                }
            }
            EditMode.Extend -> {
                val sel = st.selected
                if (sel == null) { setMode(EditMode.Paint); tap(x, y); return }
                findRegion(x, y) { region ->
                    val merged = BooleanArray(region.size) { region[it] || sel.hard[it] }
                    val others = st.layers.filter { it.id != sel.id }.map { it.minus(region) }
                    commit(others.filterNotNull() + makeLayer(merged, sel.swatch, sel.nameRes, sel.id, sel.number), sel.id)
                }
            }
            EditMode.Erase -> {
                val target = hit ?: return
                findRegion(x, y, preferObject = true) { region ->
                    // never wipe (almost) the whole wall in one tap: that is not what erasing means
                    val inTarget = target.hard.indices.count { target.hard[it] && region[it] }
                    if (inTarget > target.hard.count { it } * 0.8) {
                        _state.update { it.copy(message = R.string.viz_seg_error) }
                        return@findRegion
                    }
                    val layers = st.layers.mapNotNull { if (it.id == target.id) it.minus(region) else it }
                    commit(layers, layers.firstOrNull { it.id == target.id }?.id)
                }
            }
        }
    }

    private fun findRegion(x: Int, y: Int, preferObject: Boolean = false, onFound: suspend (BooleanArray) -> Unit) {
        val f = finder ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            val region = f.regionAt(x, y, preferObject)
            if (region == null) {
                _state.update { it.copy(busy = false, message = R.string.viz_seg_error) }
            } else {
                withContext(Dispatchers.Default) { onFound(region) }
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun undo() {
        val (layers, sel) = history.removeLastOrNull() ?: return
        _state.update { it.copy(layers = layers, selectedId = sel, canUndo = history.isNotEmpty()) }
        rerender()
    }

    private fun commit(layers: List<WallLayer>, selectedId: Int?) {
        val st = _state.value
        history.addLast(st.layers to st.selectedId)
        if (history.size > 30) history.removeFirst()
        _state.update { it.copy(layers = layers, selectedId = selectedId, canUndo = true) }
        rerender()
    }

    /** Adds the paint (2,5 L) or wallpaper (1 roll) on the selected wall to the cart. */
    fun addSelectedToCart(): Boolean {
        val sw = _state.value.selected?.swatch ?: _state.value.current ?: return false
        viewModelScope.launch {
            val product = catalog.product(if (sw.isWallpaper) ProductIds.WALLPAPER else ProductIds.WALL_PAINT) ?: return@launch
            val size = product.sizes.getOrNull(if (sw.isWallpaper) 0 else 1) ?: product.sizes.first()
            cart.add(cartItem(product, sw, size, 1))
        }
        return true
    }

    /** The painted photo, for saving and sharing. */
    fun renderedBitmap(): Bitmap? {
        val px = currentRender ?: return null
        return createBitmap(w, h).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    // ---- rendering -----------------------------------------------------------------------

    private var currentRender: IntArray? = null

    private fun rerender(selectionOnly: Boolean = false) {
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val st = _state.value
            val (rendered, overlay) = withContext(Dispatchers.Default) {
                val tileSize = max(24, w / 12)
                val out = if (selectionOnly && currentRender != null) currentRender!! else RoomPainter.render(
                    pixels, lum, w,
                    st.layers.map { l ->
                        RoomPainter.Layer(
                            l.alpha, l.bounds, l.meanLum,
                            if (l.swatch.isWallpaper) {
                                val t = Wallpapers.tile(l.swatch.pattern!!, tileSize)
                                val tp = IntArray(tileSize * tileSize).also { t.getPixels(it, 0, tileSize, 0, 0, tileSize, tileSize) }
                                RoomPainter.Fill(null, RoomPainter.Tile(tp, tileSize, tileSize))
                            } else RoomPainter.Fill(l.swatch.hex, null),
                        )
                    },
                )
                val sel = st.selected
                val overlayBmp = sel?.let {
                    createBitmap(w, h).apply { setPixels(RoomPainter.selectionOverlay(it.alpha), 0, w, 0, 0, w, h) }
                }
                out to overlayBmp
            }
            currentRender = rendered
            val bmp = createBitmap(w, h).apply { setPixels(rendered, 0, w, 0, 0, w, h) }
            _state.update { it.copy(rendered = bmp.asImageBitmap(), selectionOverlay = overlay?.asImageBitmap()) }
        }
    }

    // ---- layers --------------------------------------------------------------------------

    private fun nameFor(region: BooleanArray): Int? {
        if (sampleNames.isEmpty()) return null
        return sampleNames.maxByOrNull { (m, _) -> var n = 0; for (i in m.indices) if (m[i] && region[i]) n++; n }?.second
    }

    private fun makeLayer(mask: BooleanArray, swatch: Swatch, nameRes: Int?, id: Int = nextId++, number: Int = id): WallLayer {
        val alpha = RoomPainter.feather(mask, w, h, radius = max(1, w / 450))
        return WallLayer(
            id = id, hard = mask, alpha = alpha,
            bounds = RoomPainter.bounds(alpha, w, h) ?: intArrayOf(0, 0, 0, 0),
            meanLum = RoomPainter.meanLuminance(mask, lum),
            swatch = swatch, nameRes = nameRes, number = number,
        )
    }

    private fun WallLayer.copyWith(swatch: Swatch) = WallLayer(id, hard, alpha, bounds, meanLum, swatch, nameRes, number)

    /** This layer without [region]; null if nothing is left. */
    private fun WallLayer.minus(region: BooleanArray): WallLayer? {
        var changed = false
        val m = BooleanArray(hard.size) { val keep = hard[it] && !region[it]; if (hard[it] && !keep) changed = true; keep }
        if (!changed) return this
        if (m.none { it }) return null
        return makeLayer(m, swatch, nameRes, id, number)
    }

    override fun onCleared() {
        finder?.close()
        super.onCleared()
    }
}
