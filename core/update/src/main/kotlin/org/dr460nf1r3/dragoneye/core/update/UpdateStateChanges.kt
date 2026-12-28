package org.dr460nf1r3.dragoneye.core.update

public fun UpdateState.noticeFor(installed: ReleaseVersion): Release? =
    latest?.takeIf { isOn && it.version > installed }

public fun UpdateState.choose(isOn: Boolean): UpdateState =
    if (isOn) copy(choice = UpdateChoice.ON) else UpdateState(choice = UpdateChoice.OFF, known = known)

/** A new installation has no news. */
public fun UpdateState.startWith(installed: ReleaseVersion): UpdateState = if (known == null) seen(installed) else this

public fun UpdateState.seen(installed: ReleaseVersion): UpdateState = copy(known = installed)

public fun UpdateState.cardFor(
    installed: ReleaseVersion,
    hasProfile: Boolean,
): StartCard? =
    when {
        known != null && known < installed -> StartCard.UPDATED
        hasProfile && choice == UpdateChoice.UNANSWERED -> StartCard.QUESTION
        else -> null
    }
