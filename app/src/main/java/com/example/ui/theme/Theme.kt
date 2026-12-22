package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DeepRoyalBlueColorScheme = darkColorScheme(
    primary = Emerald400,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF173A9E),
    onPrimaryContainer = Color.White,
    secondary = AuroraCoral,
    onSecondary = VelvetDeep,
    secondaryContainer = Color(0xFF123084),
    onSecondaryContainer = Color(0xFFEFF6FF),
    tertiary = Color.White,
    onTertiary = VelvetDeep,
    background = VelvetIndigo,
    onBackground = Color.White,
    surface = ObsidianSurface,
    onSurface = Color.White,
    surfaceVariant = VelvetSurfaceElevated,
    onSurfaceVariant = MintTextSecondary,
    error = Rose500,
    onError = Color(0xFF2B040D),
    outline = BevelBorderMint,
    outlineVariant = BevelBorderSubtle
)

val ObsidianShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DeepRoyalBlueColorScheme,
        typography = Typography,
        shapes = ObsidianShapes,
        content = content
    )
}
