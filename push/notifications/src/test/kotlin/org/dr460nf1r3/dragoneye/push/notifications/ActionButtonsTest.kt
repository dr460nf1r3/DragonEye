package org.dr460nf1r3.dragoneye.push.notifications

import android.R.style.Theme_DeviceDefault_DayNight
import android.app.Notification
import android.view.ContextThemeWrapper
import android.view.View
import android.view.View.MeasureSpec
import android.widget.Button
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val SMALL_PHONE = "w360dp-h640dp-mdpi"

// SystemUI has `notification_side_paddings` of 16 dp on both sides of a notification.
private const val CARD_WIDTH = 360 - 2 * 16

/** Android puts all actions into one row and cuts a label without space, so the test uses the layout of Android. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = PhoneApplication::class, qualifiers = SMALL_PHONE)
class ActionButtonsTest {
    private val phone = Phone()

    @Test
    fun `a small phone shows the whole labels of an alert`() = assertAlertButtons("Acknowledge", "Silence 1h", "Open")

    @Test
    @Config(qualifiers = "de-rDE-$SMALL_PHONE")
    fun `a small phone shows the whole German labels of an alert`() =
        assertAlertButtons("Quittieren", "1 Std. stumm", "Öffnen")

    @Test
    fun `a small phone shows the whole labels of a silence that ends`() =
        assertSilenceButtons("+1 hour", "+4 hours", "End now")

    @Test
    @Config(qualifiers = "de-rDE-$SMALL_PHONE")
    fun `a small phone shows the whole German labels of a silence that ends`() =
        assertSilenceButtons("+1 Stunde", "+4 Stunden", "Beenden")

    @Test
    fun `a small phone shows the whole labels of an alert while the investigation runs`() =
        assertAlertButtons("Acknowledge", "Silence 1h", "Open", state = RUNNING)

    private fun assertAlertButtons(
        vararg labels: String,
        state: InvestigationState? = null,
    ) = runTest {
        phone.display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk"), investigation = state)))
        assertEquals(labels.toList(), phone.single.visibleLabels())
    }

    private fun assertSilenceButtons(vararg labels: String) =
        runTest {
            phone.display.showSilences(SAMPLE_PROFILE, silencePlanOf())
            assertEquals(labels.toList(), phone.single.visibleLabels())
        }

    private fun Notification.visibleLabels(): List<String> {
        val shade = ContextThemeWrapper(phone.application, Theme_DeviceDefault_DayNight)
        val host = FrameLayout(shade)
        val views = checkNotNull(NotificationCompat.Builder(shade, this).createBigContentView())
        host.addView(views.apply(shade, host))
        host.measure(MeasureSpec.makeMeasureSpec(CARD_WIDTH, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED)
        host.layout(0, 0, host.measuredWidth, host.measuredHeight)
        return actionTitles.map { host.button(it).visibleLabel() }
    }

    private fun View.button(label: String): Button {
        val found = arrayListOf<View>()
        findViewsWithText(found, label, View.FIND_VIEWS_WITH_TEXT)
        return found.filterIsInstance<Button>().single()
    }

    private fun Button.visibleLabel(): String {
        val cut = layout.getEllipsisCount(0)
        return if (cut == 0) "$text" else "${text.dropLast(cut)}…"
    }
}
