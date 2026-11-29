package ro.sentosa.app.feature.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import ro.sentosa.app.R

/** Opens a web page in an in-app browser tab (Chrome Custom Tabs). */
fun Context.openWeb(url: String) {
    try {
        CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(CustomTabColorSchemeParams.Builder().setToolbarColor(0xFF272727.toInt()).build())
            .build()
            .launchUrl(this, url.toUri())
    } catch (_: ActivityNotFoundException) {
        openExternal(url)
    }
}

/** Opens a link in whichever app handles it (Maps, Facebook, Instagram…). */
fun Context.openExternal(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
    }
}

/** Opens the phone's email app with everything filled in. */
fun Context.composeEmail(to: String, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
    }
}
