package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val ObsidianBg = Color(0xFF000000)
val ObsidianSurface = Color(0xFF0A0A0F)
val ObsidianSurfaceHigh = Color(0xFF14141D)
val ObsidianSurfaceHighest = Color(0xFF1F1F2B)
val JuicyGlassSurface = Color(0x14FFFFFF)
val JuicyGlassBorder = Color(0x26FFFFFF)
val CrimsonAccent = Color(0xFFFF4D4F)
val CrimsonContainer = Color(0xFF4A151B)
val SaffronGold = Color(0xFFFFB020)
val SaffronContainer = Color(0xFF3F2B08)
val LiveEmerald = Color(0xFF10B981)
val FailoverAmber = Color(0xFFF59E0B)
val InkPrimary = Color(0xFFF8FAFC)
val InkSecondary = Color(0xFFA1A7B8)
val OutlineSubtle = Color(0x28FFFFFF)

private val RasagullaColorScheme = darkColorScheme(
    primary = CrimsonAccent,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = Color(0xFFFFDAD9),
    secondary = SaffronGold,
    onSecondary = Color(0xFF1A1100),
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = Color(0xFFFFE0A3),
    tertiary = LiveEmerald,
    onTertiary = Color(0xFF002114),
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = Color(0xFF08080D),
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = OutlineSubtle,
    outlineVariant = Color(0x1EFFFFFF),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2B0000)
)

// Apple TV (tvOS) SF Pro geometric equivalent using local bundled Inter
val AppleTvFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Light),
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val DisplayFontFamily = AppleTvFontFamily
val BodyFontFamily = AppleTvFontFamily

val MonoFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val TabularNumTextStyle = TextStyle(
    fontFamily = AppleTvFontFamily,
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = "tnum"
)

val RasagullaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.65).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.25).sp
    ),
    titleSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.15).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.05.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.1).sp
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = "tnum"
    )
)

val RasagullaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RasagullaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RasagullaColorScheme,
        typography = RasagullaTypography,
        shapes = RasagullaShapes,
        content = content
    )
}
