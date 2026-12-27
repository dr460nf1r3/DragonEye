package org.dr460nf1r3.dragoneye.feature.query.target.listing

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Instant

/** What a screen knows about a list that Prometheus gives as a whole. */
@Immutable
internal sealed interface Listing<out T> {
    data object Loading : Listing<Nothing>

    data object NoProfile : Listing<Nothing>

    /** There is no content yet. */
    data class Failed(
        val error: StackError,
    ) : Listing<Nothing>

    data class Loaded<T>(
        val content: T,
        /** The time of the [content], also after a refresh that failed. */
        val loadedAt: Instant,
        val isRefreshing: Boolean = false,
        /** Why the last refresh failed. */
        val problem: StackError? = null,
    ) : Listing<T>
}

internal inline fun <T, R> Listing<T>.map(change: (T) -> R): Listing<R> =
    when (this) {
        Listing.Loading -> {
            Listing.Loading
        }

        Listing.NoProfile -> {
            Listing.NoProfile
        }

        is Listing.Failed -> {
            this
        }

        is Listing.Loaded -> {
            Listing.Loaded(
                content = change(content),
                loadedAt = loadedAt,
                isRefreshing = isRefreshing,
                problem = problem,
            )
        }
    }
