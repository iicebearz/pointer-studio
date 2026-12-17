package com.iicebearz.pointerstudio.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.uiStore by preferencesDataStore("ui")

/** State UI sederhana. Pilihan tester Canvas sengaja TIDAK di sini (selalu mulai dari Arrow). */
data class UiPrefsData(
    val bg: String = "grid-dark",
    val gone: Boolean = false,
    val fav: Set<String> = emptySet(),
    val dirty: Set<Int> = emptySet(),
    val scalarDirty: Boolean = false,
    val channel: String = "Release",
    val language: String = "en-US",
    val loaded: Boolean = false,
)

class UiPrefs(ctx: Context) {
    private val store = ctx.applicationContext.uiStore
    private val bg = stringPreferencesKey("bg")
    private val gone = booleanPreferencesKey("gone")
    private val fav = stringSetPreferencesKey("fav")
    private val dirty = stringSetPreferencesKey("dirty")
    private val scalar = booleanPreferencesKey("scalarDirty")
    private val channel = stringPreferencesKey("channel")
    private val language = stringPreferencesKey("language")

    val flow: Flow<UiPrefsData> = store.data.map {
        UiPrefsData(
            bg = it[bg] ?: "grid-dark", gone = it[gone] ?: false, fav = it[fav] ?: emptySet(),
            dirty = (it[dirty] ?: emptySet()).mapNotNull { s -> s.toIntOrNull() }.toSet(),
            scalarDirty = it[scalar] ?: false, channel = it[channel] ?: "Release",
            language = it[language] ?: "en-US", loaded = true,
        )
    }

    suspend fun setBg(v: String) = store.edit { it[bg] = v }
    suspend fun setGone(v: Boolean) = store.edit { it[gone] = v }
    suspend fun setFav(v: Set<String>) = store.edit { it[fav] = v }
    suspend fun setChannel(v: String) = store.edit { it[channel] = v }
    suspend fun setLanguage(v: String) = store.edit { it[language] = v }
    suspend fun addDirty(types: Collection<Int>) = store.edit { p ->
        p[dirty] = (p[dirty] ?: emptySet()) + types.map { it.toString() }
    }
    suspend fun markScalarDirty() = store.edit { it[scalar] = true }
    suspend fun clearDirty() = store.edit { it[dirty] = emptySet(); it[scalar] = false }
}
