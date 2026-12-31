package org.dr460nf1r3.dragoneye.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/** Gets the content of the screen around it. `app` provides one for each screen, and a preview has none. */
public val LocalContentReport: ProvidableCompositionLocal<((ScreenContent?) -> Unit)?> =
    staticCompositionLocalOf { null }

/**
 * Tells the app what this screen shows, until it leaves the composition. Null is a screen that has nothing to tell yet,
 * for example because it loads.
 */
@Composable
public fun ReportContent(content: ScreenContent?) {
    val report = LocalContentReport.current ?: return
    DisposableEffect(report, content) {
        report(content)
        onDispose { report(null) }
    }
}
