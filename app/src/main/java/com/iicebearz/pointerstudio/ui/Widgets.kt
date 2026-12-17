package com.iicebearz.pointerstudio.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.iicebearz.pointerstudio.core.Icon
import com.iicebearz.pointerstudio.core.IconRenderer
import com.iicebearz.pointerstudio.core.Specs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable fun Section(text: String) = Text(text.uppercase(), style = T.section, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
@Composable fun Small(text: String, modifier: Modifier = Modifier, color: Color = C.Muted, align: TextAlign? = null) =
    Text(text, style = T.small.copy(color = color), modifier = modifier, textAlign = align)

@Composable
fun CardBox(modifier: Modifier = Modifier, bg: Color = C.Cream2, border: Color = C.Grid, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(bg).border(1.dp, border, shape).padding(12.dp), content = content)
}

/** .btn (isi gelap) dan .btn.alt (krem2 + garis). Tinggi minimal 48 dp. */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = true, enabled: Boolean = true, desc: String? = null, burst: BurstState? = null) {
    val bg = if (filled) C.Dark else C.Cream2
    val fg = if (filled) C.On else C.Dark
    val fallbackBurst = rememberBurstState()
    val b = burst ?: fallbackBurst
    Box(
        Modifier.then(if (burst != null) Modifier.particleBurst(b) else Modifier)
            .heightIn(min = 48.dp).clip(CircleShape).background(bg.copy(alpha = if (enabled) 1f else .4f))
            .then(if (filled) Modifier else Modifier.border(1.dp, C.Grid, CircleShape))
            .clickable(enabled = enabled) { if (enabled) b.fire(); onClick() }
            .semantics { if (desc != null) contentDescription = desc }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.button.copy(color = fg.copy(alpha = if (enabled) 1f else .5f))) }
}

@Composable
fun StepButton(text: String, desc: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(Modifier.minimumInteractiveComponentSize().size(36.dp).clip(CircleShape).background(C.Dark2.copy(alpha = if (enabled) 1f else .4f))
        .clickable(enabled = enabled, onClick = onClick).semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
        Text(text, style = T.body.copy(color = C.On))
    }
}

@Composable
fun StepSlider(label: String, value: Int, min: Int, max: Int, step: Int, unit: String, modifier: Modifier = Modifier, enabled: Boolean = true, burst: BurstState? = null, onChange: (Int) -> Unit) {
    var local by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Row(modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(84.dp), style = T.body.copy(color = if (enabled) C.Dark else C.Muted))
        Slider(
            value = local, onValueChange = { local = it; onChange(it.roundToInt()) },
            onValueChangeFinished = { if (enabled) burst?.fire() },
            valueRange = min.toFloat()..max.toFloat(), steps = (max - min) / step - 1, enabled = enabled,
            modifier = Modifier.weight(1f).semantics { contentDescription = label },
            colors = SliderDefaults.colors(thumbColor = C.Dark, activeTrackColor = C.Dark, inactiveTrackColor = C.Grid,
                disabledThumbColor = C.Taupe, disabledActiveTrackColor = C.Taupe, disabledInactiveTrackColor = C.Grid,
                activeTickColor = C.Dark, inactiveTickColor = C.Grid, disabledActiveTickColor = C.Taupe, disabledInactiveTickColor = C.Grid),
        )
        Text("${local.roundToInt()}$unit", Modifier.width(44.dp), style = T.body, textAlign = TextAlign.End)
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, enabled: Boolean = true, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    Row(modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = T.body)
        Switch(
            checked = checked, onCheckedChange = onChange, enabled = enabled, modifier = Modifier.semantics { contentDescription = label },
            colors = SwitchDefaults.colors(checkedTrackColor = C.Dark, checkedThumbColor = C.On, checkedBorderColor = C.Dark,
                uncheckedTrackColor = C.Grid, uncheckedThumbColor = C.Taupe, uncheckedBorderColor = C.Taupe),
        )
    }
}

/** Segmen (.seg): pil bulat, aktif = gelap. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Seg(items: List<Triple<String, Boolean, () -> Unit>>, modifier: Modifier = Modifier, burstIndexes: Set<Int> = emptySet()) {
    FlowRow(modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEachIndexed { i, (text, on, click) ->
            val burst = rememberBurstState()
            Box(Modifier.then(if (i in burstIndexes) Modifier.particleBurst(burst) else Modifier)
                .heightIn(min = 40.dp).clip(CircleShape).background(if (on) C.Dark else C.Grid)
                .clickable { if (i in burstIndexes) burst.fire(); click() }
                .padding(horizontal = 12.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                Text(text, style = T.body.copy(color = if (on) C.On else C.Dark))
            }
        }
    }
}

/** Render lewat core Rust (hasil sama dengan yang dikirim ke sistem), di thread latar. */
@Composable
fun IconImage(req: Specs.Req, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val icon by produceState<Icon?>(null, req.json, req.uploadFile) {
        value = withContext(Dispatchers.Default) { IconRenderer.render(ctx, req) }
    }
    Box(modifier.size(size)) { icon?.let { Image(it.bitmap.asImageBitmap(), null, Modifier.fillMaxSize()) } }
}

@Composable
fun px(dp: Dp): Int = with(LocalDensity.current) { dp.roundToPx() }
