package com.megatransition.core.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

/**
 * Languages shipped with every template.
 *
 * To add one: add an entry here, then fill the new branch the compiler asks for in
 * [coreStrings] and in each template's `xxxStrings()` function. Exhaustive `when`s make a
 * missing translation a compile error instead of a runtime surprise.
 */
enum class AppLanguage(
    val tag: String,
    val nativeName: String,
    val englishName: String,
    val flag: String,
    val isRtl: Boolean = false,
) {
    English("en", "English", "English", "🇬🇧"),
    Turkmen("tk", "Türkmençe", "Turkmen", "🇹🇲"),
    Turkish("tr", "Türkçe", "Turkish", "🇹🇷"),
    Russian("ru", "Русский", "Russian", "🇷🇺"),
    Arabic("ar", "العربية", "Arabic", "🇸🇦", isRtl = true),
    Chinese("zh", "中文", "Chinese", "🇨🇳");

    val locale: Locale get() = Locale.forLanguageTag(tag)

    /** Locale-correct upper-casing (Turkish/Turkmen dotted İ, etc). */
    fun upper(text: String): String = text.uppercase(locale)

    companion object {
        fun fromTag(tag: String?): AppLanguage? {
            if (tag.isNullOrBlank()) return null
            val primary = tag.substringBefore('-').substringBefore('_').lowercase(Locale.ROOT)
            return entries.firstOrNull { it.tag == primary }
        }

        /** Resolves the effective language: explicit choice, else the device language, else English. */
        fun resolve(choice: AppLanguage?, systemTag: String): AppLanguage =
            choice ?: fromTag(systemTag) ?: English
    }
}

// Dynamic (not static) locals: readers inside lazy lists / lookahead scopes are invalidated
// precisely when the value changes, so theme and language switches always reach every item.
val LocalAppLanguage = compositionLocalOf { AppLanguage.English }

/** Provides language, matching layout direction (RTL for Arabic) and the core strings. */
@Composable
fun ProvideAppLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalCoreStrings provides coreStrings(language),
        content = content,
    )
}
