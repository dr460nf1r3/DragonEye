package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import java.time.Duration

/**
 * What the app does after the user confirms it, with each value that the card shows. The app checked the values. Only a
 * comment, the text and the tags of an annotation and the name of a query are free texts of the model.
 */
@Serializable
public sealed interface SuggestedAction {
    /** An action that saves a silence. Its end counts from the moment of the tap. */
    @Serializable
    public sealed interface SavesSilence : SuggestedAction {
        public val matchers: List<LabelMatcher>
        public val comment: String
    }

    @Serializable
    public data class Acknowledge(
        /** The names of the alerts that the model chose. The matchers can also match others. */
        val alerts: List<String>,
        override val matchers: List<LabelMatcher>,
        val minutes: Long,
        override val comment: String,
    ) : SavesSilence

    @Serializable
    public data class CreateSilence(
        override val matchers: List<LabelMatcher>,
        val minutes: Long,
        override val comment: String,
    ) : SavesSilence

    @Serializable
    public data class ChangeSilence(
        val before: Silence,
        override val matchers: List<LabelMatcher>,
        /** From the moment of the tap. Null keeps the end. */
        val minutes: Long?,
        override val comment: String,
    ) : SavesSilence

    @Serializable
    public data class ExtendSilence(
        val before: Silence,
        /** From the end of the silence. */
        val minutes: Long,
    ) : SavesSilence {
        override val matchers: List<LabelMatcher>
            get() = before.matchers
        override val comment: String
            get() = before.comment
    }

    @Serializable
    public data class EndSilence(
        val before: Silence,
    ) : SuggestedAction

    @Serializable(with = CreateAnnotationSerializer::class)
    public data class CreateAnnotation(
        val target: NamedTarget,
        val values: AnnotationDraft,
    ) : SuggestedAction {
        /** Null if no screen has the form for it. Only a panel has one. */
        val place: PanelPlace?
            get() = (target as? NamedTarget.Panel)?.place
    }

    @Serializable
    public data class ChangeAnnotation(
        val id: Long,
        val before: AnnotationDraft,
        val after: AnnotationDraft,
        /** Null for an annotation without a dashboard. */
        val dashboardUid: String? = null,
        /** Null if no screen has the form for it, for example for an annotation without a panel. */
        val place: PanelPlace? = null,
    ) : SuggestedAction

    @Serializable
    public data class DeleteAnnotation(
        val id: Long,
        val before: AnnotationDraft,
        /** Null for an annotation without a dashboard. */
        val dashboardUid: String? = null,
    ) : SuggestedAction

    @Serializable
    public data class Star(
        val uid: String,
        val dashboard: String,
        val isStarred: Boolean,
    ) : SuggestedAction

    @Serializable
    public data class SaveQuery(
        val query: QueryLog.Saved,
        /** The saved query with the same name, which this one replaces. */
        val before: QueryLog.Saved? = null,
    ) : SuggestedAction

    @Serializable
    public data class ChangeNotifications(
        val before: NotificationValues,
        val after: NotificationValues,
    ) : SuggestedAction
}

internal fun minutes(count: Long): Duration = Duration.ofMinutes(count)
