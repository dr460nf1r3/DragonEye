package org.dr460nf1r3.dragoneye.surface.widget

import org.dr460nf1r3.dragoneye.core.chart.ShownValue
import org.dr460nf1r3.dragoneye.core.chart.shownValues
import org.dr460nf1r3.dragoneye.core.dashboard.PanelReader
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.surface.StatSource
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import javax.inject.Inject

/** Reads the panel and formats its values as the dashboard does. */
internal class PanelStatSource
    @Inject
    constructor(
        private val panels: PanelReader,
    ) : StatSource {
        override suspend fun read(
            profile: Profile,
            choice: WidgetChoice.Stat,
        ): Outcome<StatValues?> {
            val answer =
                panels.read(
                    profile = profile,
                    uid = choice.dashboard,
                    panel = choice.panel,
                    selection = choice.selection,
                )
            return answer.then { reading ->
                if (reading == null) {
                    Outcome.Success(null)
                } else {
                    reading.shownValues().then { shown ->
                        val values = shown.take(StatValues.MAX_VALUES).map { it.toStored() }
                        Outcome.Success(StatValues(title = reading.panel.title, values = values))
                    }
                }
            }
        }
    }

internal fun ShownValue.toStored() =
    StatValue(name = name, text = text, meaning = severity?.let { StatValue.Meaning.valueOf(it.name) })
