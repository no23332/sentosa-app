package ro.sentosa.app.data.order

import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import ro.sentosa.app.data.cart.CartItem
import ro.sentosa.app.data.cart.CartJson
import ro.sentosa.app.data.cart.Pricing
import kotlin.random.Random

enum class PaymentMethod { CASH_ON_DELIVERY, CARD_DEMO }

data class Customer(val name: String, val phone: String, val address: String)

data class Order(
    val number: String,
    val createdAtMillis: Long,
    val items: List<CartItem>,
    val subtotalBani: Long,
    val deliveryBani: Long,
    val totalBani: Long,
    val customer: Customer,
    val payment: PaymentMethod,
)

/**
 * Places orders. v1 only saves a demo order on the phone; a future version sends it
 * to an online database (see ARCHITECTURE.md, section 8).
 */
interface OrderRepository {
    suspend fun place(items: List<CartItem>, customer: Customer, payment: PaymentMethod): Order
    fun history(): List<Order>
}

class LocalOrderRepository(private val prefs: SharedPreferences) : OrderRepository {

    override suspend fun place(items: List<CartItem>, customer: Customer, payment: PaymentMethod): Order {
        val order = Order(
            number = "SE-" + Random.nextInt(10000, 99999),
            createdAtMillis = System.currentTimeMillis(),
            items = items,
            subtotalBani = Pricing.subtotal(items),
            deliveryBani = Pricing.delivery(items),
            totalBani = Pricing.total(items),
            customer = customer,
            payment = payment,
        )
        val arr = runCatching { JSONArray(prefs.getString(KEY, "[]")) }.getOrDefault(JSONArray())
        arr.put(encode(order))
        prefs.edit { putString(KEY, arr.toString()) }
        return order
    }

    override fun history(): List<Order> = runCatching {
        val arr = JSONArray(prefs.getString(KEY, "[]"))
        (0 until arr.length()).map { decode(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun encode(o: Order) = JSONObject().apply {
        put("number", o.number); put("createdAt", o.createdAtMillis)
        put("items", CartJson.encode(o.items))
        put("subtotal", o.subtotalBani); put("delivery", o.deliveryBani); put("total", o.totalBani)
        put("name", o.customer.name); put("phone", o.customer.phone); put("address", o.customer.address)
        put("payment", o.payment.name)
    }

    private fun decode(j: JSONObject) = Order(
        number = j.getString("number"),
        createdAtMillis = j.getLong("createdAt"),
        items = CartJson.decode(j.getJSONArray("items")),
        subtotalBani = j.getLong("subtotal"),
        deliveryBani = j.getLong("delivery"),
        totalBani = j.getLong("total"),
        customer = Customer(j.getString("name"), j.getString("phone"), j.getString("address")),
        payment = PaymentMethod.valueOf(j.getString("payment")),
    )

    private companion object {
        const val KEY = "orders_v1"
    }
}
