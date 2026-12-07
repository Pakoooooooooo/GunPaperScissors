package com.pamage.gunpaperscissors.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.staticCompositionLocalOf
import com.pamage.gunpaperscissors.R

val Bronson = FontFamily(
    Font(R.font.bronson, FontWeight.Bold)
)

val Noto = FontFamily(
    Font(R.font.noto, FontWeight.Bold)
)

val Lalezar = FontFamily(
    Font(R.font.lalezar, FontWeight.Normal)
)

val LocalDisplayFont = staticCompositionLocalOf { Bronson }