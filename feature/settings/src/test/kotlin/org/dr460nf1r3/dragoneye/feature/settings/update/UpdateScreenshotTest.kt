package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.update.CheckFailure
import org.dr460nf1r3.dragoneye.core.update.changelogLines
import org.dr460nf1r3.dragoneye.feature.settings.PHONE
import org.dr460nf1r3.dragoneye.feature.settings.PHONE_AT_NIGHT
import org.dr460nf1r3.dragoneye.feature.settings.captureScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class UpdateScreenshotTest {
    private val on = UpdatesState(installed = "1.2.0", isOn = true, checkedAt = NOW)

    @Test
    fun noticeInLight() = section("Updates_notice_light", on.copy(notice = NOTICE))

    @Test
    @Config(qualifiers = PHONE_AT_NIGHT)
    fun noticeInDark() = section("Updates_notice_dark", on.copy(notice = NOTICE))

    @Test
    fun failedCheck() =
        section("Updates_failed_light", on.copy(progress = UpdateProgress(failure = CheckFailure.LIMIT_REACHED)))

    @Test
    @Config(qualifiers = PHONE_AT_NIGHT)
    fun off() = section("Updates_off_dark", UpdatesState(installed = "1.2.0"))

    @Test
    fun sheetInLight() = sheet("Changes_light", CHANGES)

    @Test
    @Config(qualifiers = PHONE_AT_NIGHT)
    fun sheetInDark() = sheet("Changes_installed_dark", OWN_CHANGES)

    /** The text of a stranger, which must stay text. */
    @Test
    fun sheetWithForeignText() {
        val text =
            """
            [Get it](https://evil.example/app.apk) **now**
            <a href="https://evil.example">Here</a>
            - ${"long".repeat(50)}
            """.trimIndent()
        sheet("Changes_foreign_text", CHANGES.copy(lines = changelogLines(text)))
    }

    @Test
    fun questionCard() = framed("Start_question_light") { QuestionCard(onChoose = {}) }

    @Test
    @Config(qualifiers = PHONE_AT_NIGHT)
    fun updatedCard() = framed("Start_updated_dark") { UpdatedCard(changes = OWN_CHANGES, onClose = {}) }

    private fun section(
        name: String,
        state: UpdatesState,
    ) = framed(name) { UpdateSection(state, NO_ACTIONS) }

    private fun sheet(
        name: String,
        changes: Changes,
    ) = captureScreen(name) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            val modifier = Modifier.padding(top = MaterialTheme.spacing.sheetMargin)
            ChangesContent(changes, onOpenPage = {}, modifier = modifier)
        }
    }

    private fun framed(
        name: String,
        content: @Composable () -> Unit,
    ) = captureScreen(name) {
        Surface { Surface(Modifier.padding(MaterialTheme.spacing.screenMargin), content = content) }
    }
}
