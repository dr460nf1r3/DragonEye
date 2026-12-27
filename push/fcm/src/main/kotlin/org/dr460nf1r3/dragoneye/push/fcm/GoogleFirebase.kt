package org.dr460nf1r3.dragoneye.push.fcm

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import org.dr460nf1r3.dragoneye.core.notify.FcmApp
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** Uses the default Firebase app, because the SDK gives an installation ID only for this one to the service. */
@Singleton
internal class GoogleFirebase
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : FirebaseSdk {
        override val isSupported: Boolean
            get() =
                GoogleApiAvailabilityLight.getInstance().isGooglePlayServicesAvailable(context) ==
                    ConnectionResult.SUCCESS

        /** The service and a sync can call it at the same time, and Firebase refuses a second default app. */
        @Synchronized
        override fun start(app: FcmApp) {
            val options = app.toOptions()
            val current = FirebaseApp.getApps(context).find { it.name == FirebaseApp.DEFAULT_APP_NAME }
            if (current?.options != options) {
                current?.delete()
                FirebaseApp.initializeApp(context, options)
            }
        }

        override suspend fun register(): Boolean = FirebaseMessaging.getInstance().register().succeeds()

        override suspend fun unregister(): Boolean = FirebaseMessaging.getInstance().unregister().succeeds()

        private fun FcmApp.toOptions(): FirebaseOptions =
            FirebaseOptions
                .Builder()
                .setProjectId(projectId)
                .setApplicationId(applicationId)
                .setApiKey(apiKey)
                .setGcmSenderId(senderId)
                .build()
    }

/** Waits for the end of the task. The exception can have the installation ID, so nobody gets it. */
internal suspend fun Task<*>.succeeds(): Boolean =
    suspendCancellableCoroutine { waiting ->
        addOnCompleteListener(Runnable::run) { waiting.resume(it.isSuccessful) }
    }
