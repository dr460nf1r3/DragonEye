package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.accepts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Each error in the groups must take alerts away and never add one. */
class UserScopeTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val critical = listOf(LabelMatcher(name = "severity", value = "critical"))
    private val alerts =
        listOf("db", "web", "net").flatMap { team ->
            listOf("critical", "info").map { mapOf("team" to team, "severity" to it) }
        }

    @Test
    fun `two groups give the union, and an own list takes away from it`() {
        assertEquals(listOf("db critical", "db info", "web critical", "web info"), alertsOf("db", "web"))
        assertEquals(listOf("db critical", "web critical"), alertsOf("db", "web", own = critical))
    }

    @Test
    fun `a user without a group has only the own list`() {
        assertEquals(alerts.size, alertsOf().size)
        assertEquals(listOf("db critical", "web critical", "net critical"), alertsOf(own = critical))
    }

    @Test
    fun `a group that is not configured gives no alert`() {
        assertEquals(emptyList<String>(), alertsOf("deleted"))
        assertEquals(listOf("db critical", "db info"), alertsOf("deleted", "db"))
    }

    @Test
    fun `reads the groups in the notation of Alertmanager`() {
        val groups = read("""{"db": ["team=\"db\"", "severity!~\"info|debug\""], "admins": []}""")

        assertEquals(listOf("db critical"), alertsOf("db", groups = groups))
        assertEquals(AlertScope.EVERYTHING, groups.scopeOf(userOf("admins")))
        assertTrue(groups.hasAll(listOf("db", "admins")))
        assertEquals(AlertScope(emptyList()), UserScopes.read(file = null).scopeOf(userOf("db")))
    }

    /** The relay does not start with one of these files, and its log then has the error with the stack trace. */
    @Test
    fun `an error in the file names the place, and no group and no matcher`() {
        val many = List(51) { """"team=\"payroll\""""" }
        val notValid = "DRAGONEYE_RELAY_GROUPS_FILE: matcher 2 of group 2 is not valid"
        val expected =
            mapOf(
                """{"web": [], "payroll": ["a=b", "payroll"]}""" to notValid,
                """{"web": [], "payroll": ["a=b", "team=~\"(payroll\""]}""" to notValid,
                """{"payroll": $many}""" to
                    "DRAGONEYE_RELAY_GROUPS_FILE: the matchers of group 1 are too many or too long",
            ) +
                listOf("", "[]", """{"payroll": "team=\"payroll\""}""").associateWith {
                    "DRAGONEYE_RELAY_GROUPS_FILE must have an object with lists of matchers"
                }

        val errors = expected.keys.map { assertThrows(IllegalArgumentException::class.java) { read(it) } }

        assertEquals(expected.values.toList(), errors.map { it.message })
        errors.forEach { assertFalse(it.stackTraceToString(), "payroll" in it.stackTraceToString()) }
    }

    private fun read(text: String) = UserScopes.read(folder.newFile().apply { writeText(text) }.toPath())

    private fun userOf(
        vararg groups: String,
        own: List<LabelMatcher> = emptyList(),
    ) = RelayUser(id = 2, name = "anna", login = RelayUser.Login.TOKEN, limits = UserLimits(groups.toList(), own))

    private fun alertsOf(
        vararg names: String,
        own: List<LabelMatcher> = emptyList(),
        groups: UserScopes = GROUPS,
    ): List<String> {
        val scope = groups.scopeOf(userOf(*names, own = own))
        return alerts.filter(scope::accepts).map { "${it["team"]} ${it["severity"]}" }
    }
}
