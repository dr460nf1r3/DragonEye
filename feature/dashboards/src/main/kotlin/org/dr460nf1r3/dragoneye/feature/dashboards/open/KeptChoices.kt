package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.asKept
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.dashboard.model.startSelection
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import javax.inject.Inject

/**
 * The values of the variables from the last time that the dashboard was open. The device must not store a part of a log
 * line, so a dashboard with such values starts without them.
 */
internal class KeptChoices
    @Inject
    constructor(
        private val store: ChoiceStore,
    ) {
        /** The [given] values are newer than the kept ones. They come from a link or from before the end of the app. */
        suspend fun startOf(
            profile: ProfileId,
            dashboard: Dashboard,
            given: VariableSelection,
        ): VariableSelection {
            dropLineValues(profile, dashboard)
            return dashboard.startSelection(kept = store.read(profile, dashboard.uid)?.asKept(), link = given)
        }

        // An author can add such a variable to a dashboard whose values the app already has.
        private suspend fun dropLineValues(
            profile: ProfileId,
            dashboard: Dashboard,
        ) {
            if (dashboard.hasLineVariables) store.delete(profile, dashboard.uid)
        }

        suspend fun keep(
            profile: ProfileId,
            dashboard: Dashboard,
            selection: VariableSelection,
        ) {
            if (!dashboard.hasLineVariables) store.write(profile, dashboard.uid, selection)
        }

        suspend fun forget(
            profile: ProfileId,
            dashboard: Dashboard,
        ) = store.delete(profile, dashboard.uid)
    }
