package org.dr460nf1r3.dragoneye.core.model

/** Content of a server that is kept outside of the files of the phone, so it must not outlive its user. */
public fun interface KeptContent {
    /**
     * Removes the content of the [profile] after a sign-out, before the profile is deleted, and when it gets another
     * Grafana. The [problem] says why there is no content, if the user can do something about it.
     */
    public suspend fun forget(
        profile: ProfileId,
        problem: ReadProblem?,
    )
}
