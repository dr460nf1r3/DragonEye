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
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRefreshQueue
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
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

    /** The source that the actions read. A test can replace it. */
    var actionSource: AlertSource = source
    private val clock = InstantSource { now }.withZone(ZoneOffset.UTC)
    private val links =
        object : NotificationLinks {
            override fun open(
                profile: ProfileId,
                labels: Map<String, String>?,
            ) = opening("$profile ${labels ?: "error"}")

            override fun openInvestigation(
                profile: ProfileId,
                group: NotificationKey,
            ) = opening("$profile ${group.value} investigation")

            override fun openSilences(profile: ProfileId) = opening("$profile silences")
        }
    private val permission = ActionPermission(application, store, appLock)
    private val intents = ActionIntents(application)
    private val group = ProfileGroup(application, links)
    private val posted = PostedNotifications(application, group)
    val channels = NotificationChannels(application, posted)
    private val changes =
        CardChanges(context = application, intents = intents, permission = permission, clock = clock)
    private val investigations = InvestigationCards(application)
    val display =
        AndroidNotificationDisplay(
            cards =
                AlertCards(
                    context = application,
                    group = group,
                    links = links,
                    intents = intents,
                    permission = permission,
                    investigations = investigations,
                ),
            investigations = investigations,
            silences =
                SilenceCards(
                    context = application,
                    group = group,
                    links = links,
                    intents = intents,
                    permission = permission,
                    clock = clock,
                ),
            errors = ErrorCards(application, group, links),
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

    /** What the user sees and touches in place of the closed notifications of a group. */
    val bundles: Map<String, Notification>
        get() =
            manager.activeNotifications
                .map { it.notification }
                .filter { it.isSummary }
                .associateBy { it.group }

    /** The notifications by their tags. The summary of a group is not one, but it must not stay without them. */
    val shown: Map<String, Notification>
        get() {
            val all = manager.activeNotifications.associate { it.tag to it.notification }
            val cards = all.filterValues { !it.isSummary }
            assertEquals("summaries of nothing", emptySet<String>(), bundles.keys - cards.values.map { it.group })
            return cards
        }

    val single: Notification
        get() = shown.values.single()

    override fun posted() = posted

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

    /** Android removes the notification after its time, and tells it to the app only by the intent for this. */
    fun timeOut(tag: String) {
        pass(Duration.ofSeconds(10))
        val ended = checkNotNull(shown[tag])
        manager.cancel(tag, 1)
        ended.deleteIntent?.send()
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

internal val Notification.isSummary: Boolean
    get() = flags and Notification.FLAG_GROUP_SUMMARY != 0

internal val Notification.actionTitles: List<String>
    get() = actions.orEmpty().map { it.title.toString() }

internal fun Notification.action(title: String): Notification.Action = actions.single { it.title == title }

/** What [NotificationLinks] would open. */
internal val PendingIntent.target: String?
    get() = shadowOf(this).savedIntent.action

internal val Notification.isOngoing: Boolean
    get() = flags and Notification.FLAG_ONGOING_EVENT != 0
