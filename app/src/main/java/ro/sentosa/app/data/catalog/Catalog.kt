package ro.sentosa.app.data.catalog

import androidx.annotation.StringRes
import ro.sentosa.app.R

/** A paint colour (hex) or a wallpaper (pattern). */
data class Swatch(
    val id: String,
    val nameRo: String,
    val nameEn: String,
    val hex: Int? = null,
    val pattern: String? = null,
) {
    val isWallpaper: Boolean get() = pattern != null
    fun name(english: Boolean) = if (english) nameEn else nameRo
}

data class SizeOption(val label: String, val priceBani: Long)

enum class Category(val id: String, @StringRes val label: Int) {
    PAINTS("paints", R.string.cat_paints),
    PIGMENTS("pigments", R.string.cat_pigments),
    BRUSHES("brushes", R.string.cat_brushes),
    ADHESIVES("adhesives", R.string.cat_adhesives),
    TOOLS("tools", R.string.cat_tools),
    PROTECTION("protection", R.string.cat_protection),
    WALLPAPER("wallpaper", R.string.cat_wallpaper);

    companion object {
        fun of(id: String) = entries.firstOrNull { it.id == id } ?: TOOLS
    }
}

data class Product(
    val id: String,
    val category: Category,
    /** Which drawing to use: can, tube, brush, roller, tray, cartridge, tape, tool, cutter, gloves, sheet, wallroll */
    val art: String,
    val color: Int,
    val tag: String?,
    val nameRo: String,
    val nameEn: String,
    val descRo: String,
    val descEn: String,
    val swatches: List<Swatch>,
    val sizes: List<SizeOption>,
    /** Can be tried on a wall in the room painter. */
    val visualizer: Boolean,
) {
    fun name(english: Boolean) = if (english) nameEn else nameRo
    fun desc(english: Boolean) = if (english) descEn else descRo
    val fromPriceBani: Long get() = sizes.minOf { it.priceBani }
}

/**
 * Where products come from. v1 reads a JSON file in the app; a future version can
 * load from an online database without the screens changing.
 */
interface CatalogRepository {
    suspend fun products(): List<Product>
    suspend fun product(id: String): Product?
    suspend fun palette(): List<Swatch>
    suspend fun wallpapers(): List<Swatch>
}

object ProductIds {
    const val WALL_PAINT = "p-lavabila-int"
    const val WALLPAPER = "p-tapet"
}
