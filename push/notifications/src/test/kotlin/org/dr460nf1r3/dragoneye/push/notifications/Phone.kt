package org.dr460nf1r3.dragoneye.push.notifications

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Looper
import dagger.hilt.internal.GeneratedComponent
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationActions
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRefreshQueue
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import java.time.Instant
import java.time.InstantSource
import java.time.ZoneOffset

/** Everything that the module gets from the app, and what the user sees. */
internal class Phone :
    NotificationActionEntryPoint,
    GeneratedComponent {
    val application = RuntimeEnvironment.getApplication() as PhoneApplication
    val manager: NotificationManager = application.getSystemService(NotificationManager::class.java)
    var now: Instant = STARTED
    val source = FakeAlertSource()
    val silences = FakeSilenceControl()
    val store = FakeNotificationStore()
    val appLock = FakeAppLockSettings()
    val queue = FakeRefreshQueue()
    val profiles = FakeProfileStore(SAMPLE_PROFILE, OFFICE)
    val channels = NotificationChannels(application, PostedNotifications(application))

    /** The source that the actions read. A test can replace it. */
    var actionSource: AlertSource = source
    private val clock = InstantSource { now }.withZone(ZoneOffset.UTC)
    private val links =
        object : NotificationLinks {
            override fun open(
                profile: ProfileId,
                labels: Map<String, String>?,
            ) = opening("$profile ${labels ?: "error"}")

            override fun openSilences(profile: ProfileId) = opening("$profile silences")
        }
    private val permission = ActionPermission(application, store, appLock)
    private val intents = ActionIntents(application)
    private val posted = PostedNotifications(application)
    private val changes =
        CardChanges(context = application, intents = intents, permission = permission, clock = clock)
    val display =
        AndroidNotificationDisplay(
            cards = AlertCards(context = application, links = links, intents = intents, permission = permission),
            silences =
                SilenceCards(
                    context = application,
                    links = links,
                    intents = intents,
                    permission = permission,
                    posted = posted,
                    clock = clock,
                ),
            errors = ErrorCards(application, links),
            channels = channels,
            posted = posted,
        )
    var isSignedIn = true
    val notifications =
        ShownNotifications(store = store, display = display, profiles = profiles, isSignedIn = { isSignedIn })

    init {
        application.phone = this
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    /** The notifications by their tags. */
    val shown: Map<String, Notification>
        get() = manager.activeNotifications.associate { it.tag to it.notification }

    val single: Notification
        get() = shown.values.single()

    override fun runner() =
        ActionRunner(
            work =
                ActionWork(
                    profiles = profiles,
                    actions = NotificationActions(actionSource, silences, clock) { Outcome.Success("Dragon") },
                    queue = queue,
                ),
            intents = intents,
            permission = permission,
            cards =
                ActionCards(
                    results = ResultCards(application, changes),
                    silences = SilenceResultCards(application, changes, clock),
                ),
            posted = posted,
            notifications = notifications,
        )

    private fun opening(target: String): PendingIntent {
        val intent = Intent(application, Activity::class.java).setAction(target)
        return PendingIntent.getActivity(application, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    fun setLocked(isLocked: Boolean) {
        shadowOf(application.getSystemService(KeyguardManager::class.java)).setIsDeviceLocked(isLocked)
    }

    fun touch(title: String) {
        single.action(title).actionIntent.send()
        idle()
    }

    fun idle() = shadowOf(Looper.getMainLooper()).idle()

    fun pass(duration: Duration) = shadowOf(Looper.getMainLooper()).idleFor(duration)
}

internal val Notification.title: String?
    get() = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()

internal val Notification.text: String?
    get() = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

internal val Notification.lines: List<String>
    get() =
        extras
            .getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?.lines()
            .orEmpty()

/** Android makes no sound for a member of a group whose summary has the sound. */
internal val Notification.isSilent: Boolean
    get() = groupAlertBehavior == Notification.GROUP_ALERT_SUMMARY

internal val Notification.actionTitles: List<String>
    get() = actions.orEmpty().map { it.title.toString() }

internal fun Notification.action(title: String): Notification.Action = actions.single { it.title == title }

/** What [NotificationLinks] would open. */
internal val PendingIntent.target: String?
    get() = shadowOf(this).savedIntent.action

internal val Notification.isOngoing: Boolean
    get() = flags and Notification.FLAG_ONGOING_EVENT != 0
