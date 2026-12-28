package org.dr460nf1r3.dragoneye.push.unifiedpush

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushDistributor

internal val HOME = ProfileId("home")
internal val WORK = ProfileId("work")
internal val NTFY = PushDistributor(packageName = "io.heckel.ntfy", name = "ntfy")
internal val SUNUP = PushDistributor(packageName = "org.unifiedpush.distributor.sunup", name = "Sunup")

/** Has the form of a key, which is all that the library looks at. */
internal val VAPID_KEY = "B" + "A".repeat(86)
