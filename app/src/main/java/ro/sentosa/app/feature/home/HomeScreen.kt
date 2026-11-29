package ro.sentosa.app.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import ro.sentosa.app.R
import ro.sentosa.app.SentosaInfo
import ro.sentosa.app.designsystem.components.ButtonStyle
import ro.sentosa.app.designsystem.components.DarkTopScreen
import ro.sentosa.app.designsystem.components.DripDivider
import ro.sentosa.app.designsystem.components.Pill
import ro.sentosa.app.designsystem.components.SentosaButton
import ro.sentosa.app.designsystem.components.Spacer
import ro.sentosa.app.designsystem.theme.SentosaColors
import ro.sentosa.app.designsystem.theme.SentosaType
import ro.sentosa.app.feature.common.Footer
import ro.sentosa.app.feature.common.openWeb
import ro.sentosa.app.toggleLanguage

@Composable
fun HomeScreen(onShop: () -> Unit, onVisualizer: () -> Unit) {
    val context = LocalContext.current
    DarkTopScreen()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Hero: the website's red-and-grey marbled paint
        Box(Modifier.fillMaxWidth().height(540.dp).clipToBounds()) {
            Image(
                painterResource(R.drawable.hero1), null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().background(SentosaColors.Grey),
            )
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painterResource(R.drawable.logo), "Sentosa",
                    modifier = Modifier.background(Color.White).padding(horizontal = 8.dp, vertical = 5.dp).width(104.dp),
                )
                Box(Modifier.weight(1f))
                Pill(stringResource(R.string.lang_switch), onClick = { toggleLanguage() })
                Box(Modifier.width(6.dp))
                Pill(stringResource(R.string.b2b_pill), onClick = { context.openWeb(SentosaInfo.B2B_URL) })
            }
            Column(
                Modifier.align(Alignment.Center).padding(horizontal = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.home_hero),
                    style = SentosaType.Hero.copy(shadow = Shadow(Color(0x44000000), blurRadius = 12f)),
                    textAlign = TextAlign.Center,
                )
                Spacer(26.dp)
                SentosaButton(stringResource(R.string.home_cta), onShop, style = ButtonStyle.Ghost)
            }
            Column(
                Modifier.align(Alignment.CenterEnd).padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                repeat(5) { i ->
                    Box(Modifier.size(5.dp).background(Color.White.copy(alpha = if (i == 0) 1f else 0.5f), CircleShape))
                }
            }
            Text(
                stringResource(R.string.home_scroll),
                Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
                color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, letterSpacing = 2.sp,
            )
        }

        // Video
        Box(Modifier.padding(top = 34.dp)) { CompanyVideo() }

        DripDivider(Modifier.padding(top = 34.dp))

        Column(Modifier.padding(horizontal = 22.dp, vertical = 14.dp)) {
            Text(stringResource(R.string.home_no1), style = SentosaType.H1)
            Text(stringResource(R.string.home_since), style = SentosaType.RedSub, modifier = Modifier.padding(top = 6.dp))
        }

        // "Try the colour on your wall" banner
        PromoCard(onVisualizer, Modifier.padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 34.dp))

        Footer()
    }
}

@Composable
private fun PromoCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().background(SentosaColors.Dark).clipToBounds()) {
        Image(
            painterResource(R.drawable.ic_splash), null,
            colorFilter = ColorFilter.tint(SentosaColors.Red),
            modifier = Modifier.size(170.dp).align(Alignment.TopEnd).offset(x = 40.dp, y = (-40).dp),
        )
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(R.string.promo_title), style = SentosaType.H2.copy(color = Color.White, fontSize = 22.sp))
            Text(
                stringResource(R.string.promo_text),
                style = SentosaType.Small.copy(color = Color.White.copy(alpha = 0.8f)),
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(14.dp)
            SentosaButton(stringResource(R.string.promo_cta), onClick, style = ButtonStyle.Red)
        }
    }
}

/** The company video from the website, played inside the app. */
@Composable
private fun CompanyVideo() {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    val view = remember {
        YouTubePlayerView(context).apply {
            addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
                override fun onReady(youTubePlayer: YouTubePlayer) {
                    youTubePlayer.cueVideo(SentosaInfo.YOUTUBE_VIDEO_ID, 0f)
                }
            })
        }
    }
    DisposableEffect(lifecycle) {
        lifecycle.addObserver(view)
        onDispose { lifecycle.removeObserver(view); view.release() }
    }
    Column {
        AndroidView({ view }, Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black))
        Text(
            stringResource(R.string.home_video_title),
            style = SentosaType.H3,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            textAlign = TextAlign.Center,
        )
    }
}
