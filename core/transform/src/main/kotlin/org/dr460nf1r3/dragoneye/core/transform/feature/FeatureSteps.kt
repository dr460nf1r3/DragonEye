package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.transform.StepReader

/** The transformations of the web interface of Grafana, which has the licence AGPL-3.0. */
internal val FEATURE_STEPS: Map<String, StepReader> =
    mapOf(
        "configFromData" to CONFIG_FROM_DATA,
        "extractFields" to EXTRACT_FIELDS,
        "fieldLookup" to FIELD_LOOKUP,
        "heatmap" to HEATMAP,
        "joinByLabels" to JOIN_BY_LABELS,
        "partitionByValues" to PARTITION_BY_VALUES,
        "prepareTimeSeries" to PREPARE_TIME_SERIES,
        "regression" to REGRESSION,
        "rowsToFields" to ROWS_TO_FIELDS,
        "timeSeriesTable" to TIME_SERIES_TABLE,
    )
