package org.dr460nf1r3.dragoneye.feature.notifications.overview

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.feature.notifications.NOW
import org.dr460nf1r3.dragoneye.feature.notifications.NTFY
import org.dr460nf1r3.dragoneye.feature.notifications.SUNUP
import org.dr460nf1r3.dragoneye.feature.notifications.permission.NotificationPermission
import org.dr460nf1r3.dragoneye.feature.notifications.profile.Distributors
import org.dr460nf1r3.dragoneye.feature.notifications.profile.ProfileSettings
import org.dr460nf1r3.dragoneye.feature.notifications.profile.PushStatus
import org.dr460nf1r3.dragoneye.feature.notifications.profile.Receivers
import org.dr460nf1r3.dragoneye.feature.notifications.rules.RuleDialog
import org.dr460nf1r3.dragoneye.feature.notifications.settings
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneOffset

// High enough for the whole screen, because a picture does not scroll.
private const val TALL = "w400dp-h1900dp-notnight-xhdpi"
private const val TALL_DARK = "w400dp-h1900dp-night-xhdpi"
private const val TALL_LARGE_FONT = "w400dp-h4200dp-notnight-xhdpi"
private const val WIDE_TALL = "w900dp-h1300dp-notnight-xhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationsScreenScreenshotTest {
    private val night = QuietHours(start = LocalTime.of(22, 0), end = LocalTime.of(7, 0), days = WORKDAYS)
    private val push =
        settings(status = PushStatus.Registered(PushWay.UNIFIED_PUSH, NOW))
            .copy(distributors = Distributors(listOf(NTFY, SUNUP), current = NTFY), chosenReceivers = setOf("pager"))
    private val problem =
        settings(status = PushStatus.Failed(PushProblem.RELAY_REFUSED, lastRegistration = NOW))
            .copy(receivers = Receivers.Failed(StackError.Unreachable))
    private val polling = settings(status = PushStatus.Polling(30)).copy(hasRelay = false, pollingMinutes = 30)

    @Test
    @Config(qualifiers = TALL)
    fun push() = screen("Push", push)

    @Test
    @Config(qualifiers = TALL_DARK)
    fun pushDark() = screen("Push_dark", push)

    @Test
    @Config(qualifiers = TALL)
    fun problem() = screen("Problem", problem)

    @Test
    @Config(qualifiers = TALL_DARK)
    fun problemDark() = screen("Problem_dark", problem)

    @Test
    @Config(qualifiers = TALL)
    fun polling() = screen("Polling", polling)

    @Test
    @Config(qualifiers = TALL_DARK)
    fun pollingDark() = screen("Polling_dark", polling)

    @Test
    @Config(qualifiers = PHONE)
    fun noPermission() = screen("No_permission", push, permission = NotificationPermission.MISSING)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun noPermissionDark() = screen("No_permission_dark", push, permission = NotificationPermission.REFUSED)

    @Test
    @Config(qualifiers = TALL)
    fun quietHours() = quietHours("Quiet_hours")

    @Test
    @Config(qualifiers = TALL_DARK)
    fun quietHoursDark() = quietHours("Quiet_hours_dark")

    @Test
    @Config(qualifiers = TALL_LARGE_FONT, fontScale = 2f)
    fun largeFont() = screen("Large_font", problem, NotificationRules(quietHours = night))

    @Test
    @Config(qualifiers = WIDE_TALL)
    fun wide() =
        screen(
            name = "Wide",
            profile = push,
            rules = NotificationRules(quietHours = night),
            permission = NotificationPermission.MISSING,
        )

    @Test
    @Config(qualifiers = WIDE)
    fun noProfile() = screen("No_profile_wide", profile = null)

    @Test
    @Config(qualifiers = PHONE)
    fun rule() = dialog("Rule")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun ruleDark() = dialog("Rule_dark")

    private fun quietHours(name: String) =
        screen(name = name, profile = OFF, rules = NotificationRules(quietHours = night), isAppLockEnabled = true)

    private fun screen(
        name: String,
        profile: ProfileSettings?,
        rules: NotificationRules = NotificationRules(),
        isAppLockEnabled: Boolean = false,
        permission: NotificationPermission = NotificationPermission.GRANTED,
    ) = picture(name) {
        NotificationsScreen(
            state = NotificationSettingsState.Content(profile, rules, isAppLockEnabled),
            permission = permission,
            zone = ZoneOffset.UTC,
            actions = NotificationSettingsActions(),
        )
    }

    private fun dialog(name: String) =
        picture(name) {
            RuleDialog(
                severity = AlertSeverity.WARNING,
                rule = SeverityRule(usual = Delivery.SOUND, quiet = Delivery.SILENT),
                onChange = {},
                onClose = {},
            )
        }

    private companion object {
        val WORKDAYS = DayOfWeek.entries.toSet() - DayOfWeek.SATURDAY - DayOfWeek.SUNDAY
        val OFF = settings(status = PushStatus.Off).copy(choice = PushChoice.OFF)
    }
}
