package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SchoolLightColorScheme = lightColorScheme(
    primary = SchoolNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6F7),
    onPrimaryContainer = SchoolNavy,
    secondary = SchoolTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF0F3D38),
    tertiary = SchoolSaffron,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = SchoolBg,
    onBackground = SchoolTextPrimary,
    surface = SchoolSurface,
    onSurface = SchoolTextPrimary,
    surfaceVariant = SchoolSurfaceVariant,
    onSurfaceVariant = SchoolTextSecondary,
    error = SchoolError,
    onError = Color.White,
    outline = Color(0xFFCBD5E1)
)

val SchoolShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SchoolLightColorScheme,
        typography = Typography,
        shapes = SchoolShapes,
        content = content
    )
}
