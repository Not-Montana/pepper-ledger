package com.pepperledger.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ChiliRed = Color(0xFFB83227)
val ChiliContainer = Color(0xFFFBE7E5)
val LeafGreen = Color(0xFF2E6F40)
val LeafContainer = Color(0xFFE4F2E7)
val AmberGold = Color(0xFFD97706)
val WarmSurface = Color(0xFFFAF7F2)
val WarmCard = Color(0xFFFFFFFF)
val EspressoInk = Color(0xFF231917)

private val PepperLightColors = lightColorScheme(
    primary = ChiliRed,
    onPrimary = Color.White,
    primaryContainer = ChiliContainer,
    onPrimaryContainer = Color(0xFF4B100B),
    secondary = LeafGreen,
    onSecondary = Color.White,
    secondaryContainer = LeafContainer,
    onSecondaryContainer = Color(0xFF0E2F18),
    tertiary = AmberGold,
    background = WarmSurface,
    onBackground = EspressoInk,
    surface = WarmSurface,
    onSurface = EspressoInk,
    surfaceVariant = Color(0xFFF0EAE1),
    onSurfaceVariant = Color(0xFF564743),
)

@Composable
fun PepperLedgerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PepperLightColors,
        content = content,
    )
}
