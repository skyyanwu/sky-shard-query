package com.guangyu.stonequery.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = GoldDeep,
    onPrimary = Color.White,
    primaryContainer = GoldLight,
    onPrimaryContainer = TextMainLight,
    secondary = SkyDeep,
    onSecondary = Color.White,
    secondaryContainer = SkyLight,
    onSecondaryContainer = TextMainLight,
    background = WarmBgLight,
    onBackground = TextMainLight,
    surface = CardBgLight,
    onSurface = TextMainLight,
    surfaceVariant = Color(0xFFEFE7D8),
    onSurfaceVariant = TextSubLight,
    error = RedStoneDeep,
)

private val DarkColors = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF3A2C08),
    primaryContainer = GoldDeep,
    onPrimaryContainer = WarmBgLight,
    secondary = Sky,
    onSecondary = Color(0xFF0E2A45),
    secondaryContainer = SkyDeep,
    onSecondaryContainer = WarmBgLight,
    background = WarmBgDark,
    onBackground = TextMainDark,
    surface = CardBgDark,
    onSurface = TextMainDark,
    surfaceVariant = Color(0xFF2E3648),
    onSurfaceVariant = TextSubDark,
    error = RedStone,
)

@Composable
fun SkyShardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
