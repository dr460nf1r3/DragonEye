package org.dr460nf1r3.dragoneye.feature.notifications

import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.feature.notifications.profile.Distributors
import org.dr460nf1r3.dragoneye.feature.notifications.profile.ProfileSettings
import org.dr460nf1r3.dragoneye.feature.notifications.profile.PushStatus
import org.dr460nf1r3.dragoneye.feature.notifications.profile.Receivers
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-12-27T14:05:00Z")
internal const val RELAY_URL = "https://relay.example.org"
internal val POLLED = SAMPLE_PROFILE.copy(alertmanagerUid = "alerts")
internal val PUSHED = POLLED.copy(relayUrl = RELAY_URL)
internal val NTFY = PushDistributor(packageName = "io.heckel.ntfy", name = "ntfy")
internal val SUNUP = PushDistributor(packageName = "org.unifiedpush.distributor.sunup", name = "Sunup")

/** A profile with a relay and no distributor. */
internal fun settings(status: PushStatus = PushStatus.Registering) =
    ProfileSettings(
        name = "Home",
        hasRelay = true,
        status = status,
        choice = PushChoice.AUTOMATIC,
        ways = PushWay.entries.toSet(),
        distributors = Distributors(installed = emptyList(), current = null),
        pollingMinutes = 15,
        receivers = Receivers.Loaded(listOf("default", "pager")),
        chosenReceivers = emptySet(),
    )
