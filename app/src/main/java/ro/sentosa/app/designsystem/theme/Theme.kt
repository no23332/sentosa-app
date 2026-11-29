@file:OptIn(ExperimentalTextApi::class)

package ro.sentosa.app.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import ro.sentosa.app.R

/** Colours taken from sentosaeurope.com. */
object SentosaColors {
    val Red = Color(0xFFF40009)
    val Dark = Color(0xFF272727)
    val Grey = Color(0xFF4A4A4A)
    val Soft = Color(0xFFFAFAFA)
    val Line = Color(0xFFCCCCCC)
    val Divider = Color(0xFFEEEEEE)
    val Muted = Color(0xFF767676)
    val Ink = Color(0xD9000000)
    val Body = Color(0xFF444444)
    val RedTint = Color(0xFFFFF3F3)
}

val Playfair = FontFamily(
    Font(R.font.playfair, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.playfair, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.playfair_italic, FontWeight.Normal, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
)

val Lato = FontFamily(
    Font(R.font.lato_light, FontWeight.Light),
    Font(R.font.lato_regular, FontWeight.Normal),
    Font(R.font.lato_bold, FontWeight.Bold),
)

/** The text styles used on the website, as app styles. */
object SentosaType {
    val Hero = TextStyle(fontFamily = Playfair, fontSize = 31.sp, lineHeight = 38.sp, color = Color.White)
    val H1 = TextStyle(fontFamily = Playfair, fontSize = 28.sp, lineHeight = 33.sp, color = SentosaColors.Ink)
    val H2 = TextStyle(fontFamily = Playfair, fontSize = 24.sp, lineHeight = 29.sp, color = SentosaColors.Ink)
    val H3 = TextStyle(fontFamily = Playfair, fontSize = 20.sp, lineHeight = 25.sp, color = SentosaColors.Ink)
    val Price = TextStyle(fontFamily = Playfair, fontSize = 18.sp, color = SentosaColors.Ink)
    val BigNumber = TextStyle(fontFamily = Playfair, fontSize = 34.sp, color = SentosaColors.Dark)
    val RedSub = TextStyle(fontFamily = Lato, fontWeight = FontWeight.Light, fontSize = 16.sp, color = SentosaColors.Red)
    val Body = TextStyle(fontFamily = Lato, fontWeight = FontWeight.Light, fontSize = 14.5.sp, lineHeight = 23.sp, color = SentosaColors.Ink)
    val Small = TextStyle(fontFamily = Lato, fontWeight = FontWeight.Light, fontSize = 12.5.sp, lineHeight = 17.sp, color = SentosaColors.Body)
    val Kicker = TextStyle(fontFamily = Lato, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.15.em, color = SentosaColors.Red)
    val Label = TextStyle(fontFamily = Lato, fontWeight = FontWeight.Normal, fontSize = 11.sp, letterSpacing = 0.12.em, color = SentosaColors.Muted)
    val Button = TextStyle(fontFamily = Lato, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 0.14.em)
    val Quote = TextStyle(fontFamily = Playfair, fontStyle = FontStyle.Italic, fontSize = 14.5.sp, lineHeight = 22.sp, color = Color(0xFF3A3A3A))
}

@Composable
fun SentosaTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = SentosaColors.Red,
        onPrimary = Color.White,
        secondary = SentosaColors.Dark,
        onSecondary = Color.White,
        background = Color.White,
        onBackground = SentosaColors.Ink,
        surface = Color.White,
        onSurface = SentosaColors.Ink,
        surfaceVariant = SentosaColors.Soft,
        outline = SentosaColors.Line,
    )
    val type = Typography(
        bodyLarge = SentosaType.Body.copy(fontSize = 15.sp),
        bodyMedium = SentosaType.Body,
        bodySmall = SentosaType.Small,
        labelLarge = SentosaType.Button,
        titleLarge = SentosaType.H2,
    )
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}

/** True when the app is showing English (Romanian is the default). */
@Composable
@ReadOnlyComposable
fun isEnglish(): Boolean = LocalConfiguration.current.locales[0].language == "en"
