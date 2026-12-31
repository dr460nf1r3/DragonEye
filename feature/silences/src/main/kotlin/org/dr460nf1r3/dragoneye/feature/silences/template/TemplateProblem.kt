package org.dr460nf1r3.dragoneye.feature.silences.template

import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.matcherProblem
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate

/** What stops the save of a template. */
internal enum class TemplateProblem {
    NO_NAME,

    /** Another template of the profile has the name. Only the store can tell. */
    NAME_IN_USE,
    INVALID_MATCHER,
    MATCHES_EVERYTHING,
}

/** The comment can be empty, because the form of each silence asks for it. */
internal fun SilenceTemplate.problems(): Set<TemplateProblem> {
    val problem = matchers.matcherProblem()
    return setOfNotNull(
        TemplateProblem.NO_NAME.takeIf { name.isBlank() },
        TemplateProblem.INVALID_MATCHER.takeIf { problem == SilenceProblem.INVALID_MATCHER },
        TemplateProblem.MATCHES_EVERYTHING.takeIf { problem == SilenceProblem.MATCHES_EVERYTHING },
    )
}
