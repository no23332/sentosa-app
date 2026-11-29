package ro.sentosa.app.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ro.sentosa.app.AppContainer
import ro.sentosa.app.R
import ro.sentosa.app.designsystem.components.BouncyBadge
import ro.sentosa.app.designsystem.components.LocalDarkTop
import ro.sentosa.app.designsystem.components.SentosaIcons
import ro.sentosa.app.designsystem.components.StatusBarScrim
import ro.sentosa.app.designsystem.splash.BlobGenerator
import ro.sentosa.app.designsystem.splash.SplashHost
import ro.sentosa.app.designsystem.splash.paintSplash
import ro.sentosa.app.designsystem.theme.Lato
import ro.sentosa.app.designsystem.theme.SentosaColors
import ro.sentosa.app.feature.about.AboutScreen
import ro.sentosa.app.feature.cart.CartScreen
import ro.sentosa.app.feature.cart.ConfirmationScreen
import ro.sentosa.app.feature.contact.ContactScreen
import ro.sentosa.app.feature.home.HomeScreen
import ro.sentosa.app.feature.shop.ProductScreen
import ro.sentosa.app.feature.shop.ShopScreen
import ro.sentosa.app.feature.visualizer.VisualizerScreen
import kotlin.random.Random

object Routes {
    const val HOME = "home"
    const val ABOUT = "about"
    const val SHOP = "shop"
    const val CONTACT = "contact"
    const val CART = "cart"
    const val PRODUCT = "product/{id}"
    const val VISUALIZER = "visualizer?product={product}"
    const val DONE = "done/{order}"

    fun product(id: String) = "product/$id"
    fun visualizer(productId: String? = null) = if (productId == null) "visualizer" else "visualizer?product=$productId"
    fun done(order: String) = "done/$order"
}

private enum class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Home(Routes.HOME, R.string.tab_home, SentosaIcons.Home),
    About(Routes.ABOUT, R.string.tab_about, SentosaIcons.About),
    Shop(Routes.SHOP, R.string.tab_shop, SentosaIcons.Shop),
    Contact(Routes.CONTACT, R.string.tab_contact, SentosaIcons.Contact),
    Cart(Routes.CART, R.string.tab_cart, SentosaIcons.Cart),
}

@Composable
fun SentosaApp(container: AppContainer, showIntro: Boolean) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val cartCount = container.cart.items.collectAsStateWithLifecycle().value.sumOf { it.qty }
    var introDone by rememberSaveable { mutableStateOf(!showIntro) }
    val darkTop = remember { mutableStateOf(false) }

    SplashHost {
      CompositionLocalProvider(LocalDarkTop provides darkTop) {
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                if (route?.startsWith("done") != true) {
                    BottomBar(currentRoute = route, cartCount = cartCount) { tab -> nav.navigateTab(tab.route) }
                }
            },
            containerColor = Color.White,
        ) { padding ->
            NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
                composable(Routes.HOME) {
                    HomeScreen(
                        onShop = { nav.navigateTab(Routes.SHOP) },
                        onVisualizer = { nav.navigate(Routes.visualizer()) },
                    )
                }
                composable(Routes.ABOUT) { AboutScreen() }
                composable(Routes.SHOP) {
                    ShopScreen(container, onProduct = { nav.navigate(Routes.product(it)) })
                }
                composable(Routes.CONTACT) { ContactScreen() }
                composable(Routes.CART) {
                    CartScreen(
                        container,
                        onShop = { nav.navigateTab(Routes.SHOP) },
                        onOrderPlaced = { number -> nav.navigate(Routes.done(number)) { popUpTo(Routes.CART) { inclusive = false } } },
                    )
                }
                composable(Routes.PRODUCT, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                    ProductScreen(
                        container,
                        productId = entry.arguments?.getString("id").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onTryOnWall = { nav.navigate(Routes.visualizer(it)) },
                    )
                }
                composable(
                    Routes.VISUALIZER,
                    arguments = listOf(navArgument("product") { type = NavType.StringType; nullable = true; defaultValue = null }),
                ) { entry ->
                    VisualizerScreen(container, initialProductId = entry.arguments?.getString("product"), onBack = { nav.popBackStack() })
                }
                composable(Routes.DONE, arguments = listOf(navArgument("order") { type = NavType.StringType })) { entry ->
                    ConfirmationScreen(
                        orderNumber = entry.arguments?.getString("order").orEmpty(),
                        onBackToShop = { nav.navigateTab(Routes.SHOP) },
                    )
                }
            }
        }
        StatusBarScrim(darkTop)
      }
        if (!introDone) IntroOverlay { introDone = true }
    }
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomBar(currentRoute: String?, cartCount: Int, onSelect: (Tab) -> Unit) {
    val activeTab = when {
        currentRoute == null -> Tab.Home
        currentRoute.startsWith("product") || currentRoute.startsWith("visualizer") -> Tab.Shop
        else -> Tab.entries.firstOrNull { it.route == currentRoute } ?: Tab.Home
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(SentosaColors.Dark)
            .navigationBarsPadding()
            .height(66.dp),
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == activeTab
            val tint = if (on) Color.White else Color.White.copy(alpha = 0.55f)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .paintSplash()
                    .clickable { onSelect(tab) },
                contentAlignment = Alignment.Center,
            ) {
                if (on) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .size(width = 28.dp, height = 3.dp)
                            .background(SentosaColors.Red),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box {
                        Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(23.dp))
                        if (tab == Tab.Cart) BouncyBadge(cartCount, Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-6).dp))
                    }
                    Text(stringResource(tab.label), color = tint, fontFamily = Lato, fontSize = 10.5.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/** Launch animation: the white SENTOSA logo on red, then the paint shrinks away to reveal the app. */
@Composable
private fun IntroOverlay(onFinished: () -> Unit) {
    val shrink = remember { Animatable(1f) }
    val logoAlpha = remember { Animatable(1f) }
    val blob = remember { BlobGenerator.blob(Random(3)) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(650)
        logoAlpha.animateTo(0f, tween(250))
        shrink.animateTo(0f, tween(650, easing = FastOutSlowInEasing))
        onFinished()
    }
    Box(Modifier.fillMaxSize().clickable(enabled = false) {}) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.maxDimension * 3.2f * shrink.value
            translate(size.width / 2, size.height / 2) {
                scale(s, pivot = Offset.Zero) { drawPath(blob, SentosaColors.Red) }
            }
        }
        Image(
            painterResource(R.drawable.logo),
            contentDescription = "Sentosa",
            colorFilter = ColorFilter.tint(Color.White),
            modifier = Modifier.align(Alignment.Center).width(220.dp).alpha(logoAlpha.value),
        )
    }
}
