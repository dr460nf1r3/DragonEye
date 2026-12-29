package org.dr460nf1r3.dragoneye.core.ui.feed

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime

/** What a screen knows about content that a service gives as a whole. */
@Immutable
public sealed interface FeedState<out T> {
    public data object Loading : FeedState<Nothing>

    public data object NoProfile : FeedState<Nothing>

    /** There is no content yet. */
    public data class Failed(
        public val error: StackError,
    ) : FeedState<Nothing>

    public data class Loaded<T>(
        public val content: T,
        /** Of the [content], also after a refresh that failed. */
        public val time: DataTime,
        public val isRefreshing: Boolean = false,
        /** Why the last refresh failed. */
        public val problem: StackError? = null,
    ) : FeedState<T>
}

public inline fun <T, R> FeedState<T>.map(change: (T) -> R): FeedState<R> =
    when (this) {
        FeedState.Loading -> {
            FeedState.Loading
        }

        FeedState.NoProfile -> {
            FeedState.NoProfile
        }

        is FeedState.Failed -> {
            this
        }

        is FeedState.Loaded -> {
            FeedState.Loaded(
                content = change(content),
                time = time,
                isRefreshing = isRefreshing,
                problem = problem,
            )
        }
    }
