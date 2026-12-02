package com.sada.note.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.sada.note.R

/** Manrope variable font (OFL), one file serving every weight. */
@OptIn(ExperimentalTextApi::class)
object CinemaFonts {
    private fun manrope(weight: Int) = Font(
        resId = R.font.manrope,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

    val Manrope = FontFamily(manrope(400), manrope(500), manrope(600), manrope(700), manrope(800))
}
