package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import java.time.Duration
import java.time.Instant

/** What a watch says that has no active alert, and what it says about an open alert that ended. */
const val ALL_CLEAR = "No active alerts"
const val ALERT_OVER = "Alert is over"

private const val NOT_READ = "Alerts not fetched"
private const val SUPPRESSED = "Alert is suppressed"
private const val INCOMPLETE = "Not all alerts"
private const val OLD = "Old data"
private const val OTHER_PROFILE = "Another profile"
private const val HIDDEN = "Names are hidden"
private const val PART = 73

/** One state of the data of the watch. Each surface of the watch must say the same about it. */
data class WatchCase(
    val name: String,
    val data: PhoneData,
    /** What each surface says in English. Null if it has counts, which say it. */
    val says: String?,
    /** What the screen of [SAMPLE_WATCH_ALERT] says. Null if the watch has the alert. */
    val saysOfAlert: String? = says,
    val age: Duration = Duration.ofMinutes(1),
) {
    val now: Instant get() = SAMPLE_READ_AT + age

    override fun toString(): String = name
}

private val OTHER_ALERT = SAMPLE_WATCH_ALERT.copy(fingerprint = Fingerprint("00000000000000b1"), name = "Slow")
private val OTHER = SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("work"), name = "Work", isActive = false)
private val FAILED_READ = PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS), isReadable = false)

private fun contentOf(
    alerts: List<WatchAlert>?,
    counts: Map<AlertSeverity, Int> = mapOf(AlertSeverity.CRITICAL to 1),
    total: Int = alerts.orEmpty().size,
) = WatchContent(counts, alerts?.let { WatchContent.Details(it, total) })

private val NONE = contentOf(emptyList(), counts = emptyMap())

// Another alert is active, and it suppresses the open one.
private val INHIBITED =
    WatchContent(
        counts = mapOf(AlertSeverity.CRITICAL to 1),
        details =
            WatchContent
                .Details(listOf(OTHER_ALERT), total = 1, suppressed = listOf(SAMPLE_WATCH_ALERT.fingerprint)),
        suppressed = 1,
    )

private fun dataOf(
    content: WatchContent?,
    problem: ReadProblem? = null,
    isAppLocked: Boolean? = false,
) = PhoneData.Alerts(
    listOf(
        SAMPLE_WATCH_ALERTS.copy(
            reading = Reading(content?.let { Dated(it, SAMPLE_READ_AT) }, problem),
            isAppLocked = isAppLocked,
        ),
    ),
)

private val WITHOUT_CONTENT =
    listOf(
        WatchCase("nothing from the phone", PhoneData.Missing, says = "Nothing from the phone"),
        WatchCase("newer app on the phone", PhoneData.UpdateWatch, says = "Update the watch"),
        WatchCase("older app on the phone", PhoneData.UpdatePhone, says = "Update the phone"),
        WatchCase("read of the watch failed", PhoneData.Unreadable, says = "Watch error"),
        WatchCase(
            name = "read of the watch failed after an item without content",
            data = dataOf(content = null).copy(isReadable = false),
            says = "Watch error",
        ),
        WatchCase("no active profile", PhoneData.Alerts(listOf(OTHER)), says = NOT_READ),
        WatchCase("only a broken item", PhoneData.Alerts(emptyList(), isComplete = false), says = NOT_READ),
        WatchCase("never read, for example after a change of the address", dataOf(content = null), says = NOT_READ),
        WatchCase("signed out", dataOf(content = null, problem = ReadProblem.SIGNED_OUT), says = "Signed out"),
        WatchCase(
            name = "server never reached",
            data = dataOf(content = null, problem = ReadProblem.UNREACHABLE),
            says = "Server not reachable",
        ),
        WatchCase("server error", dataOf(content = null, problem = ReadProblem.FAILED), says = "Server error"),
    )

private val OLD_CONTENT =
    listOf(
        WatchCase("read failed after an alert", FAILED_READ, says = null),
        WatchCase(
            name = "read failed after no alert",
            data = dataOf(NONE).copy(isReadable = false),
            says = OLD,
        ),
        WatchCase(name = "no alert, but old", data = dataOf(NONE), says = OLD, age = Duration.ofMinutes(31)),
        WatchCase("no alert, but unreachable since", dataOf(NONE, ReadProblem.UNREACHABLE), says = OLD),
        WatchCase(
            name = "suppressed, but old",
            data = dataOf(INHIBITED, ReadProblem.UNREACHABLE),
            says = null,
            saysOfAlert = OLD,
        ),
        WatchCase(
            name = "another alert, but old",
            data = dataOf(contentOf(listOf(OTHER_ALERT))),
            says = null,
            saysOfAlert = OLD,
            age = Duration.ofMinutes(31),
        ),
    )

private val CURRENT_CONTENT =
    listOf(
        WatchCase("the alert", PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS)), says = null),
        WatchCase(name = "no alert", data = dataOf(NONE), says = ALL_CLEAR, saysOfAlert = ALERT_OVER),
        WatchCase(
            name = "another alert",
            data = dataOf(contentOf(listOf(OTHER_ALERT))),
            says = null,
            saysOfAlert = ALERT_OVER,
        ),
        WatchCase(
            name = "another alert suppresses the alert",
            data = dataOf(INHIBITED),
            says = null,
            saysOfAlert = SUPPRESSED,
        ),
        WatchCase(
            name = "a time interval suppresses the only alert",
            data =
                dataOf(
                    INHIBITED.copy(counts = emptyMap(), details = INHIBITED.details?.copy(emptyList(), total = 0)),
                ),
            says = ALL_CLEAR,
            saysOfAlert = SUPPRESSED,
        ),
        WatchCase(
            name = "more suppressed alerts than the item has",
            data = dataOf(INHIBITED.copy(details = INHIBITED.details?.copy(suppressed = emptyList()))),
            says = null,
            saysOfAlert = INCOMPLETE,
        ),
        WatchCase(
            name = "another alert, and it is silenced",
            data = dataOf(contentOf(listOf(OTHER_ALERT.copy(isSilenced = true)), counts = emptyMap())),
            says = ALL_CLEAR,
            saysOfAlert = ALERT_OVER,
        ),
        WatchCase(
            name = "a part of the alerts",
            data = dataOf(contentOf(listOf(OTHER_ALERT), total = PART)),
            says = null,
            saysOfAlert = INCOMPLETE,
        ),
        WatchCase(
            name = "a part of the alerts, all of them silenced",
            data = dataOf(contentOf(listOf(OTHER_ALERT.copy(isSilenced = true)), counts = emptyMap(), total = PART)),
            says = INCOMPLETE,
        ),
        WatchCase(
            name = "app lock",
            data = dataOf(contentOf(alerts = null), isAppLocked = true),
            says = null,
            saysOfAlert = HIDDEN,
        ),
        WatchCase(
            name = "app lock without an active alert",
            data = dataOf(contentOf(alerts = null, counts = emptyMap()), isAppLocked = true),
            says = ALL_CLEAR,
            saysOfAlert = HIDDEN,
        ),
        WatchCase(
            name = "names that the phone did not send",
            data = dataOf(contentOf(alerts = null)),
            says = null,
            saysOfAlert = "Names are missing",
        ),
        WatchCase(
            name = "another profile without an alert",
            data =
                PhoneData.Alerts(
                    listOf(
                        OTHER.copy(isActive = true, reading = Reading(Dated(NONE, SAMPLE_READ_AT))),
                        dataOf(NONE).profiles.single().copy(isActive = false),
                    ),
                ),
            says = ALL_CLEAR,
            saysOfAlert = OTHER_PROFILE,
        ),
        WatchCase(
            name = "another profile after a delete",
            data = PhoneData.Alerts(listOf(OTHER.copy(isActive = true))),
            says = null,
            saysOfAlert = OTHER_PROFILE,
        ),
    )

val WATCH_CASES: List<WatchCase> = WITHOUT_CONTENT + OLD_CONTENT + CURRENT_CONTENT
