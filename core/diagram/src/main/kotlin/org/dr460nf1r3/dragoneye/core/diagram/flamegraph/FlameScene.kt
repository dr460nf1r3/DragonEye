package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.runtime.Stable
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkRamp

// The hue of red also is the last one of Grafana, but its first one, yellow, becomes orange with enough contrast.
private val VALUES = checkNotNull(MarkRamp.named("continuous-YlRd"))

// Grafana has green and red, and as a choice blue and red, which all people can tell apart.
private val CHANGES = checkNotNull(MarkRamp.named("continuous-BlYlRd"))

/** A profile with the texts and the colours of its calls. The scene never changes, and new data gives a new one. */
@Stable
internal class FlameScene(
    val profile: Profile,
    val functions: List<FunctionCost>,
    val texts: CostTexts,
    val isGraphOnly: Boolean,
) {
    private val widest =
        buildMap {
            profile.names.forEachIndexed { call, name ->
                val known = get(name)
                if (known == null || profile.widthOf(call) > profile.widthOf(known)) put(name, call)
            }
        }
    private val packages = functions.associate { it.name to packageColorOf(it.name) }

    val isComparison: Boolean get() = profile.comparison != null

    /** The colour of a [call]. With [FlameColors.VALUE], the call in [focus] has the strongest one. */
    fun colorOf(
        call: Int,
        colors: FlameColors,
        focus: Int?,
    ): MarkColor =
        when {
            isComparison -> {
                val change = texts.changeOf(costOf(call)).coerceIn(minimumValue = -1.0, maximumValue = 1.0)
                MarkColor.onRamp(CHANGES, share = (change.toFloat() + 1) / 2)
            }

            colors == FlameColors.PACKAGE -> {
                MarkColor.named(PACKAGE_COLORS[packages.getValue(profile.names[call])])
            }

            else -> {
                val largest = focus?.let(profile::widthOf) ?: profile.total
                MarkColor.onRamp(VALUES, share = (profile.widthOf(call) / largest).toFloat().coerceAtMost(1f))
            }
        }

    /** The cost of one call, in the same form as the one of a function. */
    fun costOf(call: Int): FunctionCost =
        FunctionCost(
            name = profile.names[call],
            own = profile.baseline.own[call],
            total = profile.baseline.total[call],
            later = profile.comparison?.run { total[call] },
        )

    /** The [call] in a form that is valid without this scene. */
    fun chosen(call: Int): ChosenCall {
        val cost = costOf(call)
        return ChosenCall(path = profile.pathOf(call), name = cost.name, facts = texts.factsOf(cost))
    }

    /** The call of the function [name] with the highest cost. */
    fun widestCallOf(name: String): ChosenCall? = widest[name]?.let(::chosen)
}
