package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class QueryPartsScreenshotTest {
    @Test
    fun save() = picture("Query_save") { SaveDialog(isKnown = { false }, onSave = {}, onDismiss = {}) }

    @Test
    fun parts() = picture("Query_parts") { Parts() }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun partsDark() = picture("Query_parts_dark") { Parts() }

    @Test
    @Config(fontScale = 2f)
    fun partsLargeFont() = picture("Query_parts_large_font") { Parts() }

    @Test
    fun noProfile() = picture("Query_no_profile") { NoProfile(hint = "Add a profile.", onOpenSettings = {}) }
}

@Composable
private fun Parts() {
    val spacing = MaterialTheme.spacing
    val end = Instant.parse("2026-12-27T14:30:00Z")
    Column(Modifier.padding(spacing.screenMargin), verticalArrangement = Arrangement.spacedBy(spacing.partGap)) {
        QueryField(text = TextFieldState(), description = "Query", sample = "up == 0", onRun = {})
        RunButton(canRun = true, isRunning = false, onRun = {}, onStop = {})
        RunButton(canRun = true, isRunning = true, onRun = {}, onStop = {})
        PeriodButton(
            window = TimeWindow(from = "now-1h", to = "now"),
            period = TimeRange(end.minusSeconds(3600), end),
            zone = ZoneOffset.UTC,
            onChoose = {},
        )
        OldResultNotice(problem = StackError.SignedOut, oldQuery = "up", onRun = {}, onSignIn = {})
    }
}
