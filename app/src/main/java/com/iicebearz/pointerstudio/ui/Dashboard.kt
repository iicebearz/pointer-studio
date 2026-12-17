package com.iicebearz.pointerstudio.ui

import android.os.Build
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iicebearz.pointerstudio.R
import com.iicebearz.pointerstudio.core.Specs
import com.iicebearz.pointerstudio.data.*
import com.iicebearz.pointerstudio.model.PointerTypes

@Composable
fun DashboardPage(vm: MainViewModel) {
    val types by vm.types.collectAsStateWithLifecycle()
    val images by vm.images.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val tester by vm.tester.collectAsStateWithLifecycle()
    val editing by vm.editing.collectAsStateWithLifecycle()
    val module by vm.module.collectAsStateWithLifecycle()
    var override by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(tester) { override = null }
    val live = editing ?: override ?: tester
    val cfg = types[live] ?: TypeConfig.blank(live)
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val reducedMotion = rememberReducedMotion()
    val applyBurst = rememberBurstState()
    val resetAllBurst = rememberBurstState()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val full = maxOf(250.dp, maxHeight * 0.42f) + top
        val canvasTween = tween<androidx.compose.ui.unit.Dp>(if (reducedMotion) 0 else 350)
        val canvasH by animateDpAsState(if (prefs.gone) 0.dp else full, canvasTween, label = "canvasH")
        val radius by animateDpAsState(if (prefs.gone) 0.dp else 28.dp, canvasTween, label = "radius")
        val inset by animateDpAsState(if (prefs.gone) top else 0.dp, canvasTween, label = "inset")

        if (!prefs.gone) CanvasView(
            Modifier.fillMaxWidth().height(canvasH), top, live, tester, vm::setTester, { override = it },
            cfg, images[cfg.imageId], s, vm.autoColors, prefs.bg, vm::setBg, vm::toast,
        )
        // Sheet krem menimpa Canvas -28 dp
        Column(
            Modifier.fillMaxSize().padding(top = maxOf(canvasH - 28.dp, 0.dp)).zIndex(1f)
                .clip(RoundedCornerShape(topStart = radius, topEnd = radius)).background(C.Cream),
        ) {
            Grabber(
                prefs.gone, inset,
                desc = stringResource(R.string.grabber_desc),
                hiddenState = stringResource(R.string.canvas_hidden_state),
                visibleState = stringResource(R.string.canvas_visible_state),
            ) { vm.setGone(it) }
            val scroll = rememberScrollState()
            Column(Modifier.weight(1f).elasticOverscroll(scroll).verticalScroll(scroll).padding(horizontal = 16.dp)
                .padding(bottom = 90.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())) {
                Text("Pointer Studio", style = T.title)
                Section(stringResource(if (module.state == ModState.ACTIVE) R.string.scope_system else R.string.scope_preview))
                StatusCard(
                    module,
                    lsposedLabel = stringResource(R.string.lsposed_shortcut),
                    lsposedToast = stringResource(R.string.lsposed_toast),
                ) { vm.toast(it) }
                PointerTypes.groups.forEachIndexed { gi, group ->
                    Section(stringResource(group.labelRes))
                    group.types.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { pt ->
                                val label = stringResource(pt.labelRes)
                                Tile(pt.int, label, types[pt.int] ?: TypeConfig.blank(pt.int), images, s, vm) { vm.openEditor(pt.int) }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    if (gi == 0) Small(stringResource(R.string.default_arrow_note))
                }
                Section(stringResource(R.string.global_defaults))
                GlobalCard(s, vm)
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("↺", { vm.resetGlobal() }, desc = stringResource(R.string.reset_global), burst = resetAllBurst)
                    PillButton(
                        stringResource(R.string.apply), { vm.apply() }, Modifier.weight(1f),
                        enabled = module.canApply && (prefs.dirty.isNotEmpty() || prefs.scalarDirty),
                        burst = applyBurst,
                    )
                }
                Small(
                    when {
                        !module.canApply -> stringResource(R.string.apply_disabled)
                        prefs.dirty.isEmpty() && !prefs.scalarDirty -> stringResource(R.string.no_changes)
                        else -> stringResource(R.string.changed_types, prefs.dirty.size)
                    }, Modifier.fillMaxWidth().padding(top = 6.dp), align = TextAlign.Center,
                )
                var confirm by remember { mutableStateOf(false) }
                Text(stringResource(R.string.restore_system), Modifier.fillMaxWidth().clickable { confirm = true }.padding(vertical = 14.dp).semantics { role = Role.Button }, style = T.body)
                HorizontalLine()
                if (confirm) AlertDialog(
                    onDismissRequest = { confirm = false }, containerColor = C.Cream,
                    title = { Text(stringResource(R.string.restore_dialog_title), style = T.dialogTitle) },
                    text = { Small(stringResource(R.string.restore_dialog_text)) },
                    dismissButton = { TextButton({ confirm = false }) { Text(stringResource(R.string.cancel), style = T.button) } },
                    confirmButton = { TextButton({ confirm = false; vm.restoreAll() }) { Text(stringResource(R.string.restore), style = T.button) } },
                )
            }
        }
    }
    editing?.let { EditorSheet(vm, it) }
}

@Composable private fun HorizontalLine() = Box(Modifier.fillMaxWidth().height(1.dp).background(C.Grid))

@Composable
private fun Grabber(gone: Boolean, topInset: androidx.compose.ui.unit.Dp, desc: String, hiddenState: String, visibleState: String, onSet: (Boolean) -> Unit) {
    var acc by remember { mutableFloatStateOf(0f) }
    Box(
        Modifier.fillMaxWidth().padding(top = topInset).height(28.dp)
            .pointerInput(gone) {
                detectVerticalDragGestures(onDragStart = { acc = 0f }, onDragEnd = { if (kotlin.math.abs(acc) > 36.dp.toPx()) onSet(acc < 0) }) { _, d -> acc += d }
            }
            .clickable { onSet(!gone) }
            .semantics { contentDescription = desc; stateDescription = if (gone) hiddenState else visibleState; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.size(40.dp, 4.dp).clip(CircleShape).background(C.Taupe)) }
}

@Composable
private fun StatusCard(m: ModuleInfo, lsposedLabel: String, lsposedToast: String, onLsposed: (String) -> Unit) {
    val ok = m.state == ModState.ACTIVE
    val bg = if (ok) C.Dark else C.WarnBg
    val fg = if (ok) C.On else C.WarnText
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.padding(top = 10.dp).fillMaxWidth().clip(shape).background(bg).border(1.dp, if (ok) C.Taupe else C.WarnBorder, shape).padding(12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(width = 48.dp, height = 40.dp).drawBehind { drawLine(fg, Offset(size.width, 0f), Offset(size.width, size.height), 1f) }, contentAlignment = Alignment.Center) {
            Text(if (ok) "✓" else "⊘", style = T.body.copy(color = fg, fontSize = 22.sp))
        }
        Column(Modifier.weight(1f)) {
            Text(m.title, style = T.body.copy(color = fg, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 14.sp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (ok) { Dot(); Spacer(Modifier.width(5.dp)) }
                Small(m.sub, color = fg)
            }
        }
        if (m.state == ModState.NOT_ACTIVE) Box(
            Modifier.heightIn(min = 40.dp).clip(CircleShape).background(C.WarnText).clickable { onLsposed(lsposedToast) }.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) { Text(lsposedLabel, style = T.body.copy(color = C.On)) }
    }
}

@Composable
private fun Dot() {
    val reduced = rememberReducedMotion()
    val a = if (reduced) 1f else {
        val v by rememberInfiniteTransition(label = "dot").animateFloat(1f, .25f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "a")
        v
    }
    Box(Modifier.size(6.dp).alpha(a).clip(CircleShape).background(C.Taupe))
}

@Composable
private fun RowScope.Tile(t: Int, label: String, c: TypeConfig, images: Map<Long, ImageEntity>, s: GlobalSettings, vm: MainViewModel, onClick: () -> Unit) {
    val custom = c.isCustom()
    val shape = RoundedCornerShape(16.dp)
    val editDesc = stringResource(R.string.tile_edit_desc, label)
    Column(
        Modifier.weight(1f).clip(shape).background(C.Cream2).border(1.dp, if (custom) C.Dark else C.Grid, shape).clickable(onClick = onClick)
            .semantics { contentDescription = editDesc }.padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconImage(Specs.plain(t, c, images[c.imageId], s, px(32.dp), vm.autoColors), 32.dp)
        Text(label, style = T.body.copy(fontSize = 10.5.sp), maxLines = 1, textAlign = TextAlign.Center)
        Small(stringResource(if (custom) R.string.state_custom else R.string.state_default))
    }
}

@Composable
private fun GlobalCard(s: GlobalSettings, vm: MainViewModel) {
    val sizeBurst = rememberBurstState()
    val opacityBurst = rememberBurstState()
    CardBox {
        Small(stringResource(R.string.canvas_defaults_group))
        StepSlider(stringResource(R.string.size), s.sizeDp, 16, 128, 2, "dp", burst = sizeBurst) { v -> vm.editSettings { it.copy(sizeDp = v) } }
        StepSlider(stringResource(R.string.opacity), s.opacityPercent, 20, 100, 5, "%", burst = opacityBurst) { v -> vm.editSettings { it.copy(opacityPercent = v) } }
        StepSlider(stringResource(R.string.rotation), s.rotationDeg, 0, 315, 45, "°") { v -> vm.editSettings { it.copy(rotationDeg = v) } }
        Small(stringResource(R.string.speed_global))
        StepSlider(stringResource(R.string.sensitivity), s.sensitivity, -7, 7, 1, "") { v -> vm.editSettings { it.copy(sensitivity = v) } }
        StepSlider(stringResource(R.string.dpi_equiv), s.dpi, 400, 3200, 100, "") { v -> vm.editSettings { it.copy(dpi = v) } }
        Small(stringResource(R.string.dpi_note))
        Small(stringResource(R.string.appearance_advanced), Modifier.padding(top = 8.dp))
        SwitchRow(stringResource(R.string.acceleration), s.accelOn) { on -> vm.editSettings { it.copy(accelOn = on) } }
        if (s.accelOn) StepSlider(stringResource(R.string.level), s.accelLevel, 1, 10, 1, "") { v -> vm.editSettings { it.copy(accelLevel = v) } }
        Small(stringResource(R.string.accel_note))
        val autoOk = Build.VERSION.SDK_INT >= 31
        SwitchRow(stringResource(R.string.auto_theme), s.autoTheme && autoOk, enabled = autoOk) { on -> vm.editSettings { it.copy(autoTheme = on) } }
        if (!autoOk) Small(stringResource(R.string.auto_theme_requires))
    }
}
