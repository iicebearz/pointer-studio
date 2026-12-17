package com.iicebearz.pointerstudio.ui

import android.app.Activity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iicebearz.pointerstudio.R
import kotlinx.coroutines.delay

@Composable
fun PointerStudioApp(vm: MainViewModel) {
    val page by vm.page.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    var toast by remember { mutableStateOf<ToastMsg?>(null) }

    LifecycleResumeEffect(Unit) { vm.refreshModule(); onPauseOrDispose {} }
    LaunchedEffect(Unit) { vm.toasts.collect { toast = it } }
    LaunchedEffect(toast) { if (toast != null) { delay(2600); toast = null } }

    // Terapkan pilihan bahasa setelah DataStore selesai dimuat (default en-US).
    LaunchedEffect(prefs.loaded, prefs.language) {
        if (prefs.loaded) {
            val tag = prefs.language
            if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != tag) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
            }
        }
    }

    // Ikon status bar: gelap di atas krem (Dev, atau Canvas disembunyikan), terang di atas Canvas gelap.
    val view = LocalView.current
    SideEffect {
        (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = page == 1 || prefs.gone }
    }
    val tabs = listOf(stringResource(R.string.tab_dashboard), stringResource(R.string.tab_dev))

    Box(Modifier.fillMaxSize().background(C.Cream)) {
        if (page == 0) DashboardPage(vm) else DevPage(vm)

        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).navigationBarsPadding().zIndex(10f)
                .clip(CircleShape).background(C.Dark).padding(4.dp),
        ) {
            tabs.forEachIndexed { i, n ->
                val on = page == i
                Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).background(if (on) C.Cream else C.Dark)
                    .clickable { vm.page.value = i }.semantics { role = Role.Tab; selected = on }.padding(horizontal = 18.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center) { Text(n, style = T.body.copy(color = if (on) C.Dark else C.On)) }
            }
        }

        toast?.let {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp).navigationBarsPadding().widthIn(max = 352.dp).fillMaxWidth(0.88f).zIndex(10f),
                contentAlignment = Alignment.Center) {
                Text(it.text, Modifier.clip(CircleShape).background(C.Toast).padding(horizontal = 16.dp, vertical = 10.dp),
                    style = T.body.copy(color = C.On, fontSize = 12.sp))
            }
        }
    }
}
