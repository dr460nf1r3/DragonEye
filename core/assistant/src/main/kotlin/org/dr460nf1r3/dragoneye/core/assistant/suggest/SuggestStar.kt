package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.model.Profile

internal class SuggestStar(
    private val catalog: DashboardCatalog,
    private val actions: SuggestedActions,
) : Tool<SuggestStar.Input>(
        ToolName.SUGGEST_STAR,
        Input.serializer(),
        "Suggests a star for a dashboard, or its removal. The app also keeps starred dashboards for a time without a " +
            "network. It changes nothing until the user taps the button.",
    ) {
    override fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall =
        PreparedCall(input.dashboard, StepTarget.Dashboard(input.dashboard)) {
            val dashboard = catalog.load(profile, input.dashboard).orFail()
            if (dashboard.isStarred == input.isStarred) fail("The dashboard is already like this.")
            actions.suggest(
                profile,
                SuggestedAction
                    .Star(uid = input.dashboard, dashboard = shortLine(dashboard.title), isStarred = input.isStarred),
            )
        }

    @Serializable
    data class Input(
        @Meaning("The UID of the dashboard.")
        val dashboard: String,
        @Meaning("False removes the star.")
        val isStarred: Boolean,
    )
}
