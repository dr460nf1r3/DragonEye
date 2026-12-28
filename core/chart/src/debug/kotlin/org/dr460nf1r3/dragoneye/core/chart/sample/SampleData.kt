package org.dr460nf1r3.dragoneye.core.chart.sample

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration
import java.time.Instant
import kotlin.math.PI
import kotlin.math.sin

private const val SAMPLES = 180
private const val WAVES = 3.0
private const val NOISE = 7

internal val SAMPLE_START: Instant = Instant.parse("2026-03-10T09:00:00Z")
internal val SAMPLE_RANGE = TimeRange(start = SAMPLE_START, end = SAMPLE_START + Duration.ofHours(3))
private val STEP: Duration = Duration.ofMinutes(1)

/** A course that looks like a measurement but is the same in each run. */
internal fun wave(
    middle: Double,
    height: Double,
    shift: Int = 0,
): List<Double?> =
    List(SAMPLES) { index ->
        val angle = 2 * PI * WAVES * (index + shift * NOISE) / SAMPLES
        val noise = (index * (NOISE + shift) % NOISE - NOISE / 2) / NOISE.toDouble()
        middle + height * (sin(angle) + noise / 2)
    }

/** The [values] with holes, as after an outage of the target. */
internal fun List<Double?>.withoutSamples(vararg missing: IntRange): List<Double?> =
    mapIndexed { index, value -> value.takeUnless { missing.any { range -> index in range } } }

internal fun sampleSeries(
    name: String,
    values: List<Double?>,
    step: Duration = STEP,
): Frame =
    Frame(
        refId = "A",
        name = null,
        fields = listOf(sampleTimes(values.size, step), sampleField(name, Column.Numbers(values))),
    )

internal fun sampleTimes(
    size: Int,
    step: Duration = STEP,
): Field =
    sampleField("Time", Column.Times(List(size) { (SAMPLE_START + step.multipliedBy(it.toLong())).toEpochMilli() }))

internal fun sampleField(
    name: String,
    column: Column,
): Field = Field(name = name, labels = emptyMap(), displayName = null, column = column)

internal fun sampleData(vararg frames: Frame): PanelData = PanelData(frames.toList(), errors = emptyMap())
