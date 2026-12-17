package com.iicebearz.pointerstudio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iicebearz.pointerstudio.BuildConfig
import com.iicebearz.pointerstudio.R
import com.iicebearz.pointerstudio.update.UpdateState

private const val URL_GITHUB = "https://github.com/iicebearz/pointer-studio"
private const val URL_TELEGRAM = "https://t.me/iiceberr"
private const val URL_TELEGRAM_GROUP = "https://t.me/maincloudch"
private const val URL_INSTAGRAM = "https://instagram.com/bi.achmd"
private const val URL_THREADS = "https://threads.net/@bi.achmd"

@Composable
fun DevPage(vm: MainViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val state by vm.update.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    val social = listOf(
        "GitHub" to URL_GITHUB,
        "Telegram · @iiceberr" to URL_TELEGRAM,
        stringResource(R.string.link_telegram_group) to URL_TELEGRAM_GROUP,
        "Instagram · @bi.achmd" to URL_INSTAGRAM,
        "Threads · @bi.achmd" to URL_THREADS,
    )
    val releaseLabel = stringResource(R.string.channel_release)
    val debugLabel = stringResource(R.string.channel_debug)
    val languages = listOf(
        "en-US" to stringResource(R.string.language_en),
        "id" to stringResource(R.string.language_id),
        "ru" to stringResource(R.string.language_ru),
        "zh-CN" to stringResource(R.string.language_zh),
    )
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().elasticOverscroll(scroll).verticalScroll(scroll).padding(horizontal = 16.dp)
        .padding(top = 20.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding(), bottom = 90.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())) {
        Text(stringResource(R.string.tab_dev), style = T.title)
        Section(stringResource(R.string.section_language))
        Seg(languages.map { (tag, label) -> Triple(label, prefs.language == tag) { vm.setLanguage(tag) } })

        Section(stringResource(R.string.section_update))
        CardBox {
            Text(stringResource(R.string.update_title), style = T.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
            Small(stringResource(R.string.version_installed, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
            Seg(listOf("Release", "Debug").map { ch ->
                Triple(if (ch == "Release") releaseLabel else debugLabel, prefs.channel == ch) { vm.setChannel(ch) }
            })
            PillButton(stringResource(R.string.check_update), { vm.checkUpdate() }, enabled = state != UpdateState.Checking)
            Column(Modifier.padding(top = 8.dp)) { UpdateResult(state, prefs.channel == "Debug", uri::openUri) }
        }
        Section(stringResource(R.string.section_social))
        social.forEach { (n, u) -> LinkRow(n) { uri.openUri(u) } }
    }
}

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Text(text, Modifier.padding(vertical = 12.dp), style = T.body)
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Grid))
    }
}

@Composable
private fun UpdateResult(s: UpdateState, debug: Boolean, open: (String) -> Unit) {
    if (debug) Small(stringResource(R.string.update_debug_warning))
    when (s) {
        UpdateState.Idle -> {}
        UpdateState.Checking -> Small(stringResource(R.string.update_checking))
        is UpdateState.UpToDate -> Small(stringResource(R.string.update_up_to_date, s.tag))
        is UpdateState.NewVersion -> Column {
            Text(stringResource(R.string.update_latest, s.tag), style = T.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
            if (s.body.isNotBlank()) Small(s.body)
            Small(stringResource(R.string.update_reboot_note))
            s.assets.forEach { a ->
                LinkRow(stringResource(R.string.update_download, a.name, "%.1f".format(a.sizeBytes / 1048576.0))) { open(a.url) }
            }
        }
        is UpdateState.Commits -> s.list.forEach { LinkRow("${it.sha}  ${it.message}") {} }
        UpdateState.NoConnection -> Small(stringResource(R.string.update_no_connection))
        UpdateState.RateLimited -> Small(stringResource(R.string.update_rate_limited))
        is UpdateState.Http -> Small(stringResource(R.string.update_http, s.code, if (s.code == 404) stringResource(R.string.update_http_404) else ""))
        UpdateState.ParseFail -> Small(stringResource(R.string.update_parse_fail))
    }
}
