package ro.sentosa.app.feature.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ro.sentosa.app.SentosaInfo
import ro.sentosa.app.designsystem.components.SentosaIcons
import ro.sentosa.app.designsystem.splash.paintSplash
import ro.sentosa.app.designsystem.theme.Lato
import ro.sentosa.app.designsystem.theme.SentosaColors
import ro.sentosa.app.designsystem.theme.isEnglish

@Composable
fun SocialButtons(dark: Boolean = true) {
    val context = LocalContext.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(SentosaIcons.Facebook to SentosaInfo.FACEBOOK_URL, SentosaIcons.Instagram to SentosaInfo.INSTAGRAM_URL).forEach { (icon, url) ->
            Box(
                Modifier
                    .size(42.dp)
                    .paintSplash()
                    .background(if (dark) SentosaColors.Dark else Color.White)
                    .clickable { context.openExternal(url) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = if (dark) Color.White else SentosaColors.Dark, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Dark footer like the website: socials and copyright. */
@Composable
fun Footer() {
    Column(
        Modifier.fillMaxWidth().background(SentosaColors.Dark).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SocialButtons(dark = false)
        Text(
            if (isEnglish()) "© 2026 Sentosa Europe. All rights reserved." else "© 2026 Sentosa Europe. Toate drepturile rezervate.",
            color = Color.White.copy(alpha = 0.6f), fontFamily = Lato, fontSize = 11.sp,
            modifier = Modifier.padding(top = 14.dp),
        )
    }
}
