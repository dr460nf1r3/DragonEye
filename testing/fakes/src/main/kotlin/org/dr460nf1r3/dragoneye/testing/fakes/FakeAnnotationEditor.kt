package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationEditor
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Keeps the annotations in memory. As in Grafana, each new one gets an ID. */
class FakeAnnotationEditor(
    /** Each call fails with this error while it is not null. A write whose answer got lost still has its effect. */
    var error: StackError? = null,
    var knownTags: List<String> = emptyList(),
    /** Runs between a write and its answer. */
    var beforeAnswer: suspend () -> Unit = {},
) : AnnotationEditor {
    val annotations = mutableMapOf<Long, AnnotationDraft>()

    /** What each annotation belongs to that a call created. */
    val targets = mutableListOf<AnnotationTarget>()

    override suspend fun create(
        profile: Profile,
        target: AnnotationTarget,
        draft: AnnotationDraft,
    ): Outcome<Long> =
        write {
            targets += target
            targets.size.toLong().also { annotations[it] = draft }
        }

    override suspend fun update(
        profile: Profile,
        id: Long,
        before: AnnotationDraft,
        after: AnnotationDraft,
    ): Outcome<Unit> =
        ifKnown(id) {
            fun <T> merged(
                now: AnnotationDraft,
                value: (AnnotationDraft) -> T,
            ): T = value(if (value(after) == value(before)) now else after)
            annotations.computeIfPresent(id) { _, now ->
                AnnotationDraft(
                    text = merged(now) { it.text },
                    tags = merged(now) { it.tags },
                    start = merged(now) { it.start },
                    end = merged(now) { it.end },
                )
            }
        }

    override suspend fun delete(
        profile: Profile,
        id: Long,
    ): Outcome<Unit> = ifKnown(id) { annotations -= id }

    override suspend fun tags(profile: Profile): Outcome<List<String>> = error.orElse { knownTags }

    private suspend fun ifKnown(
        id: Long,
        change: () -> Unit,
    ): Outcome<Unit> = if (id in annotations) write(change) else Outcome.Failure(error ?: StackError.NotFound)

    private suspend fun <T> write(change: () -> T): Outcome<T> {
        val outcome = error.takeUnless { it == StackError.AnswerLost }.orElse(change)
        val answer = error?.let { Outcome.Failure(it) } ?: outcome
        beforeAnswer()
        return answer
    }
}
