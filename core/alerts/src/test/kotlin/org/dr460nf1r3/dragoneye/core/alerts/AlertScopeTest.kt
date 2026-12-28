package org.dr460nf1r3.dragoneye.core.alerts

import com.sun.management.ThreadMXBean
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.management.ManagementFactory
import kotlin.random.Random

/** The result of a scope must always be a part of what the operator permits. */
class AlertScopeTest {
    private val db = mapOf("team" to "db")
    private val web = mapOf("team" to "web")
    private val onlyDb = AlertScope(listOf(listOf("team" equalTo "db")))

    @Test
    fun `a device matcher never adds an alert`() {
        val random = Random(seed = 7)
        var taken = 0
        repeat(times = 20_000) {
            val scope = AlertScope(List(random.nextInt(until = 4)) { random.matchers() })
            val own = random.matchers()
            val labels = random.labels()

            val isAccepted = scope.limitedTo(own).accepts(labels)

            assertEquals("$scope $own $labels", scope.accepts(labels) && own.matchAll(labels), isAccepted)
            if (isAccepted != scope.accepts(labels)) taken++
        }
        assertTrue("The matchers of the device must have an effect: $taken", taken > 1_000)
    }

    /** The union of `team="db"` and `team!="db"` would be each alert. */
    @Test
    fun `a negative device matcher does not widen the scope`() {
        listOf(Operation.NOT_EQUALS, Operation.NOT_MATCHES).forEach { operation ->
            val scope = onlyDb.limitedTo(listOf(LabelMatcher(name = "team", value = "db", operation = operation)))

            listOf(db, web, emptyMap()).forEach { assertFalse("$operation $it", scope.accepts(it)) }
        }
        val notInfo = LabelMatcher(name = "severity", value = "info", operation = Operation.NOT_EQUALS)
        assertTrue(onlyDb.limitedTo(listOf(notInfo)).accepts(db))
        assertFalse(onlyDb.limitedTo(listOf(notInfo)).accepts(web))
    }

    @Test
    fun `an invalid matcher matches nothing`() {
        listOf(Operation.MATCHES, Operation.NOT_MATCHES).forEach { operation ->
            val broken = listOf(LabelMatcher(name = "team", value = "(", operation = operation))

            assertFalse(AlertScope(listOf(broken)).accepts(db))
            assertFalse(AlertScope.EVERYTHING.limitedTo(broken).accepts(db))
        }
    }

    @Test
    fun `no alternative matches no alert, and an empty alternative matches each alert`() {
        val nothing = AlertScope(emptyList())
        assertFalse(nothing.accepts(db))
        assertFalse(nothing.limitedTo(emptyList()).accepts(db))
        assertTrue(nothing.isLimited)

        val severalWithEmpty = AlertScope(onlyDb.alternatives + listOf(emptyList()))
        listOf(AlertScope.EVERYTHING, severalWithEmpty).forEach { scope ->
            listOf(db, web, emptyMap()).forEach { assertTrue("$scope $it", scope.accepts(it)) }
            assertFalse("$scope", scope.isLimited)
        }
    }

    /** The app and the relay have separate releases. */
    @Test
    fun `the relay sends an account in this form`() {
        val scope = """{"alternatives":[[{"name":"team","value":"db"}]]}"""
        val text = """{"name":"anna","devices":1,"maxDevices":10,"scope":$scope}"""
        val account = RelayAccount(name = "anna", devices = 1, maxDevices = 10, scope = onlyDb)

        assertEquals(text, Json.encodeToString(account))
        assertEquals(account, Json.decodeFromString<RelayAccount>(text))
        assertEquals(text.dropLast(1) + ""","isShared":true}""", Json.encodeToString(account.copy(isShared = true)))
    }

    @Test
    fun `a list has 50 short and valid matchers at most`() {
        val matcher = "team" equalTo "db"

        assertTrue(emptyList<LabelMatcher>().isPermitted())
        assertTrue(List(50) { matcher }.isPermitted())
        assertTrue(listOf(matcher.copy(value = "a".repeat(1_000))).isPermitted())
        listOf(
            List(51) { matcher },
            listOf(matcher.copy(value = "a".repeat(1_001))),
            listOf(matcher.copy(name = "a".repeat(1_001))),
            listOf(matcher, "team" like "("),
            listOf("" equalTo "db"),
        ).forEach { assertFalse("${it.size} ${it.last().value.length}", it.isPermitted()) }
    }

    /** 994 characters can need 9 MB, and the relay has 128 MB for all users. */
    @Test
    fun `a list has no regular expressions that need much memory`() {
        val large = "team" like "x{1000}".repeat(142)
        val medium = "team" like "x{1000}"

        listOf(listOf(large), List(50) { large }, List(6) { medium }).forEach { list ->
            assertFalse(list.hasSmallPatterns())
            assertFalse(list.isPermitted())
        }
        assertTrue(List(4) { medium }.isPermitted())
        assertTrue("Only a regular expression has a pattern", listOf("team" equalTo large.value).isPermitted())
    }

    /** The library refuses this one after it used 969 MB. It fits into the body of one query. */
    @Test
    fun `does not compile a long regular expression to measure it`() {
        val threads = ManagementFactory.getThreadMXBean() as ThreadMXBean
        val long = listOf("team" like "[a-z0-9_x]{1000}".repeat(3_000))
        val before = threads.currentThreadAllocatedBytes

        assertFalse(long.hasSmallPatterns())

        val used = threads.currentThreadAllocatedBytes - before
        assertTrue("$used bytes", used < 1_000_000)
    }

    private fun Random.matchers(): List<LabelMatcher> =
        List(nextInt(until = 3)) {
            LabelMatcher(name = NAMES.random(this), value = PATTERNS.random(this), Operation.entries.random(this))
        }

    private fun Random.labels() = NAMES.filter { nextBoolean() }.associateWith { VALUES.random(this) }

    private companion object {
        val NAMES = listOf("team", "severity", "job")
        val VALUES = listOf("db", "web", "")
        val PATTERNS = VALUES + listOf("d.*", "db|web", ".+", "(")
    }
}
