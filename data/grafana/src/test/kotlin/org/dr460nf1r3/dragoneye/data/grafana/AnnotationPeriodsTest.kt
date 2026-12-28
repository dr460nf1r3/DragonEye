package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.MOST_EVENTS
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration.Companion.minutes

/**
 * Ported from `processEvents` in `packages/grafana-prometheus/src/annotations.test.ts` of the plugin 13.2.5 of Grafana
 * for Prometheus (AGPL-3.0-only). The upstream tests replace the function with a mock, so two of them expect a result
 * that the function does not give. Here each test expects the real one.
 */
class AnnotationPeriodsTest {
    @Test
    fun `should process single frame into annotation events`() {
        val source =
            SOURCE.copy(
                titleFormat = "{{instance}}",
                textFormat = "value: {{value}}",
                tagLabels = listOf("instance"),
            )
        val frame = frameOf(1_000L to 1.0, 2_000L to 1.0, labels = mapOf("instance" to "server1", "value" to "100"))

        val expected =
            ChartEvent.Annotation(
                start = Instant.ofEpochMilli(1_000),
                end = Instant.ofEpochMilli(2_000),
                text = "value: 100",
                tags = listOf("server1"),
                color = "red",
                title = "server1",
            )
        assertEquals(listOf(expected), eventsOf(source, frame))
    }

    @Test
    fun `should handle multiple frames`() {
        val source = SOURCE.copy(tagLabels = listOf("app"))
        val first = frameOf(1_000L to 1.0, 2_000L to 1.0, labels = mapOf("app" to "app1"))
        val second = frameOf(3_000L to 1.0, 4_000L to 1.0, labels = mapOf("app" to "app2"))

        val events = eventsOf(source, first, second)

        assertEquals(listOf(1_000L to 2_000L, 3_000L to 4_000L), events.map { it.period() })
        assertEquals(listOf(listOf("app1"), listOf("app2")), events.map { it.tags })
    }

    @Test
    fun `should group events within step intervals`() {
        val events = eventsOf(SOURCE, frameOf(1_000L to 1.0, 2_000L to 1.0, 60_000L to 1.0, 120_000L to 1.0))

        assertEquals(listOf(1_000L to 120_000L), events.map { it.period() })
    }

    @Test
    fun `should handle useValueForTime option`() {
        val events = eventsOf(SOURCE.copy(isValueTime = true), frameOf(1_000L to 3_000.0, 2_000L to 4_000.0))

        assertEquals(listOf(3_000L to 4_000L), events.map { it.period() })
    }

    @Test
    fun `should filter by zero values`() {
        val frame = frameOf(1_000L to 1.0, 2_000L to 0.0, 3_000L to 1.0, 4_000L to 0.0)

        assertEquals(listOf(1_000L to 3_000L), eventsOf(SOURCE, frame).map { it.period() })
    }

    @Test
    fun `should handle empty frames with no fields`() {
        assertEquals(emptyList<Any>(), eventsOf(SOURCE, Frame(refId = "Anno", name = null, fields = emptyList())))
    }

    @Test
    fun `should handle inactive regions with gaps`() {
        val samples = listOf(2 to 1.0, 3 to 1.0, 5 to 1.0, 6 to 1.0, 7 to 1.0, 8 to 0.0, 9 to 1.0)
        val frame = frameOf(*samples.map { (minute, value) -> minute * 60_000L to value }.toTypedArray())

        assertEquals(
            listOf(120_000L to 180_000L, 300_000L to 420_000L, 540_000L to null),
            eventsOf(SOURCE, frame).map { it.period() },
        )
    }

    /** Upstream has no limit. */
    @Test
    fun `gives only the newest periods of all series`() {
        val old = frameOf(*Array(60_000) { it * 60_000L to 1.0 - it % 2 })
        val new = frameOf(*Array(10) { (100_000 + it) * 60_000L to 1.0 - it % 2 })

        val starts = eventsOf(SOURCE, new, old).map { it.start.toEpochMilli() / 60_000 }

        val expected = List(5) { 100_000L + it * 2 } + List(MOST_EVENTS - 5) { 59_998L - it * 2 }
        assertEquals(expected.toSet(), starts.toSet())
        assertEquals(MOST_EVENTS, starts.size)
    }

    private fun eventsOf(
        source: Source.Prometheus,
        vararg frames: Frame,
    ): List<ChartEvent.Annotation> {
        val query =
            AnnotationQuery(
                name = "test",
                color = "red",
                isOn = true,
                isHidden = false,
                isBuiltIn = false,
                source = source,
            )
        return annotationsOf(frames = frames.toList(), query = query, source = source, step = 1.minutes)
    }

    private fun frameOf(
        vararg samples: Pair<Long, Double>,
        labels: Map<String, String> = emptyMap(),
    ) = Frame(
        refId = "Anno",
        name = null,
        fields =
            listOf(
                Field(
                    name = "Time",
                    labels = emptyMap(),
                    displayName = null,
                    column = Column.Times(samples.map { it.first }),
                ),
                Field(
                    name = "Value",
                    labels = labels,
                    displayName = null,
                    column = Column.Numbers(samples.map { it.second }),
                ),
            ),
    )

    private fun ChartEvent.period() = start.toEpochMilli() to end?.toEpochMilli()

    private companion object {
        val SOURCE = Source.Prometheus(sourceUid = "prometheus", expression = "up")
    }
}
