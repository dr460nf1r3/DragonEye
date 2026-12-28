package org.dr460nf1r3.dragoneye.core.transform

import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex

internal fun regexOf(expression: String): DashboardRegex =
    DashboardRegex.parse(expression)
        ?: throw TransformationProblem("The app cannot read the regular expression $expression.")
