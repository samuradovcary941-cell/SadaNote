package com.megatransition.core.settings

import androidx.compose.runtime.Immutable
import com.megatransition.core.i18n.AppLanguage
import com.megatransition.core.transition.RevealStyle

/** How the app decides between the light and the dark palette. */
enum class ThemeMode {
    Light,
    Dark,
    System;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        Light -> false
        Dark -> true
        System -> systemDark
    }
}

/**
 * Every user preference a template persists.
 *
 * Add new fields with a default value, then map them in
 * [com.megatransition.core.platform.AndroidSettingsStore].
 */
@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    /** `null` follows the device language. */
    val language: AppLanguage? = null,
    /** `null` uses the template's signature effect. */
    val revealStyle: RevealStyle? = null,
    val accentIndex: Int = 0,
    val reduceMotion: Boolean = false,
    val haptics: Boolean = true,
    val onboardingDone: Boolean = false,
)
