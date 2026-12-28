package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptHeader
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

val KEPT_TEXT = KeptKind(name = "text", version = 1, serializer = serializer<String>())
val KEPT_AT: Instant = Instant.parse("2026-12-28T12:00:00Z")

fun keptText(
    text: String,
    id: String = "a",
    kind: KeptKind<String> = KEPT_TEXT,
    readAt: Instant = KEPT_AT,
) = KeptEntry(kind = kind, id = id, value = Dated(text, readAt), title = titleOf(id))

private const val USER = "dragon"
private const val FIRST = "one"
private const val SECOND = "two"
private const val THIRD = "three"

private fun titleOf(id: String) = "Title of $id"

private fun headerOf(id: String) =
    KeptHeader(kind = KEPT_TEXT.name, version = 1, id = id, readAt = KEPT_AT, title = titleOf(id))

abstract class KeptStoreContract {
    /** The login name of each profile. */
    protected var user: String? = USER

    /** The address that the profile of each test has now. */
    protected var grafanaUrl: String = SAMPLE_PROFILE.grafanaUrl

    private val work = SAMPLE_PROFILE.copy(id = ProfileId("work"))

    /** The same store for a test, or the one after a start of the app. */
    protected abstract fun store(): KeptStore

    @Test
    fun `gives the last value of each entry with its time`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText("old", readAt = KEPT_AT.minusSeconds(60)))
            store().write(SAMPLE_PROFILE, keptText("new"))
            store().write(SAMPLE_PROFILE, keptText(SECOND, id = "../../b"))

            assertEquals(Dated("new", KEPT_AT), read())
            assertEquals(SECOND, read(id = "../../b"))
            assertNull(read(id = "unknown"))
            assertNull(read(work))
        }

    @Test
    fun `lists the headers of one kind`() =
        runTest {
            val numbers = KeptKind(name = "number", version = 1, serializer = serializer<Int>())
            store().write(SAMPLE_PROFILE, keptText(FIRST))
            store().write(SAMPLE_PROFILE, keptText(SECOND, id = "b"))
            store().write(SAMPLE_PROFILE, KeptEntry(numbers, "a", Dated(3, KEPT_AT)))
            store().write(work, keptText(THIRD, id = "c"))

            assertEquals(
                listOf("a", "b").map(::headerOf),
                store().headers(SAMPLE_PROFILE, KEPT_TEXT).sortedBy { it.id },
            )
            assertEquals(Dated(3, KEPT_AT), store().read(SAMPLE_PROFILE, numbers, "a"))
        }

    @Test
    fun `deletes one entry, or all of a profile`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText(FIRST))
            store().write(SAMPLE_PROFILE, keptText(SECOND, id = "b"))
            store().write(work, keptText(THIRD))

            store().delete(SAMPLE_PROFILE, KEPT_TEXT, "a")
            store().delete(SAMPLE_PROFILE, KEPT_TEXT, "never saved")
            assertNull(read())
            assertEquals(SECOND, read(id = "b"))

            store().deleteAll(SAMPLE_PROFILE.id)
            assertNull(read(id = "b"))
            assertEquals(Dated(THIRD, KEPT_AT), read(work))
        }

    @Test
    fun `tells its size, and deletes the entries of all profiles`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText(FIRST))
            val one = store().size()
            store().write(work, keptText(THIRD))

            assertTrue("$one bytes", one > 0 && store().size() > one)

            store().deleteAll()
            assertEquals(0L, store().size())
            assertNull(read(work))
        }

    @Test
    fun `an entry of another version counts as missing`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText(FIRST))
            val next = KeptKind(name = KEPT_TEXT.name, version = 2, serializer = serializer<String>())

            assertEquals(emptyList<KeptHeader>(), store().headers(SAMPLE_PROFILE, next))
            assertNull(store().read(SAMPLE_PROFILE, next, "a"))
        }

    @Test
    fun `an ended session hides the entries until the same user is back`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText(FIRST))
            user = null
            store().write(SAMPLE_PROFILE, keptText("late"))
            assertNull(read())
            assertEquals(emptyList<KeptHeader>(), store().headers(SAMPLE_PROFILE, KEPT_TEXT))

            user = USER
            assertEquals(Dated(FIRST, KEPT_AT), read())
        }

    @Test
    fun `another user deletes the entries of the one before`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText(FIRST))
            user = "other"
            assertNull(read())

            user = USER
            assertNull(read())
        }

    /** With OIDC the session stays after a change of the address, so an answer of the old Grafana can still come. */
    @Test
    fun `an answer of the Grafana before is not written`() =
        runTest {
            grafanaUrl = "https://other.example.org"
            store().write(SAMPLE_PROFILE, keptText("late"))
            assertNull(read())
            assertNull(read(SAMPLE_PROFILE.copy(grafanaUrl = grafanaUrl)))

            store().write(SAMPLE_PROFILE.copy(grafanaUrl = grafanaUrl), keptText("current"))
            assertEquals(Dated("current", KEPT_AT), read(SAMPLE_PROFILE.copy(grafanaUrl = grafanaUrl)))
        }

    private suspend fun read(profile: Profile = SAMPLE_PROFILE) = store().read(profile, KEPT_TEXT, "a")

    private suspend fun read(id: String) = store().read(SAMPLE_PROFILE, KEPT_TEXT, id)?.value
}
