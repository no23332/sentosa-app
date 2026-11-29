package ro.sentosa.app.feature.contact

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ro.sentosa.app.R
import ro.sentosa.app.SentosaInfo
import ro.sentosa.app.designsystem.components.ButtonStyle
import ro.sentosa.app.designsystem.components.DarkTopScreen
import ro.sentosa.app.designsystem.components.FieldLabel
import ro.sentosa.app.designsystem.components.SentosaButton
import ro.sentosa.app.designsystem.components.SentosaTextField
import ro.sentosa.app.designsystem.components.Spacer
import ro.sentosa.app.designsystem.theme.SentosaColors
import ro.sentosa.app.designsystem.theme.SentosaType
import ro.sentosa.app.feature.common.SocialButtons
import ro.sentosa.app.feature.common.composeEmail
import ro.sentosa.app.feature.common.openExternal

@Composable
fun ContactScreen() {
    val context = LocalContext.current
    var first by rememberSaveable { mutableStateOf("") }
    var last by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    val requiredMsg = stringResource(R.string.f_required)
    val badEmailMsg = stringResource(R.string.f_bad_email)
    DarkTopScreen()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        // "Get in touch" header on the site's second marbled image
        Box(Modifier.fillMaxWidth().height(250.dp).clipToBounds()) {
            Image(painterResource(R.drawable.hero2), null, Modifier.fillMaxSize().background(SentosaColors.Grey), contentScale = ContentScale.Crop)
            Column(
                Modifier.align(Alignment.BottomCenter).padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.contact_hero), style = SentosaType.Hero.copy(fontSize = 30.sp), textAlign = TextAlign.Center)
                Text(
                    stringResource(R.string.contact_hero_sub),
                    style = SentosaType.Body.copy(color = Color.White.copy(alpha = 0.92f)),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        // Form: same fields as the website
        Column(Modifier.padding(horizontal = 22.dp, vertical = 30.dp)) {
            Text(stringResource(R.string.contact_form_title), style = SentosaType.H2)
            Spacer(8.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).padding(top = 12.dp)) { FieldLabel(stringResource(R.string.f_first)); SentosaTextField(first, { first = it }) }
                Column(Modifier.weight(1f).padding(top = 12.dp)) { FieldLabel(stringResource(R.string.f_last)); SentosaTextField(last, { last = it }) }
            }
            Column(Modifier.padding(top = 12.dp)) {
                FieldLabel(stringResource(R.string.f_email))
                SentosaTextField(email, { email = it }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            }
            Column(Modifier.padding(top = 12.dp)) { FieldLabel(stringResource(R.string.f_subject)); SentosaTextField(subject, { subject = it }) }
            Column(Modifier.padding(top = 12.dp)) {
                FieldLabel(stringResource(R.string.f_message))
                SentosaTextField(message, { message = it }, singleLine = false, minLines = 4)
            }
            Spacer(16.dp)
            SentosaButton(
                stringResource(R.string.f_send),
                onClick = {
                    when {
                        listOf(first, last, email, subject, message).any { it.isBlank() } ->
                            Toast.makeText(context, requiredMsg, Toast.LENGTH_SHORT).show()
                        !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
                            Toast.makeText(context, badEmailMsg, Toast.LENGTH_SHORT).show()
                        else -> context.composeEmail(
                            to = SentosaInfo.CONTACT_EMAIL,
                            subject = subject.trim(),
                            body = "${message.trim()}\n\n— ${first.trim()} ${last.trim()}\n${email.trim()}",
                        )
                    }
                },
                fullWidth = true,
            )
        }

        // Visit us
        Column(Modifier.fillMaxWidth().background(SentosaColors.Soft).padding(vertical = 30.dp)) {
            Column(Modifier.padding(horizontal = 22.dp)) {
                Text(stringResource(R.string.visit_title), style = SentosaType.H2)
                Text(stringResource(R.string.visit_address), style = SentosaType.Body, modifier = Modifier.padding(top = 10.dp))
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 14.dp),
            ) {
                items(listOf(R.drawable.hq_1, R.drawable.hq_2, R.drawable.hq_3)) {
                    Image(painterResource(it), null, Modifier.width(250.dp).height(160.dp), contentScale = ContentScale.Crop)
                }
            }
            Column(Modifier.padding(horizontal = 22.dp)) {
                Spacer(14.dp)
                SentosaButton(
                    stringResource(R.string.visit_maps),
                    onClick = { context.openExternal(SentosaInfo.MAPS_URL) },
                    style = ButtonStyle.Red, fullWidth = true,
                )
                Spacer(16.dp)
                SocialButtons()
                Spacer(10.dp)
            }
        }
    }
}
