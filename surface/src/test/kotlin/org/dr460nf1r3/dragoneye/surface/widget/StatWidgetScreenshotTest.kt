package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.ui.unit.DpSize
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.StatValue.Meaning
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.readBefore
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

internal val SINGLE = StatValues("CPU load", listOf(StatValue(name = null, text = "42%", meaning = Meaning.OK)))
internal val SEVERAL =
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

internal val GERMAN_VALUES = SEVERAL.copy(title = "Arbeitsspeicher aller Datenbankserver im Cluster")

/** The first value is a longer one, and two names have the same start. */
internal val REVERSED_VALUES =
    SEVERAL.copy(
        values =
            listOf(
                StatValue(name = "database-primary", text = "14.8 GiB", meaning = Meaning.CRITICAL),
                StatValue(name = "database-replica", text = "13.2 GiB", meaning = Meaning.CRITICAL),
                StatValue(name = "web", text = "3.2 GiB", meaning = Meaning.OK),
            ),
    )

/** A value with a unit, which needs much more width than a percentage. */
internal val LONG_VALUE = SINGLE.copy(values = listOf(StatValue(name = null, text = "14.8 GiB", meaning = Meaning.OK)))

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = SurfaceApplication::class, qualifiers = PHONE)
class StatWidgetScreenshotTest {
    @Test
    fun card() = picture("Stat_card", SINGLE)

    @Test
    fun row() = picture("Stat_row", SINGLE, size = ROW)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun large() = picture("Stat_large", SEVERAL, size = LARGE)

    @Test
    fun several() = picture("Stat_several", SEVERAL)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = picture("Stat_dark", SEVERAL, size = LARGE)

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
    fun germanRow() = picture(name = "Stat_german_row", values = GERMAN_VALUES, age = LONG_AGO, size = ROW)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun germanLockedRow() {
        application.graph.lock.enabled.value = true
        picture("Stat_german_lockedRow", GERMAN_VALUES, size = ROW)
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
            size = LARGE,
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

    @Test
    fun logLines() = refused("Stat_logLines")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun logLinesInGerman() = refused("Stat_logLines_german")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun logLinesInGermanRow() = refused("Stat_logLines_german_row", ROW)

    @Test
    fun unsupported() = refused("Stat_unsupported", problem = ReadProblem.UNSUPPORTED)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun unsupportedInGermanRow() = refused("Stat_unsupported_german_row", ROW, ReadProblem.UNSUPPORTED)

    private fun refused(
        name: String,
        size: DpSize = CARD,
        problem: ReadProblem = ReadProblem.CONFIDENTIAL,
    ) {
        statPicture(name, Reading(problem = problem), size)
    }

    private fun picture(
        name: String,
        values: StatValues,
        age: Duration = Duration.ZERO,
        size: DpSize = CARD,
        problem: ReadProblem? = null,
    ) {
        statPicture(name, readBefore(values, age).copy(problem = problem), size)
    }
}
