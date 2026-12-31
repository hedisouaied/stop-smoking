package com.stopsmoking.app.core.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.intl.Locale

/** The languages of the interface, each named in itself. */
enum class Language(val code: String, val ownName: String) {
    ENGLISH("en", "English"),
    FRENCH("fr", "Français"),
    ARABIC("ar", "العربية");

    val strings: Strings
        get() = when (this) {
            ENGLISH -> English
            FRENCH -> French
            ARABIC -> Arabic
        }

    companion object {
        /** The phone's language; English when the app does not speak it. */
        @Suppress("DEPRECATION") // Notifications are written outside the interface, where the newer way does not exist.
        fun ofPhone(): Language = Locale.current.language.let { code -> entries.firstOrNull { it.code == code } } ?: ENGLISH
    }
}

/** The texts of the chosen language. */
val LocalStrings = staticCompositionLocalOf<Strings> { English }
