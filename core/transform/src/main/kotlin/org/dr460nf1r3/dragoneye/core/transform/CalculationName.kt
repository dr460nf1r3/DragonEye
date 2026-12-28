package org.dr460nf1r3.dragoneye.core.transform

/** The ID and the name of a calculation in Grafana, which become parts of a column name. */
internal data class CalculationName(
    val id: String,
    val name: String,
)
