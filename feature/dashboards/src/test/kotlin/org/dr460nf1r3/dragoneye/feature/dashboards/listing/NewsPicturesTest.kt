package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems.Problem
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Test
import org.robolectric.annotation.Config
import java.time.Instant

private const val HOST = "blog.example.org"
private val CONTENT = NewsContent("https://$HOST/feed.xml")
private val PAGE = ResolvedLink.Target.Browser("https://$HOST/post")
private val ENTRIES =
    listOf(
        NewsItems.Entry(
            title = "Version 13.4 has a faster search for dashboards",
            text =
                "The search now keeps an index of all titles, tags and folders. An instance with ten thousand " +
                    "dashboards answers in less than a tenth of a second, and the index needs no other database.",
            date = Instant.parse("2026-12-24T09:30:00Z"),
            target = PAGE,
        ),
        NewsItems.Entry(title = "Holidays", text = "", date = Instant.parse("2026-12-20T08:00:00Z"), target = PAGE),
        NewsItems.Entry(
            title = "How to find the query that makes a dashboard slow",
            text = "Open the inspector of the panel and look at the time of each request.",
            date = Instant.parse("2025-11-03T15:00:00Z"),
            target = null,
        ),
    )
private val FULL = ListSample("News", CONTENT, NewsItems(HOST, ENTRIES + ENTRIES + ENTRIES))
private val LOCKED = ListSample("Blog", CONTENT, NewsItems(HOST, problem = Problem.LOCKED))
private val LOCAL = ListSample("Blog", CONTENT, NewsItems("192.168.178.20:8443", problem = Problem.LOCKED))
private val EMPTY = ListSample("Releases", CONTENT, NewsItems(HOST))
private val BROKEN = ListSample("Security", CONTENT, NewsItems(HOST, problem = Problem.NO_FEED))

/** The news panel on the dashboard and in full screen. */
class NewsPicturesTest : ListPictures() {
    override val name = "News"
    override val panels = listOf(FULL, EMPTY, LOCKED, BROKEN)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun fullScreen() = inFullScreen("News_full_screen", FULL)

    @Test
    @Config(qualifiers = TABLET)
    fun wide() = inFullScreen("News_full_screen-wide", FULL)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun locked() = inFullScreen("News_locked", LOCKED)

    @Test
    @Config(qualifiers = GERMAN)
    fun german() = inFullScreen("News_german", LOCAL)

    @Test
    fun empty() = inFullScreen("News_empty", EMPTY)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun error() = inFullScreen("News_error", BROKEN)
}
