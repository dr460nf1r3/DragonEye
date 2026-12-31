package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.ui.unit.DpSize
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.core.surface.StoredChart
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.surface.choose
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.HOME_CHART
import org.dr460nf1r3.dragoneye.surface.HOME_CPU
import org.dr460nf1r3.dragoneye.surface.readBefore

internal fun alertPicture(
    name: String,
    reading: Reading<AlertCounts>,
    size: DpSize = CARD,
) {
    addWidget(AlertWidgetReceiver::class)
    store { it.choose(WIDGET, WidgetChoice.Alerts(HOME.id)).copy(alerts = mapOf(HOME.id to reading)) }
    AlertWidget().show(size).capture(name)
}

internal fun statPicture(
    name: String,
    reading: Reading<StatValues>,
    size: DpSize = CARD,
) {
    addWidget(StatWidgetReceiver::class)
    store { it.choose(WIDGET, HOME_CPU).copy(stats = mapOf(WIDGET to reading)) }
    StatWidget().show(size).capture(name)
}

/** The longest line of the age: a date and the longest reason. */
internal fun <T> unreachable(value: T): Reading<T> = readBefore(value, LONG_AGO).copy(problem = ReadProblem.UNREACHABLE)

internal fun chartWidget(
    reading: Reading<StoredChart>,
    sizes: List<DpSize>,
): ChartWidget {
    addWidget(ChartWidgetReceiver::class, sizes = sizes)
    store { it.choose(WIDGET, HOME_CHART).copy(charts = mapOf(WIDGET to reading)) }
    return ChartWidget()
}
