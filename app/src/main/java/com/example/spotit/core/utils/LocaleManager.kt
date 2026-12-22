package com.example.spotit.core.utils

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LocaleManager {
    enum class SupportedLanguage(val code: String, val nativeLabel: String) {
        ENGLISH("en", "English"),
        HINDI("hi", "हिन्दी (Hindi)"),
        MARATHI("mr", "मराठी (Marathi)")
    }

    fun applyLanguage(languageCode: String) {
        val list = LocaleListCompat.forLanguageTags(languageCode)
        AppCompatDelegate.setApplicationLocales(list)
    }
}
