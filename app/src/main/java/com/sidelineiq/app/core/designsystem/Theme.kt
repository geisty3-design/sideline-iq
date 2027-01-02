package com.sidelineiq.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sidelineiq.app.core.media.SidelineMediaStore
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.SportsTeamPreset
import com.sidelineiq.app.core.model.TeamCatalog

// Legacy dark constants retained only for untouched background utilities (TV OCR camera overlay & canvas turf)
val OledTrueBlack = Color(0xFF0F1116)
val SidelineSurface = Color(0xFF171A21)
val SidelineCard = Color(0xFF1C2029)
val SidelineCardElevated = Color(0xFF232834)
val SidelineCardBorder = Color(0xFF2D3342)

val CfbEmerald = Color(0xFF16A34A)
val CfbEmeraldContainer = Color(0xFF14532D)
val MaddenElectricBlue = Color(0xFF2563EB)
val MaddenBlueContainer = Color(0xFF1E3A8A)

val TacticalAmber = Color(0xFFD97706)
val AlertCrimson = Color(0xFFDC2626)
val HudMutedText = Color(0xFF8A94A6)

@Immutable
data class SidelineErgonomicsConfig(
    val leftHandedGrip: Boolean = false,
    val rapidSnap64Dp: Boolean = false,
    val theaterDimmed: Boolean = false
)

@Immutable
data class SportsPalette(
    val isLight: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val teamPrimary: Color,
    val teamSecondary: Color,
    val teamAccent: Color,
    val onTeamAccent: Color,
    val winGreen: Color,
    val lossRed: Color,
    val goldStar: Color
)

val LocalSidelineErgonomics = staticCompositionLocalOf { SidelineErgonomicsConfig() }

val LocalSportsPalette = staticCompositionLocalOf {
    SportsPalette(
        isLight = true,
        canvas = Color(0xFFF3F5F9),
        surface = Color(0xFFFFFFFF),
        surfaceMuted = Color(0xFFF7F8FB),
        hairline = Color(0xFFE4E8F0),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF5B677A),
        teamPrimary = Color(0xFF1E3A8A),
        teamSecondary = Color(0xFF64748B),
        teamAccent = Color(0xFF1E3A8A),
        onTeamAccent = Color.White,
        winGreen = Color(0xFF15803D),
        lossRed = Color(0xFFC81E1E),
        goldStar = Color(0xFFD97706)
    )
}

// Apple Sports / ESPN / Sleeper Editorial Sports Typography
val SidelineTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun SidelineIqTheme(
    activeGame: GameTitle,
    teamPreset: SportsTeamPreset = TeamCatalog.resolveTeam(null, activeGame),
    isLightTheme: Boolean = true,
    ergonomics: SidelineErgonomicsConfig = SidelineErgonomicsConfig(),
    content: @Composable () -> Unit
) {
    val rawTeamPrimary = Color(teamPreset.primaryHex)
    val rawTeamSecondary = Color(teamPreset.secondaryHex)

    // Ensure team accent always has readable contrast against light or dark cards
    val readableAccent = when {
        isLightTheme && rawTeamPrimary.luminance() > 0.68f -> Color(0xFF1E293B)
        !isLightTheme && rawTeamPrimary.luminance() < 0.05f ->
            if (rawTeamSecondary.luminance() > 0.15f) rawTeamSecondary else Color(0xFF60A5FA)
        else -> rawTeamPrimary
    }
    val onAccent = if (readableAccent.luminance() > 0.5f) Color(0xFF0F172A) else Color.White

    val palette = if (isLightTheme) {
        SportsPalette(
            isLight = true,
            canvas = Color(0xFFF2F4F8),
            surface = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFF7F9FC),
            hairline = Color(0xFFE3E8F0),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF5B677A),
            teamPrimary = rawTeamPrimary,
            teamSecondary = rawTeamSecondary,
            teamAccent = readableAccent,
            onTeamAccent = onAccent,
            winGreen = Color(0xFF15803D),
            lossRed = Color(0xFFC81E1E),
            goldStar = Color(0xFFD97706)
        )
    } else {
        SportsPalette(
            isLight = false,
            canvas = Color(0xFF0F1116),
            surface = Color(0xFF181B22),
            surfaceMuted = Color(0xFF21252F),
            hairline = Color(0xFF2B303D),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFF94A0B4),
            teamPrimary = rawTeamPrimary,
            teamSecondary = rawTeamSecondary,
            teamAccent = readableAccent,
            onTeamAccent = onAccent,
            winGreen = Color(0xFF22C55E),
            lossRed = Color(0xFFEF4444),
            goldStar = Color(0xFFF59E0B)
        )
    }

    val colorScheme = if (isLightTheme) {
        lightColorScheme(
            primary = palette.teamAccent,
            onPrimary = palette.onTeamAccent,
            primaryContainer = palette.teamAccent.copy(alpha = 0.12f),
            onPrimaryContainer = palette.teamAccent,
            secondary = palette.teamSecondary,
            onSecondary = Color.White,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.hairline,
            error = palette.lossRed
        )
    } else {
        darkColorScheme(
            primary = palette.teamAccent,
            onPrimary = palette.onTeamAccent,
            primaryContainer = palette.teamAccent.copy(alpha = 0.2f),
            onPrimaryContainer = Color.White,
            secondary = palette.teamSecondary,
            onSecondary = Color.White,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.hairline,
            error = palette.lossRed
        )
    }

    CompositionLocalProvider(
        LocalSidelineErgonomics provides ergonomics,
        LocalSportsPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SidelineTypography,
            content = content
        )
    }
}

/**
 * Clean Apple Sports / ESPN rounded-shield crest in the team's authentic school/NFL colors
 * (or custom uploaded photo logo when present — zero neon glow!).
 */
@Composable
fun TeamCrestBadge(
    teamPreset: SportsTeamPreset,
    logoPath: String = "",
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val bitmapState = produceState<ImageBitmap?>(initialValue = null, key1 = logoPath) {
        value = if (logoPath.isNotBlank()) SidelineMediaStore.loadSavedImageBitmap(logoPath) else null
    }
    val primary = Color(teamPreset.primaryHex)
    val secondary = Color(teamPreset.secondaryHex)
    val shape = RoundedCornerShape((size.value * 0.28f).dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primary,
                        primary.copy(alpha = 0.86f)
                    )
                )
            )
            .border(1.5.dp, secondary.copy(alpha = 0.65f), shape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmapState.value
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = teamPreset.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val fontSize = when {
                size >= 60.dp -> 17.sp
                size >= 44.dp -> 13.sp
                else -> 11.sp
            }
            Text(
                text = teamPreset.abbr.take(4),
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                color = if (primary.luminance() > 0.62f) Color(0xFF0F172A) else Color.White,
                maxLines = 1
            )
        }
    }
}

/**
 * Crisp Apple Sports / Sleeper floating card with soft hairline border and subtle elevation.
 */
@Composable
fun SportsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalSportsPalette.current
    val shape = RoundedCornerShape(18.dp)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairline),
            shadowElevation = if (palette.isLight) 1.dp else 0.dp,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairline),
            shadowElevation = if (palette.isLight) 1.dp else 0.dp,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * Clean sports input field styled for both Clean Light Mode and Sleeper Dark Mode.
 */
@Composable
fun SportsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isNumeric: Boolean = false,
    placeholder: String = ""
) {
    val palette = LocalSportsPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary) }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = if (isNumeric) {
            KeyboardOptions(keyboardType = KeyboardType.Decimal)
        } else {
            KeyboardOptions.Default
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            focusedBorderColor = palette.teamAccent,
            unfocusedBorderColor = palette.hairline,
            focusedLabelColor = palette.teamAccent,
            unfocusedLabelColor = palette.textSecondary,
            focusedContainerColor = palette.surfaceMuted,
            unfocusedContainerColor = palette.surfaceMuted
        ),
        modifier = modifier.fillMaxWidth()
    )
}
