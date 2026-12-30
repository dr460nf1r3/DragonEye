package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.update.CheckFailure
import org.dr460nf1r3.dragoneye.core.update.changelogLines
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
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
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun noticeInDark() = section("Updates_notice_dark", on.copy(notice = NOTICE))

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun noticeInGerman() = section("Updates_notice_german", on.copy(notice = NOTICE))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun noticeWithWatch() = section("Updates_watch", on.copy(notice = NOTICE.copy(watchFile = WATCH_FILE)))

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun noticeWithWatchInGerman() =
        section("Updates_watch_german", on.copy(notice = NOTICE.copy(watchFile = WATCH_FILE)))

    @Test
    fun failedCheck() =
        section("Updates_failed_light", on.copy(progress = UpdateProgress(failure = CheckFailure.LIMIT_REACHED)))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun off() = section("Updates_off_dark", UpdatesState(installed = "1.2.0"))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun changes() = sheet("Changes", CHANGES)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun sheetInDark() = sheet("Changes_installed_dark", OWN_CHANGES)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun sheetInGerman() = sheet("Changes_german", CHANGES)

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
    @Config(qualifiers = GERMAN + PHONE)
    fun questionCardInGerman() = framed("Start_question_german") { QuestionCard(onChoose = {}) }

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun updatedCardInGerman() = framed("Start_updated_german") { UpdatedCard(changes = OWN_CHANGES, onClose = {}) }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun updatedCard() = framed("Start_updated_dark") { UpdatedCard(changes = OWN_CHANGES, onClose = {}) }

    @Test
    fun updatedCardWithWatch() = updatedWithWatch("Start_updated_watch_light")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun updatedCardWithWatchInGerman() = updatedWithWatch("Start_updated_watch_german")

    private fun updatedWithWatch(name: String) =
        framed(name) { UpdatedCard(changes = OWN_CHANGES, onClose = {}, watchFile = "dragoneye-1.2.0-wear.apk") }

    private fun section(
        name: String,
        state: UpdatesState,
    ) = framed(name) { UpdateSection(state, UpdateActions()) }

    private fun sheet(
        name: String,
        changes: Changes,
    ) = picture(name) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            val modifier = Modifier.padding(top = MaterialTheme.spacing.sheetMargin)
            ChangesContent(changes = changes, onOpenPage = {}, onClose = {}, modifier = modifier)
        }
    }

    private fun framed(
        name: String,
        content: @Composable () -> Unit,
    ) = picture(name) {
        Surface { Surface(Modifier.padding(MaterialTheme.spacing.screenMargin), content = content) }
    }
}
