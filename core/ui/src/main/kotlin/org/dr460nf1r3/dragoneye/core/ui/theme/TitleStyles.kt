package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

/** The title of a screen. It is bold, because it stands next to icons without a heading above it. */
internal val Typography.screenTitle: TextStyle
    get() = headlineMediumEmphasized.copy(fontWeight = FontWeight.Bold)

/** The title of a sheet, one step below the one of a screen. */
internal val Typography.sheetTitle: TextStyle
    get() = headlineSmallEmphasized.copy(fontWeight = FontWeight.Bold)

/** The name of a profile above its part of a list. It is larger than the headings of the groups below it. */
public val Typography.profileTitle: TextStyle
    get() = titleLargeEmphasized.copy(fontWeight = FontWeight.Bold)
