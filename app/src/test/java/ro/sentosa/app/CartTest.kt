package ro.sentosa.app

import org.junit.Assert.assertEquals
import org.junit.Test
import ro.sentosa.app.data.cart.CartItem
import ro.sentosa.app.data.cart.Pricing
import ro.sentosa.app.designsystem.components.formatLei
import ro.sentosa.app.feature.shop.fold

class CartTest {
    private fun item(priceBani: Long, qty: Int) = CartItem(
        "p", "n", "n", "can", 0, null, null, null, null, null, "1 L", priceBani, qty,
    )

    @Test
    fun deliveryIsChargedUnder300Lei() {
        val items = listOf(item(8990, 1), item(749, 2))
        assertEquals(10488, Pricing.subtotal(items))
        assertEquals(Pricing.DELIVERY_BANI, Pricing.delivery(items))
        assertEquals(10488 + 1999, Pricing.total(items))
    }

    @Test
    fun deliveryIsFreeFrom300Lei() {
        val items = listOf(item(16490, 2))
        assertEquals(0, Pricing.delivery(items))
    }

    @Test
    fun emptyCartCostsNothing() {
        assertEquals(0, Pricing.total(emptyList()))
    }

    @Test
    fun pricesUseRomanianFormat() {
        assertEquals("89,90 lei", formatLei(8990))
        assertEquals("1.234,50 lei", formatLei(123450))
    }

    @Test
    fun searchIgnoresDiacriticsAndCase() {
        assertEquals("pensula profesionala", "Pensulă Profesională".fold())
        assertEquals("sapca", "ȘAPCĂ".fold())
    }
}
