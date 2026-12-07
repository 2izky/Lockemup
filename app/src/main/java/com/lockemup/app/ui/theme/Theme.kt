package com.lockemup.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lockemup.app.R

// TT Interphases Pro font families
val TtInterphases = FontFamily(
    Font(R.font.tt_interphases_regular, FontWeight.Normal),
    Font(R.font.tt_interphases_medium, FontWeight.Medium),
    Font(R.font.tt_interphases_demibold, FontWeight.SemiBold),
    Font(R.font.tt_interphases_bold, FontWeight.Bold)
)

val TtInterphasesMono = FontFamily(
    Font(R.font.tt_interphases_mono_bold, FontWeight.Bold)
)

// Reference-inspired Pastel Bento + Matte Black Chrome + Glassmorphism Palette
val ChromeBlack = Color(0xFF0E0E11)
val CanvasOffWhite = Color(0xFFF6F6F3)
val InkPrimary = Color(0xFF141417)
val InkSecondary = Color(0xFF6B6E76)

val PastelSky = Color(0xFFD9F3FF)
val PastelSkyAccent = Color(0xFF0284C7)

val PastelMint = Color(0xFFCCF5D6)
val PastelMintAccent = Color(0xFF15803D)

val PastelLavender = Color(0xFFF0CBFF)
val PastelLavenderAccent = Color(0xFF7E22CE)

val PastelButter = Color(0xFFFFF0C2)
val PastelButterAccent = Color(0xFFB45309)

val PastelRose = Color(0xFFFFD6DC)
val PastelRoseAccent = Color(0xFFBE123C)

val GlassWhite = Color(0xB8FFFFFF)
val GlassBorderLight = Color(0xE6FFFFFF)
val GlassBorderSubtle = Color(0x55FFFFFF)

private val LockemupLightColorScheme = lightColorScheme(
    primary = ChromeBlack,
    onPrimary = Color.White,
    secondary = PastelLavenderAccent,
    onSecondary = Color.White,
    background = CanvasOffWhite,
    onBackground = InkPrimary,
    surface = Color.White,
    onSurface = InkPrimary,
    surfaceVariant = Color(0xFFEEEEEC),
    onSurfaceVariant = InkSecondary,
    error = PastelRoseAccent,
    onError = Color.White
)

private val LockemupTypography = Typography(
    displayLarge = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.Bold, fontSize = 36.sp),
    headlineLarge = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.Bold, fontSize = 28.sp),
    headlineMedium = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleLarge = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.Bold, fontSize = 19.sp),
    titleMedium = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = TtInterphases, fontWeight = FontWeight.Medium, fontSize = 11.sp)
)

@Composable
fun LockemupTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LockemupLightColorScheme,
        typography = LockemupTypography,
        content = content
    )
}
