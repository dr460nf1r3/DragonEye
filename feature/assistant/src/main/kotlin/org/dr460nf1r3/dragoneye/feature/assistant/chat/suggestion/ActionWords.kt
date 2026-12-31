package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.feature.assistant.R

@get:StringRes
internal val SuggestedAction.title: Int
    get() =
        when (this) {
            is SuggestedAction.Acknowledge -> {
                R.string.assistant_chat_acknowledgement
            }

            is SuggestedAction.CreateSilence -> {
                R.string.assistant_chat_new_silence
            }

            is SuggestedAction.ChangeSilence -> {
                R.string.assistant_chat_changed_silence
            }

            is SuggestedAction.ExtendSilence -> {
                R.string.assistant_chat_longer_silence
            }

            is SuggestedAction.EndSilence -> {
                R.string.assistant_chat_silence_end
            }

            is SuggestedAction.CreateAnnotation -> {
                R.string.assistant_chat_new_annotation
            }

            is SuggestedAction.ChangeAnnotation -> {
                R.string.assistant_chat_changed_annotation
            }

            is SuggestedAction.DeleteAnnotation -> {
                R.string.assistant_chat_old_annotation
            }

            is SuggestedAction.Star -> {
                starWords(
                    add = R.string.assistant_chat_star,
                    remove = R.string.assistant_chat_star_removal,
                )
            }

            is SuggestedAction.SaveQuery -> {
                R.string.assistant_chat_saved_query
            }

            is SuggestedAction.ChangeNotifications -> {
                R.string.assistant_chat_notifications
            }
        }

/** The filled button says what it does. */
@get:StringRes
internal val SuggestedAction.verb: Int
    get() =
        when (this) {
            is SuggestedAction.Acknowledge -> {
                R.string.assistant_chat_acknowledge
            }

            is SuggestedAction.CreateSilence -> {
                R.string.assistant_chat_create_silence
            }

            is SuggestedAction.ChangeSilence -> {
                R.string.assistant_chat_change_silence
            }

            is SuggestedAction.ExtendSilence -> {
                R.string.assistant_chat_extend_silence
            }

            is SuggestedAction.EndSilence -> {
                R.string.assistant_chat_end_silence
            }

            is SuggestedAction.CreateAnnotation -> {
                R.string.assistant_chat_create_annotation
            }

            is SuggestedAction.ChangeAnnotation -> {
                R.string.assistant_chat_change_annotation
            }

            is SuggestedAction.DeleteAnnotation -> {
                R.string.assistant_chat_delete_annotation
            }

            is SuggestedAction.Star -> {
                starWords(
                    add = R.string.assistant_chat_add_star,
                    remove = R.string.assistant_chat_remove_star,
                )
            }

            is SuggestedAction.SaveQuery -> {
                R.string.assistant_chat_save_query
            }

            is SuggestedAction.ChangeNotifications -> {
                R.string.assistant_chat_change_notifications
            }
        }

/**
 * An end, a deletion and a star have no values that a form could change. The page of the notifications saves each
 * change at once, so it is no form.
 */
internal val SuggestedAction.hasForm: Boolean
    get() =
        when (this) {
            is SuggestedAction.CreateAnnotation -> place != null

            is SuggestedAction.ChangeAnnotation -> place != null

            is SuggestedAction.EndSilence,
            is SuggestedAction.DeleteAnnotation,
            is SuggestedAction.Star,
            is SuggestedAction.ChangeNotifications,
            -> false

            is SuggestedAction.Acknowledge,
            is SuggestedAction.CreateSilence,
            is SuggestedAction.ChangeSilence,
            is SuggestedAction.ExtendSilence,
            is SuggestedAction.SaveQuery,
            -> true
        }

@StringRes
private fun SuggestedAction.Star.starWords(
    @StringRes add: Int,
    @StringRes remove: Int,
): Int = if (isStarred) add else remove
