package com.iicebearz.pointerstudio.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iicebearz.pointerstudio.Contract
import com.iicebearz.pointerstudio.R
import com.iicebearz.pointerstudio.core.PointerCore
import com.iicebearz.pointerstudio.core.Specs
import com.iicebearz.pointerstudio.data.*
import com.iicebearz.pointerstudio.model.PointerTypes
import com.iicebearz.pointerstudio.provider.ReportStore
import com.iicebearz.pointerstudio.root.Root
import com.iicebearz.pointerstudio.update.UpdateState
import com.iicebearz.pointerstudio.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class ModState { NO_ROOT, NOT_ACTIVE, ACTIVE }
data class ModuleInfo(val state: ModState, val title: String, val sub: String, val canApply: Boolean = false)
data class ToastMsg(val id: Long, val text: String)

class MainViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repo = Repo(app)
    private fun <T> Flow<T>.hot(init: T) = stateIn(viewModelScope, SharingStarted.Eagerly, init)
    private fun s(id: Int, vararg args: Any): String = app.getString(id, *args)
    private fun typeName(t: Int): String = s(PointerTypes.of(t).labelRes)

    val types = repo.types.hot(emptyMap())
    val images = repo.images.hot(emptyMap())
    val settings = repo.settings.hot(GlobalSettings())
    val prefs = repo.prefs.flow.hot(UiPrefsData())
    val autoColors = Specs.autoColors(app)

    /** Pratinjau sementara. Tidak menyentuh Room, rev, dirty, atau modul. Selalu mulai dari Arrow. */
    val tester = MutableStateFlow(1000)
    val editing = MutableStateFlow<Int?>(null)
    val page = MutableStateFlow(0)
    val update = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val module = MutableStateFlow(ModuleInfo(ModState.NOT_ACTIVE, s(R.string.module_checking_title), s(R.string.module_checking_sub)))
    val toasts = MutableSharedFlow<ToastMsg>(extraBufferCapacity = 8)
    private var toastId = 0L
    fun toast(s: String) { toasts.tryEmit(ToastMsg(++toastId, s)) }

    fun cfg(t: Int) = types.value[t] ?: TypeConfig.blank(t)
    fun image(c: TypeConfig) = c.imageId?.let { images.value[it] }

    fun setTester(t: Int) { tester.value = t }
    fun openEditor(t: Int) { editing.value = t }
    fun closeEditor() { editing.value = null }

    // ---- per ikon (satu TYPE saja) ----
    fun editType(t: Int, f: (TypeConfig) -> TypeConfig) { viewModelScope.launch { repo.editType(t, f) } }
    fun setPreset(t: Int, shape: String, color: String) { viewModelScope.launch { repo.setPreset(t, shape, color) } }
    fun setAosp(t: Int, shape: String, hx: Float, hy: Float) { viewModelScope.launch { repo.setAosp(t, shape, hx, hy) } }
    fun useSystem(t: Int) = editType(t) { it.copy(enabled = false, imageId = null) }
    fun resetType(t: Int) {
        viewModelScope.launch { repo.resetType(t); toast(s(R.string.toast_reset_type, typeName(t))) }
    }
    fun toggleFav(shape: String) {
        viewModelScope.launch { val f = prefs.value.fav; repo.prefs.setFav(if (shape in f) f - shape else f + shape) }
    }

    fun upload(t: Int, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val cr = app.contentResolver
            val mime = cr.getType(uri).orEmpty()
            val name = cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }.orEmpty()
            val ext = when {
                mime == "image/png" || name.endsWith(".png", true) -> "png"
                mime == "image/webp" || name.endsWith(".webp", true) -> "webp"
                mime == "image/svg+xml" || name.endsWith(".svg", true) -> "svg"
                else -> { toast(s(R.string.toast_format_invalid)); return@launch }
            }
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: run { toast(s(R.string.toast_image_unreadable)); return@launch }
            when (repo.setUpload(t, bytes, ext)) {
                0 -> toast(s(R.string.toast_upload_used, typeName(t)))
                2 -> toast(s(R.string.toast_format_invalid))
                4 -> toast(s(R.string.toast_too_large))
                else -> toast(s(R.string.toast_image_unreadable))
            }
        }
    }

    // ---- default global ----
    fun editSettings(f: (GlobalSettings) -> GlobalSettings) { viewModelScope.launch { repo.editSettings(f) } }
    fun resetGlobal() {
        viewModelScope.launch {
            repo.editSettings { it.copy(sizeDp = 48, sensitivity = 0, dpi = 1600) } // Opacity, Rotasi, Acceleration, Auto-tema tidak disentuh
            toast(s(R.string.toast_defaults_reset))
        }
    }
    fun restoreAll() { viewModelScope.launch { repo.restoreAll(); toast(s(R.string.toast_all_restored)) } }

    // ---- tampilan ----
    fun setBg(v: String) { viewModelScope.launch { repo.prefs.setBg(v) } }
    fun setGone(v: Boolean) {
        viewModelScope.launch { repo.prefs.setGone(v) }
        if (v) toast(s(R.string.toast_canvas_hidden))
    }
    fun setLanguage(tag: String) { viewModelScope.launch { repo.prefs.setLanguage(tag) } }

    // ---- terapkan ----
    fun apply() {
        viewModelScope.launch(Dispatchers.IO) {
            val p = prefs.value
            val dirty = p.dirty.toList()
            val settings = settings.value
            val parts = mutableListOf<String>()
            var warn = false
            if (p.scalarDirty) {
                val speed = PointerCore.mapSpeed(settings.sensitivity, settings.dpi, settings.accelOn, settings.accelLevel)
                val r = Root.setPointerSpeed(speed)
                if (r.code == 0) parts += "pointer_speed=$speed" else { warn = true; parts += s(R.string.toast_speed_fail, r.out) }
            }
            val cr = app.contentResolver
            dirty.forEach { cr.notifyChange(Contract.iconUri(it), null) }
            cr.notifyChange(Contract.SETTINGS, null)
            repo.prefs.clearDirty()
            val head = if (dirty.isNotEmpty()) s(R.string.toast_icons_sent, dirty.size) else s(R.string.toast_settings_sent)
            toast((listOf(head) + parts).joinToString(" · ").let { if (warn) s(R.string.toast_partial_fail, it) else it })
        }
    }

    // ---- status modul ----
    private var rootOk = false
    fun refreshModule() {
        viewModelScope.launch(Dispatchers.IO) {
            if (!rootOk) rootOk = Root.available()
            // Sinyal kebenaran = laporan hook dari system_server pada boot ini (hanya uid sistem boleh melapor).
            val r = ReportStore.load(app)
            val boot = Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, -1)
            val fresh = r != null && r.optInt("bootCount", -2) == boot // [uji] jendela kesegaran sinyal
            module.value = when {
                !rootOk -> ModuleInfo(ModState.NO_ROOT, s(R.string.module_no_root_title), s(R.string.module_no_root_sub))
                !fresh -> ModuleInfo(ModState.NOT_ACTIVE, s(R.string.module_not_connected_title), s(R.string.module_not_connected_sub))
                r!!.optString("route") == "NONE" -> ModuleInfo(ModState.NOT_ACTIVE, s(R.string.module_not_connected_title),
                    s(R.string.module_no_hook_sub, r.optString("note")))
                else -> ModuleInfo(ModState.ACTIVE, s(R.string.module_connected_title),
                    s(R.string.module_connected_sub, r.optString("route"), r.optString("rom"), r.optInt("sdk")), canApply = true)
            }
        }
    }

    // ---- Dev ----
    fun setChannel(c: String) { viewModelScope.launch { repo.prefs.setChannel(c) }; update.value = UpdateState.Idle }
    fun checkUpdate() {
        update.value = UpdateState.Checking
        viewModelScope.launch { update.value = Updater.check(prefs.value.channel == "Debug") }
    }
}
