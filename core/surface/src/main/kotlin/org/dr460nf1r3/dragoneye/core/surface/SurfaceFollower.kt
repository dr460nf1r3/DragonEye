package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Keeps the surfaces equal to the settings of the app. */
public class SurfaceFollower
    @Inject
    constructor(
        private val sources: SurfaceSources,
        private val dashboards: KnownDashboards,
        private val readings: SurfaceReadings,
        private val outputs: Outputs,
    ) {
        public data class Outputs
            @Inject
            constructor(
                internal val display: SurfaceDisplay,
                internal val shelf: ShortcutShelf,
                internal val work: SurfaceWork,
            )

        /** Call it one time at the start of the process. It does not return. */
        public suspend fun follow(): Unit =
            coroutineScope {
                launch { followUse() }
                launch { followLock() }
                launch { followNames() }
                launch { followShortcuts() }
            }

        private suspend fun followUse() {
            sources.store.state
                .map { it.isUsed }
                .distinctUntilChanged()
                .collect(outputs.work::repeat)
        }

        private suspend fun followLock() {
            sources.lock.enabled
                .distinctUntilChanged()
                .filter { it }
                .collect { readings.forgetPanels() }
        }

        // A widget shows the name of its profile, and the lock hides it.
        private suspend fun followNames() {
            combine(sources.profiles.profiles, sources.lock.enabled) { all, isAppLocked -> all to isAppLocked }
                .distinctUntilChanged()
                .collect { outputs.display.redraw() }
        }

        private suspend fun followShortcuts() {
            combine(
                flow = sources.profiles.profiles,
                flow2 = sources.profiles.active,
                flow3 = sources.lock.enabled,
                flow4 = dashboards.lists,
            ) {
                all,
                active,
                isAppLocked,
                lists,
                ->
                ShortcutFacts(
                    profiles = all.map { it.id }.toSet(),
                    active = active?.id,
                    isAppLocked = isAppLocked,
                    dashboards = lists,
                )
            }.distinctUntilChanged()
                .collect { outputs.shelf.apply(ShortcutPlan.from(it, outputs.shelf.published())) }
        }
    }
