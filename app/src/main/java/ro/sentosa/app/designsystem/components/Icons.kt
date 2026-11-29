package ro.sentosa.app.designsystem.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Thin outline icons drawn like the mockup (no icon library needed). */
object SentosaIcons {
    private fun outline(name: String, vararg paths: String) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach {
                addPath(
                    pathData = addPathNodes(it),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.6f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val Home = outline("home", "M3 11l9-7 9 7v9h-6v-6H9v6H3z")
    val About = outline("about", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0", "M12 11v6M12 7v0.5")
    val Shop = outline("shop", "M5 8h14l-1 12H6zM9 8V6a3 3 0 0 1 6 0v2")
    val Contact = outline("contact", "M4 5h16v12H8l-4 3z")
    val Cart = outline(
        "cart", "M3 4h3l2 12h11l2-8H7",
        "M10.3 20a1.3 1.3 0 1 1-2.6 0a1.3 1.3 0 1 1 2.6 0",
        "M19.3 20a1.3 1.3 0 1 1-2.6 0a1.3 1.3 0 1 1 2.6 0",
    )
    val Back = outline("back", "M15 5l-7 7 7 7")
    val Search = outline("search", "M16 10a6 6 0 1 1-12 0a6 6 0 1 1 12 0", "M15 15l5 5")
    val Camera = outline("camera", "M4 8h4l2-3h4l2 3h4v11H4z", "M15.5 13a3.5 3.5 0 1 1-7 0a3.5 3.5 0 1 1 7 0")
    val Gallery = outline("gallery", "M4 5h16v14H4z", "M4 16l5-5 4 4 3-3 4 4")
    val Undo = outline("undo", "M9 7L4 12l5 5", "M4 12h10a4.5 4.5 0 0 1 0 9h-3")
    val Share = outline("share", "M12 3v12M7 8l5-5 5 5", "M5 14v6h14v-6")
    val Download = outline("download", "M12 4v11M7 10l5 5 5-5", "M5 20h14")
    val Compare = outline("compare", "M20 12a8 8 0 1 1-16 0a8 8 0 1 1 16 0", "M12 4v16", "M12 6.5h5M12 10h7.5M12 13.5h7.5M12 17h5")
    val Trash = outline("trash", "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13")
    val Facebook = outline("facebook", "M14 21v-8h3l0.5-3.5H14V7.5c0-1 0.4-1.5 1.6-1.5H17.5V3H15c-3 0-4.5 1.6-4.5 4.4v2.1H8V13h2.5v8")
    val Instagram = outline(
        "instagram", "M4 8a4 4 0 0 1 4-4h8a4 4 0 0 1 4 4v8a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4z",
        "M16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0", "M17.5 6.5v0.1",
    )
}
