package ro.sentosa.app.feature.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ro.sentosa.app.data.cart.CartItem
import ro.sentosa.app.data.cart.CartRepository
import ro.sentosa.app.data.catalog.CatalogRepository
import ro.sentosa.app.data.catalog.Category
import ro.sentosa.app.data.catalog.Product
import ro.sentosa.app.data.catalog.SizeOption
import ro.sentosa.app.data.catalog.Swatch
import java.text.Normalizer

data class ShopUiState(
    val all: List<Product> = emptyList(),
    val category: Category? = null,
    val query: String = "",
    val refreshing: Boolean = false,
) {
    val visible: List<Product>
        get() {
            val q = query.trim().fold()
            return all.filter { p ->
                (category == null || p.category == category) &&
                    (q.isEmpty() || p.nameRo.fold().contains(q) || p.nameEn.fold().contains(q))
            }
        }
    val categories: List<Category> get() = Category.entries.filter { c -> all.any { it.category == c } }
}

/** Lower-case and without diacritics, so "vopsea" finds "Vopsea" and "pensula" finds "Pensulă". */
internal fun String.fold(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

class ShopViewModel(private val catalog: CatalogRepository, private val cart: CartRepository) : ViewModel() {
    private val _state = MutableStateFlow(ShopUiState())
    val state: StateFlow<ShopUiState> = _state.asStateFlow()

    init { load() }

    private fun load() = viewModelScope.launch {
        _state.update { it.copy(all = catalog.products()) }
    }

    fun setCategory(c: Category?) = _state.update { it.copy(category = c) }
    fun setQuery(q: String) = _state.update { it.copy(query = q) }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(refreshing = true) }
        _state.update { it.copy(all = catalog.products()) }
        delay(900) // long enough to enjoy the paint drop
        _state.update { it.copy(refreshing = false) }
    }

    /** Quick add from the grid: first colour (if any), smallest size. */
    fun quickAdd(p: Product) = cart.add(cartItem(p, p.swatches.firstOrNull(), p.sizes.first(), 1))
}

fun cartItem(p: Product, swatch: Swatch?, size: SizeOption, qty: Int) = CartItem(
    productId = p.id,
    nameRo = p.nameRo,
    nameEn = p.nameEn,
    art = p.art,
    color = p.color,
    swatchId = swatch?.id,
    swatchRo = swatch?.nameRo,
    swatchEn = swatch?.nameEn,
    swatchHex = swatch?.hex,
    swatchPattern = swatch?.pattern,
    sizeLabel = size.label,
    unitPriceBani = size.priceBani,
    qty = qty,
)
