package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.isCurrentAt
import java.time.Instant

/** What a surface shows in the place of its value. Only [Current] can look like the state of the stack now. */
public sealed interface SurfaceContent<out T> {
    public data class Current<T>(
        val value: T,
        val readAt: Instant,
    ) : SurfaceContent<T>

    /** The value is too old, or the newest attempt to read it failed for the [problem]. */
    public data class Stale<T>(
        val value: T,
        val readAt: Instant,
        val problem: ReadProblem?,
    ) : SurfaceContent<T>

    public data class Missing(
        val reason: Reason,
    ) : SurfaceContent<Nothing>

    public enum class Reason {
        /** The widget has no choice, for example because the user deleted the data of the app. */
        NOT_CHOSEN,
        NO_PROFILE,
        NO_ALERTMANAGER,

        /** The app lock is on, so the value is only in the app. */
        LOCKED,

        /** Nothing was read yet. */
        WAITING,
        SIGNED_OUT,
        UNREACHABLE,
        GONE,
        CONFIDENTIAL,
        UNSUPPORTED,
        FAILED,
    }
}

internal fun <T> Reading<T>?.contentAt(now: Instant): SurfaceContent<T> {
    val last = this?.last ?: return SurfaceContent.Missing(this?.problem.reason())
    return if (isCurrentAt(now)) {
        SurfaceContent.Current(last.value, last.readAt)
    } else {
        SurfaceContent.Stale(last.value, last.readAt, problem)
    }
}

private fun ReadProblem?.reason(): SurfaceContent.Reason =
    when (this) {
        null -> SurfaceContent.Reason.WAITING
        ReadProblem.SIGNED_OUT -> SurfaceContent.Reason.SIGNED_OUT
        ReadProblem.UNREACHABLE -> SurfaceContent.Reason.UNREACHABLE
        ReadProblem.GONE -> SurfaceContent.Reason.GONE
        ReadProblem.CONFIDENTIAL -> SurfaceContent.Reason.CONFIDENTIAL
        ReadProblem.UNSUPPORTED -> SurfaceContent.Reason.UNSUPPORTED
        ReadProblem.FAILED -> SurfaceContent.Reason.FAILED
    }
