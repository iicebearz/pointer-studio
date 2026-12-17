package com.iicebearz.pointerstudio.root

import com.iicebearz.pointerstudio.Contract
import java.util.concurrent.TimeUnit

/** Eksekusi lewat `su`. Tanpa dependensi (libsu belum perlu). Jangan panggil dari main thread. */
object Root {
    data class Result(val code: Int, val out: String)

    fun exec(cmd: String, timeoutSec: Long = 10): Result = try {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        if (!p.waitFor(timeoutSec, TimeUnit.SECONDS)) { p.destroyForcibly(); Result(-1, "timeout") } else Result(p.exitValue(), out.trim())
    } catch (t: Throwable) {
        Result(-1, t.message ?: "su tidak tersedia")
    }

    fun available(): Boolean = exec("id -u").let { it.code == 0 && it.out.trim() == "0" }

    /** `settings put system pointer_speed n`. [uji] nama kunci dan rentang di versi target. */
    fun setPointerSpeed(n: Int): Result = exec("settings put system pointer_speed $n")

    fun createKillSwitch(): Result = exec("touch ${Contract.KILL_SWITCH}")
    fun removeKillSwitch(): Result = exec("rm -f ${Contract.KILL_SWITCH}")
}
