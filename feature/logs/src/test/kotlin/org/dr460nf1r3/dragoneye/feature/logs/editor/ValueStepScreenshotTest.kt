package org.dr460nf1r3.dragoneye.feature.logs.editor

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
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
class ValueStepScreenshotTest {
    private val hosts = LabelChoices(label = "host", entries = listOf("db-1", "web-1", "web-2"))

    @Test
    fun newValue() = value("Logs_value_new", LabelMatcher(name = "host", value = ""), isNew = true)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun wrongPattern() =
        value(
            "Logs_value_wrong_dark",
            LabelMatcher(name = "host", value = "web-(", operation = LabelMatcher.Operation.MATCHES),
        )

    private fun value(
        name: String,
        first: LabelMatcher,
        isNew: Boolean = false,
    ) = picture(name) {
        ValueStep(
            first = first,
            choices = hosts,
            onRename = {},
            onDone = {},
            onClose = {},
            onRemove = {}.takeUnless { isNew },
        )
    }
}
