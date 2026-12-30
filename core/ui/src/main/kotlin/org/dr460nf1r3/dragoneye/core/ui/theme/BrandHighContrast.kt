package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/** The highest contrast only changes some tones of the medium one. Material Color Utilities calculated them too. */
internal val BrandLightHigh: ColorScheme =
    BrandLightMedium.copy(
        primary = Color(0xFF571400),
        primaryContainer = Color(0xFF8A2400),
        secondary = Color(0xFF3C2815),
        secondaryContainer = Color(0xFF5C442F),
        tertiary = Color(0xFF492200),
        tertiaryContainer = Color(0xFF733A02),
        onSurface = Color(0xFF000000),
        onSurfaceVariant = Color(0xFF000000),
        inverseOnSurface = Color(0xFFFFFFFF),
        error = Color(0xFF600004),
        errorContainer = Color(0xFF98000A),
        outline = Color(0xFF3A291A),
        outlineVariant = Color(0xFF594535),
        surfaceDim = Color(0xFFC1B7AB),
        surfaceContainer = Color(0xFFECE1D4),
        surfaceContainerHigh = Color(0xFFDDD3C6),
        surfaceContainerHighest = Color(0xFFCFC5B8),
        surfaceContainerLow = Color(0xFFFAEFE2),
        primaryFixed = Color(0xFF634300),
        primaryFixedDim = Color(0xFF462E00),
        secondaryFixed = Color(0xFF5C442F),
        secondaryFixedDim = Color(0xFF432E1B),
        tertiaryFixed = Color(0xFF733A02),
        tertiaryFixedDim = Color(0xFF522700),
    )

internal val BrandDarkHigh: ColorScheme =
    BrandDarkMedium.copy(
        primary = Color(0xFFFFEDD7),
        onPrimary = Color(0xFF000000),
        primaryContainer = Color(0xFFFFB515),
        onPrimaryContainer = Color(0xFF130900),
        secondary = Color(0xFFFFEDE0),
        onSecondary = Color(0xFF000000),
        secondaryContainer = Color(0xFFDEBCA1),
        onSecondaryContainer = Color(0xFF160800),
        tertiary = Color(0xFFFFECE2),
        onTertiary = Color(0xFF000000),
        tertiaryContainer = Color(0xFFFFB178),
        onTertiaryContainer = Color(0xFF180700),
        onSurfaceVariant = Color(0xFFFFFFFF),
        inverseOnSurface = Color(0xFF000000),
        error = Color(0xFFFFECE9),
        onError = Color(0xFF000000),
        errorContainer = Color(0xFFFFAEA4),
        onErrorContainer = Color(0xFF220001),
        outline = Color(0xFFFFEDDA),
        outlineVariant = Color(0xFFD0C0AE),
        surfaceBright = Color(0xFF5F4C3F),
        surfaceContainer = Color(0xFF3D2D21),
        surfaceContainerHigh = Color(0xFF49382C),
        surfaceContainerHighest = Color(0xFF554337),
        surfaceContainerLow = Color(0xFF2B1D12),
        surfaceContainerLowest = Color(0xFF000000),
        onPrimaryFixed = Color(0xFF000000),
        onPrimaryFixedVariant = Color(0xFF1A0F00),
        onSecondaryFixed = Color(0xFF000000),
        onSecondaryFixedVariant = Color(0xFF1D0D01),
        onTertiaryFixed = Color(0xFF000000),
        onTertiaryFixedVariant = Color(0xFF200C00),
    )
