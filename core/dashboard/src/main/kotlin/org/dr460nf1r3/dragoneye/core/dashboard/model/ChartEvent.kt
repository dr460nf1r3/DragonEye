package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** The most events of one query. A chart has fewer pixels, and more would only make the app slow. */
public const val MOST_EVENTS: Int = 1_000

/** What a chart shows next to its data. The fields without a place in a snapshot have a default. */
@Serializable
public sealed interface ChartEvent {
    public val start: Instant

    /** Null for a point in time. */
    public val end: Instant?

    /** The [text], the [title] and the [tags] are from other users, so a screen shows them as plain text. */
    @Serializable
    public data class Annotation(
        @Serializable(InstantSerializer::class)
        override val start: Instant,
        @Serializable(InstantSerializer::class)
        override val end: Instant?,
        val text: String,
        val tags: List<String>,
        /** The color as the dashboard writes it, for example `red` or `rgba(0, 211, 255, 1)`. */
        val color: String,
        val title: String? = null,
        /** Null if Grafana did not store the annotation, for example for the result of a query. */
        @Transient
        val id: Long? = null,
        @Transient
        val dashboardUid: String? = null,
        /** Null if the annotation belongs to no panel. */
        @Transient
        val panelId: Long? = null,
        /** The login of the user that wrote the annotation. */
        @Transient
        val author: String? = null,
    ) : ChartEvent {
        /** What a user can change of it. */
        public fun toDraft(): AnnotationDraft = AnnotationDraft(text = text, tags = tags, start = start, end = end)
    }

    @Serializable
    public data class AlertState(
        @Serializable(InstantSerializer::class)
        override val start: Instant,
        /** The last time for which the server gave the state, also of an alert that [isActive]. */
        @Serializable(InstantSerializer::class)
        override val end: Instant,
        val name: String,
        val severity: String?,
        val isFiring: Boolean,
        /** Only the labels that differ between the instances of the alert. */
        @Transient
        val labels: Map<String, String> = emptyMap(),
        /** The expression of the rule, which tells why the alert is on the chart. */
        @Transient
        val expression: String = "",
        /** False if the alert already had this state at the [start] and nothing tells since when. */
        val isStartKnown: Boolean = true,
        /** True if the alert still had this state at the [end]. Nobody knows until now what happened after it. */
        val isActive: Boolean = false,
    ) : ChartEvent
}
