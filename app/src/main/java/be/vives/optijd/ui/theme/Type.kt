package be.vives.optijd.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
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

/**
 * The OpTijd text styles (spec 08). They set no colour on purpose: text then takes the
 * content colour of its container (e.g. black on a pastel accent).
 */
@Immutable
data class OpTijdTypography(
    val display: TextStyle = TextStyle(fontFamily = Sansita, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp),
    val title: TextStyle = TextStyle(fontFamily = Sansita, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    val heading: TextStyle = TextStyle(fontFamily = Sansita, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    val body: TextStyle = TextStyle(fontFamily = Mulish, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    val bodyBold: TextStyle = TextStyle(fontFamily = Mulish, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    val button: TextStyle = TextStyle(fontFamily = Mulish, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
    val label: TextStyle = TextStyle(fontFamily = Mulish, fontWeight = FontWeight.Bold, fontSize = 14.sp),
    val caption: TextStyle = TextStyle(fontFamily = Mulish, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    val tabLabel: TextStyle = TextStyle(fontFamily = Mulish, fontWeight = FontWeight.Bold, fontSize = 12.sp),
)

/**
 * Maps the OpTijd styles onto the Material 3 slots, so stock M3 components (top bar,
 * navigation bar, dialogs, …) use the same fonts. Unmapped slots fall back to body text.
 */
fun OpTijdTypography.toMaterialTypography(): Typography =
    Typography(
        displayLarge = display,
        displayMedium = display,
        displaySmall = display,
        headlineLarge = title,
        headlineMedium = title,
        headlineSmall = title,
        titleLarge = heading,
        titleMedium = bodyBold,
        titleSmall = label,
        bodyLarge = body,
        bodyMedium = body,
        bodySmall = caption,
        labelLarge = button,
        labelMedium = label,
        labelSmall = tabLabel,
    )
