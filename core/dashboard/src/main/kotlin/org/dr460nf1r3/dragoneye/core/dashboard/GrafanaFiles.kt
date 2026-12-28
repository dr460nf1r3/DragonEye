package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The files that Grafana serves for its own frontend, for example the icons and the outlines of the countries. */
public interface GrafanaFiles {
    /** The [path] starts below `public/`. Another address is a failure, and no request goes out for it. */
    public suspend fun text(
        profile: Profile,
        path: String,
    ): Outcome<String>

    /** The bytes of an image, which has a limited size. The [path] is as for [text]. */
    public suspend fun image(
        profile: Profile,
        path: String,
    ): Outcome<ByteArray>
}
