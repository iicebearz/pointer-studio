package com.iicebearz.pointerstudio.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.iicebearz.pointerstudio.R

// Palet: UI-UX bagian 2. Tanpa merah, tanpa warna di luar tabel.
object C {
    val Dark = Color(0xFF1C1C1E); val Dark2 = Color(0xFF202022); val Dim = Color(0xFF3A3A3D)
    val Cream = Color(0xFFF2EFE9); val Cream2 = Color(0xFFEFECE6); val On = Color(0xFFF5F3EF)
    val Muted = Color(0xFF67645F); val Taupe = Color(0xFF9E8C84); val Grid = Color(0xFFD6D2CA)
    val WarnBg = Color(0xFFEFE3D8); val WarnBorder = Color(0xFFE2CFC0); val WarnText = Color(0xFF7A4A35)
    val Toast = Color(0xFF4A3F38)
}

@OptIn(ExperimentalTextApi::class)
val DmSans = FontFamily(
    listOf(400 to FontWeight.Normal, 500 to FontWeight.Medium, 600 to FontWeight.SemiBold, 700 to FontWeight.Bold).map { (w, fw) ->
        Font(R.font.dmsans, fw, variationSettings = FontVariation.Settings(FontVariation.weight(w), FontVariation.opticalSizing(14.sp)))
    }
)
val Serif = FontFamily(Font(R.font.instrument_serif, FontWeight.Normal))

object T {
    private const val TNUM = "tnum"
    val body = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, fontFeatureSettings = TNUM, color = C.Dark)
    val title = TextStyle(fontFamily = Serif, fontSize = 30.sp, letterSpacing = (-0.01).em, color = C.Dark)
    val dialogTitle = TextStyle(fontFamily = Serif, fontSize = 22.sp, color = C.Dark)
    val section = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.12.em, color = C.Muted)
    val small = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = C.Muted, fontFeatureSettings = TNUM)
    val badge = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 44.sp, letterSpacing = (-0.02).em, fontFeatureSettings = TNUM)
    val button = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, fontFeatureSettings = TNUM)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PointerStudioTheme(content: @Composable () -> Unit) {
    // Overscroll platform (glow/stretch) dimatikan; semua layar memakai elastic overscroll sendiri.
    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = C.Dark, onPrimary = C.On, surface = C.Cream, onSurface = C.Dark, background = C.Cream,
                surfaceContainerHigh = C.Cream, surfaceContainerLow = C.Cream, secondary = C.Taupe,
            ),
            content = content,
        )
    }
}
