package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.transform.Step
import org.dr460nf1r3.dragoneye.core.transform.StepReader

/** The transformations of the package `@grafana/data`, which has the licence Apache-2.0. */
internal val STANDARD_STEPS: Map<String, StepReader> =
    mapOf("noop" to StepReader { Step { frames, _ -> frames } }) + FIELD_STEPS + ROW_STEPS
