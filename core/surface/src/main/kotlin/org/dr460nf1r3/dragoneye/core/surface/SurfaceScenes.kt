package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import org.dr460nf1r3.dragoneye.core.model.FRESH_FOR
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/** What each surface shows, from the stored values alone. A surface on the screen becomes stale by itself. */
public class SurfaceScenes
    @Inject
    constructor(
        sources: SurfaceSources,
        private val clock: Clock,
    ) {
        private val facts =
            combine(
                flow = sources.store.state,
                flow2 = sources.profiles.profiles,
                flow3 = sources.profiles.active,
                flow4 = sources.lock.enabled,
            ) {
                state,
                all,
                active,
                isAppLocked,
                ->
                SurfaceFacts(state = state, profiles = all, active = active, isAppLocked = isAppLocked)
            }

        public fun alerts(
            widget: Int,
            place: WidgetPlace,
        ): Flow<SurfaceScene<AlertCounts>> = scenes { alerts(widget, place, it) }

        public fun stat(widget: Int): Flow<SurfaceScene<StatValues>> = scenes { stat(widget, it) }

        public fun chart(widget: Int): Flow<SurfaceScene<StoredChart>> = scenes { chart(widget, it) }

        public fun tile(): Flow<SurfaceScene<AlertCounts>> = scenes { tile(it) }

        @OptIn(ExperimentalCoroutinesApi::class)
        private fun <T> scenes(draw: SurfaceFacts.(Instant) -> SurfaceScene<T>): Flow<SurfaceScene<T>> {
            val scenes =
                facts.transformLatest { known ->
                    val now = clock.instant()
                    val scene = known.draw(now)
                    emit(scene)
                    val content = scene.content
                    if (content is SurfaceContent.Current) {
                        delay(Duration.between(now, content.readAt + FRESH_FOR).toMillis())
                        emit(known.draw(clock.instant()))
                    }
                }
            return scenes.distinctUntilChanged()
        }
    }
