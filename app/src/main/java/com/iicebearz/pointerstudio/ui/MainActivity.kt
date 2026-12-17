package com.iicebearz.pointerstudio.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

class MainActivity : AppCompatActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Default selalu English (US), bukan locale perangkat; pilihan pengguna disimpan AppCompat/DataStore.
        if (AppCompatDelegate.getApplicationLocales().isEmpty) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en-US"))
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PointerStudioTheme { PointerStudioApp(vm) } }
    }
}
