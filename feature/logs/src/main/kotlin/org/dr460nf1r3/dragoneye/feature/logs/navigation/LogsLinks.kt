package org.dr460nf1r3.dragoneye.feature.logs.navigation

import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks

/** The ways from the logs to other screens. */
data class LogsLinks(
    val common: CommonLinks = CommonLinks(),
    /** The history and the saved queries. */
    val onOpenLog: () -> Unit = {},
    /** The page of the active profile, which has the choice of the data source. */
    val onOpenProfile: () -> Unit = {},
    /** Gets a query that gives numbers, which the query console shows. */
    val onOpenNumbers: (LogSearch) -> Unit = {},
    /** Opens the lines around a line. */
    val onShowSurrounding: (LinePlace) -> Unit = {},
    /** Opens the log screen above the lines around a line. */
    val onOpenLogs: (LogSearch) -> Unit = {},
)
