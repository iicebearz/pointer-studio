package com.iicebearz.pointerstudio.data

import android.content.Context
import com.iicebearz.pointerstudio.core.PointerCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class Repo(private val ctx: Context) {
    private val dao = AppDb.get(ctx).dao()
    val prefs = UiPrefs(ctx)

    val types: Flow<Map<Int, TypeConfig>> = dao.observeTypes().map { l -> l.associateBy { it.typeInt } }
    val images: Flow<Map<Long, ImageEntity>> = dao.observeImages().map { l -> l.associateBy { it.id } }
    val settings: Flow<GlobalSettings> = dao.observeSettings().map { it ?: GlobalSettings() }

    private fun typeOf(t: Int) = dao.type(t) ?: TypeConfig.blank(t)

    /** Satu-satunya jalur ubah konfigurasi: tepat satu TYPE. rev naik, TYPE ditandai belum diterapkan. */
    suspend fun editType(t: Int, f: (TypeConfig) -> TypeConfig) = withContext(Dispatchers.IO) {
        val cur = typeOf(t)
        dao.upsert(f(cur).copy(typeInt = t, rev = cur.rev + 1))
        prefs.addDirty(listOf(t))
    }

    suspend fun setPreset(t: Int, shape: String, color: String) = withContext(Dispatchers.IO) {
        val id = dao.preset(shape, color)?.id ?: dao.insertImage(ImageEntity(kind = "PRESET", shape = shape, color = color))
        editType(t) { it.copy(enabled = true, imageId = id) }
    }

    suspend fun setAosp(t: Int, shape: String, hx: Float, hy: Float) = withContext(Dispatchers.IO) {
        val id = dao.aospPreset(shape)?.id ?: dao.insertImage(ImageEntity(kind = "AOSP", shape = shape))
        editType(t) { it.copy(enabled = true, imageId = id, hotspotX = hx, hotspotY = hy) }
    }

    /** Mengembalikan kode validasi Rust (0 = sukses). */
    suspend fun setUpload(t: Int, bytes: ByteArray, ext: String): Int = withContext(Dispatchers.IO) {
        val code = PointerCore.validateImage(bytes)
        if (code != 0) return@withContext code
        val name = UUID.randomUUID().toString() + "." + ext.lowercase()
        File(ctx.filesDir, "pointers").apply { mkdirs() }.let { File(it, name).writeBytes(bytes) }
        val id = dao.insertImage(ImageEntity(kind = "UPLOAD", fileName = name))
        editType(t) { it.copy(enabled = true, imageId = id) }
        0
    }

    /** Hanya TYPE ini. Tipe lain dan default global tidak berubah. */
    suspend fun resetType(t: Int) = withContext(Dispatchers.IO) {
        val cur = typeOf(t)
        dao.upsert(TypeConfig.blank(t, cur.rev + 1))
        prefs.addDirty(listOf(t))
    }

    /** Pulihkan pointer sistem: hapus semua type_config. */
    suspend fun restoreAll() = withContext(Dispatchers.IO) {
        val all = dao.allTypes()
        dao.clearTypes()
        prefs.addDirty(all.map { it.typeInt })
    }

    suspend fun editSettings(f: (GlobalSettings) -> GlobalSettings) = withContext(Dispatchers.IO) {
        val old = dao.settings() ?: GlobalSettings()
        val n = f(old)
        dao.upsertSettings(n)
        val enabled = dao.allTypes().filter { it.enabled }
        val hit = enabled.filter {
            (n.sizeDp != old.sizeDp && it.sizeDp == null) ||
                (n.opacityPercent != old.opacityPercent && it.opacityPercent == null) ||
                (n.rotationDeg != old.rotationDeg && it.rotationDeg == null) ||
                (n.autoTheme != old.autoTheme && it.followAutoTheme && it.imageId?.let { id -> dao.image(id)?.kind == "PRESET" } == true)
        }
        // rev naik supaya cache modul untuk tipe yang ikut default menjadi usang
        hit.forEach { dao.upsert(it.copy(rev = it.rev + 1)) }
        if (hit.isNotEmpty()) prefs.addDirty(hit.map { it.typeInt })
        if (n.sensitivity != old.sensitivity || n.dpi != old.dpi || n.accelOn != old.accelOn || n.accelLevel != old.accelLevel) prefs.markScalarDirty()
    }

    // ---- sinkron, untuk ContentProvider (thread binder, bukan main) ----
    fun settingsSync(): GlobalSettings = dao.settings() ?: GlobalSettings()
    fun allTypesSync(): List<TypeConfig> = dao.allTypes()
    fun typeSync(t: Int): TypeConfig = typeOf(t)
    fun imageSync(id: Long?): ImageEntity? = id?.let { dao.image(it) }
}
