package com.iicebearz.pointerstudio.update

import com.iicebearz.pointerstudio.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Asset(val name: String, val sizeBytes: Long, val url: String)
data class Commit(val sha: String, val message: String)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val tag: String) : UpdateState
    data class NewVersion(val tag: String, val body: String, val assets: List<Asset>) : UpdateState
    data class Commits(val list: List<Commit>) : UpdateState
    data object NoConnection : UpdateState
    data object RateLimited : UpdateState
    data class Http(val code: Int) : UpdateState
    data object ParseFail : UpdateState
}

/** Repo publik, tanpa token. [usul] ETag/cache hasil belum diimplementasi (rate-limit 403 ditangani sebagai state). */
object Updater {
    private const val REPO = "https://api.github.com/repos/iicebearz/pointer-studio/"

    suspend fun check(debug: Boolean): UpdateState = withContext(Dispatchers.IO) {
        val url = REPO + if (debug) "commits?per_page=5" else "releases/latest"
        val c = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000; readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "pointer-studio/" + BuildConfig.VERSION_NAME)
            }
        } catch (e: IOException) { return@withContext UpdateState.NoConnection }
        try {
            val code = try { c.responseCode } catch (e: IOException) { return@withContext UpdateState.NoConnection }
            if (code == 403) return@withContext UpdateState.RateLimited
            if (code != 200) return@withContext UpdateState.Http(code)
            val text = c.inputStream.bufferedReader().readText()
            try {
                if (debug) {
                    val a = JSONArray(text)
                    UpdateState.Commits((0 until a.length()).map {
                        val o = a.getJSONObject(it)
                        Commit(o.getString("sha").take(7), o.getJSONObject("commit").getString("message").lineSequence().first())
                    })
                } else {
                    val o = JSONObject(text)
                    val tag = o.getString("tag_name")
                    val assets = o.optJSONArray("assets")?.let { a ->
                        (0 until a.length()).map { a.getJSONObject(it) }.map { Asset(it.getString("name"), it.getLong("size"), it.getString("browser_download_url")) }
                    } ?: emptyList()
                    if (isNewer(tag, BuildConfig.VERSION_NAME)) UpdateState.NewVersion(tag, o.optString("body"), assets) else UpdateState.UpToDate(tag)
                }
            } catch (e: Exception) { UpdateState.ParseFail }
        } finally { c.disconnect() }
    }

    fun isNewer(tag: String, current: String): Boolean {
        fun parts(s: String) = s.trimStart('v', 'V').split('.', '-').map { it.toIntOrNull() ?: 0 }
        val a = parts(tag); val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val d = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }
}
