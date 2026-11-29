package ro.sentosa.app.feature.shop

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ro.sentosa.app.AppContainer
import ro.sentosa.app.R
import ro.sentosa.app.data.catalog.Product
import ro.sentosa.app.designsystem.components.ButtonStyle
import ro.sentosa.app.designsystem.components.QtyStepper
import ro.sentosa.app.designsystem.components.SentosaButton
import ro.sentosa.app.designsystem.components.SentosaChip
import ro.sentosa.app.designsystem.components.SentosaIcons
import ro.sentosa.app.designsystem.components.Spacer
import ro.sentosa.app.designsystem.components.formatLei
import ro.sentosa.app.designsystem.paint.ProductArt
import ro.sentosa.app.designsystem.splash.LocalSplash
import ro.sentosa.app.designsystem.splash.SplashSize
import ro.sentosa.app.designsystem.theme.SentosaColors
import ro.sentosa.app.designsystem.theme.SentosaType
import ro.sentosa.app.designsystem.theme.isEnglish
import ro.sentosa.app.feature.common.SwatchDot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductScreen(container: AppContainer, productId: String, onBack: () -> Unit, onTryOnWall: (String) -> Unit) {
    var product by remember { mutableStateOf<Product?>(null) }
    LaunchedEffect(productId) { product = container.catalog.product(productId) }
    val p = product ?: return Box(Modifier.fillMaxSize())

    val english = isEnglish()
    val context = LocalContext.current
    val splash = LocalSplash.current
    val density = LocalDensity.current
    var swatchIdx by rememberSaveable { mutableIntStateOf(0) }
    var sizeIdx by rememberSaveable { mutableIntStateOf(0) }
    var qty by rememberSaveable { mutableIntStateOf(1) }
    var artColorIdx by remember { mutableIntStateOf(0) } // switches a moment after the splash lands
    var artBox by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val swatch = p.swatches.getOrNull(swatchIdx)
    val artSwatch = p.swatches.getOrNull(artColorIdx)
    val size = p.sizes[sizeIdx.coerceIn(p.sizes.indices)]
    val addedMsg = stringResource(R.string.added_to_cart)

    LaunchedEffect(swatchIdx) { delay(220); artColorIdx = swatchIdx }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 80.dp)) {
            // Big picture; a colour splash hits it when you pick a colour
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(SentosaColors.Soft)
                    .clipToBounds()
                    .onGloballyPositioned { artBox = it },
                contentAlignment = Alignment.Center,
            ) {
                ProductArt(
                    p.art,
                    artSwatch?.hex?.let { Color(it) } ?: Color(p.color),
                    Modifier.size(200.dp).padding(top = 20.dp),
                    pattern = artSwatch?.pattern,
                )
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(14.dp)
                        .size(40.dp)
                        .shadow(4.dp)
                        .background(Color.White)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(SentosaIcons.Back, stringResource(R.string.back), tint = SentosaColors.Dark, modifier = Modifier.size(20.dp)) }
            }

            Column(Modifier.padding(22.dp)) {
                Text(stringResource(p.category.label).uppercase(), style = SentosaType.Kicker)
                Text(p.name(english), style = SentosaType.H1.copy(fontSize = 26.sp), modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.Bottom) {
                    Text(formatLei(size.priceBani), style = SentosaType.H1)
                    Text(" / ${size.label}", style = SentosaType.Small.copy(color = SentosaColors.Muted), modifier = Modifier.padding(bottom = 4.dp, start = 4.dp))
                }

                if (p.swatches.isNotEmpty()) {
                    SectionLabel(stringResource(R.string.pd_color), swatch?.name(english))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        p.swatches.forEachIndexed { i, s ->
                            SwatchDot(s, selected = i == swatchIdx, onClick = {
                                swatchIdx = i
                                artBox?.takeIf { it.isAttached }?.let { box ->
                                    val center = box.localToRoot(Offset(box.size.width / 2f, box.size.height / 2f))
                                    val color = s.hex?.let { Color(it) } ?: SentosaColors.Dark
                                    splash.splash(center, color, with(density) { SplashSize.ColorPick.toPx() })
                                }
                            })
                        }
                    }
                }

                SectionLabel(stringResource(R.string.pd_size), null)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    p.sizes.forEachIndexed { i, s -> SentosaChip(s.label, i == sizeIdx, { sizeIdx = i }) }
                }

                SectionLabel(stringResource(R.string.pd_qty), null)
                QtyStepper(qty, { qty = it })

                Text(p.desc(english), style = SentosaType.Body, modifier = Modifier.padding(top = 20.dp))
                Text(stringResource(R.string.pd_demo_note), style = SentosaType.Small.copy(color = SentosaColors.Muted), modifier = Modifier.padding(top = 4.dp))

                if (p.visualizer) {
                    Spacer(18.dp)
                    SentosaButton("📷  " + stringResource(R.string.pd_try_wall), { onTryOnWall(p.id) }, fullWidth = true)
                }
            }
        }

        // Buy bar
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.White)) {
            HorizontalDivider(color = SentosaColors.Divider)
            Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(formatLei(size.priceBani * qty), style = SentosaType.H2.copy(fontSize = 22.sp), modifier = Modifier.weight(1f))
                SentosaButton(
                    stringResource(R.string.pd_add),
                    onClick = {
                        container.cart.add(cartItem(p, swatch, size, qty))
                        Toast.makeText(context, addedMsg, Toast.LENGTH_SHORT).show()
                    },
                    style = ButtonStyle.Red,
                    splashColor = swatch?.hex?.let { Color(it) } ?: Color(p.color),
                    splashSize = SplashSize.AddToCart,
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(label: String, value: String?) {
    Row(Modifier.padding(top = 20.dp, bottom = 9.dp)) {
        Text(label.uppercase() + if (value != null) ": " else "", style = SentosaType.Label)
        if (value != null) Text(value, style = SentosaType.Small.copy(color = SentosaColors.Dark, fontSize = 13.sp))
    }
}
