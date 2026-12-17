package com.iicebearz.pointerstudio.xposed

import android.util.Log
import com.iicebearz.pointerstudio.Contract
import io.github.libxposed.api.XposedInterface

/** Log lewat framework; jatuh ke logcat biasa bila belum diinisialisasi. Semua log memakai tag PointerStudio. */
object HookLog {
    @Volatile var module: XposedInterface? = null
    fun e(msg: String, t: Throwable? = null) = module?.log(Log.ERROR, Contract.TAG, msg, t) ?: Log.e(Contract.TAG, msg, t)
    fun i(msg: String) = module?.log(Log.INFO, Contract.TAG, msg) ?: Log.i(Contract.TAG, msg).let { }
}
