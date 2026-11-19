package com.example.congreso.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = RojoFolio,
    onPrimary = Color.White,
    primaryContainer = RojoFolioContenedor,
    onPrimaryContainer = SobreRojoContenedor,
    secondary = TintaSuave,
    onSecondary = Color.White,
    secondaryContainer = PapelVariante,
    onSecondaryContainer = Tinta,
    background = Papel,
    onBackground = Tinta,
    surface = PapelTarjeta,
    onSurface = Tinta,
    surfaceVariant = PapelVariante,
    onSurfaceVariant = TintaSuave,
    surfaceContainerHighest = PapelVariante,
    outline = LineaPapel,
    outlineVariant = PapelVariante,
    error = Color(0xFFBA1A1A),
)

private val DarkColorScheme = darkColorScheme(
    primary = RojoFolioOscuro,
    onPrimary = Color(0xFF3D0713),
    primaryContainer = RojoFolioContenedorOscuro,
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = TintaSuaveOscura,
    onSecondary = Color(0xFF232838),
    secondaryContainer = PapelVarianteOscuro,
    onSecondaryContainer = TintaClara,
    background = PapelOscuro,
    onBackground = TintaClara,
    surface = PapelTarjetaOscuro,
    onSurface = TintaClara,
    surfaceVariant = PapelVarianteOscuro,
    onSurfaceVariant = TintaSuaveOscura,
    surfaceContainerHighest = PapelVarianteOscuro,
    outline = LineaOscura,
    outlineVariant = PapelVarianteOscuro,
    error = Color(0xFFFFB4AB),
)

@Composable
fun CongresoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // El mundo Talonario es dueño de la paleta; el color dinámico la disolvería.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
