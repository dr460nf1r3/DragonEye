package org.dr460nf1r3.dragoneye.push.fcm

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import javax.inject.Inject

private const val FILE = "fcm"
private const val KEY = "registration"

/** Keeps the public values of the Firebase project, because a message can start the process without a relay. */
internal class FcmPreferences
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        /** Null if no profile uses FCM. An unreadable value is null too, and the next sync writes it again. */
        var registration: FcmRegistration?
            get() = file().getString(KEY, null)?.let(::parse)
            set(value) {
                file().edit { putString(KEY, value?.let { Json.encodeToString(it) }) }
            }

        private fun file() = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

        private fun parse(text: String): FcmRegistration? =
            try {
                Json.decodeFromString<FcmRegistration>(text)
            } catch (_: IllegalArgumentException) {
                null
            }
    }
