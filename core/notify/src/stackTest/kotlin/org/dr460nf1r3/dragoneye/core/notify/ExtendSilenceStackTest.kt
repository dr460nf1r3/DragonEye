package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.loginName
import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.data.alertmanager.ProxyAlertSource
import org.dr460nf1r3.dragoneye.data.alertmanager.ProxySilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRefreshQueue
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.dr460nf1r3.dragoneye.testing.stack.signInToStack
import org.dr460nf1r3.dragoneye.testing.stack.stackAuthentication
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/** The way of a silence from Alertmanager to the notification, and of the action back. Only Android is a fake. */
class ExtendSilenceStackTest {
    private val clock = Clock.systemUTC()
    private val profile = TestStack.profile.copy(login = LoginMethod.Password)
    private val authentication = stackAuthentication()
    private val user = authentication.sessions::userName
    private val silences = ProxySilenceControl(authentication.http, ParserThreads())
    private val source = ProxyAlertSource(authentication.http, ParserThreads())
    private val display = FakeNotificationDisplay()
    private val queue = FakeRefreshQueue()
    private val notifier =
        SilenceNotifier(
            silences = silences,
            shown =
                ShownNotifications(
                    store =
                        FakeNotificationStore().apply {
                            rules.value = NotificationRules(silences = SilenceRule(leadMinutes = 1))
                        },
                    display = display,
                    profiles = FakeProfileStore(profile),
                    isSignedIn = { authentication.sessions.loginName(it) != null },
                ),
            queue = queue,
            creator = user,
            now = { clock.instant().atZone(ZoneOffset.UTC) },
        )
    private val actions = NotificationActions(source = source, silences = silences, clock = clock, creator = user)
    private var created: SilenceId? = null

    @After
    fun expire() {
        runBlocking { created?.let { silences.expire(profile, it) } }
    }

    /** Alertmanager starts a silence at the earliest now, so the test waits until its last minute begins. */
    @Test
    fun `a silence that ends soon gives a notification, and its action extends the silence`() =
        runTest {
            authentication.signInToStack(profile)
            val end = (clock.instant() + LEAD + Duration.ofSeconds(5)).truncatedTo(ChronoUnit.MILLIS)
            val id = silences.save(profile, draftUntil(end)).expectSuccess().also { created = it }

            notifier.refresh(profile).expectSuccess()
            assertTrue(planned().isEmpty())
            assertEquals(end - LEAD, queue.wakeUps[profile.id])

            eventually(read = { clock.instant() }) { it > end - LEAD }
            notifier.refresh(profile).expectSuccess()
            val notification = planned().single()
            assertEquals(id, notification.silence.id)
            assertTrue(notification.isOwn)

            val result = actions.change(profile, id, SilenceAction.EXTEND_ONE_HOUR)
            val extended = end + Duration.ofHours(1)
            assertEquals(ActionResult.Extended(end = extended, before = end), result)
            assertEquals(extended, silence(id).end)
            assertEquals(SilenceState.ACTIVE, silence(id).state)

            notifier.refresh(profile).expectSuccess()
            assertEquals(setOf(id), display.silencePlans.last().cancel)

            assertEquals(ActionResult.TakenBack, actions.restore(profile, id, end))
            assertEquals(end, silence(id).end)
            assertEquals(ActionResult.Ended(before = end), actions.change(profile, id, SilenceAction.EXPIRE))
            assertEquals(SilenceState.EXPIRED, silence(id).state)
        }

    private suspend fun draftUntil(end: Instant) =
        SilenceDraft(
            matchers = listOf(LabelMatcher(name = "alertname", value = "ExtendSilenceStackTest")),
            end = end,
            creator = user(profile.id).expectSuccess(),
            comment = "Test of the notification",
        )

    private fun planned(): List<SilenceNotification> = display.silencePlans.last().show

    private suspend fun silence(id: SilenceId): Silence =
        silences.silences(profile).expectSuccess().single { it.id == id }

    private companion object {
        val LEAD: Duration = Duration.ofMinutes(1)
    }
}
