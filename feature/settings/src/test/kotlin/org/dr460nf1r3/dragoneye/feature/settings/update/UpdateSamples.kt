package org.dr460nf1r3.dragoneye.feature.settings.update

import org.dr460nf1r3.dragoneye.core.ui.address.ReleasePage
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.core.update.changelogLines

internal val NO_ACTIONS = UpdateActions(onChoose = {}, onCheck = {}, onOpenChanges = {}, onOpenPage = {})

private val TEXT =
    """
    ### Features

    - Alerts: Silence a whole group at once
    - Query: Save a query with a name and find it again on each phone that has the same profile

    ### Bug fixes

    - Dashboards: A panel keeps its time range after a rotation
    """.trimIndent()

internal val CHANGES =
    Changes(
        version = "1.4.1",
        lines = changelogLines(TEXT),
        page = ReleasePage(ReleaseVersion(major = 1, minor = 4, patch = 1)),
        hasVersionsBetween = true,
    )
internal val OWN_CHANGES = CHANGES.copy(version = "1.2.0", page = null, hasVersionsBetween = false)
internal val NOTICE = UpdateNotice(version = "1.4.1", file = "dragoneye-1.4.1-full.apk", changes = CHANGES)
internal const val WATCH_FILE = "dragoneye-1.4.1-wear.apk"
