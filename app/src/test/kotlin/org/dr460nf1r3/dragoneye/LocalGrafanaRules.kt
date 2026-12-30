package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Rule

/** The real activity with a Grafana that answers. */
open class LocalGrafanaRules {
    @get:Rule(order = 0)
    val grafana = LocalGrafana()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    internal val app by lazy { RealScreens(compose) }
}
