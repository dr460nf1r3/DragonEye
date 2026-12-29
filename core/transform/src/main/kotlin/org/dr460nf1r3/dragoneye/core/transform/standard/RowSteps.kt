package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.transform.StepReader

/** The transformations that change, join and count the rows. */
internal val ROW_STEPS: Map<String, StepReader> =
    mapOf(
        "filterByValue" to FILTER_BY_VALUE,
        "sortBy" to SORT_BY,
        "limit" to LIMIT,
        "merge" to MERGE,
        "concatenate" to CONCATENATE,
        "joinByField" to JOIN_BY_FIELD,
        "seriesToColumns" to JOIN_BY_FIELD,
        "seriesToRows" to SERIES_TO_ROWS,
        "transpose" to TRANSPOSE,
        "labelsToFields" to LABELS_TO_FIELDS,
        "groupBy" to GROUP_BY,
        "groupToNestedTable" to GROUP_TO_NESTED_TABLE,
        "groupingToMatrix" to GROUPING_TO_MATRIX,
        "histogram" to HISTOGRAM,
    )
