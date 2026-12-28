package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.chart.data.TableCell
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

/** The series of the [cell], which is empty if there is none. It is null until it is read. */
@Composable
internal fun rememberTrend(cell: TableCell): StableList<TimedValue<Double>>? =
    rememberCalculated(cell.trendSize, cell) { StableList(cell.trend.orEmpty()) }
