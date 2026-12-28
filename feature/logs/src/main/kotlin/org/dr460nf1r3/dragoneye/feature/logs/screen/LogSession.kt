package org.dr460nf1r3.dragoneye.feature.logs.screen

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.logs.editor.LabelSearch

/** The active profile with the UID of the data source for its lines. */
internal data class LogSession(
    val profile: Profile?,
    val source: String?,
)

/** Where the app looks for labels. Null if the profile or the data source is missing. */
internal fun LogSession.placeFor(range: TimeRange): LabelSearch.Place? =
    if (profile == null || source == null) null else LabelSearch.Place(profile, uid = source, range = range)
