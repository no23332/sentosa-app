package ro.sentosa.app.feature.about

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ro.sentosa.app.R
import ro.sentosa.app.SentosaInfo
import ro.sentosa.app.designsystem.components.Spacer
import ro.sentosa.app.designsystem.theme.SentosaColors
import ro.sentosa.app.designsystem.theme.SentosaType
import ro.sentosa.app.feature.common.Footer
import ro.sentosa.app.feature.common.openWeb
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private data class Stat(val value: Int, @StringRes val label: Int)

private val stats = listOf(
    Stat(39, R.string.stat_warehouses), Stat(139, R.string.stat_cars),
    Stat(11, R.string.stat_trucks), Stat(200, R.string.stat_employees),
    Stat(4500, R.string.stat_clients), Stat(40, R.string.stat_partners),
)

private data class Award(@DrawableRes val image: Int, @StringRes val place: Int, @StringRes val meta: Int, @StringRes val text: Int)

private val awards = listOf(
    Award(R.drawable.award_1, R.string.award1_place, R.string.award1_meta, R.string.award1_text),
    Award(R.drawable.award_2, R.string.award2_place, R.string.award2_meta, R.string.award2_text),
    Award(R.drawable.award_3, R.string.award3_place, R.string.award3_meta, R.string.award3_text),
)

@Composable
fun AboutScreen() {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Coverage + counters
        Column(Modifier.statusBarsPadding().padding(horizontal = 22.dp, vertical = 30.dp)) {
            Text(stringResource(R.string.about_coverage), style = SentosaType.H1)
            Image(
                painterResource(R.drawable.romania_map), null,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                contentScale = ContentScale.FillWidth,
            )
            Column(Modifier.padding(top = 18.dp)) {
                HorizontalDivider(color = SentosaColors.Divider)
                stats.chunked(2).forEach { row ->
                    Row {
                        row.forEachIndexed { i, s ->
                            StatCell(s, Modifier.weight(1f), drawRightBorder = i == 0)
                        }
                    }
                    HorizontalDivider(color = SentosaColors.Divider)
                }
            }
            Text(
                stringResource(R.string.about_b2b_link),
                style = SentosaType.Body.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SentosaColors.Dark),
                modifier = Modifier
                    .padding(top = 16.dp)
                    .clickable { context.openWeb(SentosaInfo.B2B_URL) }
                    .drawBehind {
                        drawLine(SentosaColors.Red, Offset(0f, size.height + 4f), Offset(size.width, size.height + 4f), 2.dp.toPx())
                    },
            )
        }

        // European partners
        Column(Modifier.fillMaxWidth().background(SentosaColors.Soft).padding(horizontal = 22.dp, vertical = 34.dp)) {
            Text(stringResource(R.string.about_partners_title), style = SentosaType.H1)
            Text(stringResource(R.string.about_partners_text), style = SentosaType.Body, modifier = Modifier.padding(top = 12.dp))
            Image(painterResource(R.drawable.europe_map), null, Modifier.fillMaxWidth().padding(top = 16.dp), contentScale = ContentScale.FillWidth)
            Image(painterResource(R.drawable.chart_ro), null, Modifier.fillMaxWidth().padding(top = 20.dp), contentScale = ContentScale.FillWidth)
            Text(stringResource(R.string.about_chart_caption), style = SentosaType.Small, modifier = Modifier.padding(top = 6.dp))
        }

        // Warehouse
        Column(Modifier.padding(vertical = 34.dp)) {
            Column(Modifier.padding(horizontal = 22.dp)) {
                Text(stringResource(R.string.about_storage_pre), style = SentosaType.RedSub.copy(fontSize = 13.sp))
                Text(stringResource(R.string.about_storage_title), style = SentosaType.H1, modifier = Modifier.padding(top = 6.dp))
                Text(stringResource(R.string.about_storage_sub), style = SentosaType.RedSub, modifier = Modifier.padding(top = 6.dp))
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 16.dp),
            ) {
                items(listOf(R.drawable.warehouse_1, R.drawable.warehouse_2, R.drawable.warehouse_3)) { img ->
                    Image(painterResource(img), null, Modifier.width(260.dp).height(170.dp), contentScale = ContentScale.Crop)
                }
            }
        }

        // Awards
        Column(Modifier.fillMaxWidth().background(SentosaColors.Soft).padding(vertical = 34.dp)) {
            Text(stringResource(R.string.awards_title), style = SentosaType.H1, modifier = Modifier.padding(horizontal = 22.dp))
            LazyRow(
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(awards) { AwardCard(it) }
            }
        }
        Footer()
    }
}

/** A counter that counts up, with a red splash landing behind it, when it scrolls into view. */
@Composable
private fun StatCell(stat: Stat, modifier: Modifier, drawRightBorder: Boolean) {
    var seen by remember { mutableStateOf(false) }
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val count = remember { Animatable(0f) }
    val blob = remember { Animatable(0.2f) }
    LaunchedEffect(seen) {
        if (seen) {
            kotlinx.coroutines.coroutineScope {
                launch { blob.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
                count.animateTo(stat.value.toFloat(), tween(900, easing = FastOutSlowInEasing))
            }
        }
    }
    val nf = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("ro-RO")) }
    Box(
        modifier
            .onGloballyPositioned { if (!seen && it.positionInWindow().y < windowHeight * 0.85f) seen = true }
            .drawBehind {
                if (drawRightBorder) drawLine(SentosaColors.Divider, Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx())
            }
            .padding(start = 6.dp, top = 18.dp, bottom = 16.dp),
    ) {
        // matchParentSize: the splash sits behind the number without making the cell taller
        Box(Modifier.matchParentSize()) {
            Image(
                painterResource(R.drawable.ic_splash), null,
                colorFilter = ColorFilter.tint(SentosaColors.Red),
                modifier = Modifier.size(84.dp).offset(x = (-24).dp, y = (-30).dp).scale(blob.value).alpha(if (seen) 0.16f else 0f),
            )
        }
        Column {
            Text(nf.format(count.value.toInt()), style = SentosaType.BigNumber)
            Text(stringResource(stat.label), style = SentosaType.Small.copy(color = SentosaColors.Muted, fontSize = 12.sp))
        }
    }
}

/** Award card, restyled in v2: red top edge, serif italic description. */
@Composable
private fun AwardCard(a: Award) {
    Column(
        Modifier
            .width(240.dp)
            .shadow(8.dp, spotColor = SentosaColors.Dark.copy(alpha = 0.15f), ambientColor = SentosaColors.Dark.copy(alpha = 0.08f))
            .background(androidx.compose.ui.graphics.Color.White),
    ) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(SentosaColors.Red))
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 20.dp)) {
            Image(
                painterResource(a.image), null,
                Modifier.fillMaxWidth().height(130.dp).border(1.dp, SentosaColors.Divider),
                contentScale = ContentScale.Crop,
            )
            Text(stringResource(a.place), style = SentosaType.H2, modifier = Modifier.padding(top = 12.dp))
            Text(
                stringResource(a.meta).uppercase(),
                style = SentosaType.Kicker.copy(fontSize = 10.5.sp, letterSpacing = 2.sp),
                modifier = Modifier.padding(top = 6.dp),
            )
            HorizontalDivider(Modifier.padding(top = 12.dp), color = androidx.compose.ui.graphics.Color(0xFFE6E6E6))
            Spacer(12.dp)
            Text(stringResource(a.text), style = SentosaType.Quote)
        }
    }
}
