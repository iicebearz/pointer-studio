package com.iicebearz.pointerstudio.xposed

import android.content.Context
import android.os.Build
import java.lang.reflect.Method

/**
 * Audit runtime sebelum memasang hook (Documentasi_AOSP, tahap 2-3). Semua nama class/metode adalah kandidat [uji].
 * Jalur `loadResource(Context, Resources, int)` dari dokumen TIDAK dipakai: int-nya resource id, bukan TYPE.
 */
object HookAuditor {
    enum class Route { A_LOADED_SYSTEM_ICON, A_GET_SYSTEM_ICON, UNSUPPORTED }

    class Report(val sdk: Int, val rom: String, val route: Route, val methods: List<Method>, val note: String) {
        val signatures get() = methods.joinToString(" | ") { it.toGenericString() }
    }

    private fun find(name: String, cl: ClassLoader): Class<*>? = try { Class.forName(name, false, cl) } catch (_: Throwable) { null }

    private fun detectRom(cl: ClassLoader): String = when {
        find("android.view.SemPointerIcon", cl) != null -> "OneUI"
        find("android.view.PointerIconStub", cl) != null -> "HyperOS/MIUI"
        else -> "AOSP"
    }

    /** Overload bernama `name` yang mengembalikan PointerIcon dan menerima (Context, ..., int type, ...). */
    private fun candidates(cls: Class<*>, name: String): List<Method> = cls.declaredMethods.filter { m ->
        m.name == name && cls.isAssignableFrom(m.returnType) &&
            m.parameterTypes.firstOrNull() == Context::class.java &&
            m.parameterTypes.any { it == Int::class.javaPrimitiveType }
    }

    fun audit(cl: ClassLoader): Report {
        val sdk = Build.VERSION.SDK_INT
        val rom = detectRom(cl)
        val cls = find("android.view.PointerIcon", cl) ?: return Report(sdk, rom, Route.UNSUPPORTED, emptyList(), "class PointerIcon tidak ditemukan")
        if (sdk >= 34) candidates(cls, "getLoadedSystemIcon").takeIf { it.isNotEmpty() }
            ?.let { return Report(sdk, rom, Route.A_LOADED_SYSTEM_ICON, it, "ok") }
        candidates(cls, "getSystemIcon").takeIf { it.isNotEmpty() }
            ?.let { return Report(sdk, rom, Route.A_GET_SYSTEM_ICON, it, "ok") }
        return Report(sdk, rom, Route.UNSUPPORTED, emptyList(), "tidak ada kandidat metode yang cocok")
    }
}
