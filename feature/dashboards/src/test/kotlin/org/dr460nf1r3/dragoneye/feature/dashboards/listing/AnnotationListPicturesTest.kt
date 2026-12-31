package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Test
import org.robolectric.annotation.Config
import java.time.Duration

private val ROWS =
    listOf(
        note("Restarted Prometheus", listOf("restart"), author = "dragon"),
        note("Release 1.2 of the relay", listOf("release", "relay"), author = "pipeline").before(Duration.ofHours(3)),
        note(
            "Maintenance of the storage nodes, the copies of the volumes are behind until the end",
            listOf("maintenance", "node"),
        ).before(Duration.ofHours(20), length = Duration.ofMinutes(90)),
        note("Changed the scrape interval", author = "dragon").before(Duration.ofDays(4)),
        note("").before(Duration.ofDays(9)),
    ).map { Row(it, targetOf("node")) }
private val FULL = ListSample("Annotations", AnnotationListContent(), AnnotationItems(ROWS + ROWS + ROWS))
private val SHORT =
    ListSample(
        title = "Releases",
        content = AnnotationListContent(hasTags = false, hasAuthor = false),
        items = AnnotationItems(ROWS.drop(1).take(2)),
    )
private val EMPTY = ListSample("Outages", AnnotationListContent(), AnnotationItems(emptyList()))
private val BROKEN =
    ListSample(
        title = "Deployments",
        content = AnnotationListContent(),
        items = null,
        error = StackError.Unreachable,
    )

/** The annotations list on the dashboard and in full screen. */
class AnnotationListPicturesTest : ListPictures() {
    override val name = "Annotations_list"
    override val panels = listOf(FULL, SHORT, EMPTY, BROKEN)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun fullScreen() = inFullScreen("Annotations_list_full_screen", FULL)

    @Test
    @Config(qualifiers = GERMAN)
    fun german() = inFullScreen("Annotations_list_german", FULL)

    @Test
    @Config(qualifiers = TABLET)
    fun wide() = inFullScreen("Annotations_list_full_screen-wide", FULL)

    @Test
    fun empty() = inFullScreen("Annotations_list_empty", EMPTY)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun error() = inFullScreen("Annotations_list_error", BROKEN)
}

private fun ChartEvent.Annotation.before(
    age: Duration,
    length: Duration? = null,
) = copy(start = NOW - age, end = length?.let { NOW - age + it })
