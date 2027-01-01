package com.sidelineiq.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sidelineiq.app.core.model.GameTitle

// Pixel 10 Pro XL LTPO OLED True-Black Palette
val OledTrueBlack = Color(0xFF000000)
val SidelineSurface = Color(0xFF0A0E0D)
val SidelineCard = Color(0xFF121817)
val SidelineCardBorder = Color(0xFF222E2B)

val CfbEmerald = Color(0xFF10B981)
val CfbEmeraldContainer = Color(0xFF064E3B)
val MaddenElectricBlue = Color(0xFF38BDF8)
val MaddenBlueContainer = Color(0xFF0C4A6E)

val TacticalAmber = Color(0xFFF59E0B)
val AlertCrimson = Color(0xFFF43F5E)
val HudMutedText = Color(0xFF94A3B8)

private val Cfb27ColorScheme = darkColorScheme(
    primary = CfbEmerald,
    onPrimary = Color.Black,
    primaryContainer = CfbEmeraldContainer,
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = TacticalAmber,
    onSecondary = Color.Black,
    background = OledTrueBlack,
    onBackground = Color(0xFFF1F5F9),
    surface = SidelineSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = SidelineCard,
    onSurfaceVariant = HudMutedText,
    outline = SidelineCardBorder,
    error = AlertCrimson
)

private val Madden27ColorScheme = darkColorScheme(
    primary = MaddenElectricBlue,
    onPrimary = Color.Black,
    primaryContainer = MaddenBlueContainer,
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = TacticalAmber,
    onSecondary = Color.Black,
    background = OledTrueBlack,
    onBackground = Color(0xFFF1F5F9),
    surface = SidelineSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = SidelineCard,
    onSurfaceVariant = HudMutedText,
    outline = SidelineCardBorder,
    error = AlertCrimson
)

// Flexible line-height metrics (Android 18 vertical font metrics safe: no fixed clipping heights)
val SidelineTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun SidelineIqTheme(
    activeGame: GameTitle,
    content: @Composable () -> Unit
) {
    val colorScheme = when (activeGame) {
        GameTitle.CFB_27 -> Cfb27ColorScheme
        GameTitle.MADDEN_27 -> Madden27ColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SidelineTypography,
        content = content
    )
}
