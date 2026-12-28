package org.dr460nf1r3.dragoneye.surface.widget

import org.dr460nf1r3.dragoneye.core.surface.ReadProblem
import org.dr460nf1r3.dragoneye.core.surface.Reading
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.StatValue.Meaning
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.core.surface.choose
import org.dr460nf1r3.dragoneye.surface.HOME_CPU
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.readBefore
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

private val SINGLE = StatValues("CPU load", listOf(StatValue(name = null, text = "42%", meaning = Meaning.OK)))
private val SEVERAL =
    StatValues(
        title = "Memory of each node in the cluster",
        values =
            listOf(
                StatValue(name = "web", text = "3.2 GiB", meaning = Meaning.OK),
                StatValue(name = "database-primary", text = "14.8 GiB", meaning = Meaning.CRITICAL),
                StatValue(name = "cache", text = "7.1 GiB", meaning = Meaning.WARNING),
                StatValue(name = "backup", text = "512 MiB", meaning = null),
            ),
    )

private val GERMAN_VALUES = SEVERAL.copy(title = "Arbeitsspeicher aller Datenbankserver im Cluster")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = SurfaceApplication::class, qualifiers = PHONE)
class StatWidgetScreenshotTest {
    @Before
    fun add() {
        addWidget(StatWidgetReceiver::class)
        store { it.choose(WIDGET, HOME_CPU) }
    }

    @Test
    fun card() = picture("Stat_card", SINGLE)

    @Test
    fun row() = picture("Stat_row", SINGLE, place = ROW)

    @Test
    fun large() = picture("Stat_large", SEVERAL, place = LARGE)

    @Test
    fun several() = picture("Stat_several", SEVERAL)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = picture("Stat_dark", SEVERAL, place = LARGE)

    @Test
    fun stale() = picture("Stat_stale", SINGLE, age = Duration.ofHours(1))

    @Test
    fun empty() = picture("Stat_empty", SINGLE.copy(values = emptyList()))

    @Test
    fun locked() {
        application.graph.lock.enabled.value = true
        picture("Stat_locked", SINGLE)
    }

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun germanRow() = picture(name = "Stat_german_row", values = GERMAN_VALUES, age = LONG_AGO, place = ROW)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun germanLockedRow() {
        application.graph.lock.enabled.value = true
        picture("Stat_german_lockedRow", GERMAN_VALUES, place = ROW)
    }

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() =
        picture(
            name = "Stat_german",
            values = GERMAN_VALUES.copy(values = emptyList()),
            age = LONG_AGO,
            problem = ReadProblem.SIGNED_OUT,
        )

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun germanLarge() =
        picture(
            name = "Stat_german_large",
            values = GERMAN_VALUES,
            age = LONG_AGO,
            place = LARGE,
            problem = ReadProblem.UNREACHABLE,
        )

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun germanSingle() =
        picture(
            name = "Stat_german_single",
            values = SINGLE.copy(title = GERMAN_VALUES.title),
            age = LONG_AGO,
            problem = ReadProblem.UNREACHABLE,
        )

    fun logLines() {
        refused("Stat_logLines")
    }

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun logLinesInGerman() = refused("Stat_logLines_german")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun logLinesInGermanRow() = refused("Stat_logLines_german_row", ROW)

    private fun refused(
        name: String,
        place: Place = CARD,
    ) {
        store { it.copy(stats = mapOf(WIDGET to Reading(problem = ReadProblem.LOG_LINES))) }
        StatWidget().show(place).capture(name)
    }

    private fun picture(
        name: String,
        values: StatValues,
        age: Duration = Duration.ZERO,
        place: Place = CARD,
        problem: ReadProblem? = null,
    ) {
        store { it.copy(stats = mapOf(WIDGET to readBefore(values, age).copy(problem = problem))) }
        StatWidget().show(place).capture(name)
    }
}
