package ro.sentosa.app.data.cart

import kotlinx.coroutines.flow.StateFlow

/** One line in the cart. Prices are in bani (1 leu = 100 bani) so totals never round wrongly. */
data class CartItem(
    val productId: String,
    val nameRo: String,
    val nameEn: String,
    val art: String,
    val color: Int,
    val swatchId: String?,
    val swatchRo: String?,
    val swatchEn: String?,
    val swatchHex: Int?,
    val swatchPattern: String?,
    val sizeLabel: String,
    val unitPriceBani: Long,
    val qty: Int,
) {
    val key: String get() = "$productId|${swatchId.orEmpty()}|$sizeLabel"
    val lineTotalBani: Long get() = unitPriceBani * qty
    fun name(english: Boolean) = if (english) nameEn else nameRo
    fun swatchName(english: Boolean) = if (english) swatchEn else swatchRo
}

interface CartRepository {
    val items: StateFlow<List<CartItem>>
    fun add(item: CartItem)
    fun setQty(key: String, qty: Int)
    fun remove(key: String)
    fun clear()
}

object Pricing {
    const val DELIVERY_BANI = 1999L
    const val FREE_DELIVERY_FROM_BANI = 30000L

    fun subtotal(items: List<CartItem>) = items.sumOf { it.lineTotalBani }
    fun delivery(items: List<CartItem>): Long {
        val sub = subtotal(items)
        return if (sub == 0L || sub >= FREE_DELIVERY_FROM_BANI) 0L else DELIVERY_BANI
    }
    fun total(items: List<CartItem>) = subtotal(items) + delivery(items)
}
