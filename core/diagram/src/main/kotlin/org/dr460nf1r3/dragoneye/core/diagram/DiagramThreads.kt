package org.dr460nf1r3.dragoneye.core.diagram

import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads

/**
 * Where the diagrams are calculated. The number of values does not say how long that takes, because a force layout is
 * long for few of them. So, unlike a chart, no diagram is calculated on the main thread.
 */
internal val DIAGRAM_THREADS = CalculationThreads()
