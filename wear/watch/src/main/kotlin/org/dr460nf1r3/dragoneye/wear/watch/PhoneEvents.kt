package org.dr460nf1r3.dragoneye.wear.watch

import org.dr460nf1r3.dragoneye.core.wear.PHONE_CAPABILITY
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths
import javax.inject.Inject

/** What the watch does when something changes on the phone, also while its app is closed. */
internal class PhoneEvents
    @Inject
    constructor(
        private val dataLayer: WatchDataLayer,
        private val observers: Set<@JvmSuppressWildcards PhoneDataObserver>,
    ) {
        fun onData() = observers.forEach { it.onPhoneData() }

        /** The Data Layer keeps the items of a phone that it does not see, so the watch deletes them itself. */
        suspend fun onCapability(name: String) {
            if (name == PHONE_CAPABILITY && dataLayer.isGone(name)) dataLayer.delete(WatchPaths.ITEMS)
        }
    }
