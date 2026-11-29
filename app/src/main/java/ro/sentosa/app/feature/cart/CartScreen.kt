@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package ro.sentosa.app.feature.cart

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ro.sentosa.app.AppContainer
import ro.sentosa.app.R
import ro.sentosa.app.data.cart.CartItem
import ro.sentosa.app.data.cart.Pricing
import ro.sentosa.app.data.order.Customer
import ro.sentosa.app.data.order.PaymentMethod
import ro.sentosa.app.designsystem.components.ButtonStyle
import ro.sentosa.app.designsystem.components.DarkTopScreen
import ro.sentosa.app.designsystem.components.KeyValueRow
import ro.sentosa.app.designsystem.components.QtyStepper
import ro.sentosa.app.designsystem.components.SentosaButton
import ro.sentosa.app.designsystem.components.SentosaChip
import ro.sentosa.app.designsystem.components.SentosaIcons
import ro.sentosa.app.designsystem.components.SentosaTextField
import ro.sentosa.app.designsystem.components.Spacer
import ro.sentosa.app.designsystem.components.formatLei
import ro.sentosa.app.designsystem.paint.ProductArt
import ro.sentosa.app.designsystem.splash.SplashSize
import ro.sentosa.app.designsystem.theme.SentosaColors
import ro.sentosa.app.designsystem.theme.SentosaType
import ro.sentosa.app.designsystem.theme.isEnglish
import ro.sentosa.app.feature.common.SwatchMini

@Composable
fun CartScreen(container: AppContainer, onShop: () -> Unit, onOrderPlaced: (String) -> Unit) {
    val items by container.cart.items.collectAsStateWithLifecycle()
    val english = isEnglish()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var payment by rememberSaveable { mutableStateOf(PaymentMethod.CASH_ON_DELIVERY) }
    var placing by remember { mutableStateOf(false) }
    val fillAllMsg = stringResource(R.string.cart_fill_all)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 22.dp, vertical = 28.dp),
    ) {
        Text(stringResource(R.string.cart_title), style = SentosaType.H1)
        if (items.isEmpty()) {
            Text(stringResource(R.string.cart_empty), style = SentosaType.Body, modifier = Modifier.padding(top = 16.dp))
            Spacer(16.dp)
            SentosaButton(stringResource(R.string.cart_go_shop), onShop, style = ButtonStyle.Red)
            return@Column
        }
        Text(stringResource(R.string.cart_swipe_hint), style = SentosaType.Small.copy(color = SentosaColors.Muted), modifier = Modifier.padding(top = 6.dp))
        Spacer(8.dp)
        items.forEach { item ->
            key(item.key) {
                CartLine(
                    item, english,
                    onQty = { container.cart.setQty(item.key, it) },
                    onRemove = { container.cart.remove(item.key) },
                )
            }
        }

        // Totals
        Column(Modifier.padding(top = 16.dp)) {
            val delivery = Pricing.delivery(items)
            KeyValueRow(stringResource(R.string.cart_subtotal), formatLei(Pricing.subtotal(items)))
            KeyValueRow(stringResource(R.string.cart_delivery), if (delivery == 0L) stringResource(R.string.cart_free) else formatLei(delivery))
            if (delivery > 0) Text(stringResource(R.string.cart_free_hint), style = SentosaType.Small.copy(color = SentosaColors.Red))
            HorizontalDivider(Modifier.padding(top = 8.dp), color = Color(0xFFDDDDDD))
            KeyValueRow(stringResource(R.string.cart_total), formatLei(Pricing.total(items)), big = true)
        }

        // Delivery details (demo)
        Text(stringResource(R.string.cart_shipping).uppercase(), style = SentosaType.Label, modifier = Modifier.padding(top = 22.dp, bottom = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SentosaTextField(name, { name = it }, Modifier.weight(1f), placeholder = stringResource(R.string.cart_name))
            SentosaTextField(phone, { phone = it }, Modifier.weight(1f), placeholder = stringResource(R.string.cart_phone), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        }
        Spacer(10.dp)
        SentosaTextField(address, { address = it }, placeholder = stringResource(R.string.cart_address))

        Text(stringResource(R.string.cart_payment).uppercase(), style = SentosaType.Label, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SentosaChip(stringResource(R.string.pay_cod), payment == PaymentMethod.CASH_ON_DELIVERY, { payment = PaymentMethod.CASH_ON_DELIVERY })
            SentosaChip(stringResource(R.string.pay_card), payment == PaymentMethod.CARD_DEMO, { payment = PaymentMethod.CARD_DEMO })
        }
        Spacer(20.dp)
        val valid = name.isNotBlank() && phone.isNotBlank() && address.isNotBlank()
        SentosaButton(
            stringResource(R.string.cart_place),
            onClick = {
                if (!valid) {
                    Toast.makeText(context, fillAllMsg, Toast.LENGTH_SHORT).show()
                    return@SentosaButton
                }
                if (placing) return@SentosaButton
                placing = true
                scope.launch {
                    val order = container.orders.place(items, Customer(name.trim(), phone.trim(), address.trim()), payment)
                    delay(380) // let the big red splash flood the screen first
                    onOrderPlaced(order.number)
                    container.cart.clear() // after leaving, so "cart is empty" never flashes
                }
            },
            style = ButtonStyle.Red,
            fullWidth = true,
            splashColor = if (valid) SentosaColors.Red else SentosaColors.Dark,
            splashSize = if (valid) SplashSize.Order else SplashSize.Tap,
        )
        Text(
            stringResource(R.string.cart_demo_note),
            style = SentosaType.Small.copy(color = SentosaColors.Muted, fontSize = 11.5.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        )
    }
}

@Composable
private fun CartLine(item: CartItem, english: Boolean, onQty: (Int) -> Unit, onRemove: () -> Unit) {
    val state = rememberSwipeToDismissBoxState()
    LaunchedEffect(state.currentValue) {
        if (state.currentValue == SwipeToDismissBoxValue.EndToStart) onRemove()
    }
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(Modifier.fillMaxSize().background(SentosaColors.Red).padding(end = 20.dp), contentAlignment = Alignment.CenterEnd) {
                Icon(SentosaIcons.Trash, null, tint = Color.White)
            }
        },
    ) {
        Column(Modifier.background(Color.White)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(64.dp).background(SentosaColors.Soft), contentAlignment = Alignment.Center) {
                    ProductArt(item.art, Color(item.swatchHex ?: item.color), Modifier.size(52.dp), pattern = item.swatchPattern, showLabel = false)
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(item.name(english), style = SentosaType.Small.copy(color = SentosaColors.Ink, fontSize = 13.sp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 3.dp)) {
                        if (item.swatchId != null) {
                            SwatchMini(item.swatchHex, item.swatchPattern)
                            Text(" ${item.swatchName(english)} · ", style = SentosaType.Small.copy(color = SentosaColors.Muted))
                        }
                        Text(item.sizeLabel, style = SentosaType.Small.copy(color = SentosaColors.Muted))
                    }
                    Box(Modifier.padding(top = 6.dp)) { QtyStepper(item.qty, onQty, min = 1, small = true) }
                }
                Text(formatLei(item.lineTotalBani), style = SentosaType.Price.copy(fontSize = 16.sp))
            }
            HorizontalDivider(color = SentosaColors.Divider)
        }
    }
}

/** Thank-you page after the demo order: red background, white splash with the check. */
@Composable
fun ConfirmationScreen(orderNumber: String, onBackToShop: () -> Unit) {
    DarkTopScreen()
    val pop = remember { Animatable(0.2f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }
    Box(Modifier.fillMaxSize().background(SentosaColors.Red).padding(30.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.ic_splash), null, Modifier.size(170.dp).scale(pop.value))
            Text(stringResource(R.string.done_title), style = SentosaType.Hero.copy(fontSize = 34.sp), modifier = Modifier.padding(top = 12.dp))
            Text(
                stringResource(R.string.done_text, orderNumber),
                style = SentosaType.Body.copy(color = Color.White),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp).width(280.dp),
            )
            Spacer(28.dp)
            SentosaButton(stringResource(R.string.done_back), onBackToShop, style = ButtonStyle.Dark, splashColor = Color.White)
        }
    }
}
