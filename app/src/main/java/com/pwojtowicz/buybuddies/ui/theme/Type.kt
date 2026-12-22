package com.pwojtowicz.buybuddies.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.pwojtowicz.buybuddies.R

private val MuseoModerno = FontFamily(Font(R.font.museo_moderno_regular))
private val Default = Typography()

// Titles use the brand font, everything else keeps the Material defaults
val Typography = Typography(
    headlineMedium = Default.headlineMedium.copy(fontFamily = MuseoModerno),
    headlineSmall = Default.headlineSmall.copy(fontFamily = MuseoModerno),
    titleLarge = Default.titleLarge.copy(fontFamily = MuseoModerno)
)
