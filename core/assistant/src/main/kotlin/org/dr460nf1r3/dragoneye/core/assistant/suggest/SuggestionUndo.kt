package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog

/** What takes a confirmed action back. */
@Serializable
public sealed interface SuggestionUndo {
    @Serializable
    public data class OfSilence(
        /** The silence that the action saved. Null if it only ended one. */
        val saved: SilenceId?,
        /** The silence that the action changed or ended. */
        val before: Silence?,
    ) : SuggestionUndo

    @Serializable
    public data class OfNewAnnotation(
        val id: Long,
    ) : SuggestionUndo

    @Serializable
    public data class OfStar(
        val uid: String,
        val isStarred: Boolean,
    ) : SuggestionUndo

    @Serializable
    public data class OfQuery(
        val saved: QueryLog.Saved,
        /** The query with the same name that the saved one replaced. */
        val before: QueryLog.Saved?,
    ) : SuggestionUndo

    @Serializable
    public data class OfNotifications(
        val before: NotificationValues,
        val after: NotificationValues,
    ) : SuggestionUndo
}
