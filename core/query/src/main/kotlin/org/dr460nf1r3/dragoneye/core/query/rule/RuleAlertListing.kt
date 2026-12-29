package org.dr460nf1r3.dragoneye.core.query.rule

import org.dr460nf1r3.dragoneye.core.dashboard.AlertListing
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Unread
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Unread.Kind
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.Origin
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** The alert list of a dashboard. The app only reads the rules of the Prometheus of the profile. */
public class RuleAlertListing(
    private val rules: RuleSource,
) : AlertListing {
    /** Asks no server if the panel has nothing that the app reads, so the panel never says "no alerts" for it. */
    override suspend fun read(
        profile: Profile,
        content: AlertListContent,
        dashboard: String,
    ): Outcome<AlertItems> {
        val unread = content.unreadIn(profile)
        return if (unread == null || unread.kind == Kind.ALSO_GRAFANA) {
            rules.rules(profile).then { groups ->
                val chosen = AlertSelection(content).rulesOf(groups.flatMap { it.rules }, dashboard)
                Outcome.Success(AlertItems(sectionsOf(chosen, content), count = chosen.size, unread = unread))
            }
        } else {
            Outcome.Success(AlertItems(sections = emptyList(), count = 0, unread = unread))
        }
    }
}

private fun AlertListContent.unreadIn(profile: Profile): Unread? =
    when (val origin = origin) {
        Origin.Grafana -> {
            Unread(Kind.GRAFANA)
        }

        is Origin.Folder -> {
            Unread(Kind.FOLDER, origin.title)
        }

        is Origin.Source -> {
            Unread(Kind.SOURCE, origin.name).takeIf { origin.uid != profile.prometheusUid }
                ?: unreadStates()
        }

        Origin.Any -> {
            unreadStates() ?: Unread(Kind.ALSO_GRAFANA)
        }
    }

private fun AlertListContent.unreadStates(): Unread? = if (states.isEmpty()) Unread(Kind.STATES) else null
