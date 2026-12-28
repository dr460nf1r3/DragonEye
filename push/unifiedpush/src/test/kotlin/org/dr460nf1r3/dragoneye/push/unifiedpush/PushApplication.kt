package org.dr460nf1r3.dragoneye.push.unifiedpush

import android.app.Application
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import org.dr460nf1r3.dragoneye.core.model.Logger

/** Takes the place of an app with Hilt, because this module does not have the whole graph. */
internal class PushApplication :
    Application(),
    GeneratedComponentManager<Any> {
    private lateinit var component: Any

    fun start(
        work: EventWork,
        logger: Logger,
    ) {
        component =
            object : GeneratedComponent, UnifiedPushEntryPoint {
                override fun work(): EventWork = work

                override fun logger(): Logger = logger
            }
    }

    override fun generatedComponent(): Any = component
}
