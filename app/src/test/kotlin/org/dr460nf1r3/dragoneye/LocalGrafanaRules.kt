package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import org.junit.Rule

/** The real activity with a Grafana that answers. */
open class LocalGrafanaRules {
    @get:Rule(order = 0)
    val grafana = LocalGrafana()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    internal val app by lazy { RealScreens(compose) }

    /** Opens the selector, which shows the profile [from], and chooses another entry. */
    protected fun choose(
        from: String,
        to: String,
    ) {
        app.waitFor(hasText(from) and hasClickAction(), "there is no button with $from")
        compose.onNode(hasText(from) and hasClickAction()).performClick()
        compose.onNode(hasText(to) and hasClickAction()).performClick()
    }
}
