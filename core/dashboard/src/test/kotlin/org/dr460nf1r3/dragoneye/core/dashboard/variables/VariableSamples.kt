package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

internal val SINGLE = Variable.Choice(isMulti = false, hasAll = false, allValue = null)
internal val MULTI = Variable.Choice(isMulti = true, hasAll = false, allValue = null)
internal val MULTI_WITH_ALL = Variable.Choice(isMulti = true, hasAll = true, allValue = null)
internal val UNSORTED = Variable.Sort(Variable.Sort.Order.NONE, isDescending = false)

internal fun queryVariable(
    name: String,
    query: String,
    choice: Variable.Choice = SINGLE,
    source: String = "prom",
    regex: String? = null,
    sort: Variable.Sort = UNSORTED,
): Variable.Query =
    Variable.Query(
        name = name,
        label = null,
        isHidden = false,
        saved = null,
        sourceUid = source,
        query = query,
        regex = regex,
        sort = sort,
        hasTimeRefresh = false,
        choice = choice,
    )

/** Has the jobs "app" and "node", and all of them are selected. */
internal fun jobVariable(): Variable.Custom =
    customVariable(
        name = "job",
        options = optionsOf("app", "node"),
        choice = MULTI_WITH_ALL,
        saved = VariableValue.All,
    )

internal fun customVariable(
    name: String,
    options: List<VariableOption>,
    choice: Variable.Choice = SINGLE,
    saved: VariableValue? = null,
): Variable.Custom =
    Variable.Custom(
        name = name,
        label = null,
        isHidden = false,
        saved = saved,
        options = options,
        choice = choice,
    )

internal fun optionsOf(vararg values: String): List<VariableOption> = chosen(*values).options

internal fun sourceVariable(
    saved: VariableValue?,
    regex: String? = null,
): Variable.DataSource =
    Variable.DataSource(
        name = "source",
        label = null,
        isHidden = false,
        saved = saved,
        sourceType = "prometheus",
        regex = regex,
        choice = SINGLE,
    )
