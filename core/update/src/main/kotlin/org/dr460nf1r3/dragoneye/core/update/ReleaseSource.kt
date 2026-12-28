package org.dr460nf1r3.dragoneye.core.update

public interface ReleaseSource {
    public suspend fun latest(): ReleaseAnswer

    /** The page for the user. Its address never comes from an answer. */
    public fun pageOf(version: ReleaseVersion): String
}
