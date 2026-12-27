package org.dr460nf1r3.dragoneye.surface

import android.app.Activity
import android.content.Context
import android.content.Intent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination

private const val DESTINATION = "destination"

/** The app decides how its intents look, so these only keep the text of their destination. */
internal class FakeLinks(
    private val context: Context,
) : SurfaceLinks {
    override fun open(destination: SurfaceDestination?): Intent =
        Intent(context, Activity::class.java)
            .setAction(if (destination == null) Intent.ACTION_MAIN else Intent.ACTION_VIEW)
            .putExtra(DESTINATION, destination?.toString())
}

internal val Intent?.destination: String? get() = this?.getStringExtra(DESTINATION)
