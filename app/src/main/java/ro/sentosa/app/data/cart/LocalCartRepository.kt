package ro.sentosa.app.data.cart

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Keeps the cart on the phone, so it survives closing the app. */
class LocalCartRepository(private val prefs: SharedPreferences) : CartRepository {

    private val _items = MutableStateFlow(load())
    override val items: StateFlow<List<CartItem>> = _items.asStateFlow()

    override fun add(item: CartItem) = update { list ->
        val existing = list.firstOrNull { it.key == item.key }
        if (existing == null) list + item
        else list.map { if (it.key == item.key) it.copy(qty = it.qty + item.qty) else it }
    }

    override fun setQty(key: String, qty: Int) = update { list ->
        if (qty <= 0) list.filterNot { it.key == key } else list.map { if (it.key == key) it.copy(qty = qty) else it }
    }

    override fun remove(key: String) = update { list -> list.filterNot { it.key == key } }

    override fun clear() = update { emptyList() }

    private fun update(block: (List<CartItem>) -> List<CartItem>) {
        val next = block(_items.value)
        _items.value = next
        prefs.edit { putString(KEY, CartJson.encode(next).toString()) }
    }

    private fun load(): List<CartItem> = runCatching {
        CartJson.decode(JSONArray(prefs.getString(KEY, "[]")))
    }.getOrDefault(emptyList())

    private companion object {
        const val KEY = "cart_v1"
    }
}

/** JSON (de)serialisation shared by the cart and the order history. */
object CartJson {
    fun encode(items: List<CartItem>) = JSONArray().apply {
        items.forEach { i ->
            put(JSONObject().apply {
                put("productId", i.productId); put("nameRo", i.nameRo); put("nameEn", i.nameEn)
                put("art", i.art); put("color", i.color)
                put("swatchId", i.swatchId); put("swatchRo", i.swatchRo); put("swatchEn", i.swatchEn)
                put("swatchHex", i.swatchHex); put("swatchPattern", i.swatchPattern)
                put("sizeLabel", i.sizeLabel); put("unitPriceBani", i.unitPriceBani); put("qty", i.qty)
            })
        }
    }

    fun decode(arr: JSONArray): List<CartItem> = (0 until arr.length()).map { idx ->
        val o = arr.getJSONObject(idx)
        CartItem(
            productId = o.getString("productId"),
            nameRo = o.getString("nameRo"),
            nameEn = o.getString("nameEn"),
            art = o.getString("art"),
            color = o.getInt("color"),
            swatchId = o.optStringOrNull("swatchId"),
            swatchRo = o.optStringOrNull("swatchRo"),
            swatchEn = o.optStringOrNull("swatchEn"),
            swatchHex = if (o.has("swatchHex") && !o.isNull("swatchHex")) o.getInt("swatchHex") else null,
            swatchPattern = o.optStringOrNull("swatchPattern"),
            sizeLabel = o.getString("sizeLabel"),
            unitPriceBani = o.getLong("unitPriceBani"),
            qty = o.getInt("qty"),
        )
    }

    private fun JSONObject.optStringOrNull(key: String) =
        if (has(key) && !isNull(key)) getString(key) else null
}
