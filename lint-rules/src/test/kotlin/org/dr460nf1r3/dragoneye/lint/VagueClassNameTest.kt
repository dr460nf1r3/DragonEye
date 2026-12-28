package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class VagueClassNameTest {
    private val rule = VagueClassName(Config.empty)

    @Test
    fun `finds a name that does not say what the type does`() {
        rule.assertFinds(
            "class DateUtil",
            "object DateUtils",
            "class LoginHelper",
            "interface SessionManager",
            correction = "Name the responsibility",
        )
    }

    @Test
    fun `accepts a name with a responsibility`() {
        rule.assertAccepts("class SessionStore", "class UtilityMeter", "class ManagerProfile")
    }
}
