package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.text.input.TextFieldState
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.state.Notice
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefusedStar
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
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
    LIST_CONTENT.copy(
        problem = StackError.NoNetwork(NetworkState.NONE),
        time = DataTime(NOW - Duration.ofHours(3), isOutdated = true),
        saved = mapOf("node" to NOW - Duration.ofMinutes(20), "postgres" to NOW - Duration.ofDays(3)),
    )
private val REFUSED =
    OFFLINE.copy(refusedStar = RefusedStar("home", isStarred = true, StackError.NoNetwork(NetworkState.NONE)))

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class DashboardListScreenScreenshotTest {
    @Test
    fun phone() = screen("List_phone", WITH_RECENT)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("List_dark", WITH_RECENT)

    @Test
    @Config(qualifiers = TABLET)
    fun tablet() = screen("List_tablet", WITH_RECENT)

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = screen("List_large_font", LIST_CONTENT)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = screen("List_german", WITH_RECENT)

    @Test
    @Config(fontScale = 2f)
    fun recentLargeFont() = screen("List_recent_large_font", WITH_RECENT.copy(starred = emptyList()))

    @Test
    fun empty() = screen("List_empty", NOTHING)

    @Test
    fun offlineAndEmpty() = screen("List_offline_empty", OFFLINE.copy(starred = emptyList(), folders = emptyList()))

    @Test
    fun noProfile() = screen("List_no_profile", DashboardListState.NoProfile)

    @Test
    fun signedOut() = screen("List_signed_out", DashboardListState.Failed(StackError.SignedOut))

    @Test
    fun failedRefresh() =
        screen("List_problem", LIST_CONTENT.copy(problem = StackError.Server(500, "database is locked")))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun offline() = screen("List_offline", OFFLINE)

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun offlineGermanDark() = screen("List_offline_german_dark", OFFLINE)

    @Test
    @Config(fontScale = 2f)
    fun offlineLargeFont() = screen("List_offline_large_font", OFFLINE)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun refusedStar() = screen("List_refused_star", REFUSED)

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
        AtTime(NOW) {
            DashboardListScreen(state = state, search = TextFieldState(), actions = listActions(), notice = notice)
        }
    }
}
