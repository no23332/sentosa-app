package ro.sentosa.app

import android.app.Application
import android.content.Context
import ro.sentosa.app.data.cart.CartRepository
import ro.sentosa.app.data.cart.LocalCartRepository
import ro.sentosa.app.data.catalog.CatalogRepository
import ro.sentosa.app.data.catalog.LocalCatalogRepository
import ro.sentosa.app.data.order.LocalOrderRepository
import ro.sentosa.app.data.order.OrderRepository

/**
 * The one place that decides where data lives. To move to an online database later,
 * swap these Local* classes for Remote* ones; nothing else changes.
 */
class AppContainer(context: Context) {
    private val prefs = context.getSharedPreferences("sentosa", Context.MODE_PRIVATE)
    val catalog: CatalogRepository = LocalCatalogRepository(context)
    val cart: CartRepository = LocalCartRepository(prefs)
    val orders: OrderRepository = LocalOrderRepository(prefs)
}

class SentosaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Public contact details and links used across the app. */
object SentosaInfo {
    const val CONTACT_EMAIL = "b.miclea@yahoo.com"
    const val B2B_URL = "https://b2b.sentosa.ro/"
    const val FACEBOOK_URL = "https://www.facebook.com/sentosaeurope"
    const val INSTAGRAM_URL = "https://instagram.com/sentosaeurope"
    const val WEBSITE_URL = "https://sentosaeurope.com"
    const val MAPS_URL = "https://www.google.com/maps/search/?api=1&query=Sentosa+Europe+Str.+Fabricii+de+Zah%C4%83r+109+Cluj-Napoca"
    const val YOUTUBE_VIDEO_ID = "iFlP3z5lnok"
}
