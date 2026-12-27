package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Application
import dagger.hilt.internal.GeneratedComponentManager

/** An application with a component as Hilt makes it, so the receiver runs as in the app. */
internal class PhoneApplication :
    Application(),
    GeneratedComponentManager<Any> {
    lateinit var phone: Phone

    override fun generatedComponent(): Any = phone
}
