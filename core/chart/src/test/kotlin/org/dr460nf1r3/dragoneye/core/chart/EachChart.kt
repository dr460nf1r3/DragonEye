package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_REDUCE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_TIMELINE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleBarGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import java.lang.reflect.Modifier.isAbstract

/** One content for each type of a panel that `core:chart` draws from a result. */
internal val EACH_CHART: List<PanelContent> =
    listOf(
        PanelContent.TimeSeries(SAMPLE_LEGEND),
        SAMPLE_TIMELINE,
        sampleStat(),
        sampleGauge(),
        sampleBarGauge(DisplayMode.BASIC),
        PanelContent.Table(hasHeader = true, sort = emptyList()),
        PanelContent.Logs(),
        LogsTableContent(),
        PieChartContent(reduce = SAMPLE_REDUCE),
        BarChartContent(SAMPLE_LEGEND),
        HeatmapContent(calculation = HeatmapContent.Calculation()),
        HistogramContent(SAMPLE_LEGEND),
        StatusHistoryContent(SAMPLE_LEGEND),
        TrendContent(SAMPLE_LEGEND),
        XyChartContent(SAMPLE_LEGEND),
        CandlestickContent(SAMPLE_LEGEND),
    )

// `core:diagram` draws the diagrams and has a test of its own for them. The module of the dashboards draws the
// lists, and their rows do not come from the columns of a result.
private val OTHERS =
    listOf(PanelContent.Unsupported::class.java, PanelContent.Text::class.java, PanelContent.Diagram::class.java) +
        listOf(AlertListContent::class.java, AnnotationListContent::class.java) +
        listOf(DashboardListContent::class.java, NewsContent::class.java)

/** The parameters of a test for each type. A type that is missing here stops the test. */
internal fun eachChartType(): List<Array<Any>> {
    val missing = typesWithDrawing(PanelContent::class.java) - EACH_CHART.map { it.javaClass }.toSet()
    check(missing.isEmpty()) { "Add $missing to EACH_CHART." }
    return EACH_CHART.map { arrayOf(it.javaClass.simpleName) }
}

internal fun chartOfType(type: String): PanelContent = EACH_CHART.first { it.javaClass.simpleName == type }

private fun typesWithDrawing(type: Class<*>): Set<Class<*>> =
    when {
        OTHERS.any { it.isAssignableFrom(type) } -> {
            emptySet()
        }

        isAbstract(type.modifiers) -> {
            type.permittedSubclasses
                .orEmpty()
                .flatMap { typesWithDrawing(it) }
                .toSet()
        }

        else -> {
            setOf(type)
        }
    }
