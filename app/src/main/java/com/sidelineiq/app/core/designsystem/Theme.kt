package com.sidelineiq.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sidelineiq.app.core.model.GameTitle

// Pixel 10 Pro XL LTPO OLED True-Black + Dynasty Dashboard Dark-Slate Broadcast Palette
val OledTrueBlack = Color(0xFF000000)
val SidelineSurface = Color(0xFF070C16)
val SidelineCard = Color(0xFF0E1626)
val SidelineCardBorder = Color(0xFF1F2F4C)

val CfbEmerald = Color(0xFF10B981)
val CfbEmeraldContainer = Color(0xFF064E3B)
val MaddenElectricBlue = Color(0xFF38BDF8)
val MaddenBlueContainer = Color(0xFF0C4A6E)

val TacticalAmber = Color(0xFFF59E0B)
val AlertCrimson = Color(0xFFF43F5E)
val HudMutedText = Color(0xFF94A3B8)

@Immutable
data class SidelineErgonomicsConfig(
    val leftHandedGrip: Boolean = false,
    val rapidSnap64Dp: Boolean = false,
    val theaterDimmed: Boolean = false
)

val LocalSidelineErgonomics = staticCompositionLocalOf { SidelineErgonomicsConfig() }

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
    ergonomics: SidelineErgonomicsConfig = SidelineErgonomicsConfig(),
    content: @Composable () -> Unit
) {
    // [W001.5] Soften pure-white glare in dark home-theater rooms while keeping True-Black #000000 OLED contrast
    val primaryText = if (ergonomics.theaterDimmed) Color(0xFFD6E0EB) else Color(0xFFF8FAFC)

    val colorScheme = when (activeGame) {
        GameTitle.CFB_27 -> darkColorScheme(
            primary = CfbEmerald,
            onPrimary = Color.Black,
            primaryContainer = CfbEmeraldContainer,
            onPrimaryContainer = Color(0xFFD1FAE5),
            secondary = TacticalAmber,
            onSecondary = Color.Black,
            background = OledTrueBlack,
            onBackground = primaryText,
            surface = SidelineSurface,
            onSurface = primaryText,
            surfaceVariant = SidelineCard,
            onSurfaceVariant = HudMutedText,
            outline = SidelineCardBorder,
            error = AlertCrimson
        )
        GameTitle.MADDEN_27 -> darkColorScheme(
            primary = MaddenElectricBlue,
            onPrimary = Color.Black,
            primaryContainer = MaddenBlueContainer,
            onPrimaryContainer = Color(0xFFE0F2FE),
            secondary = TacticalAmber,
            onSecondary = Color.Black,
            background = OledTrueBlack,
            onBackground = primaryText,
            surface = SidelineSurface,
            onSurface = primaryText,
            surfaceVariant = SidelineCard,
            onSurfaceVariant = HudMutedText,
            outline = SidelineCardBorder,
            error = AlertCrimson
        )
    }

    CompositionLocalProvider(LocalSidelineErgonomics provides ergonomics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SidelineTypography,
            content = content
        )
    }
}
