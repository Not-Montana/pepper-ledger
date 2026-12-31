package com.pepperledger.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Dark Greenhouse Pro palette
val ObsidianBg = Color(0xFF0E1311)
val GreenhousePanel = Color(0xFF131917)
val MossCard = Color(0xFF1A221F)
val MossCardElevated = Color(0xFF202A26)
val HairlineBorder = Color(0xFF283530)

val HabaneroEmber = Color(0xFFFF5E2B)
val HabaneroContainer = Color(0xFF3A1D13)
val GrowEmerald = Color(0xFF34D399)
val GrowEmeraldContainer = Color(0xFF113126)
val ScovilleAmber = Color(0xFFF59E0B)
val ScovilleCrimson = Color(0xFFEF4444)

val InkPrimary = Color(0xFFF2F5F3)
val InkMuted = Color(0xFF95A59E)

private val PepperDarkColors = darkColorScheme(
    primary = HabaneroEmber,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = HabaneroContainer,
    onPrimaryContainer = Color(0xFFFFD8CC),
    secondary = GrowEmerald,
    onSecondary = Color(0xFF062016),
    secondaryContainer = GrowEmeraldContainer,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = ScovilleAmber,
    onTertiary = Color(0xFF241600),
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = GreenhousePanel,
    onSurface = InkPrimary,
    surfaceVariant = MossCard,
    onSurfaceVariant = InkMuted,
    outline = HairlineBorder,
    outlineVariant = Color(0xFF1F2A26),
    error = ScovilleCrimson,
    onError = Color.White,
)

@Composable
fun PepperLedgerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PepperDarkColors,
        content = content,
    )
}
