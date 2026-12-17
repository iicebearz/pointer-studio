package com.iicebearz.pointerstudio.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Hormati pengaturan sistem: Animator duration scale = 0 berarti tanpa animasi. */
@Composable
fun rememberReducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember(ctx) {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

@Composable
fun motionTime(ms: Int): Int = if (rememberReducedMotion()) 0 else ms

/** Status pemicu ledakan partikel kecil; dipanggil hanya dari aksi yang disetujui. */
class BurstState {
    var trigger by mutableIntStateOf(0)
        private set
    fun fire() { trigger++ }
}

@Composable
fun rememberBurstState(): BurstState = remember { BurstState() }

private val BURST_COLORS = listOf(C.Dark, C.Taupe, C.Muted, C.Dark, C.Taupe)

/**
 * Ledakan partikel ringan (10 titik, ~480 ms) di atas node. Tidak mengubah layout,
 * tidak menangkap sentuhan, dan mati saat reduced motion aktif.
 */
@Composable
fun Modifier.particleBurst(state: BurstState, colors: List<Color> = BURST_COLORS): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(1f) }
    LaunchedEffect(state.trigger) {
        if (state.trigger > 0 && !reduced) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        }
    }
    return this.drawWithContent {
        drawContent()
        val p = progress.value
        if (p < 1f) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = maxOf(size.width, size.height) * 0.62f
            repeat(10) { i ->
                val ang = ((i * 137.5f + 11f) * (PI / 180.0)).toFloat()
                val factor = if (i % 2 == 0) 1f else 0.76f
                val r = maxR * (0.35f + 0.65f * p) * factor
                val pos = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
                val col = colors[i % colors.size]
                drawCircle(
                    color = col.copy(alpha = (1f - p) * 0.85f),
                    radius = (3f + (i % 3)) * density * (1f - 0.35f * p),
                    center = pos,
                )
            }
        }
    }
}

/**
 * Overscroll elastis: tarikan di tepi atas/bawah memberi translasi dengan redaman,
 * lalu kembali dengan pegas. Dipasang SEBELUM verticalScroll/Modifier scroll lain.
 */
@Composable
fun Modifier.elasticOverscroll(state: ScrollState): Modifier {
    val reduced = rememberReducedMotion()
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }

    val connection = remember(state, reduced, density) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (reduced || source != NestedScrollSource.UserInput) return Offset.Zero
                val dy = available.y
                if (dy == 0f) return Offset.Zero
                val atTop = state.value == 0 && dy > 0f
                val atBottom = state.value >= state.maxValue && dy < 0f
                if (!atTop && !atBottom) return Offset.Zero
                val maxPull = 132f * density
                val proposed = offset.value + dy * 0.34f
                val damped = proposed / (1f + abs(proposed) / maxPull)
                scope.launch { offset.snapTo(damped.coerceIn(-maxPull, maxPull)) }
                return Offset(0f, dy)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offset.value != 0f) {
                    scope.launch {
                        offset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
                    }
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(state.isScrollInProgress) {
        if (!state.isScrollInProgress && offset.value != 0f) {
            offset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        }
    }

    return this
        .graphicsLayer {
            translationY = offset.value
            val stretch = 1f + abs(offset.value) / 9000f
            scaleX = stretch
        }
        .nestedScroll(connection)
}
