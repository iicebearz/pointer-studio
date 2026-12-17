package com.iicebearz.pointerstudio.provider

import android.content.Context
import org.json.JSONObject

/** Laporan terakhir dari hook di system_server: route, rom, sdk, signature, bootCount. */
object ReportStore {
    private fun p(c: Context) = c.getSharedPreferences("hook_report", Context.MODE_PRIVATE)
    fun save(c: Context, json: String) = p(c).edit().putString("report", json).apply()
    fun load(c: Context): JSONObject? = p(c).getString("report", null)?.let { runCatching { JSONObject(it) }.getOrNull() }
}
