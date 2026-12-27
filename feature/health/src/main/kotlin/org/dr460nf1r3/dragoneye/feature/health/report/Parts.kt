package org.dr460nf1r3.dragoneye.feature.health.report

import org.dr460nf1r3.dragoneye.core.health.Reading

/** The parts of a service in the order of the screen. The reading of the [main] part says if the service runs. */
internal class Parts(
    main: Pair<Part, Reading<*>>,
    vararg others: Pair<Part, Reading<*>>,
) {
    val status: Reading<*> = main.second
    val all: List<Pair<Part, Reading<*>>> = listOf(main, *others)
}
