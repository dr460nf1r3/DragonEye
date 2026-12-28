package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems.Kind
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.PanelMessage

/** The links to other dashboards, in the sections that the panel has. */
@Composable
internal fun DashboardRows(
    content: PanelContent.Listing,
    items: DashboardItems,
    isLarge: Boolean,
    onAction: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasHeadings = content !is DashboardListContent || content.hasHeadings
    val lines = remember(items, hasHeadings) { items.lines(hasHeadings) }
    if (lines.values.isEmpty()) {
        PanelMessage(Severity.NEUTRAL, stringResource(R.string.dashboards_empty), modifier)
    } else {
        Lines(lines, isLarge, modifier) { line ->
            when (line) {
                is DashboardLine.Title -> {
                    ListingHeading(stringResource(line.kind.title))
                }

                is DashboardLine.Note -> {
                    ListingNote(stringResource(line.text))
                }

                is DashboardLine.Link -> {
                    DashboardLinkRow(line.entry, isLarge) {
                        val target = ResolvedLink.Target.OneDashboard(line.entry.uid, items.start)
                        onAction(ListingAction.OpenLink(ResolvedLink(line.entry.title, target)))
                    }
                }
            }
        }
    }
}

/** A section without dashboards says why, but a panel where all sections are empty has one message for them. */
internal fun DashboardItems.lines(hasHeadings: Boolean): ListingLines<DashboardLine> =
    ListingLines(
        if (sections.all { it.dashboards?.isEmpty() == true }) {
            emptyList()
        } else {
            sections.flatMap { section ->
                listOfNotNull(DashboardLine.Title(section.kind).takeIf { hasHeadings }) + section.entriesOrNote()
            }
        },
    )

private fun DashboardItems.Section.entriesOrNote(): List<DashboardLine> {
    val note =
        when {
            dashboards?.isEmpty() == true -> R.string.dashboards_empty
            dashboards != null -> null
            kind == Kind.RECENT -> R.string.dashboards_list_recent_hint
            else -> R.string.dashboards_list_old_folder
        }
    return if (note == null) dashboards.orEmpty().map(DashboardLine::Link) else listOf(DashboardLine.Note(note))
}

@Composable
private fun DashboardLinkRow(
    entry: DashboardItems.Entry,
    isLarge: Boolean,
    onClick: () -> Unit,
) {
    ListingRow(
        title = entry.title,
        details = ListingDetails(listOf(entry.folder.orEmpty())),
        isLarge = isLarge,
        clickLabel = stringResource(R.string.dashboards_list_open),
        onClick = onClick,
    )
}

@get:StringRes
private val Kind.title: Int
    get() =
        when (this) {
            Kind.STARRED -> R.string.dashboards_starred
            Kind.RECENT -> R.string.dashboards_list_recent
            Kind.FOUND -> R.string.dashboards_list_found
        }
