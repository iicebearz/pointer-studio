package com.iicebearz.pointerstudio.provider

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.Process
import com.iicebearz.pointerstudio.Contract
import com.iicebearz.pointerstudio.core.IconRenderer
import com.iicebearz.pointerstudio.core.Specs
import com.iicebearz.pointerstudio.data.Repo
import org.json.JSONObject
import java.io.DataOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream

/**
 * Dibaca system_server. Hanya aset pointer dan status, tanpa data pribadi.
 *  - query  .../settings          -> 1 baris, kolom "json"
 *  - openFile .../icon/<t>?px=<n> -> 4 Int big-endian (w,h,hotX,hotY) lalu w*h*4 byte RGBA premultiplied
 *  - call "report" (hanya uid sistem) / "status"
 */
class PointerProvider : ContentProvider() {
    private val repo by lazy { Repo(context!!) }

    override fun onCreate() = true

    private fun settingsJson(): String {
        val s = repo.settingsSync()
        val types = JSONObject()
        repo.allTypesSync().forEach { c ->
            types.put(c.typeInt.toString(), JSONObject()
                .put("enabled", c.enabled && c.imageId != null && c.typeInt != 0)
                .put("hotspot", org.json.JSONArray(listOf(c.hotspotX.toDouble(), c.hotspotY.toDouble())))
                .put("size", c.sizeDp ?: JSONObject.NULL)
                .put("opacity", c.opacityPercent ?: JSONObject.NULL)
                .put("rotation", c.rotationDeg ?: JSONObject.NULL)
                .put("imageId", c.imageId ?: JSONObject.NULL)
                .put("rev", c.rev))
        }
        return JSONObject()
            .put("defaults", JSONObject().put("size", s.sizeDp).put("opacity", s.opacityPercent).put("rotation", s.rotationDeg))
            .put("types", types).toString()
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? {
        if (uri.pathSegments.firstOrNull() != "settings") return null
        return MatrixCursor(arrayOf("json")).apply { addRow(arrayOf(settingsJson())) }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val ctx = context ?: throw FileNotFoundException()
        val seg = uri.pathSegments
        if (seg.firstOrNull() != "icon") throw FileNotFoundException("jalur tidak dikenal")
        val t = seg.getOrNull(1)?.toIntOrNull() ?: throw FileNotFoundException("typeInt")
        val px = uri.getQueryParameter("px")?.toIntOrNull()?.coerceIn(1, 1024) ?: throw FileNotFoundException("px")
        val c = repo.typeSync(t)
        val img = repo.imageSync(c.imageId)
        if (t == 0 || !c.enabled || img == null) throw FileNotFoundException("bawaan sistem") // jangan ubah hasil asli
        val req = Specs.full(t, c, img, repo.settingsSync(), px, Specs.autoColors(ctx))
        val dir = File(ctx.cacheDir, "render").apply { mkdirs() }
        val f = File(dir, "${t}_${px}_${(req.json + req.uploadFile + c.rev).hashCode().toUInt()}.bin")
        if (!f.exists()) {
            val raw = IconRenderer.raw(ctx, req) ?: throw FileNotFoundException("render gagal")
            dir.listFiles { _, n -> n.startsWith("${t}_") }?.forEach { it.delete() }
            val tmp = File(dir, f.name + "." + Thread.currentThread().id + ".tmp")
            DataOutputStream(FileOutputStream(tmp)).use { o ->
                o.writeInt(raw.w); o.writeInt(raw.h); o.writeInt(raw.hotX); o.writeInt(raw.hotY); o.write(raw.rgba)
            }
            tmp.renameTo(f)
        }
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? = when (method) {
        Contract.CALL_REPORT -> Bundle().apply {
            // Hanya system_server yang boleh melapor, supaya status "Terhubung" tidak bisa dipalsukan app lain.
            val ok = Binder.getCallingUid() == Process.SYSTEM_UID
            if (ok) ReportStore.save(context!!, arg ?: "{}")
            putBoolean("ok", ok)
        }
        Contract.CALL_STATUS -> Bundle().apply { putString("report", ReportStore.load(context!!)?.toString()) }
        else -> null
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0
}
