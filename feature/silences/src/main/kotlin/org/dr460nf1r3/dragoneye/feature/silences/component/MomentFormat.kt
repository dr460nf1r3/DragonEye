package org.dr460nf1r3.dragoneye.feature.silences.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The date and the time in the language of the app. */
@Composable
internal fun rememberMomentFormat(zone: ZoneId): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, zone) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale).withZone(zone)
    }
}
