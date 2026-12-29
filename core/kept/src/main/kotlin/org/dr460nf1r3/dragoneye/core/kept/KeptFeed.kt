package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.NetworkLink
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isOutage
import kotlin.time.Duration

/** Reads again and again, by the rule of [KeptAttempt], and also when the profile gets another owner. */
@OptIn(ExperimentalCoroutinesApi::class)
public class KeptFeed<T>(
    private val conditions: FeedConditions,
    private val attempt: KeptAttempt<T>,
) {
    private val network = conditions.network

    /**
     * Reads one time, or again after each [interval]. After an outage, another network of the phone starts one more
     * attempt. Collect it again for a refresh. Without a value, only this shows that the feed is loading.
     */
    public fun readings(
        profile: Profile,
        interval: Duration? = null,
    ): Flow<FeedReading<T>> = conditions.owners.owner(profile).flatMapLatest { readings(profile, it, interval) }

    private fun readings(
        profile: Profile,
        owner: String?,
        interval: Duration?,
    ): Flow<FeedReading<T>> =
        flow {
            var isActive = true
            var isFirst = true
            while (isActive) {
                val link = network.link.value
                var problem: StackError? = null
                attempt.readings(profile, owner).collect { reading ->
                    problem = reading.problem
                    val isRequested = isFirst && reading.isLoading && reading.last == null
                    emit(if (isRequested) FeedReading(isLoading = true) else reading)
                }
                isFirst = false
                isActive = hasNextAfterWait(problem, link, interval)
            }
        }

    private suspend fun hasNextAfterWait(
        problem: StackError?,
        link: NetworkLink,
        interval: Duration?,
    ): Boolean {
        val isOutage = problem?.isOutage == true
        when {
            isOutage && interval == null -> network.awaitOtherThan(link)
            isOutage && interval != null -> withTimeoutOrNull(interval) { network.awaitOtherThan(link) }
            interval != null -> delay(interval)
        }
        return isOutage || interval != null
    }
}
