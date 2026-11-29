package ro.sentosa.app.data.catalog

import android.content.Context
import androidx.core.graphics.toColorInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Reads the demo catalogue from assets/products.json. */
class LocalCatalogRepository(private val context: Context) : CatalogRepository {

    private data class Data(val products: List<Product>, val palette: List<Swatch>, val wallpapers: List<Swatch>)

    private val mutex = Mutex()
    private var cache: Data? = null

    private suspend fun data(): Data = mutex.withLock {
        cache ?: withContext(Dispatchers.IO) {
            val text = context.assets.open("products.json").bufferedReader().use { it.readText() }
            parse(JSONObject(text))
        }.also { cache = it }
    }

    override suspend fun products() = data().products
    override suspend fun product(id: String) = data().products.firstOrNull { it.id == id }
    override suspend fun palette() = data().palette
    override suspend fun wallpapers() = data().wallpapers

    companion object {
        internal fun parseText(text: String) = parse(JSONObject(text)).products

        private fun parse(root: JSONObject): Data {
            val palette = root.getJSONArray("palette").objects().map {
                Swatch(it.getString("id"), it.getString("ro"), it.getString("en"), hex = it.getString("hex").toColorInt())
            }
            val wallpapers = root.getJSONArray("wallpapers").objects().map {
                Swatch(it.getString("id"), it.getString("ro"), it.getString("en"), pattern = it.getString("pattern"))
            }
            val products = root.getJSONArray("products").objects().map { p ->
                val swatches = when {
                    p.optBoolean("useAllColors") -> palette
                    p.optBoolean("useAllWallpapers") -> wallpapers
                    p.has("colors") -> p.getJSONArray("colors").strings().mapNotNull { id -> palette.firstOrNull { it.id == id } }
                    else -> emptyList()
                }
                Product(
                    id = p.getString("id"),
                    category = Category.of(p.getString("cat")),
                    art = p.getString("art"),
                    color = p.getString("color").toColorInt(),
                    tag = p.optString("tag").ifBlank { null },
                    nameRo = p.getString("ro"),
                    nameEn = p.getString("en"),
                    descRo = p.optString("descRo"),
                    descEn = p.optString("descEn"),
                    swatches = swatches,
                    sizes = p.getJSONArray("sizes").objects().map { SizeOption(it.getString("label"), it.getLong("price")) },
                    visualizer = p.optBoolean("visualizer"),
                )
            }
            return Data(products, palette, wallpapers)
        }

        private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
        private fun JSONArray.strings() = (0 until length()).map { getString(it) }
    }
}
