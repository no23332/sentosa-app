@file:OptIn(ExperimentalLayoutApi::class)

package ro.sentosa.app.feature.visualizer

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ro.sentosa.app.AppContainer
import ro.sentosa.app.R
import ro.sentosa.app.designsystem.components.ButtonStyle
import ro.sentosa.app.designsystem.components.DarkTopScreen
import ro.sentosa.app.designsystem.components.SentosaButton
import ro.sentosa.app.designsystem.components.SentosaChip
import ro.sentosa.app.designsystem.components.SentosaIcons
import ro.sentosa.app.designsystem.components.Spacer
import ro.sentosa.app.designsystem.splash.LocalSplash
import ro.sentosa.app.designsystem.splash.noTapSplash
import ro.sentosa.app.designsystem.theme.Lato
import ro.sentosa.app.designsystem.theme.SentosaColors
import ro.sentosa.app.designsystem.theme.SentosaType
import ro.sentosa.app.designsystem.theme.isEnglish
import ro.sentosa.app.feature.common.SwatchDot
import ro.sentosa.app.feature.common.SwatchMini
import kotlin.math.min

@Composable
fun VisualizerScreen(container: AppContainer, initialProductId: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val vm: VisualizerViewModel = viewModel { VisualizerViewModel(app, container.catalog, container.cart, initialProductId) }
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.message) {
        state.message?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); vm.clearMessage() }
    }
    BackHandler(enabled = state.photo != null) { vm.reset() }

    if (state.photo == null) UploadView(vm, state.preparing, onBack) else EditorView(vm, state)
}

// ---------------------------------------------------------------------------------------------
// 1/2: choose a photo

@Composable
private fun UploadView(vm: VisualizerViewModel, preparing: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(vm::loadUri) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) cameraUri?.let(vm::loadUri) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()) {
        Row(Modifier.padding(start = 8.dp, top = 8.dp)) {
            Box(Modifier.size(44.dp).clickable(onClick = onBack), Alignment.Center) {
                Icon(SentosaIcons.Back, stringResource(R.string.back), tint = SentosaColors.Dark)
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.viz_kicker), style = SentosaType.Kicker)
            Text(stringResource(R.string.viz_title), style = SentosaType.H1.copy(fontSize = 26.sp), modifier = Modifier.padding(top = 4.dp))
            Text(stringResource(R.string.viz_intro), style = SentosaType.Small.copy(fontSize = 13.5.sp), modifier = Modifier.padding(top = 6.dp))
        }
        ScanPreview(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp), preparing)
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SentosaButton("📷  " + stringResource(R.string.viz_camera), {
                val uri = PhotoIO.cameraUri(context); cameraUri = uri; takePhoto.launch(uri)
            }, style = ButtonStyle.Red, fullWidth = true, enabled = !preparing)
            SentosaButton("🖼  " + stringResource(R.string.viz_gallery), {
                pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, fullWidth = true, enabled = !preparing)
            SentosaButton(stringResource(R.string.viz_sample), { vm.loadSample() }, style = ButtonStyle.Outline, fullWidth = true, enabled = !preparing)
        }
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            listOf(R.string.viz_step1, R.string.viz_step2, R.string.viz_step3).forEachIndexed { i, s ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(22.dp).background(SentosaColors.Dark), Alignment.Center) {
                        Text("${i + 1}", color = Color.White, fontSize = 11.sp, fontFamily = Lato)
                    }
                    Text(stringResource(s), style = SentosaType.Small.copy(color = SentosaColors.Ink), modifier = Modifier.padding(start = 10.dp))
                }
            }
        }
    }
}

/** The sample room with a red scan line and wall outlines, as in mockup 08. */
@Composable
private fun ScanPreview(modifier: Modifier, preparing: Boolean) {
    val room = remember { SampleRoom.photo().asImageBitmap() }
    val t = rememberInfiniteTransition(label = "scan")
    val scan by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "line")
    val outline by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "outline")
    Box(modifier.fillMaxWidth().aspectRatio(SampleRoom.W / SampleRoom.H.toFloat()).background(Color(0xFF222222)).clipToBounds()) {
        Image(room, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / 336f
            SampleRoom.walls.drop(1).forEach { wall ->
                val path = Path().apply {
                    wall.points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * k, y * k) else lineTo(x * k, y * k) }
                    close()
                }
                drawPath(path, SentosaColors.Red.copy(alpha = 0.14f * outline))
                drawPath(path, SentosaColors.Red.copy(alpha = outline), style = Stroke(1.5.dp.toPx()))
            }
            val y = scan * size.height
            drawRect(SentosaColors.Red.copy(alpha = 0.25f), Offset(0f, y - 8.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 16.dp.toPx()))
            drawRect(SentosaColors.Red, Offset(0f, y - 1.5.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 3.dp.toPx()))
        }
        HintChip(
            if (preparing) stringResource(R.string.viz_preparing) else stringResource(R.string.viz_step2).substringBefore(':'),
            Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
        )
        if (preparing) CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
    }
}

// ---------------------------------------------------------------------------------------------
// 2/2: paint the walls

@Composable
private fun EditorView(vm: VisualizerViewModel, state: VizUiState) {
    val context = LocalContext.current
    val english = isEnglish()
    val splash = LocalSplash.current
    val density = LocalDensity.current
    var showOriginal by remember { mutableStateOf(false) }
    var imageCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val photo = state.photo ?: return
    DarkTopScreen()
    val savedMsg = stringResource(R.string.viz_saved)
    val addedMsg = stringResource(R.string.added_to_cart)

    val latest by rememberUpdatedState(state)
    val pulse by rememberInfiniteTransition(label = "sel").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse",
    )

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Photo
        BoxWithConstraints(Modifier.fillMaxWidth().background(SentosaColors.Dark).statusBarsPadding()) {
            val aspect = photo.width / photo.height.toFloat()
            val dispH = min(maxWidth.value / aspect, 470f).dp
            val dispW = (dispH.value * aspect).dp
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(dispW, dispH)
                    .noTapSplash()
                    .onGloballyPositioned { imageCoords = it }
                    .pointerInput(photo) {
                        detectTapGestures { off ->
                            val x = (off.x / size.width * photo.width).toInt()
                            val y = (off.y / size.height * photo.height).toInt()
                            vm.tap(x, y)
                            val hex = latest.current?.hex
                            val color = when {
                                latest.mode == EditMode.Erase -> Color.White
                                hex != null -> Color(hex)
                                else -> SentosaColors.Dark
                            }
                            imageCoords?.takeIf { it.isAttached }?.let {
                                splash.splash(it.localToRoot(off), color, with(density) { 48.dp.toPx() })
                            }
                        }
                    },
            ) {
                val shown = if (showOriginal) state.photoImage else state.rendered ?: state.photoImage
                shown?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
                if (!showOriginal) state.selectionOverlay?.let {
                    Image(it, null, Modifier.fillMaxSize().alpha(pulse * 0.6f), contentScale = ContentScale.FillBounds)
                }
                if (state.busy) CircularProgressIndicator(Modifier.align(Alignment.Center).size(36.dp), color = Color.White, strokeWidth = 3.dp)
            }
            HintChip(
                when {
                    state.busy -> stringResource(R.string.viz_detecting)
                    showOriginal -> stringResource(R.string.viz_before)
                    state.mode == EditMode.Extend -> stringResource(R.string.viz_mode_help_add)
                    state.mode == EditMode.Erase -> stringResource(R.string.viz_mode_help_erase)
                    else -> stringResource(R.string.viz_tap_hint)
                },
                Modifier.align(Alignment.TopCenter).padding(top = 12.dp, start = 12.dp, end = 60.dp),
            )
            Column(Modifier.align(Alignment.TopEnd).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolButton(SentosaIcons.Compare, stringResource(R.string.viz_before), active = showOriginal, modifier = Modifier.pointerInput(Unit) {
                    detectTapGestures(onPress = { showOriginal = true; tryAwaitRelease(); showOriginal = false })
                })
                ToolButton(SentosaIcons.Undo, stringResource(R.string.viz_undo), enabled = state.canUndo, onClick = vm::undo)
                ToolButton(SentosaIcons.Share, stringResource(R.string.viz_share), onClick = { vm.renderedBitmap()?.let { PhotoIO.share(context, it) } })
                if (PhotoIO.canSaveToGallery) {
                    ToolButton(SentosaIcons.Download, stringResource(R.string.viz_save), onClick = {
                        vm.renderedBitmap()?.let { if (PhotoIO.saveToGallery(context, it)) Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show() }
                    })
                }
            }
        }

        // Controls
        Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth()) {
                TabLabel(stringResource(R.string.viz_tab_colors), !state.wallpaperTab, Modifier.weight(1f)) { vm.setTab(false) }
                TabLabel(stringResource(R.string.viz_tab_wallpaper), state.wallpaperTab, Modifier.weight(1f)) { vm.setTab(true) }
            }
            HorizontalDivider(color = SentosaColors.Divider)
            LazyRow(
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(if (state.wallpaperTab) state.wallpapers else state.palette, key = { it.id }) { s ->
                    SwatchDot(s, selected = state.current?.id == s.id, onClick = { vm.chooseSwatch(s) }, size = 42.dp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SentosaChip(stringResource(R.string.viz_mode_paint), state.mode == EditMode.Paint, { vm.setMode(EditMode.Paint) })
                SentosaChip(stringResource(R.string.viz_mode_add), state.mode == EditMode.Extend, { vm.setMode(EditMode.Extend) })
                SentosaChip(stringResource(R.string.viz_mode_erase), state.mode == EditMode.Erase, { vm.setMode(EditMode.Erase) })
            }
            val sel = state.selected
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (sel == null) stringResource(R.string.viz_none_selected)
                        else stringResource(R.string.viz_selected, wallName(sel)),
                        style = SentosaType.Small.copy(color = SentosaColors.Muted),
                    )
                    Text((sel?.swatch ?: state.current)?.name(english).orEmpty(), style = SentosaType.H3.copy(fontSize = 17.sp))
                }
                Text(
                    stringResource(R.string.viz_add_cart),
                    color = SentosaColors.Red, fontFamily = Lato, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    modifier = Modifier.clickable {
                        if (vm.addSelectedToCart()) Toast.makeText(context, addedMsg, Toast.LENGTH_SHORT).show()
                    }.padding(8.dp),
                )
            }
            if (state.layers.isNotEmpty()) {
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.layers.forEach { l ->
                        Row(
                            Modifier
                                .background(if (l.id == state.selectedId) SentosaColors.Soft else Color.White)
                                .padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SwatchMini(l.swatch.hex, l.swatch.pattern)
                            Text(" ${wallName(l)}: ${l.swatch.name(english)}", fontSize = 10.5.sp, fontFamily = Lato, color = SentosaColors.Ink)
                        }
                    }
                }
            }
            Spacer(14.dp)
            Text(
                "← " + stringResource(R.string.viz_new_photo),
                style = SentosaType.Small.copy(color = SentosaColors.Dark, fontWeight = FontWeight.Bold),
                modifier = Modifier.clickable { vm.reset() }.padding(vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun wallName(l: WallLayer): String = l.nameRes?.let { stringResource(it) } ?: stringResource(R.string.viz_wall_n, l.number)

@Composable
private fun TabLabel(text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text.uppercase(),
            style = SentosaType.Button,
            color = if (on) SentosaColors.Dark else SentosaColors.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        Box(Modifier.fillMaxWidth().height(3.dp).background(if (on) SentosaColors.Red else Color.Transparent))
    }
}

@Composable
private fun HintChip(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.background(Color(0x99000000)).padding(horizontal = 10.dp, vertical = 6.dp),
        color = Color.White, fontSize = 11.sp, fontFamily = Lato, textAlign = TextAlign.Center,
    )
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    Box(
        modifier
            .size(40.dp)
            .shadow(3.dp)
            .background(if (active) SentosaColors.Red else Color.White.copy(alpha = 0.94f))
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.4f),
        Alignment.Center,
    ) {
        Icon(icon, description, tint = if (active) Color.White else SentosaColors.Dark, modifier = Modifier.size(20.dp))
    }
}
