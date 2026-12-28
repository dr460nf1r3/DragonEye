package org.dr460nf1r3.dragoneye.core.update

public interface ReleaseSource {
    public suspend fun latest(): ReleaseAnswer
}
