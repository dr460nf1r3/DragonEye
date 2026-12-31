package org.dr460nf1r3.dragoneye.surface.widget

import org.dr460nf1r3.dragoneye.core.chart.ShownValue
import org.dr460nf1r3.dragoneye.core.chart.picture
import org.dr460nf1r3.dragoneye.core.chart.shownValues
import org.dr460nf1r3.dragoneye.core.dashboard.PanelReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.surface.PanelSource
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.core.surface.StoredChart
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import javax.inject.Inject

// About two megabytes. The file of the surfaces has the charts of all widgets, and each change writes the whole file.
private const val MOST_CELLS = 100_000

/** Reads the panel and formats its values as the dashboard does. */
internal class WidgetPanelSource
    @Inject
    constructor(
        private val panels: PanelReader,
    ) : PanelSource {
        override suspend fun stat(
            profile: Profile,
            choice: WidgetChoice.Stat,
        ): Outcome<StatValues?> =
            read(profile, choice) { reading ->
                reading.shownValues().then { shown ->
                    val values = shown.take(StatValues.MAX_VALUES).map { it.toStored() }
                    Outcome.Success(StatValues(title = reading.panel.title, values = values))
                }
            }

        override suspend fun chart(
            profile: Profile,
            choice: WidgetChoice.Chart,
        ): Outcome<StoredChart?> =
            read(profile, choice) { reading ->
                if (reading.data.frames.sumOf { frame -> frame.fields.sumOf { it.column.size } } > MOST_CELLS) {
                    Outcome.Failure(StackError.AnswerTooLarge)
                } else {
                    reading.picture().then { Outcome.Success(reading.toStored()) }
                }
            }

        private suspend fun <T> read(
            profile: Profile,
            choice: WidgetChoice.OfPanel,
            stored: (PanelReading) -> Outcome<T>,
        ): Outcome<T?> {
            val answer =
                panels.read(
                    profile = profile,
                    uid = choice.dashboard,
                    panel = choice.panel,
                    selection = choice.selection,
                )
            return answer.then { reading -> if (reading == null) Outcome.Success(null) else stored(reading) }
        }
    }

internal fun ShownValue.toStored() =
    StatValue(name = name, text = text, meaning = severity?.let { StatValue.Meaning.valueOf(it.name) })
