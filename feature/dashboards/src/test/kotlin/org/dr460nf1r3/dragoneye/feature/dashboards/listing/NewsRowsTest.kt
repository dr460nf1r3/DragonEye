package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems.Problem
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NewsRowsTest {
    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<ListingAction>()

    @Test
    fun `a feed loads only after the user permits its server`() {
        show(NewsItems("feed.example.org", problem = Problem.LOCKED))
        compose.onNodeWithText("Load the feed from feed.example.org?").assertIsDisplayed()
        assertEquals(emptyList<ListingAction>(), actions)

        compose.onNodeWithText("Load feed").performClick()

        assertEquals(listOf(ListingAction.PermitFeed("feed.example.org")), actions)
    }

    @Test
    fun `the question for an address of the local network says so`() {
        val shown = mutableStateOf("192.168.1.5:8443")
        compose.setContent { ShownList(NewsItems(shown.value, problem = Problem.LOCKED), NewsContent(""), {}) }

        compose.onNodeWithText("Load the feed from 192.168.1.5:8443?").assertIsDisplayed()
        compose
            .onNodeWithText("This address is in your local network. The server", substring = true)
            .assertIsDisplayed()

        shown.value = "feed.example.org:8443"
        compose.onNodeWithText("Load the feed from feed.example.org:8443?").assertIsDisplayed()
        compose.onNodeWithText("local network", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a problem of the feed is not an empty feed`() {
        show(NewsItems("feed.example.org", problem = Problem.UNREACHABLE))

        compose.onNodeWithText("feed.example.org is not reachable").assertIsDisplayed()
    }

    @Test
    fun `an entry opens its link, and one without a link does nothing`() {
        val page = ResolvedLink.Target.Browser("https://example.org/a")
        val entry = NewsItems.Entry(title = "Release", text = "New", date = null, target = page)
        show(NewsItems("feed.example.org", listOf(entry, entry.copy(title = "", text = "Old", target = null))))

        compose.onNodeWithText("Release").performClick()

        assertEquals(listOf(ListingAction.OpenLink(ResolvedLink("Release", page))), actions)
        compose.onNodeWithText("Without a title").assertHasNoClickAction()
    }

    private fun show(items: NewsItems) {
        compose.setContent { ShownList(items, NewsContent(""), onAction = { actions += it }) }
    }
}
