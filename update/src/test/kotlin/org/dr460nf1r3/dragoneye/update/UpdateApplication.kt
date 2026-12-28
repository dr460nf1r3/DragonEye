package org.dr460nf1r3.dragoneye.update

import android.app.Application
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import org.dr460nf1r3.dragoneye.core.update.InstalledApp
import org.dr460nf1r3.dragoneye.core.update.Release
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.core.update.UpdateCheck
import org.dr460nf1r3.dragoneye.testing.fakes.FakeReleaseSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeUpdateSettings
import java.time.Clock

internal val NEW = ReleaseVersion(major = 1, minor = 3, patch = 0)

/** Has the entry point as the app of Hilt has it, so WorkManager can create the worker in its usual way. */
class UpdateApplication :
    Application(),
    GeneratedComponentManager<UpdateApplication.Graph> {
    val graph by lazy { Graph(this) }

    override fun generatedComponent(): Graph = graph

    class Graph(
        application: Application,
    ) : UpdateWork,
        GeneratedComponent {
        val installed = InstalledApp(NEW.copy(minor = 2), flavor = "full") { "" }
        val source = FakeReleaseSource(Release(NEW, changes = ""))
        val settings = FakeUpdateSettings()
        internal val display = UpdateNotification(application, source)

        override fun check() =
            UpdateCheck(
                source = source,
                settings = settings,
                display = display,
                installed = installed.version,
                clock = Clock.systemUTC(),
            )
    }
}
