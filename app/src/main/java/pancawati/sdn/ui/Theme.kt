package pancawati.sdn.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val SchoolBluePrimary = Color(0xFF0D5C9E)
private val SchoolBlueOnPrimary = Color(0xFFFFFFFF)
private val SchoolBluePrimaryContainer = Color(0xFFD2E4FF)
private val SchoolBlueOnPrimaryContainer = Color(0xFF001C3B)

private val SchoolGreenSecondary = Color(0xFF1E7E5A)
private val SchoolGreenOnSecondary = Color(0xFFFFFFFF)
private val SchoolGreenSecondaryContainer = Color(0xFFC9F2DF)
private val SchoolGreenOnSecondaryContainer = Color(0xFF002114)

private val SchoolTealTertiary = Color(0xFF006A6A)
private val SchoolTealOnTertiary = Color(0xFFFFFFFF)
private val SchoolTealTertiaryContainer = Color(0xFF9CF1F0)
private val SchoolTealOnTertiaryContainer = Color(0xFF002020)

private val LightBackground = Color(0xFFF7FAFC)
private val LightOnBackground = Color(0xFF181C20)
private val LightSurface = Color(0xFFF7FAFC)
private val LightOnSurface = Color(0xFF181C20)
private val LightSurfaceContainerLow = Color(0xFFFFFFFF)
private val LightSurfaceContainerHigh = Color(0xFFEAF1F6)
private val LightOutlineVariant = Color(0xFFC4C9D2)

private val DarkBluePrimary = Color(0xFF9ECAFF)
private val DarkBlueOnPrimary = Color(0xFF003258)
private val DarkBluePrimaryContainer = Color(0xFF00497D)
private val DarkBlueOnPrimaryContainer = Color(0xFFD2E4FF)

private val DarkGreenSecondary = Color(0xFF7AD7B1)
private val DarkGreenOnSecondary = Color(0xFF003824)
private val DarkGreenSecondaryContainer = Color(0xFF005136)
private val DarkGreenOnSecondaryContainer = Color(0xFFC9F2DF)

private val DarkTealTertiary = Color(0xFF80D5D4)
private val DarkTealOnTertiary = Color(0xFF003737)
private val DarkTealTertiaryContainer = Color(0xFF004F4F)
private val DarkTealOnTertiaryContainer = Color(0xFF9CF1F0)

private val DarkBackground = Color(0xFF101418)
private val DarkOnBackground = Color(0xFFE1E2E8)
private val DarkSurface = Color(0xFF101418)
private val DarkOnSurface = Color(0xFFE1E2E8)
private val DarkSurfaceContainerLow = Color(0xFF181C21)
private val DarkSurfaceContainerHigh = Color(0xFF22272E)
private val DarkOutlineVariant = Color(0xFF43474E)

private val PancawatiLightColorScheme = lightColorScheme(
    primary = SchoolBluePrimary,
    onPrimary = SchoolBlueOnPrimary,
    primaryContainer = SchoolBluePrimaryContainer,
    onPrimaryContainer = SchoolBlueOnPrimaryContainer,
    secondary = SchoolGreenSecondary,
    onSecondary = SchoolGreenOnSecondary,
    secondaryContainer = SchoolGreenSecondaryContainer,
    onSecondaryContainer = SchoolGreenOnSecondaryContainer,
    tertiary = SchoolTealTertiary,
    onTertiary = SchoolTealOnTertiary,
    tertiaryContainer = SchoolTealTertiaryContainer,
    onTertiaryContainer = SchoolTealOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outlineVariant = LightOutlineVariant
)

private val PancawatiDarkColorScheme = darkColorScheme(
    primary = DarkBluePrimary,
    onPrimary = DarkBlueOnPrimary,
    primaryContainer = DarkBluePrimaryContainer,
    onPrimaryContainer = DarkBlueOnPrimaryContainer,
    secondary = DarkGreenSecondary,
    onSecondary = DarkGreenOnSecondary,
    secondaryContainer = DarkGreenSecondaryContainer,
    onSecondaryContainer = DarkGreenOnSecondaryContainer,
    tertiary = DarkTealTertiary,
    onTertiary = DarkTealOnTertiary,
    tertiaryContainer = DarkTealTertiaryContainer,
    onTertiaryContainer = DarkTealOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outlineVariant = DarkOutlineVariant
)

@Composable
fun PancawatiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> PancawatiDarkColorScheme
        else -> PancawatiLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
