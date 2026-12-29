package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import kotlin.time.Duration

@Serializable
public data class Dashboard(
    val uid: String,
    val title: String,
    val window: TimeWindow,
    val refresh: Duration?,
    val timeZone: DashboardZone,
    val variables: List<Variable>,
    val rows: List<Row>,
    val isStarred: Boolean,
    val links: List<DashboardLink> = emptyList(),
    val calendar: DashboardCalendar = DashboardCalendar(),
    /** The scrape interval of each data source that has one, by the UID of the data source. */
    val scrapeIntervals: Map<String, String> = emptyMap(),
    /** The type of each data source, by its UID. */
    val sourceTypes: Map<String, String> = emptyMap(),
    val notices: Set<DashboardNotice> = emptySet(),
    /** True if a text of the dashboard has the name of the user or of the organization in it. */
    val hasAccountNames: Boolean = false,
    val annotations: List<AnnotationQuery> = emptyList(),
    val annotationRights: AnnotationRights = AnnotationRights(),
)
