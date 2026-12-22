package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val FolioLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracotta,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SageSecondary,
    onSecondary = OnSage,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = OchreTertiary,
    onTertiary = OnOchre,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = OnOchreContainer,
    background = ParchmentBackground,
    onBackground = InkCharcoal,
    surface = IvorySurface,
    onSurface = InkCharcoal,
    surfaceVariant = WarmPaperContainer,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = WarmPaperContainerLowest,
    surfaceContainerLow = WarmPaperContainerLow,
    surfaceContainer = WarmPaperContainer,
    surfaceContainerHigh = WarmPaperContainerHigh,
    surfaceContainerHighest = WarmPaperContainerHighest,
    outline = HairlineOutline,
    outlineVariant = HairlineOutlineVariant,
    error = EditorialErrorLight,
    onError = OnEditorialErrorLight,
    errorContainer = EditorialErrorContainerLight,
    onErrorContainer = OnEditorialErrorContainerLight
)

private val FolioDarkColorScheme = darkColorScheme(
    primary = TerracottaPrimaryDark,
    onPrimary = OnTerracottaDark,
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = OnTerracottaContainerDark,
    secondary = SageSecondaryDark,
    onSecondary = OnSageDark,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = OnSageContainerDark,
    tertiary = OchreTertiaryDark,
    onTertiary = OnOchreDark,
    tertiaryContainer = OchreContainerDark,
    onTertiaryContainer = OnOchreContainerDark,
    background = GraphiteBackground,
    onBackground = WarmCreamText,
    surface = GraphiteSurface,
    onSurface = WarmCreamText,
    surfaceVariant = GraphiteContainerHigh,
    onSurfaceVariant = WarmMutedText,
    surfaceContainerLowest = GraphiteContainerLowest,
    surfaceContainerLow = GraphiteContainerLow,
    surfaceContainer = GraphiteContainer,
    surfaceContainerHigh = GraphiteContainerHigh,
    surfaceContainerHighest = GraphiteContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = EditorialErrorDark,
    onError = OnEditorialErrorDark,
    errorContainer = EditorialErrorContainerDark,
    onErrorContainer = OnEditorialErrorContainerDark
)

val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FolioNotesTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FolioDarkColorScheme
        else -> FolioLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FolioTypography,
        shapes = FolioShapes,
        content = content
    )
}
