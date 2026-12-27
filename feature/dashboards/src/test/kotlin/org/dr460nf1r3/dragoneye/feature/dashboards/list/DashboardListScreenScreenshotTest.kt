package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.text.input.TextFieldState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.PHONE
import org.dr460nf1r3.dragoneye.feature.dashboards.PHONE_DARK
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge
import org.dr460nf1r3.dragoneye.feature.dashboards.picture
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

private val DASHBOARDS =
    listOf(
        summary(
            uid = "node",
            title = "Node overview",
            folder = "Linux",
            isStarred = true,
            tags = listOf("os", "hardware"),
        ),
        summary(uid = "postgres", title = "PostgreSQL replication and locks", folder = "Databases", isStarred = true),
        summary(uid = "traefik", title = "Traefik", folder = "Network", isStarred = true, tags = listOf("proxy")),
        summary(uid = "mysql", title = "MySQL", folder = "Databases"),
        summary(uid = "home", title = "Home"),
    )

private val CONTENT =
    DashboardListState.Content(
        starred = DASHBOARDS.starredFirst(),
        folders = DASHBOARDS.inFolders(),
        isFiltered = false,
        isRefreshing = false,
        problem = null,
    )

private val NOTHING = CONTENT.copy(starred = emptyList(), folders = emptyList())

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
    fun phone() = screen("List_phone", CONTENT)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("List_dark", CONTENT)

    @Test
    @Config(qualifiers = TABLET)
    fun tablet() = screen("List_tablet", CONTENT)

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = screen("List_large_font", CONTENT)

    @Test
    fun empty() = screen("List_empty", NOTHING)

    @Test
    fun noProfile() = screen("List_no_profile", DashboardListState.NoProfile)

    @Test
    fun signedOut() = screen("List_signed_out", DashboardListState.Failed(StackError.SignedOut))

    @Test
    fun failedRefresh() = screen("List_problem", CONTENT.copy(problem = StackError.Server(500, "database is locked")))

    @Test
    fun offline() = screen("List_offline", OFFLINE)

    private fun screen(
        name: String,
        state: DashboardListState,
    ) = picture(name) {
        DashboardListScreen(
            state,
            TextFieldState(),
            DashboardListActions(onOpen = {}, onOpenSettings = {}, onSignIn = {}, onRefresh = {}, onStar = { _, _ -> }),
        )
    }
}
