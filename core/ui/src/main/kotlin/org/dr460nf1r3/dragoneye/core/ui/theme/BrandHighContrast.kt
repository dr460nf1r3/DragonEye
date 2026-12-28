package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/** The highest contrast only changes some tones of the medium one. Material Color Utilities calculated them too. */
internal val BrandLightHigh: ColorScheme =
    BrandLightMedium.copy(
        primary = Color(0xFF361B65),
        primaryContainer = Color(0xFF543B84),
        secondary = Color(0xFF292A41),
        secondaryContainer = Color(0xFF46475F),
        tertiary = Color(0xFF3C2800),
        tertiaryContainer = Color(0xFF624400),
        onSurface = Color(0xFF000000),
        onSurfaceVariant = Color(0xFF000000),
        inverseOnSurface = Color(0xFFFFFFFF),
        error = Color(0xFF600004),
        errorContainer = Color(0xFF98000A),
        outline = Color(0xFF2E2B34),
        outlineVariant = Color(0xFF4B4751),
        surfaceDim = Color(0xFFBDB7BE),
        surfaceContainer = Color(0xFFE7E0E8),
        surfaceContainerHigh = Color(0xFFD9D2DA),
        surfaceContainerHighest = Color(0xFFCBC4CC),
        surfaceContainerLow = Color(0xFFF5EEF7),
        primaryFixed = Color(0xFF543B84),
        primaryFixedDim = Color(0xFF3D236C),
        secondaryFixed = Color(0xFF46475F),
        secondaryFixedDim = Color(0xFF2F3148),
        tertiaryFixed = Color(0xFF624400),
        tertiaryFixedDim = Color(0xFF452F00),
    )

internal val BrandDarkHigh: ColorScheme =
    BrandDarkMedium.copy(
        primary = Color(0xFFF6ECFF),
        onPrimary = Color(0xFF000000),
        primaryContainer = Color(0xFFD0B6FF),
        onPrimaryContainer = Color(0xFF110030),
        secondary = Color(0xFFF0EEFF),
        onSecondary = Color(0xFF000000),
        secondaryContainer = Color(0xFFC0C0DD),
        onSecondaryContainer = Color(0xFF08091E),
        tertiary = Color(0xFFFFEED6),
        onTertiary = Color(0xFF000000),
        tertiaryContainer = Color(0xFFF8B736),
        onTertiaryContainer = Color(0xFF120A00),
        onSurfaceVariant = Color(0xFFFFFFFF),
        inverseOnSurface = Color(0xFF000000),
        error = Color(0xFFFFECE9),
        onError = Color(0xFF000000),
        errorContainer = Color(0xFFFFAEA4),
        onErrorContainer = Color(0xFF220001),
        outline = Color(0xFFF5EDFA),
        outlineVariant = Color(0xFFC7C0CC),
        surfaceBright = Color(0xFF524F55),
        surfaceContainer = Color(0xFF322F35),
        surfaceContainerHigh = Color(0xFF3D3A40),
        surfaceContainerHighest = Color(0xFF49454C),
        surfaceContainerLow = Color(0xFF211F24),
        surfaceContainerLowest = Color(0xFF000000),
        onPrimaryFixed = Color(0xFF000000),
        onPrimaryFixedVariant = Color(0xFF19003F),
        onSecondaryFixed = Color(0xFF000000),
        onSecondaryFixedVariant = Color(0xFF0E0F24),
        onTertiaryFixed = Color(0xFF000000),
        onTertiaryFixedVariant = Color(0xFF1A0F00),
    )
