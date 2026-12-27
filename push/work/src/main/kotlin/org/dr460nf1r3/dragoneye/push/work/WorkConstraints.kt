package org.dr460nf1r3.dragoneye.push.work

import androidx.work.Constraints
import androidx.work.NetworkType

internal val NEEDS_NETWORK = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
