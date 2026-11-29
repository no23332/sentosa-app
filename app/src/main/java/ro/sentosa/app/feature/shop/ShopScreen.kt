@file:OptIn(ExperimentalMaterial3Api::class)

package ro.sentosa.app.feature.shop

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ro.sentosa.app.AppContainer
import ro.sentosa.app.R
import ro.sentosa.app.data.catalog.Product
import ro.sentosa.app.designsystem.components.DemoBanner
import ro.sentosa.app.designsystem.components.SentosaChip
import ro.sentosa.app.designsystem.components.SentosaIcons
import ro.sentosa.app.designsystem.components.SentosaTextField
import ro.sentosa.app.designsystem.components.formatLei
import ro.sentosa.app.designsystem.paint.ProductArt
import ro.sentosa.app.designsystem.splash.SplashSize
import ro.sentosa.app.designsystem.splash.paintSplash
import ro.sentosa.app.designsystem.theme.Lato
import ro.sentosa.app.designsystem.theme.SentosaColors
import ro.sentosa.app.designsystem.theme.SentosaType
import ro.sentosa.app.designsystem.theme.isEnglish

@Composable
fun ShopScreen(container: AppContainer, onProduct: (String) -> Unit) {
    val vm: ShopViewModel = viewModel { ShopViewModel(container.catalog, container.cart) }
    val state by vm.state.collectAsStateWithLifecycle()
    val english = isEnglish()
    val pull = rememberPullToRefreshState()

    Column(Modifier.fillMaxSize()) {
        // Sticky header
        Column(Modifier.fillMaxWidth().background(Color.White).statusBarsPadding().padding(top = 18.dp)) {
            Text(stringResource(R.string.shop_title), style = SentosaType.H1, modifier = Modifier.padding(horizontal = 18.dp))
            Box(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                SentosaTextField(state.query, vm::setQuery, placeholder = stringResource(R.string.shop_search))
                Icon(SentosaIcons.Search, null, tint = SentosaColors.Muted, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).size(20.dp))
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { SentosaChip(stringResource(R.string.cat_all), state.category == null, { vm.setCategory(null) }) }
                items(state.categories) { c ->
                    SentosaChip(stringResource(c.label), state.category == c, { vm.setCategory(c) })
                }
            }
            Box(Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 10.dp)) { DemoBanner(stringResource(R.string.shop_demo)) }
        }

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { vm.refresh() },
            state = pull,
            modifier = Modifier.fillMaxSize(),
            indicator = { PaintDropIndicator(pull, state.refreshing) },
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.visible, key = { it.id }) { p ->
                    ProductCard(p, english, onOpen = { onProduct(p.id) }, onAdd = { vm.quickAdd(p) })
                }
                if (state.visible.isEmpty() && state.all.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Text(stringResource(R.string.shop_empty), style = SentosaType.Body, modifier = Modifier.padding(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductCard(p: Product, english: Boolean, onOpen: () -> Unit, onAdd: () -> Unit) {
    Column(
        Modifier
            .border(1.dp, SentosaColors.Divider)
            .background(Color.White)
            .clickable(onClick = onOpen),
    ) {
        Box(Modifier.fillMaxWidth().height(130.dp).background(SentosaColors.Soft), contentAlignment = Alignment.Center) {
            ProductArt(p.art, Color(p.color), Modifier.size(96.dp), pattern = p.swatches.firstOrNull()?.pattern, showLabel = true)
            p.tag?.let {
                Text(
                    it.uppercase(),
                    Modifier.align(Alignment.TopStart).padding(8.dp).background(SentosaColors.Dark).padding(horizontal = 6.dp, vertical = 3.dp),
                    color = Color.White, fontFamily = Lato, fontSize = 9.sp, letterSpacing = 1.sp,
                )
            }
        }
        Box(Modifier.fillMaxWidth().padding(10.dp)) {
            Column(Modifier.padding(end = 38.dp)) {
                Text(p.name(english), style = SentosaType.Small.copy(color = SentosaColors.Ink, fontSize = 12.5.sp), modifier = Modifier.heightIn(min = 34.dp))
                Text(formatLei(p.fromPriceBani), style = SentosaType.Price, modifier = Modifier.padding(top = 6.dp))
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(34.dp)
                    .paintSplash(Color(p.color), SplashSize.AddToCart)
                    .background(SentosaColors.Red)
                    .clickable(onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) { Text("+", color = Color.White, fontSize = 22.sp) }
        }
    }
}

/** Pull-to-refresh as a red paint drop that stretches, then falls. */
@Composable
private fun BoxScope.PaintDropIndicator(state: PullToRefreshState, refreshing: Boolean) {
    val fall by rememberInfiniteTransition(label = "drop").animateFloat(
        0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Restart), label = "fall",
    )
    val pull = state.distanceFraction.coerceIn(0f, 1.4f)
    if (pull <= 0f && !refreshing) return
    Canvas(Modifier.align(Alignment.TopCenter).size(width = 40.dp, height = 70.dp)) {
        val w = size.width
        val r = w * 0.22f
        val stretch = if (refreshing) 1f else pull
        val cy = if (refreshing) r + fall * (size.height - 2 * r) else r + stretch * size.height * 0.45f
        val alpha = if (refreshing) 1f - fall * 0.6f else 1f
        val drop = Path().apply {
            moveTo(w / 2, (cy - r * (1.6f + stretch)).coerceAtLeast(0f))
            cubicTo(w / 2 + r * 0.3f, cy - r, w / 2 + r, cy - r * 0.2f, w / 2 + r, cy)
            cubicTo(w / 2 + r, cy + r * 1.3f, w / 2 - r, cy + r * 1.3f, w / 2 - r, cy)
            cubicTo(w / 2 - r, cy - r * 0.2f, w / 2 - r * 0.3f, cy - r, w / 2, (cy - r * (1.6f + stretch)).coerceAtLeast(0f))
            close()
        }
        drawPath(drop, SentosaColors.Red.copy(alpha = alpha))
        drawCircle(Color.White.copy(alpha = 0.5f * alpha), r * 0.22f, Offset(w / 2 - r * 0.4f, cy - r * 0.1f))
    }
}
