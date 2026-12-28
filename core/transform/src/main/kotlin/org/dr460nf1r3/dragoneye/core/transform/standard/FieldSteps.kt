package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.transform.Step
import org.dr460nf1r3.dragoneye.core.transform.StepReader

/** Fields get other places, names, types or values with these transformations, and new fields come from others. */
internal val FIELD_STEPS: Map<String, StepReader> =
    mapOf(
        "append" to StepReader { Step { frames, _ -> frames } },
        "calculateField" to CALCULATE_FIELD,
        "convertFieldType" to CONVERT_FIELD_TYPE,
        "convertFrameType" to CONVERT_FRAME_TYPE,
        "ensureColumns" to StepReader { Step { frames, _ -> frames.withColumns() } },
        "filterByRefId" to FILTER_BY_REF_ID,
        "filterFields" to FILTER_FIELDS,
        "filterFieldsByName" to FILTER_FIELDS_BY_NAME,
        "filterFrames" to FILTER_FRAMES,
        "formatString" to FORMAT_STRING,
        "formatTime" to FORMAT_TIME,
        "order" to ORDER_FIELDS,
        "organize" to ORGANIZE_FIELDS,
        "reduce" to REDUCE,
        "rename" to RENAME_FIELDS,
        "renameByRegex" to RENAME_BY_REGEX,
    )
