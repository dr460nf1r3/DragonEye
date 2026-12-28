package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.NetworkLink
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isOutage
import kotlin.time.Duration

/** Reads again and again, by the rule of [KeptAttempt]. */
public class KeptFeed<T>(
    private val network: DeviceNetwork,
    private val attempt: KeptAttempt<T>,
) {
    /**
     * Reads one time, or again after each [interval]. After an outage, another network of the phone starts one more
     * attempt. Collect it again for a refresh.
     */
    public fun readings(
        profile: Profile,
        interval: Duration? = null,
    ): Flow<FeedReading<T>> =
        flow {
            var isActive = true
            while (isActive) {
                val link = network.link.value
                var problem: StackError? = null
                attempt.readings(profile).collect { reading ->
                    problem = reading.problem
                    emit(reading)
                }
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
