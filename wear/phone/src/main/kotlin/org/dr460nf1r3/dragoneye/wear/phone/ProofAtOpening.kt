package org.dr460nf1r3.dragoneye.wear.phone

import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleInitializer
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.startup.Initializer
import kotlinx.coroutines.launch

/** Writes each time the user opens the app. The manifest starts it, so `app` has no code that only `full` needs. */
internal class ProofAtOpening : Initializer<Unit> {
    override fun create(context: Context) {
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    val objects = wearObjects(context)
                    objects.scope().launch { objects.writer().write() }
                }
            },
        )
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = listOf(ProcessLifecycleInitializer::class.java)
}
