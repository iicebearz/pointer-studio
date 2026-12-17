package com.iicebearz.pointerstudio

import android.net.Uri

/** Konstanta bersama app, provider, dan modul (satu APK). */
object Contract {
    const val TAG = "PointerStudio"
    const val AUTHORITY = BuildConfig.APPLICATION_ID + ".provider"
    val BASE: Uri = Uri.parse("content://$AUTHORITY")
    val SETTINGS: Uri = BASE.buildUpon().appendPath("settings").build()

    fun iconUri(typeInt: Int, px: Int? = null): Uri {
        val b = BASE.buildUpon().appendPath("icon").appendPath(typeInt.toString())
        if (px != null) b.appendQueryParameter("px", px.toString())
        return b.build()
    }

    // Berkas penanda yang dibuat lewat su. [uji] izin baca system_server dan konteks SELinux.
    const val KILL_SWITCH = "/data/local/tmp/pointerstudio.disable"
    const val TRIAL_MODE = "/data/local/tmp/pointerstudio.trial"

    const val CALL_REPORT = "report"
    const val CALL_STATUS = "status"
}
