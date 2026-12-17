package com.iicebearz.pointerstudio.core

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import com.iicebearz.pointerstudio.data.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer

/** Membangun spec JSON untuk core Rust. Dipakai UI (tile, Canvas, editor) dan provider (bitmap ke sistem). */
object Specs {
    class Req(val json: String, val uploadFile: String?)

    /** [isi, outline] Material You, Android 12+. [usul] system_accent1_800/100; [uji] kontras di beberapa wallpaper. */
    fun autoColors(ctx: Context): Pair<String, String>? {
        if (Build.VERSION.SDK_INT < 31) return null
        fun hex(id: Int) = String.format("#%06X", ctx.getColor(id) and 0xFFFFFF)
        return hex(android.R.color.system_accent1_800) to hex(android.R.color.system_accent1_100)
    }

    private fun base(t: Int, c: TypeConfig, img: ImageEntity?, s: GlobalSettings, px: Int, auto: Pair<String, String>?): Pair<JSONObject, String?> {
        val o = JSONObject().put("type", t).put("sizePx", px)
        var file: String? = null
        when {
            t == 0 || !c.enabled || img == null -> o.put("src", "system")
            img.kind == "PRESET" -> {
                o.put("src", "preset").put("shape", img.shape).put("color", img.color)
                if (s.autoTheme && c.followAutoTheme && auto != null) o.put("autoColors", JSONArray(listOf(auto.first, auto.second)))
            }
            img.kind == "AOSP" -> o.put("src", "aosp").put("shape", img.shape)
            else -> { o.put("src", "upload"); file = img.fileName }
        }
        return o to file
    }

    /** Tile/pratinjau editor: gambar apa adanya, tanpa Size/Opacity/Rotasi. */
    fun plain(t: Int, c: TypeConfig, img: ImageEntity?, s: GlobalSettings, px: Int, auto: Pair<String, String>?): Req {
        val (o, f) = base(t, c, img, s, px, auto)
        return Req(o.toString(), f)
    }

    /** Hasil yang dipakai sistem: nilai efektif + hotspot. sizePx = sizeDp * densitas. */
    fun full(t: Int, c: TypeConfig, img: ImageEntity?, s: GlobalSettings, sizePx: Int, auto: Pair<String, String>?): Req {
        val (o, f) = base(t, c, img, s, sizePx, auto)
        o.put("opacityPercent", c.effOpacity(s)).put("rotationDeg", c.effRotation(s))
            .put("hot", JSONArray(listOf(c.hotspotX.toDouble(), c.hotspotY.toDouble())))
        return Req(o.toString(), f)
    }
}

class RawIcon(val w: Int, val h: Int, val hotX: Int, val hotY: Int, val rgba: ByteArray)
class Icon(val bitmap: Bitmap, val hotX: Int, val hotY: Int)

object IconRenderer {
    private val cache = LruCache<String, Icon>(64)

    fun raw(ctx: Context, req: Specs.Req): RawIcon? {
        val bytes = req.uploadFile?.let {
            File(ctx.filesDir, "pointers/$it").takeIf { f -> f.exists() }?.readBytes() ?: return null
        }
        val info = IntArray(4)
        val px = PointerCore.render(req.json, bytes, info) ?: return null
        return RawIcon(info[0], info[1], info[2], info[3], px)
    }

    fun render(ctx: Context, req: Specs.Req): Icon? {
        val key = req.json + "|" + req.uploadFile
        cache.get(key)?.let { return it }
        val r = raw(ctx, req) ?: return null
        val bmp = Bitmap.createBitmap(r.w, r.h, Bitmap.Config.ARGB_8888)
        bmp.copyPixelsFromBuffer(ByteBuffer.wrap(r.rgba))
        return Icon(bmp, r.hotX, r.hotY).also { cache.put(key, it) }
    }
}
