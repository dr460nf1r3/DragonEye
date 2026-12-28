package org.dr460nf1r3.dragoneye.feature.silences.form

import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.silences.DISK
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NODES
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

private const val TALL_DAY = "w400dp-h1300dp-notnight-xhdpi"
private const val TALL_NIGHT = "w400dp-h1300dp-night-xhdpi"

private val COUNTED =
    SilenceFormState.Editing(
        form = SilenceForm(matchers = listOf(DISK, NODES), end = NOW + HOUR, creator = "Dragon", comment = "New disks"),
        isNew = true,
        matched = MatchedAlerts.Found(List(7) { alert("DiskFull", instance = "node-$it") }),
    )
private val WRONG =
    SilenceFormState.Editing(
        form =
            SilenceForm(
                matchers = listOf(DISK.copy(name = "", value = ""), NODES.copy(value = "node(")),
                end = NOW,
                creator = "",
                comment = "",
            ),
        isNew = true,
        matched = MatchedAlerts.NoMatchers,
        problems = SilenceProblem.entries.toSet() - SilenceProblem.MATCHES_EVERYTHING,
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = TALL_DAY)
class SilenceFormScreenScreenshotTest {
    @Test
    @Config(qualifiers = "w400dp-h1480dp-notnight-xhdpi")
    fun count() = screen("Form_count_light", COUNTED)

    @Test
    @Config(qualifiers = TALL_NIGHT)
    fun countAtNight() = screen("Form_count_dark", COUNTED)

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h1480dp-notnight-xhdpi")
    fun german() = screen("Form_german", COUNTED)

    @Test
    fun problems() = screen("Form_problems_light", WRONG)

    @Test
    @Config(qualifiers = TALL_NIGHT)
    fun problemsAtNight() = screen("Form_problems_dark", WRONG)

    @Test
    @Config(qualifiers = "w400dp-h2000dp-notnight-xhdpi", fontScale = 2f)
    fun largeFont() = screen("Form_large_font", COUNTED)

    @Test
    @Config(qualifiers = "w400dp-h2000dp-notnight-xhdpi", fontScale = 2f)
    fun largeFontWithProblems() = screen("Form_problems_large_font", WRONG)

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("Form_wide", COUNTED.copy(isNew = false, start = NOW))

    @Test
    fun refused() = screen("Form_refused", COUNTED.copy(error = StackError.Forbidden(null)))

    @Test
    @Config(qualifiers = PHONE)
    fun saved() {
        val change = SilenceChange(PROFILE, saved = null, before = null)
        screen("Form_saved", SilenceFormState.Saved(NOW + HOUR, change))
    }

    @Test
    @Config(qualifiers = PHONE)
    fun confirmation() = dialog("Confirmation_light")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun confirmationAtNight() = dialog("Confirmation_dark")

    @Test
    @Config(qualifiers = PHONE)
    fun refusedConfirmation() = dialog("Confirmation_refused", UnlockResult.Dismissed)

    private fun screen(
        name: String,
        state: SilenceFormState,
    ) = picture(name) {
        SilenceFormScreen(state = state, zone = ZoneOffset.UTC, actions = SilenceFormActions(), hasBackButton = true)
    }

    private fun dialog(
        name: String,
        refusal: UnlockResult.Refused? = null,
    ) = screen(name, COUNTED.copy(question = Submission.NeedsConfirmation(alerts = 12, refusal = refusal)))
}
