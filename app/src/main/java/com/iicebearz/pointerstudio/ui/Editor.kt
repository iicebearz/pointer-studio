package com.iicebearz.pointerstudio.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iicebearz.pointerstudio.R
import com.iicebearz.pointerstudio.core.Specs
import com.iicebearz.pointerstudio.data.*
import com.iicebearz.pointerstudio.model.PointerTypes
import com.iicebearz.pointerstudio.model.Presets

/** Editor satu TYPE. Tidak ada aksi massal: semua perubahan hanya untuk TYPE ini. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorSheet(vm: MainViewModel, t: Int) {
    val types by vm.types.collectAsStateWithLifecycle()
    val images by vm.images.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val c = types[t] ?: TypeConfig.blank(t)
    val img = c.imageId?.let { images[it] }
    val pt = PointerTypes.of(t)
    val ptLabel = stringResource(pt.labelRes)
    val dens = androidx.compose.ui.platform.LocalDensity.current.density
    val resetBurst = rememberBurstState()

    ModalBottomSheet(
        onDismissRequest = { vm.closeEditor() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = C.Cream, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        val scroll = rememberScrollState()
        Column(Modifier.elasticOverscroll(scroll).verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, bottom = 24.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(ptLabel, style = T.dialogTitle); Small("${pt.constant} · $t") }
                StepButton("✕", stringResource(R.string.close)) { vm.closeEditor() }
            }
            if (t == 0) {
                SwitchRow(stringResource(R.string.hide_pointer), c.enabled) { on -> vm.editType(0) { it.copy(enabled = on) } }
            } else {
                // ---- hotspot ----
                var hot by remember(c.hotspotX, c.hotspotY) { mutableStateOf(Offset(c.hotspotX, c.hotspotY)) }
                var box by remember { mutableStateOf(IntSize(1, 1)) }
                val hotspotDesc = stringResource(R.string.hotspot_editor_desc)
                Box(Modifier.padding(vertical = 8.dp).size(160.dp).align(Alignment.CenterHorizontally).clip(RoundedCornerShape(16.dp)).background(C.Grid)
                    .semantics { contentDescription = hotspotDesc }
                    .androidx_onSize { box = it }
                    .pointerInput(t) {
                        awaitEachGesture {
                            fun upd(p: Offset) {
                                hot = Offset((p.x / box.width).coerceIn(0f, 1f), (p.y / box.height).coerceIn(0f, 1f))
                                vm.editType(t) { it.copy(hotspotX = hot.x, hotspotY = hot.y) }
                            }
                            val d = awaitFirstDown(); upd(d.position)
                            do {
                                val e = awaitPointerEvent(PointerEventPass.Main)
                                e.changes.forEach { upd(it.position); it.consume() }
                            } while (e.changes.any { it.pressed })
                        }
                    }) {
                    IconImage(Specs.plain(t, c, img, s, px(160.dp), vm.autoColors), 160.dp)
                    Box(Modifier.offset(160.dp * hot.x - 7.dp, 160.dp * hot.y - 7.dp).size(14.dp).clip(CircleShape).background(C.Taupe).border(2.dp, C.On, CircleShape))
                }
                Small(stringResource(R.string.hotspot_label, "%.2f".format(hot.x), "%.2f".format(hot.y)), Modifier.fillMaxWidth(), align = TextAlign.Center)

                // ---- sumber gambar ----
                Section(stringResource(R.string.image_source))
                val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) vm.upload(t, uri) }
                val isPreset = c.enabled && img?.kind == "PRESET"
                val isAosp = c.enabled && img?.kind == "AOSP"
                val isUpload = c.enabled && img?.kind == "UPLOAD"
                val systemLabel = stringResource(R.string.system_default)
                val uploadLabel = stringResource(R.string.upload)
                val uploadedLabel = stringResource(R.string.uploaded_image)
                val aospLabel = stringResource(R.string.preset_aosp)
                Seg(buildList {
                    add(Triple(systemLabel, !c.enabled) { vm.useSystem(t) })
                    add(Triple(uploadLabel, false) { pick.launch("image/*") })
                    if (isUpload) add(Triple(uploadedLabel, true) {})
                    if (isAosp) add(Triple(aospLabel, true) {})
                })
                val curColor = if (isPreset) img!!.color ?: "taupe" else "taupe"
                val favs = prefs.fav
                val list = Presets.forType(t).sortedByDescending { it.id in favs }
                list.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { shape ->
                            val name = stringResource(shape.labelRes)
                            val sel = isPreset && img?.shape == shape.id
                            PresetTile(
                                modifier = Modifier.weight(1f),
                                entity = ImageEntity(kind = "PRESET", shape = shape.id, color = curColor),
                                t = t, c = c, s = s, auto = vm.autoColors,
                                label = (if (shape.id in favs) "★ " else "") + name,
                                desc = stringResource(R.string.preset_desc, name),
                                selected = sel,
                                onClick = { vm.setPreset(t, shape.id, curColor) },
                            )
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Presets.aosp(t)?.let { a ->
                    Section(stringResource(R.string.aosp_presets))
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PresetTile(
                            modifier = Modifier.weight(1f),
                            entity = ImageEntity(kind = "AOSP", shape = a.key),
                            t = t, c = c, s = s, auto = vm.autoColors,
                            label = aospLabel,
                            desc = stringResource(R.string.preset_aosp_desc, a.key),
                            selected = isAosp && img?.shape == a.key,
                            onClick = { vm.setAosp(t, a.key, a.hx, a.hy) },
                        )
                        repeat(3) { Spacer(Modifier.weight(1f)) }
                    }
                }
                if (isPreset) {
                    val shape = img!!.shape!!
                    val colorLabels = listOf(
                        stringResource(R.string.color_charcoal),
                        stringResource(R.string.color_cream),
                        stringResource(R.string.color_taupe),
                    )
                    val favoriteLabel = stringResource(R.string.favorite)
                    Seg(Presets.colors.mapIndexed { i, col ->
                        Triple(colorLabels[i], curColor == col) { vm.setPreset(t, shape, col) }
                    } + Triple((if (shape in favs) "★" else "☆") + " " + favoriteLabel, shape in favs) { vm.toggleFav(shape) },
                        burstIndexes = setOf(Presets.colors.size))
                    SwitchRow(stringResource(R.string.follow_auto_theme), c.followAutoTheme) { on -> vm.editType(t) { it.copy(followAutoTheme = on) } }
                }

                // ---- transformasi per ikon ----
                OverrideSlider(stringResource(R.string.size), c.sizeDp, s.sizeDp, 16, 128, 2, "dp") { v -> vm.editType(t) { it.copy(sizeDp = v) } }
                OverrideSlider(stringResource(R.string.opacity), c.opacityPercent, s.opacityPercent, 20, 100, 5, "%") { v -> vm.editType(t) { it.copy(opacityPercent = v) } }
                val rotOwn = c.rotationDeg != null
                val rot = c.rotationDeg ?: s.rotationDeg
                val rotateLeft = stringResource(R.string.rotate_left)
                val rotateRight = stringResource(R.string.rotate_right)
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.rotation), Modifier.width(84.dp), style = T.body)
                    StepButton("−", rotateLeft, rotOwn) { vm.editType(t) { it.copy(rotationDeg = (rot - 45 + 360) % 360) } }
                    Text("$rot°", Modifier.width(52.dp), style = T.body, textAlign = TextAlign.Center)
                    StepButton("+", rotateRight, rotOwn) { vm.editType(t) { it.copy(rotationDeg = (rot + 45) % 360) } }
                }
                FollowDefault(!rotOwn) { follow -> vm.editType(t) { it.copy(rotationDeg = if (follow) null else s.rotationDeg) } }
            }
            PillButton(
                stringResource(R.string.reset_icon), { vm.resetType(t) },
                Modifier.fillMaxWidth().padding(top = 12.dp), filled = false, enabled = c.isCustom(), burst = resetBurst,
            )
        }
    }
}

@Composable
private fun PresetTile(
    modifier: Modifier, entity: ImageEntity, t: Int, c: TypeConfig, s: GlobalSettings,
    auto: Pair<String, String>?, label: String, desc: String, selected: Boolean, onClick: () -> Unit,
) {
    val burst = rememberBurstState()
    val fake = c.copy(enabled = true)
    Column(
        modifier.particleBurst(burst).clip(RoundedCornerShape(16.dp)).background(C.Cream2)
            .border(1.dp, if (selected) C.Dark else C.Grid, RoundedCornerShape(16.dp))
            .clickable { burst.fire(); onClick() }
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .semantics { contentDescription = desc },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconImage(Specs.plain(t, fake, entity, s, px(32.dp), auto), 32.dp)
        Text(label, style = T.small.copy(color = C.Dark, fontSize = 10.5.sp), textAlign = TextAlign.Center)
    }
}

private fun Modifier.androidx_onSize(f: (IntSize) -> Unit) = this.then(Modifier.onSizeChanged(f))

@Composable
private fun OverrideSlider(label: String, own: Int?, default: Int, min: Int, max: Int, step: Int, unit: String, onSet: (Int?) -> Unit) {
    StepSlider(label, own ?: default, min, max, step, unit, enabled = own != null) { onSet(it) }
    FollowDefault(own == null) { follow -> onSet(if (follow) null else default) }
}

@Composable
private fun FollowDefault(checked: Boolean, onChange: (Boolean) -> Unit) {
    val label = stringResource(R.string.follow_default)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        Small(label)
        Checkbox(checked, onChange, colors = CheckboxDefaults.colors(checkedColor = C.Dark, uncheckedColor = C.Taupe, checkmarkColor = C.On),
            modifier = Modifier.semantics { contentDescription = label })
    }
}
