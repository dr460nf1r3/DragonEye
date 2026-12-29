package org.dr460nf1r3.dragoneye.offline

import android.app.Application
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import kotlinx.coroutines.MainScope

/** Has the entry point as the app of Hilt has it, so WorkManager can create the worker in its usual way. */
internal class OfflineApplication :
    Application(),
    GeneratedComponentManager<OfflineApplication.Graph> {
    val bench = OfflineBench(MainScope())
    private val graph = Graph()

    override fun generatedComponent(): Graph = graph

    inner class Graph :
        OfflineWork,
        GeneratedComponent {
        override fun offlineRefresh() = bench.refresh
    }
}
