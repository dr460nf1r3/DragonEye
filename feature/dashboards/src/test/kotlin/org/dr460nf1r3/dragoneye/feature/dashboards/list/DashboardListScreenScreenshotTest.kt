package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.text.input.TextFieldState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.Notice
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

private val NOTHING = LIST_CONTENT.copy(starred = emptyList(), folders = emptyList())

private val OFFLINE =
    DashboardListState.Offline(
        error = StackError.Unreachable,
        dashboards =
            listOf(2L, 300L).map { minutes ->
                KeptDashboard(
                    uid = "$minutes",
                    title = "Dashboard $minutes",
                    age = SnapshotAge(takenAt = NOW - Duration.ofMinutes(minutes), now = NOW),
                )
            },
        isRefreshing = false,
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class DashboardListScreenScreenshotTest {
    @Test
    fun phone() = screen("List_phone", LIST_CONTENT)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("List_dark", LIST_CONTENT)

    @Test
    @Config(qualifiers = TABLET)
    fun tablet() = screen("List_tablet", LIST_CONTENT)

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = screen("List_large_font", LIST_CONTENT)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = screen("List_german", LIST_CONTENT)

    @Test
    fun empty() = screen("List_empty", NOTHING)

    @Test
    fun noProfile() = screen("List_no_profile", DashboardListState.NoProfile)

    @Test
    fun signedOut() = screen("List_signed_out", DashboardListState.Failed(StackError.SignedOut))

    @Test
    fun failedRefresh() =
        screen("List_problem", LIST_CONTENT.copy(problem = StackError.Server(500, "database is locked")))

    @Test
    fun offline() = screen("List_offline", OFFLINE)

    @Test
    fun notice() =
        screen(
            name = "List_notice",
            state = LIST_CONTENT.copy(problem = StackError.Unreachable),
            notice =
                Notice {
                    NoticeCard(severity = Severity.INFO, title = "Notice", explanation = "The app says something.")
                },
        )

    private fun screen(
        name: String,
        state: DashboardListState,
        notice: Notice? = null,
    ) = picture(name) {
        DashboardListScreen(
            state = state,
            search = TextFieldState(),
            actions = listActions(),
            notice = notice,
        )
    }
}
