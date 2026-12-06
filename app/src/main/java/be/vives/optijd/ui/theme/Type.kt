package be.vives.optijd.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import be.vives.optijd.R

/** Sansita: the chunky display font for headings, screen titles and big numbers. */
private val Sansita = FontFamily(
    Font(R.font.sansita_bold, FontWeight.Bold),
    Font(R.font.sansita_extrabold, FontWeight.ExtraBold),
)

/**
 * Mulish: the font for everything else. Google Fonts only publishes Mulish as a variable font,
 * so each weight points at the same file and selects its weight through the `wght` axis
 * (supported from API 26, our minSdk).
 */
private val Mulish = FontFamily(
    mulish(FontWeight.Normal),
    mulish(FontWeight.Bold),
    mulish(FontWeight.ExtraBold),
)

private fun mulish(weight: FontWeight) = Font(
    resId = R.font.mulish_variable,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val display = TextStyle(fontFamily = Sansita, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp)
private val title = TextStyle(fontFamily = Sansita, fontWeight = FontWeight.Bold, fontSize = 26.sp)
private val heading = TextStyle(fontFamily = Sansita, fontWeight = FontWeight.Bold, fontSize = 20.sp)
private val body = TextStyle(fontFamily = Mulish, fontWeight = FontWeight.Normal, fontSize = 16.sp)

/**
 * The OpTijd text styles (spec 08) in the Material 3 slots. Screens use them as
 * `MaterialTheme.typography.titleLarge` and so on. No colours: text takes the content colour
 * of its container.
 */
val OpTijdTypography = Typography(
    displayLarge = display,
    displayMedium = display,
    displaySmall = display,
    headlineLarge = title,
    headlineMedium = title,
    headlineSmall = title,
    titleLarge = heading,
    titleMedium = body.copy(fontWeight = FontWeight.Bold),
    titleSmall = body.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
    bodyLarge = body,
    bodyMedium = body,
    bodySmall = body.copy(fontSize = 13.sp),
    labelLarge = body.copy(fontWeight = FontWeight.ExtraBold),
    labelMedium = body.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
    labelSmall = body.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
)
