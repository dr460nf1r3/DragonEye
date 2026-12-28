package org.dr460nf1r3.dragoneye.wear.app.action

import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.wear.NoNeed
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.Refusal
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer

/** Null if the phone did what the watch asked for. */
internal fun PhoneReply.toEnd(): PhoneEnd? =
    when (this) {
        is PhoneReply.Answered -> answer.toEnd()
        PhoneReply.NoAnswer -> PhoneEnd.NO_ANSWER
        PhoneReply.NoPhone -> PhoneEnd.NO_PHONE
        PhoneReply.UpdatePhone -> PhoneEnd.UPDATE_PHONE
        PhoneReply.UpdateWatch -> PhoneEnd.UPDATE_WATCH
    }

private fun WatchAnswer.toEnd(): PhoneEnd? =
    when (this) {
        is WatchAnswer.Refreshed, WatchAnswer.Silenced -> null
        WatchAnswer.TakenBack -> PhoneEnd.TAKEN_BACK
        WatchAnswer.TooLate -> PhoneEnd.TOO_LATE
        is WatchAnswer.NothingToDo -> reason.toEnd()
        WatchAnswer.ConfirmOnPhone -> PhoneEnd.CONFIRM_ON_PHONE
        WatchAnswer.Unknown -> PhoneEnd.UNKNOWN
        WatchAnswer.NotWritten -> PhoneEnd.NOT_WRITTEN
        is WatchAnswer.Refused -> refusal.toEnd()
        is WatchAnswer.Failed -> problem.toEnd()
    }

private fun NoNeed.toEnd(): PhoneEnd =
    when (this) {
        NoNeed.OVER -> PhoneEnd.OVER
        NoNeed.SILENCED -> PhoneEnd.SILENCED_BEFORE
        NoNeed.SUPPRESSED -> PhoneEnd.SUPPRESSED
    }

private fun Refusal.toEnd(): PhoneEnd =
    when (this) {
        Refusal.APP_LOCKED -> PhoneEnd.APP_LOCKED
        Refusal.TURNED_OFF -> PhoneEnd.TURNED_OFF
        Refusal.WATCH_LOCKED -> PhoneEnd.WATCH_LOCKED
        Refusal.WATCH_WITHOUT_LOCK -> PhoneEnd.WATCH_WITHOUT_LOCK
        Refusal.NOT_PERMITTED -> PhoneEnd.NOT_PERMITTED
        Refusal.NO_PROFILE -> PhoneEnd.PROFILE_GONE
        Refusal.WRONG_TIME -> PhoneEnd.WRONG_TIME
        Refusal.NOT_SAVED -> PhoneEnd.NOT_SAVED
        Refusal.INVALID -> PhoneEnd.NOT_UNDERSTOOD
    }

private fun ReadProblem.toEnd(): PhoneEnd =
    when (this) {
        ReadProblem.SIGNED_OUT -> PhoneEnd.SIGNED_OUT
        ReadProblem.UNREACHABLE -> PhoneEnd.UNREACHABLE
        ReadProblem.GONE, ReadProblem.CONFIDENTIAL, ReadProblem.UNSUPPORTED, ReadProblem.FAILED -> PhoneEnd.FAILED
    }
