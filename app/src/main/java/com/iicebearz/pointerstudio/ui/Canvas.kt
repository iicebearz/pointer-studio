package com.iicebearz.pointerstudio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iicebearz.pointerstudio.R
import com.iicebearz.pointerstudio.core.Icon
import com.iicebearz.pointerstudio.core.IconRenderer
import com.iicebearz.pointerstudio.core.Specs
import com.iicebearz.pointerstudio.data.*
import com.iicebearz.pointerstudio.model.PointerTypes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.roundToInt

private val BG = linkedMapOf(
    "grid-dark" to (R.string.bg_grid_dark to C.Dark),
    "grid-light" to (R.string.bg_grid_light to C.Cream2),
    "blank" to (R.string.bg_blank to C.Dim),
    "paper" to (R.string.bg_paper to C.Grid),
)

/**
 * Canvas hero. live = TYPE yang dipratinjau (editor > override stage > tester).
 * Mouse fisik: stage memakai PointerIcon sistem (menguji hook). Sentuhan: pratinjau digambar mengikuti jari.
 */
@Composable
fun CanvasView(
    modifier: Modifier, topInset: androidx.compose.ui.unit.Dp,
    live: Int, tester: Int, onTester: (Int) -> Unit, onLive: (Int?) -> Unit,
    cfg: TypeConfig, image: ImageEntity?, settings: GlobalSettings, auto: Pair<String, String>?,
    bg: String, onBg: (String) -> Unit, onToast: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val dens = LocalDensity.current.density
    val reduced = rememberReducedMotion()
    val bgDur = if (reduced) 0 else 350
    var last by remember { mutableStateOf(Offset(180f * dens, 150f * dens)) }
    var mouse by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var menuOpen by remember { mutableStateOf(false) }
    var bgOpen by remember { mutableStateOf(false) }
    var bgTick by remember { mutableIntStateOf(0) }
    val light = bg == "grid-light" || bg == "paper"

    // Animasi latar, warna grid, garis paper, dan warna konten saat ◐ mengganti latar.
    val bgBase by animateColorAsState(
        when (bg) { "grid-light", "paper" -> C.Cream2; "blank" -> C.Dim; else -> C.Dark },
        tween(bgDur), label = "canvasBg",
    )
    val content by animateColorAsState(if (light) C.Dark else C.On, tween(bgDur), label = "canvasContent")
    val gridColor by animateColorAsState(
        when (bg) { "grid-dark" -> C.Dim; "grid-light", "paper" -> C.Grid; else -> C.Dim },
        tween(bgDur), label = "canvasGrid",
    )
    val gridAlpha by animateFloatAsState(if (bg == "grid-dark" || bg == "grid-light") 1f else 0f, tween(bgDur), label = "gridAlpha")
    val paperAlpha by animateFloatAsState(if (bg == "paper") 1f else 0f, tween(bgDur), label = "paperAlpha")

    LaunchedEffect(bgOpen, bgTick) { if (bgOpen) { delay(3000); bgOpen = false } } // timer 3 dtk, direset oleh interaksi
    BackHandler(menuOpen || bgOpen) { menuOpen = false; bgOpen = false }

    val a = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) { a.animateTo(1f, tween(if (reduced) 0 else 600)) } // fade + scale 1.02 -> 1

    val sizePx = (cfg.effSize(settings) * dens).roundToInt().coerceAtLeast(1)
    val req = remember(live, cfg, image, settings, auto, sizePx) { Specs.full(live, cfg, image, settings, sizePx, auto) }
    val icon by produceState<Icon?>(null, req.json, req.uploadFile) { value = withContext(Dispatchers.Default) { IconRenderer.render(ctx, req) } }
    val hidden = live == 0 && cfg.enabled
    val sysIcon = remember(live) { PointerIcon(android.view.PointerIcon.getSystemIcon(ctx, live)) } // [uji] konstruktor Compose

    BoxWithConstraints(
        modifier.graphicsLayerAnim(a.value).clipToBounds().background(bgBase)
            .drawBehind { drawBg(gridColor, gridAlpha, paperAlpha, dens) }
            .onSizeChanged { size = it }
            .pointerHoverIcon(sysIcon)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        val ch = e.changes.firstOrNull() ?: continue
                        last = ch.position; mouse = ch.type == PointerType.Mouse
                    }
                }
            },
    ) {
        val maxH = maxHeight
        // Badge Size (kanan atas)
        Text("${cfg.effSize(settings)}", Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = topInset + 10.dp),
            style = T.badge.copy(color = content))
        // Stage interaktif
        Box(Modifier.fillMaxSize().padding(start = 16.dp, end = 56.dp, top = topInset + 52.dp, bottom = 68.dp), contentAlignment = Alignment.Center) {
            Stage(tester, content, last, size, onLive)
        }
        // Live inspector
        val t = PointerTypes.of(live)
        val tLabel = stringResource(t.labelRes)
        Text(stringResource(R.string.canvas_inspector, tLabel, t.constant, live, (last.x / dens).roundToInt(), (last.y / dens).roundToInt()),
            Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 40.dp).widthIn(max = 300.dp).clip(CircleShape)
                .background(C.Dim).padding(horizontal = 10.dp, vertical = 5.dp),
            style = T.small.copy(color = C.On, fontSize = 10.5.sp), maxLines = 1)
        // Pratinjau pointer (hanya non-mouse)
        if (!mouse && !hidden) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            icon?.let { drawImage(it.bitmap.asImageBitmap(), Offset(last.x - it.hotX, last.y - it.hotY)) }
        }
        // Tutup popup bila ketuk di luar
        if (menuOpen || bgOpen) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { menuOpen = false; bgOpen = false } })

        val popDur = if (reduced) 0 else 180
        AnimatedVisibility(
            visible = bgOpen,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 62.dp, bottom = 88.dp),
            enter = fadeIn(tween(popDur)) + scaleIn(tween(popDur), initialScale = 0.88f, transformOrigin = TransformOrigin(1f, 1f)),
            exit = fadeOut(tween(popDur)) + scaleOut(tween(popDur), targetScale = 0.88f, transformOrigin = TransformOrigin(1f, 1f)),
        ) {
            Row(
                Modifier.clip(CircleShape).background(C.Dim).padding(6.dp)
                    .pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent(); bgTick++ } } },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BG.forEach { (id, v) ->
                    val label = stringResource(v.first)
                    val toastText = stringResource(R.string.canvas_bg_toast, label)
                    val burst = rememberBurstState()
                    Box(Modifier.particleBurst(burst).size(28.dp).clip(CircleShape).background(v.second).border(2.dp, C.On, CircleShape)
                        .semantics { contentDescription = label; selected = id == bg }
                        .clickable { burst.fire(); onBg(id); bgTick++; onToast(toastText) })
                }
            }
        }
        AnimatedVisibility(
            visible = menuOpen,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 88.dp),
            enter = fadeIn(tween(popDur)) + scaleIn(tween(popDur), initialScale = 0.86f, transformOrigin = TransformOrigin(1f, 1f)),
            exit = fadeOut(tween(popDur)) + scaleOut(tween(popDur), targetScale = 0.86f, transformOrigin = TransformOrigin(1f, 1f)),
        ) {
            TesterMenu(maxH - 96.dp, tester) { picked ->
                if (picked == null) menuOpen = false else { onTester(picked); menuOpen = false }
            }
        }

        // Kolom kontrol mengambang: ◐ di atas, tester 8 dp di bawahnya
        Fab("◐", stringResource(R.string.canvas_change_bg), Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 84.dp)) { menuOpen = false; bgOpen = !bgOpen; bgTick++ }
        Fab(
            "☰", stringResource(R.string.canvas_cursor_test),
            Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 36.dp),
            expanded = menuOpen,
            expandedDesc = stringResource(R.string.state_open),
            collapsedDesc = stringResource(R.string.state_closed),
        ) { bgOpen = false; menuOpen = !menuOpen }
    }
}

private fun Modifier.graphicsLayerAnim(p: Float) = this.graphicsLayer { alpha = p; scaleX = 1.02f - 0.02f * p; scaleY = 1.02f - 0.02f * p }

@Composable
private fun Fab(
    glyph: String, desc: String, modifier: Modifier, expanded: Boolean? = null,
    expandedDesc: String = "", collapsedDesc: String = "", onClick: () -> Unit,
) {
    Box(modifier.size(48.dp).clickable(onClick = onClick).semantics {
        contentDescription = desc
        if (expanded != null) stateDescription = if (expanded) expandedDesc else collapsedDesc
    }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(C.Dim), contentAlignment = Alignment.Center) { Text(glyph, style = T.body.copy(color = C.On, fontSize = 18.sp)) }
    }
}

private data class TesterRow(val type: Int, val label: String)

@Composable
private fun TesterMenu(maxH: androidx.compose.ui.unit.Dp, tester: Int, onPick: (Int?) -> Unit) {
    val scroll = rememberScrollState()
    val dur = motionTime(180)
    val closeLabel = stringResource(R.string.tester_close)
    val items = PointerTypes.tester.map { TesterRow(it.type, stringResource(it.labelRes)) }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier.width(220.dp).heightIn(max = minOf(maxH, 220.dp)).clip(shape).background(C.Cream)
            .border(1.dp, C.Grid, shape)
            .elasticOverscroll(scroll).verticalScroll(scroll).padding(5.dp)
            .semantics { collectionInfo = CollectionInfo(8, 2) },
    ) {
        (items + TesterRow(-1, closeLabel)).chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { item ->
                    TesterCell(
                        item = item,
                        selected = item.type == tester,
                        modifier = Modifier.weight(1f),
                        onClick = { picked ->
                            if (picked == null) onPick(null) else onPick(picked)
                        },
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TesterCell(item: TesterRow, selected: Boolean, modifier: Modifier = Modifier, onClick: (Int?) -> Unit) {
    val burst = rememberBurstState()
    val close = item.type < 0
    Box(
        modifier.then(if (!close) Modifier.particleBurst(burst) else Modifier)
            .heightIn(min = 32.dp).clip(RoundedCornerShape(10.dp)).background(if (selected) C.Dark else Color.Transparent)
            .clickable {
                if (close) onClick(null) else { burst.fire(); onClick(item.type) }
            }
            .semantics { role = if (close) Role.Button else Role.RadioButton; if (!close) this.selected = selected }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(item.label, style = T.body.copy(fontSize = 11.5.sp, lineHeight = 13.5.sp, color = if (selected) C.On else C.Dark), maxLines = 2)
    }
}

private fun DrawScope.drawBg(gridColor: Color, gridAlpha: Float, paperAlpha: Float, dens: Float) {
    val step = 24f * dens
    if (gridAlpha > 0.001f) {
        val c = gridColor.copy(alpha = gridColor.alpha * gridAlpha)
        var x = 0f; while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
        var y = 0f; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), 1f); y += step }
    }
    if (paperAlpha > 0.001f) {
        val c = gridColor.copy(alpha = gridColor.alpha * paperAlpha)
        var y = 23f * dens; while (y < size.height) { drawRect(c, Offset(0f, y), Size(size.width, dens)); y += step }
    }
}

// ---------------------------------------------------------------- stage uji ----

@Composable
private fun Chip(text: String, modifier: Modifier = Modifier, radius: Int = 999, pad: Int = 10) =
    Box(modifier.clip(RoundedCornerShape(radius.dp)).background(C.Dim).padding(horizontal = 16.dp, vertical = pad.dp), contentAlignment = Alignment.Center) {
        Text(text, style = T.body.copy(color = C.On))
    }

private fun Modifier.dashed(color: Color, radiusDp: Float = 0f) = drawBehind {
    drawRoundRect(color, cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusDp * density), style = Stroke(2f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * density, 8f * density))))
}

@Composable
private fun Stage(tester: Int, content: Color, last: Offset, canvas: IntSize, setLive: (Int?) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (tester) {
            1000 -> Text(stringResource(R.string.canvas_hint_move), style = T.small.copy(color = content))
            1020 -> Chip(stringResource(R.string.tester_hold_drag), Modifier.pointerInput(Unit) { detectTapGestures(onPress = { setLive(1021); tryAwaitRelease(); setLive(null) }) })
            1008 -> {
                val placeholder = stringResource(R.string.tester_type_here)
                var txt by remember(placeholder) { mutableStateOf(placeholder) }
                val a11y = stringResource(R.string.tester_text_a11y)
                BasicTextField(txt, { txt = it }, Modifier.widthIn(min = 160.dp).clip(CircleShape).background(C.Dim).padding(horizontal = 16.dp, vertical = 10.dp)
                    .semantics { contentDescription = a11y }, textStyle = T.body.copy(color = C.On), cursorBrush = SolidColor(C.Taupe))
            }
            1009 -> {
                var upright by remember { mutableStateOf(true) }
                val word = stringResource(R.string.tester_sample_word)
                val toggle = stringResource(R.string.tester_orientation_toggle)
                Box(Modifier.height(90.dp), contentAlignment = Alignment.Center) {
                    if (upright) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        word.forEach { Text(it.toString(), style = T.body.copy(color = content, fontSize = 11.sp, lineHeight = 12.sp)) }
                    } else Text(word, Modifier.rotate(90f), style = T.body.copy(color = content), softWrap = false)
                }
                Chip(toggle, Modifier.clickable { upright = !upright })
            }
            1022 -> {
                val strokes = remember { mutableStateListOf<List<Offset>>() }
                var cur by remember { mutableStateOf<List<Offset>>(emptyList()) }
                Box(Modifier.size(260.dp, 90.dp).dashed(C.Taupe).pointerInput(Unit) {
                    detectDragGestures(onDragStart = { cur = listOf(it) }, onDragEnd = { strokes.add(cur); cur = emptyList() }, onDragCancel = { cur = emptyList() }) { ch, _ -> ch.consume(); cur = cur + ch.position }
                }.drawBehind {
                    (strokes + listOf(cur)).forEach { s -> s.zipWithNext { p, q -> drawLine(C.Taupe, p, q, 2f * density, StrokeCap.Round) } }
                })
                Chip(stringResource(R.string.clear), Modifier.clickable { strokes.clear(); cur = emptyList() })
            }
            1003 -> {
                val src = remember { MutableInteractionSource() }
                val hov by src.collectIsHoveredAsState()
                var tapped by remember { mutableStateOf(false) }
                Chip("?", Modifier.hoverable(src).clickable { tapped = !tapped })
                if (hov || tapped) Text(stringResource(R.string.tester_help_reply), style = T.small.copy(color = content))
            }
            1006 -> {
                var sel by remember { mutableStateOf<String?>(null) }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    (1..3).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        "ABCD".forEach { x -> val id = "$x$r"
                            Box(Modifier.width(52.dp).clip(RoundedCornerShape(4.dp)).background(if (sel == id) C.Taupe else C.Dim).clickable { sel = id }.padding(6.dp), contentAlignment = Alignment.Center) {
                                Text(id, style = T.body.copy(color = C.On))
                            }
                        }
                    } }
                }
            }
            1011 -> { var n by remember { mutableIntStateOf(0) }; Chip(stringResource(R.string.tester_object_count, n), Modifier.clickable { n++ }) }
            1012 -> {
                Box(Modifier.dashed(C.Taupe).padding(horizontal = 40.dp, vertical = 14.dp)) { Text(stringResource(R.string.tester_drop_area), style = T.body.copy(color = content)) }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("no-drop" to 1012, "alias" to 1010, "all-scroll" to 1013).forEach { (n, t) -> Chip(n, Modifier.clickable { setLive(t) }) }
                }
            }
            1014 -> ResizeStage(content, setLive)
            1013 -> {
                val ang = Math.toDegrees(atan2((last.y - canvas.height / 2f).toDouble(), (last.x - canvas.width / 2f).toDouble())).toFloat() + 90f
                Box(Modifier.size(80.dp).border(2.dp, C.Taupe, CircleShape), contentAlignment = Alignment.Center) {
                    Text("↑", Modifier.rotate(ang), style = T.body.copy(color = content, fontSize = 40.sp))
                }
            }
            1004 -> {
                val reduced = rememberReducedMotion()
                val rot = if (reduced) 0f else {
                    val v by rememberInfiniteTransition(label = "wait").animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "r")
                    v
                }
                androidx.compose.foundation.Canvas(Modifier.size(40.dp)) {
                    val w = 4f * density
                    drawArc(C.Taupe, rot, 270f, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w))
                }
                Text(stringResource(R.string.tester_processing), style = T.small.copy(color = content))
            }
            1018, 1019 -> {
                var txt by remember(tester) { mutableStateOf("100%") }
                var sc by remember(tester) { mutableFloatStateOf(1f) }
                Chip(txt, Modifier.scale(sc).clickable { txt = if (tester == 1018) "128%" else "100%"; sc = if (tester == 1018) 1.28f else 1f }, radius = 16, pad = 20)
            }
        }
    }
}

@Composable
private fun ResizeStage(content: Color, setLive: (Int?) -> Unit) {
    val dens = LocalDensity.current.density
    var w by remember { mutableFloatStateOf(150f) }
    var h by remember { mutableFloatStateOf(80f) }
    Box(Modifier.size(w.dp, h.dp).border(2.dp, C.Taupe), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.tester_resize_dims, w.roundToInt(), h.roundToInt()), style = T.small.copy(color = content))
        listOf(-1 to -1, 0 to -1, 1 to -1, -1 to 0, 1 to 0, -1 to 1, 0 to 1, 1 to 1).forEach { (hx, hy) ->
            val type = if (hy == 0) 1014 else if (hx == 0) 1015 else if (hx == hy) 1017 else 1016
            val src = remember { MutableInteractionSource() }
            val hov by src.collectIsHoveredAsState()
            var dragging by remember { mutableStateOf(false) }
            LaunchedEffect(hov, dragging) { if (!dragging) setLive(if (hov) type else 1014) }
            val al = when {
                hx < 0 && hy < 0 -> Alignment.TopStart; hx == 0 && hy < 0 -> Alignment.TopCenter; hx > 0 && hy < 0 -> Alignment.TopEnd
                hx < 0 && hy == 0 -> Alignment.CenterStart; hx > 0 && hy == 0 -> Alignment.CenterEnd
                hx < 0 -> Alignment.BottomStart; hx == 0 -> Alignment.BottomCenter; else -> Alignment.BottomEnd
            }
            Box(Modifier.align(al).offset(12.dp * hx, 12.dp * hy).size(24.dp).hoverable(src)
                .pointerInput(Unit) {
                    detectDragGestures(onDragStart = { dragging = true; setLive(type) }, onDragEnd = { dragging = false; setLive(1014) }, onDragCancel = { dragging = false; setLive(1014) }) { ch, d ->
                        ch.consume()
                        if (hx != 0) w = (w + 2 * hx * d.x / dens).coerceIn(50f, 260f)
                        if (hy != 0) h = (h + 2 * hy * d.y / dens).coerceIn(50f, 120f)
                    }
                }, contentAlignment = Alignment.Center) { Box(Modifier.size(13.dp).clip(CircleShape).background(C.Taupe)) }
        }
    }
}
