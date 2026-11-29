package ro.sentosa.app.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ro.sentosa.app.designsystem.splash.SplashSize
import ro.sentosa.app.designsystem.splash.paintSplash
import ro.sentosa.app.designsystem.theme.Lato
import ro.sentosa.app.designsystem.theme.SentosaColors
import ro.sentosa.app.designsystem.theme.SentosaType
import java.text.NumberFormat
import java.util.Locale
import kotlin.random.Random

enum class ButtonStyle { Dark, Red, Ghost, Outline }

/** Square, uppercase button as on sentosaeurope.com ("Trimite"). */
@Composable
fun SentosaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Dark,
    fullWidth: Boolean = false,
    splashColor: Color? = null,
    splashSize: Dp = SplashSize.Tap,
    enabled: Boolean = true,
) {
    val (bg, fg, border) = when (style) {
        ButtonStyle.Dark -> Triple(SentosaColors.Dark, Color.White, null)
        ButtonStyle.Red -> Triple(SentosaColors.Red, Color.White, null)
        ButtonStyle.Ghost -> Triple(Color.Transparent, Color.White, BorderStroke(1.dp, Color.White))
        ButtonStyle.Outline -> Triple(Color.White, SentosaColors.Dark, BorderStroke(1.dp, SentosaColors.Dark))
    }
    Box(
        modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .paintSplash(splashColor ?: if (style == ButtonStyle.Red) SentosaColors.Dark else SentosaColors.Red, splashSize)
            .background(if (enabled) bg else bg.copy(alpha = 0.4f), RectangleShape)
            .then(if (border != null) Modifier.border(border, RectangleShape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.uppercase(), style = SentosaType.Button, color = fg, textAlign = TextAlign.Center)
    }
}

/** Small boxed label like the site's "EN" and "B2B Portal" pills. */
@Composable
fun Pill(text: String, onClick: () -> Unit, light: Boolean = true) {
    Box(
        Modifier
            .paintSplash()
            .background(if (light) Color(0x59000000) else Color.White)
            .border(1.dp, if (light) Color.White.copy(alpha = 0.6f) else SentosaColors.Dark)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
    ) {
        Text(
            text.uppercase(),
            style = SentosaType.Button.copy(fontSize = 10.sp, letterSpacing = 0.06.sp),
            color = if (light) Color.White else SentosaColors.Dark,
        )
    }
}

/** Selectable chip (categories, sizes, payment). */
@Composable
fun SentosaChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(if (selected) SentosaColors.Dark else Color.White)
            .border(1.dp, if (selected) SentosaColors.Dark else SentosaColors.Line)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
    ) {
        Text(
            text,
            fontFamily = Lato,
            fontSize = 13.sp,
            color = if (selected) Color.White else SentosaColors.Ink,
        )
    }
}

/** Red paint dripping down: separates sections, echoing the site's marbled paint. */
@Composable
fun DripDivider(modifier: Modifier = Modifier, color: Color = SentosaColors.Red, seed: Int = 7) {
    val drips = remember(seed) {
        val r = Random(seed)
        var x = 0f
        buildList {
            while (x < 1f) {
                val w = 0.012f + r.nextFloat() * 0.022f
                add(Triple(x + w / 2, w, 0.2f + r.nextFloat() * 0.8f))
                x += w + 0.015f + r.nextFloat() * 0.06f
            }
        }
    }
    Canvas(modifier.fillMaxWidth().height(58.dp)) {
        val band = size.height * 0.16f
        drawRect(color, size = Size(size.width, band))
        for ((cx, wf, lf) in drips) {
            val w = wf * size.width
            val len = band + lf * (size.height - band - w * 0.6f)
            drawRoundRect(color, Offset(cx * size.width - w / 2, 0f), Size(w, len), CornerRadius(w / 2))
            drawCircle(color, radius = w * 0.68f, center = Offset(cx * size.width, len - w * 0.5f))
            // soft fillet where the drip leaves the band
            drawCircle(color, radius = w * 0.9f, center = Offset(cx * size.width, band))
        }
    }
}

/** Small uppercase label above a form field. */
@Composable
fun FieldLabel(text: String) {
    Text(text.uppercase(), style = SentosaType.Label, modifier = Modifier.padding(bottom = 6.dp))
}

/** Square, light-grey text field like the site's contact form. */
@Composable
fun SentosaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().border(1.dp, SentosaColors.Line),
        placeholder = placeholder?.let { { Text(it, style = SentosaType.Body.copy(color = SentosaColors.Muted)) } },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        textStyle = SentosaType.Body.copy(fontSize = 15.sp),
        shape = RectangleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = SentosaColors.Soft,
            unfocusedContainerColor = SentosaColors.Soft,
            focusedIndicatorColor = SentosaColors.Red,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = SentosaColors.Red,
        ),
    )
}

/** − 1 + quantity stepper. */
@Composable
fun QtyStepper(qty: Int, onChange: (Int) -> Unit, min: Int = 1, small: Boolean = false) {
    val cell = if (small) 30.dp else 38.dp
    Row(Modifier.border(1.dp, SentosaColors.Line), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(cell).clickable { if (qty > min) onChange(qty - 1) }, Alignment.Center) { Text("−", fontSize = 18.sp) }
        Text("$qty", Modifier.widthIn(min = cell), textAlign = TextAlign.Center, fontFamily = Lato)
        Box(Modifier.size(cell).clickable { onChange(qty + 1) }, Alignment.Center) { Text("+", fontSize = 18.sp) }
    }
}

/** Cart count that bounces whenever it changes. */
@Composable
fun BouncyBadge(count: Int, modifier: Modifier = Modifier) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(count) {
        if (count > 0) {
            scale.snapTo(1.7f)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        }
    }
    if (count > 0) {
        Box(
            modifier
                .scale(scale.value)
                .background(SentosaColors.Red, RoundedCornerShape(50))
                .widthIn(min = 16.dp)
                .height(16.dp)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("$count", color = Color.White, fontSize = 9.sp, fontFamily = Lato, lineHeight = 9.sp)
        }
    }
}

/** A grey notice with a red edge (e.g. "demo shop"). */
@Composable
fun DemoBanner(text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().background(SentosaColors.RedTint)) {
        Box(Modifier.size(width = 3.dp, height = 34.dp).background(SentosaColors.Red))
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 9.dp), fontSize = 11.5.sp, color = Color(0xFFAA0000), fontFamily = Lato)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = SentosaType.H1) {
    Text(text, modifier, style = style)
}

/** "89,90 lei" with Romanian number formatting. */
fun formatLei(bani: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("ro-RO")).apply {
        minimumFractionDigits = 2; maximumFractionDigits = 2
    }
    return nf.format(bani / 100.0) + " lei"
}

@Composable
fun Spacer(h: Dp) = androidx.compose.foundation.layout.Spacer(Modifier.height(h))

@Composable
fun KeyValueRow(label: String, value: String, big: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (big) SentosaType.H2.copy(fontSize = 22.sp) else SentosaType.Body)
        Text(value, style = if (big) SentosaType.H2.copy(fontSize = 22.sp) else SentosaType.Body)
    }
}

@Composable
fun ColumnSection(modifier: Modifier = Modifier, background: Color = Color.White, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().background(background).padding(horizontal = 22.dp, vertical = 34.dp)) { content() }
}
