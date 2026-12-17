package com.iicebearz.pointerstudio.xposed

import android.content.ContentResolver
import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.view.PointerIcon
import com.iicebearz.pointerstudio.Contract
import org.json.JSONObject
import java.io.DataInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * Cache di memori system_server. lookup() dipanggil dari thread input: hanya baca map, tanpa IO/binder/query.
 * Muat aset di thread latar. Bila belum siap, kembalikan null (ikon asli lewat).
 */
object SystemIconCache {
    private class Cfg(val size: Int, val rev: Long)

    @Volatile private var cfgs: Map<Int, Cfg> = emptyMap()
    @Volatile var resolver: ContentResolver? = null
    private val icons = ConcurrentHashMap<String, PointerIcon>()
    private val loading = ConcurrentHashMap.newKeySet<String>()
    private val io = Executors.newSingleThreadExecutor { Thread(it, "PointerStudio-io").apply { isDaemon = true } }

    fun lookup(ctx: Context, type: Int): PointerIcon? {
        val c = cfgs[type] ?: return null
        val px = (c.size * ctx.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)
        val key = "$type:$px:${c.rev}"
        icons[key]?.let { return it }
        if (resolver != null && loading.add(key)) io.execute { load(type, px, key) }
        return null
    }

    fun refreshAsync() = io.execute { refresh() }

    /** Baca JSON settings dari provider, lalu muat awal dengan densitas default sistem. */
    private fun refresh() {
        val r = resolver ?: return
        try {
            val json = r.query(Contract.SETTINGS, null, null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: return
            val root = JSONObject(json)
            val d = root.getJSONObject("defaults")
            val types = root.getJSONObject("types")
            val m = HashMap<Int, Cfg>()
            for (k in types.keys()) {
                val o = types.getJSONObject(k)
                if (!o.getBoolean("enabled")) continue
                m[k.toInt()] = Cfg(if (o.isNull("size")) d.getInt("size") else o.getInt("size"), o.getLong("rev"))
            }
            cfgs = m
            icons.keys.filter { key -> m[key.substringBefore(':').toInt()]?.rev != key.substringAfterLast(':').toLong() }.forEach { icons.remove(it) }
            val dens = Resources.getSystem().displayMetrics.density
            m.forEach { (t, c) ->
                val px = (c.size * dens).roundToInt().coerceAtLeast(1)
                val key = "$t:$px:${c.rev}"
                if (!icons.containsKey(key) && loading.add(key)) load(t, px, key)
            }
        } catch (t: Throwable) {
            HookLog.e("refresh gagal", t)
        }
    }

    private fun load(type: Int, px: Int, key: String) {
        try {
            val r = resolver ?: return
            val pfd = r.openFileDescriptor(Contract.iconUri(type, px), "r") ?: return
            DataInputStream(android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).buffered()).use { s ->
                val w = s.readInt(); val h = s.readInt(); val hx = s.readInt(); val hy = s.readInt()
                val buf = ByteArray(w * h * 4); s.readFully(buf)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bmp.copyPixelsFromBuffer(java.nio.ByteBuffer.wrap(buf))
                icons[key] = PointerIcon.create(bmp, hx.toFloat(), hy.toFloat())
            }
            // [uji] IMS menyimpan cache ikonnya sendiri; cara memaksa pemuatan ulang belum ditemukan.
        } catch (t: Throwable) {
            HookLog.e("muat ikon $type@$px gagal", t)
        } finally {
            loading.remove(key)
        }
    }
}
