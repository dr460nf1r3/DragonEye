package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserCheckTest {
    @get:Rule
    val folder = TemporaryFolder()

    /** Nobody would see otherwise why a phone gets no alert. */
    @Test
    fun `names the users who get no alert because of the configuration`() =
        devices(folder.root.toPath()) { devices ->
            val logger = FakeLogger()
            asOperator(folder.root.toPath()) {
                newUser("anna", UserLimits(groups = listOf("db", "deleted")))
                newUser("ben", UserLimits(groups = listOf("db")))
                devices.save(PHONE, SUBSCRIPTION, NOW)

                checkUsers(users = this, scopes = GROUPS, logins = EACH_LOGIN, logger = logger)
                val group = "The user 2 has a group that DRAGONEYE_RELAY_GROUPS_FILE does not have"
                assertEquals(listOf(group), logger.lines)

                checkUsers(users = this, scopes = GROUPS, logins = setOf(RelayUser.Login.TOKEN), logger = logger)
                val lost = "1 devices of the shared token get no messages, because the relay has no access token"
                assertEquals(listOf(group, lost, group), logger.lines)
            }
        }
}
