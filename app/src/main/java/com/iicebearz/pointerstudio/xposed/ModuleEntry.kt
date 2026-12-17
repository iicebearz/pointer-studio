package com.iicebearz.pointerstudio.xposed

import android.util.Log
import com.iicebearz.pointerstudio.Contract
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface

/**
 * Entry libxposed API 102 (didaftarkan di META-INF/xposed/java_init.list). Jangan memakai API klasik de.robv.*.
 * Scope "system" = system_server. Jangan inisialisasi apa pun sebelum callback; tidak ada IO di sini.
 */
class ModuleEntry : XposedModule() {
    override fun onSystemServerStarting(param: XposedModuleInterface.SystemServerStartingParam) {
        try {
            PointerHooks.install(this, param.classLoader)
        } catch (t: Throwable) {
            log(Log.ERROR, Contract.TAG, "onSystemServerStarting gagal", t)
        }
    }
}
