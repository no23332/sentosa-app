package ro.sentosa.app.designsystem.splash

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ro.sentosa.app.designsystem.theme.SentosaColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Splash sizes agreed in the mockups. */
object SplashSize {
    val Tap = 52.dp
    val AddToCart = 95.dp
    val ColorPick = 220.dp
    val Order = 1400.dp
}

/** Makes a random, smooth paint blob with a few droplets around it. Coordinates are in -0.5..0.5. */
object BlobGenerator {
    fun blob(random: Random = Random.Default): Path {
        val n = 16
        val pts = List(n) { i ->
            val a = i.toDouble() / n * 2 * PI
            var r = 0.34 * (0.78 + random.nextDouble() * 0.3)
            if (random.nextDouble() < 0.3) r *= 1.35
            Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
        }
        fun mid(p: Offset, q: Offset) = Offset((p.x + q.x) / 2, (p.y + q.y) / 2)
        val path = Path()
        val start = mid(pts[n - 1], pts[0])
        path.moveTo(start.x, start.y)
        for (i in 0 until n) {
            val m = mid(pts[i], pts[(i + 1) % n])
            path.quadraticTo(pts[i].x, pts[i].y, m.x, m.y)
        }
        path.close()
        repeat(6) {
            val a = random.nextDouble() * 2 * PI
            val r = 0.46 + random.nextDouble() * 0.1
            val s = 0.015f + random.nextFloat() * 0.035f
            val c = Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
            path.addOval(androidx.compose.ui.geometry.Rect(c, s))
        }
        return path
    }
}

class SplashInstance(
    val id: Long,
    val center: Offset,
    val color: Color,
    val sizePx: Float,
    val path: Path,
    val rotation: Float,
)

/** Holds the splashes currently on screen. Get it with [LocalSplash]. */
class SplashState(val enabled: Boolean) {
    internal val splashes = mutableStateListOf<SplashInstance>()
    private val claimed = mutableSetOf<PointerId>()
    private var nextId = 0L

    /** Throw a splash at [rootPosition] (coordinates relative to the app window). */
    fun splash(rootPosition: Offset, color: Color, sizePx: Float) {
        if (!enabled) return
        if (splashes.size > 12) splashes.removeAt(0)
        splashes += SplashInstance(nextId++, rootPosition, color, sizePx, BlobGenerator.blob(), Random.nextFloat() * 360f)
    }

    /** A control made its own splash for this touch, so the generic tap splash is skipped. */
    fun claim(id: PointerId) { claimed += id }
    internal fun wasClaimed(id: PointerId) = claimed.remove(id)
    internal fun remove(s: SplashInstance) { splashes.remove(s) }
}

val LocalSplash = staticCompositionLocalOf { SplashState(enabled = false) }

private val Overshoot = CubicBezierEasing(0.15f, 1.4f, 0.3f, 1f)

/**
 * Wraps the whole app: every tap leaves a small red splash, and controls using
 * [paintSplash] get their own colour and size. Turns itself off when the phone's
 * "Remove animations" setting is on.
 */
@Composable
fun SplashHost(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val reducedMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val state = remember { SplashState(enabled = !reducedMotion) }
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Generic splash: only for real taps (not the start of a scroll).
                awaitPointerEventScope {
                    val downs = mutableMapOf<PointerId, Pair<Offset, Long>>()
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        for (c in event.changes) {
                            if (c.pressed && !c.previousPressed) {
                                downs[c.id] = c.position to c.uptimeMillis
                            } else if (!c.pressed && c.previousPressed) {
                                val down = downs.remove(c.id)
                                val claimed = state.wasClaimed(c.id)
                                if (down != null && !claimed &&
                                    (c.position - down.first).getDistance() < touchSlop &&
                                    c.uptimeMillis - down.second < 500
                                ) {
                                    state.splash(down.first, SentosaColors.Red, with(density) { SplashSize.Tap.toPx() })
                                }
                            }
                        }
                    }
                }
            }
    ) {
        CompositionLocalProvider(LocalSplash provides state) { content() }
        SplashLayer(state)
    }
}

@Composable
private fun SplashLayer(state: SplashState) {
    Box(Modifier.fillMaxSize()) {
        for (s in state.splashes) {
            key(s.id) { SplashView(s) { state.remove(s) } }
        }
    }
}

@Composable
private fun SplashView(s: SplashInstance, onDone: () -> Unit) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(900, easing = LinearEasing))
        onDone()
    }
    Canvas(Modifier.fillMaxSize()) {
        val p = t.value
        val scale: Float
        val alpha: Float
        if (p < 0.55f) {
            scale = 0.1f + 0.9f * Overshoot.transform(p / 0.55f)
            alpha = 1f - 0.05f * (p / 0.55f)
        } else {
            val k = (p - 0.55f) / 0.45f
            scale = 1f + 0.05f * k
            alpha = 0.95f * (1f - k)
        }
        translate(s.center.x, s.center.y) {
            rotate(s.rotation, pivot = Offset.Zero) {
                scale(s.sizePx * scale, pivot = Offset.Zero) {
                    drawPath(s.path, s.color, alpha = alpha.coerceIn(0f, 1f))
                }
            }
        }
    }
}

/** Gives this control its own paint splash (colour and size) when pressed. */
fun Modifier.paintSplash(color: Color = SentosaColors.Red, splashSize: Dp = SplashSize.Tap): Modifier = composed {
    val state = LocalSplash.current
    val density = LocalDensity.current
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    this
        .onGloballyPositioned { coords = it }
        .pointerInput(color, splashSize) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    for (c in event.changes) {
                        if (c.pressed && !c.previousPressed) {
                            state.claim(c.id)
                            coords?.takeIf { it.isAttached }?.let {
                                state.splash(it.localToRoot(c.position), color, with(density) { splashSize.toPx() })
                            }
                        }
                    }
                }
            }
        }
}

/** Marks touches on this area as handled elsewhere (the room painter makes its own splash). */
fun Modifier.noTapSplash(): Modifier = composed {
    val state = LocalSplash.current
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.filter { it.pressed && !it.previousPressed }.forEach { state.claim(it.id) }
            }
        }
    }
}
