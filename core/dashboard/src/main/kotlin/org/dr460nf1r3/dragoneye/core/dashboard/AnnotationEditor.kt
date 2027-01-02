package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Changes the annotations in Grafana, which checks the permission for each call. */
public interface AnnotationEditor {
    /** Gives the ID of the new annotation. */
    public suspend fun create(
        profile: Profile,
        target: AnnotationTarget,
        draft: AnnotationDraft,
    ): Outcome<Long>

    /** Writes only what differs from [before], so a change that another person made in the meantime stays. */
    public suspend fun update(
        profile: Profile,
        id: Long,
        before: AnnotationDraft,
        after: AnnotationDraft,
    ): Outcome<Unit>

    public suspend fun delete(
        profile: Profile,
        id: Long,
    ): Outcome<Unit>

    /** The tags that other annotations have. */
    public suspend fun tags(profile: Profile): Outcome<List<String>>
}
