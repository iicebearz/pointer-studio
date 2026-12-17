package com.iicebearz.pointerstudio.xposed

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.iicebearz.pointerstudio.Contract
import io.github.libxposed.api.XposedInterface
import org.json.JSONObject
import java.io.File

/** Pemasangan hook di system_server (libxposed 102). Aturan keselamatan: TECH-STACK 3.3. */
object PointerHooks {
    private var installed = false

    fun install(module: XposedInterface, cl: ClassLoader) {
        if (installed) return
        installed = true
        HookLog.module = module
        if (File(Contract.KILL_SWITCH).exists()) { // [uji] izin baca system_server; bila ditolak exists() = false (gagal terbuka)
            HookLog.i("Kill-switch aktif, hook dibatalkan"); return
        }
        val a = HookAuditor.audit(cl)
        HookLog.i("audit sdk=${a.sdk} rom=${a.rom} route=${a.route} ${a.signatures}")
        // Allowlist (TECH-STACK 3.3 butir 4): hanya AOSP; ROM lain butuh "mode coba" sadar (berkas penanda).
        val allowed = a.rom == "AOSP" || File(Contract.TRIAL_MODE).exists()
        val usable = a.route != HookAuditor.Route.UNSUPPORTED && allowed
        val note = if (a.route != HookAuditor.Route.UNSUPPORTED && !allowed) "ROM belum didukung (butuh mode coba)" else a.note
        if (usable) a.methods.forEach { m ->
            // id tetap: pemasangan ulang menggantikan hook lama secara atomik (API 102)
            module.hook(m).setId("pointer-icon:" + m.toGenericString()).setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept { chain ->
                val original = chain.proceed() // exception asli diteruskan; jangan pernah mengganti hasil asli dengan null
                try {
                    val args = chain.args
                    val ctx = args.firstOrNull { it is Context } as Context?
                    val type = args.firstOrNull { it is Int } as Int?
                    if (ctx == null || type == null || type !in 1000..1022) original // abaikan 0 (belum diuji) dan tipe OEM (20000+)
                    else SystemIconCache.lookup(ctx, type) ?: original
                } catch (t: Throwable) {
                    HookLog.e("callback", t); original
                }
            }
        }
        startRuntime(JSONObject().put("route", if (usable) "A" else "NONE"), a, note)
    }

    /** Thread latar: tunggu provider app tersedia, lapor ke app (heartbeat), pasang observer. */
    private fun startRuntime(base: JSONObject, a: HookAuditor.Report, note: String) {
        Thread({
            repeat(90) {
                try {
                    val atCls = Class.forName("android.app.ActivityThread")
                    val at = atCls.getDeclaredMethod("currentActivityThread").apply { isAccessible = true }.invoke(null)
                    val ctx = at?.let { atCls.getDeclaredMethod("getSystemContext").apply { isAccessible = true }.invoke(it) as? Context }
                    if (ctx != null) {
                        val r = ctx.contentResolver
                        SystemIconCache.resolver = r
                        val rep = base.put("rom", a.rom).put("sdk", a.sdk).put("signature", a.signatures).put("note", note)
                            .put("bootCount", Settings.Global.getInt(r, Settings.Global.BOOT_COUNT, -1)).put("time", System.currentTimeMillis())
                        val res = r.call(Contract.BASE, Contract.CALL_REPORT, rep.toString(), null)
                        if (res?.getBoolean("ok") == true) {
                            r.registerContentObserver(Contract.BASE, true, object : ContentObserver(Handler(Looper.getMainLooper())) {
                                override fun onChange(selfChange: Boolean, uri: Uri?) = SystemIconCache.refreshAsync()
                            })
                            SystemIconCache.refreshAsync()
                            return@Thread
                        }
                    }
                } catch (t: Throwable) {
                    HookLog.e("menunggu provider", t)
                }
                Thread.sleep(5000)
            }
        }, "PointerStudio-report").apply { isDaemon = true }.start()
    }
}
