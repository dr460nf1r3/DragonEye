package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem

/**
 * The profiles whose content must still go from the watch, each with the problem that the watch then shows. They
 * survive the end of the process. Both functions throw an `IOException` if the file does not work.
 */
public interface WatchDebts {
    public suspend fun read(): Map<ProfileId, ReadProblem?>

    public suspend fun update(change: (Map<ProfileId, ReadProblem?>) -> Map<ProfileId, ReadProblem?>)
}
