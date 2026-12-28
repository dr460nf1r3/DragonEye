package org.dr460nf1r3.dragoneye.surface

import android.content.Context
import androidx.startup.Initializer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.surface.widget.publishPreviews

/**
 * Follows the settings from the start of the process. That can also be the start of a worker, and then a change that
 * came before the last end of the process still gets to the surfaces. The application configures WorkManager, which
 * thus starts at its first use and not here.
 */
internal class SurfaceInitializer(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : Initializer<Unit> {
    override fun create(context: Context) {
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        scope.launch { context.surfaces.follower().follow() }
        scope.launch { context.publishPreviews() }
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
