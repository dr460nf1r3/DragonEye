package org.dr460nf1r3.dragoneye.push.unifiedpush

import dagger.hilt.android.EntryPointAccessors
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.unifiedpush.android.connector.FailedReason
import org.unifiedpush.android.connector.PushService
import org.unifiedpush.android.connector.data.PushEndpoint
import org.unifiedpush.android.connector.data.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint.UnifiedPush as Subscription

/** Translates the events of the connector. The instance is the ID of the profile. */
internal class UnifiedPushService : PushService() {
    private val app: UnifiedPushEntryPoint
        get() = EntryPointAccessors.fromApplication(applicationContext, UnifiedPushEntryPoint::class.java)

    override fun onNewEndpoint(
        endpoint: PushEndpoint,
        instance: String,
    ) {
        val subscription = endpoint.toSubscription()
        if (subscription == null) {
            report(PushProblem.SERVICE_FAILED, instance)
        } else {
            app.work().registration { onEndpoint(ProfileId(instance), subscription) }
        }
    }

    override fun onMessage(
        message: PushMessage,
        instance: String,
    ) {
        if (message.decrypted) {
            app.work().message(message.content.decodeToString())
        } else {
            app.logger().warn("A push message was not encrypted for this phone")
        }
    }

    override fun onRegistrationFailed(
        reason: FailedReason,
        instance: String,
    ) {
        report(reason.toPushProblem(), instance)
    }

    override fun onUnregistered(instance: String) {
        report(PushProblem.UNREGISTERED, instance)
    }

    /** The distributor gives the endpoint again when its push server is back, which ends the problem. */
    override fun onTempUnavailable(instance: String) {
        report(PushProblem.SERVICE_FAILED, instance)
    }

    private fun report(
        problem: PushProblem,
        instance: String,
    ) {
        app.work().registration { onProblem(ProfileId(instance), PushWay.UNIFIED_PUSH, problem) }
    }
}

/** Null if the relay cannot send to it, for example because the push server has no HTTPS. */
internal fun PushEndpoint.toSubscription(): Subscription? {
    val keys = pubKeySet ?: return null
    return Subscription(url = url, publicKey = keys.pubKey, auth = keys.auth).takeIf { it.isValid }
}

internal fun FailedReason.toPushProblem(): PushProblem =
    when (this) {
        FailedReason.ACTION_REQUIRED -> PushProblem.ACTION_REQUIRED
        FailedReason.INTERNAL_ERROR, FailedReason.NETWORK, FailedReason.VAPID_REQUIRED -> PushProblem.SERVICE_FAILED
    }
