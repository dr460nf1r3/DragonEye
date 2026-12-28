package org.dr460nf1r3.dragoneye.core.surface

import java.time.Duration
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

/**
 * How long a value is current. The refresh comes each 15 minutes and Android can delay it, so a value is stale when two
 * of them did not come.
 */
internal val FRESH_FOR: Duration = Duration.ofMinutes(30)

// The clock of the phone can go back. A value from the future has an unknown age, so it is not current.
private val CLOCK_TOLERANCE: Duration = Duration.ofMinutes(1)

internal fun Instant.isFreshAt(
    now: Instant,
    limit: Duration = FRESH_FOR,
): Boolean = isAfter(now - limit) && !isAfter(now + CLOCK_TOLERANCE)

internal fun <T> Reading<T>?.contentAt(now: Instant): SurfaceContent<T> {
    val last = this?.last ?: return SurfaceContent.Missing(this?.problem.reason())
    return if (problem == null && last.readAt.isFreshAt(now)) {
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
